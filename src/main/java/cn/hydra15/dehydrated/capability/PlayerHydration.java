package cn.hydra15.dehydrated.capability;

import cn.hydra15.dehydrated.config.DehydratedConfig;
import cn.hydra15.dehydrated.network.HydrationNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;

/**
 * Server side implementation of {@link IHydration}.
 *
 * <p>The mechanic is a straight port of the vanilla food design:</p>
 * <ol>
 *     <li>the exhaustion gained by vanilla food each tick is mirrored, scaled by the biome modifier;</li>
 *     <li>every time exhaustion passes 4.0 it loses 4.0 and the saturation (then hydration) drops by one;</li>
 *     <li>empty hydration hurts the player, like starvation does.</li>
 * </ol>
 */
public class PlayerHydration implements IHydration
{
    public static final int MAX_HYDRATION = 20;
    public static final float MAX_SATURATION = 20.0F;
    public static final float MAX_EXHAUSTION = 40.0F;
    public static final float EXHAUSTION_THRESHOLD = 4.0F;

    private static final int SYNC_INTERVAL = 10;
    private static final int PEACEFUL_REGEN_INTERVAL = 20;

    private int hydration = MAX_HYDRATION;
    private float saturation = 5.0F;
    private float exhaustion = 0.0F;

    /** Last vanilla food exhaustion level, used to mirror the increment. */
    private float prevFoodExhaustion = 0.0F;
    private boolean initialized = false;

    private int peacefulTimer = 0;
    private int damageTimer = 0;
    private int syncTimer = 0;
    private boolean dirty = true;

    // ------------------------------------------------------------------ accessors

    @Override
    public int getHydration()
    {
        return hydration;
    }

    @Override
    public void setHydration(int value)
    {
        hydration = Mth.clamp(value, 0, MAX_HYDRATION);
    }

    @Override
    public float getSaturation()
    {
        return saturation;
    }

    @Override
    public void setSaturation(float value)
    {
        saturation = Mth.clamp(value, 0.0F, MAX_SATURATION);
    }

    @Override
    public float getExhaustion()
    {
        return exhaustion;
    }

    @Override
    public void setExhaustion(float value)
    {
        exhaustion = Mth.clamp(value, 0.0F, MAX_EXHAUSTION);
    }

    // ------------------------------------------------------------------ mutation

    @Override
    public void addExhaustion(float amount)
    {
        if (amount <= 0.0F)
        {
            return;
        }
        exhaustion = Math.min(exhaustion + amount, MAX_EXHAUSTION);
        markDirty();
    }

    @Override
    public void drink(Player player, HydrationValue value)
    {
        if (value == null || value.isEmpty())
        {
            return;
        }

        // the two deltas are independent, each one is clamped to the range of its statistic
        if (value.hydration() != 0)
        {
            // datapacks may use any magnitude, so do the addition in a wider type
            long result = (long) hydration + value.hydration();
            hydration = (int) Math.max(0L, Math.min(result, MAX_HYDRATION));
        }
        if (value.saturation() != 0.0F)
        {
            saturation = Mth.clamp(saturation + value.saturation(), 0.0F, MAX_SATURATION);
        }

        markDirty();
        if (player instanceof ServerPlayer serverPlayer)
        {
            updateClient(serverPlayer);
        }
    }

    // ------------------------------------------------------------------ ticking

    @Override
    public void tick(Player player)
    {
        if (!(player instanceof ServerPlayer serverPlayer))
        {
            return;
        }
        if (player.isSpectator() || player.isDeadOrDying() || player.getAbilities().invulnerable)
        {
            return;
        }

        if (!initialized)
        {
            prevFoodExhaustion = player.getFoodData().getExhaustionLevel();
            initialized = true;
            updateClient(serverPlayer);
        }

        mirrorVanillaExhaustion(player);
        applyExhaustion(player);
        tickPeacefulRegeneration(player);
        tickDehydrationDamage(player);

        if (++syncTimer >= SYNC_INTERVAL)
        {
            syncTimer = 0;
            if (dirty)
            {
                updateClient(serverPlayer);
            }
        }
    }

    /**
     * Copies the increment of the vanilla exhaustion value, scaled by the biome modifier.
     * Vanilla subtracts 4.0 whenever the value passes the threshold, which has to be undone
     * before the difference can be used as an increment.
     */
    private void mirrorVanillaExhaustion(Player player)
    {
        float current = player.getFoodData().getExhaustionLevel();
        float delta = current - prevFoodExhaustion;
        prevFoodExhaustion = current;

        if (delta < 0.0F)
        {
            if (delta >= -EXHAUSTION_THRESHOLD - 0.01F)
            {
                delta += EXHAUSTION_THRESHOLD;
            }
            else
            {
                // value was reset from the outside (respawn, command, other mod)
                delta = 0.0F;
            }
        }

        if (delta > 0.0F)
        {
            addExhaustion(delta * ClimateModifier.get(player) * (float) DehydratedConfig.waterConsumptionRate());
        }
    }

    private void applyExhaustion(Player player)
    {
        Difficulty difficulty = player.level().getDifficulty();

        while (exhaustion > EXHAUSTION_THRESHOLD)
        {
            exhaustion -= EXHAUSTION_THRESHOLD;
            markDirty();

            if (saturation > 0.0F)
            {
                saturation = Math.max(saturation - 1.0F, 0.0F);
            }
            else if (difficulty != Difficulty.PEACEFUL || DehydratedConfig.depleteInPeaceful())
            {
                hydration = Math.max(hydration - 1, 0);
            }
        }
    }

    private void tickPeacefulRegeneration(Player player)
    {
        if (player.level().getDifficulty() != Difficulty.PEACEFUL || !DehydratedConfig.peacefulRegeneration())
        {
            peacefulTimer = 0;
            return;
        }
        if (++peacefulTimer < PEACEFUL_REGEN_INTERVAL)
        {
            return;
        }
        peacefulTimer = 0;
        if (hydration < MAX_HYDRATION)
        {
            hydration++;
            markDirty();
        }
    }

    private void tickDehydrationDamage(Player player)
    {
        if (hydration > 0 || !DehydratedConfig.emptyHydrationDamage())
        {
            damageTimer = 0;
            return;
        }
        if (++damageTimer < DehydratedConfig.emptyHydrationDamageInterval())
        {
            return;
        }
        damageTimer = 0;

        Difficulty difficulty = player.level().getDifficulty();
        if (player.getHealth() > 10.0F || difficulty == Difficulty.HARD
                || (player.getHealth() > 1.0F && difficulty == Difficulty.NORMAL))
        {
            player.hurt(DehydratedDamageSource.dehydrate(player.level()), DehydratedConfig.emptyHydrationDamageAmount());
        }
    }

    // ------------------------------------------------------------------ misc

    private void markDirty()
    {
        dirty = true;
    }

    private void updateClient(ServerPlayer player)
    {
        dirty = false;
        HydrationNetwork.sync(player);
    }

    @Override
    public void copy(IHydration other)
    {
        if (other instanceof PlayerHydration source)
        {
            hydration = source.hydration;
            saturation = source.saturation;
            exhaustion = source.exhaustion;
            prevFoodExhaustion = source.prevFoodExhaustion;
            initialized = source.initialized;
            damageTimer = source.damageTimer;
        }
    }

    @Override
    public void reset()
    {
        hydration = MAX_HYDRATION;
        saturation = 5.0F;
        exhaustion = 0.0F;
        prevFoodExhaustion = 0.0F;
        initialized = false;
        peacefulTimer = 0;
        damageTimer = 0;
        syncTimer = 0;
        dirty = true;
    }

    @Override
    public CompoundTag serializeNBT()
    {
        CompoundTag tag = new CompoundTag();
        tag.putInt("hyd", hydration);
        tag.putFloat("sat", saturation);
        tag.putFloat("exh", exhaustion);
        tag.putFloat("prevFoodExh", prevFoodExhaustion);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag)
    {
        hydration = Mth.clamp(tag.getInt("hyd"), 0, MAX_HYDRATION);
        saturation = Mth.clamp(tag.getFloat("sat"), 0.0F, MAX_SATURATION);
        exhaustion = Mth.clamp(tag.getFloat("exh"), 0.0F, MAX_EXHAUSTION);
        if (tag.contains("prevFoodExh"))
        {
            prevFoodExhaustion = tag.getFloat("prevFoodExh");
            initialized = true;
        }
    }
}
