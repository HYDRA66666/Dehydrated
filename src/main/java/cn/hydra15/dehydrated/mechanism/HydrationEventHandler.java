package cn.hydra15.dehydrated.mechanism;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.ModConfigs;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(modid = DehydratedMOD.MODID, bus = EventBusSubscriber.Bus.FORGE)
public final class HydrationEventHandler {

    @SubscribeEvent
    public static void attachCapability(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player player)) return;
        if (player.getCapability(PlayerHydration.CAPABILITY_TOKEN).isPresent()) return;
        event.addCapability(PlayerHydration.CAPABILITY_ID, new PlayerHydration());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.isSpectator() || player.isDeadOrDying() || player.getAbilities().invulnerable) return;

        player.getCapability(PlayerHydration.CAPABILITY_TOKEN).ifPresent(hydration -> onPlayerTickLogic(player, hydration));
    }

    private static float hcBiomeMidifier(Biome biome) {
        final float TEMP_OFFSET = -0.8F;
        final float TEMP_SCALE = 1.0F;
        final float TEMP_MODIFIER = 1.0F;
        final float TEMPMOD_MIN = 0.3F;
        final float TEMPMOD_MAX = 5.0F;

        final float HUD_OFFSET = -0.5F;
        final float HUD_SCALE = 2.0F;
        final float HUD_MODIFIER = 1.0F;
        final float HMDMOD_MIN = 0.3F;
        final float HMDMOD_MAX = 5.0F;

        float temperture = biome.getBaseTemperature();
        temperture += TEMP_OFFSET;
        temperture = (float)Math.pow(temperture * TEMP_SCALE, 2) * TEMP_MODIFIER;
        temperture = Mth.clamp(temperture, TEMPMOD_MIN, TEMPMOD_MAX);

        float humidity = biome.getModifiedClimateSettings().downfall();
        humidity += HUD_OFFSET;
        humidity = (float)Math.exp(humidity * HUD_SCALE) * HUD_MODIFIER;
        humidity = Mth.clamp(humidity, HMDMOD_MIN, HMDMOD_MAX);

        return temperture / humidity;
    }

    private static void onPlayerTickLogic(ServerPlayer player, PlayerHydration hydration) {
        final int PEACEFUL_rEGEN_INTERVAL = 20;
        final int HYDRATION_DANMAGE_INTERVAL = 40;
        final float DEHYDRATED_HURT_AMOUNT = 1.0F;

        hydration.timer++;

        if (player.level().getDifficulty() == Difficulty.PEACEFUL) {
            if (hydration.timer >= PEACEFUL_rEGEN_INTERVAL) {
                hydration.timer = 0;
                hydration.accumulate(1, 1.0F);
            }
        } else {
            float currentFoodExhaustion = player.getFoodData().getExhaustionLevel();
            float lastFoodExhaustion = hydration.lastFoodExhaustion == null ? currentFoodExhaustion : hydration.lastFoodExhaustion;

            float modifier = 1.0F;
            modifier *= ModConfigs.HydrationConsumption_rateModifier.get();
            if (player.level().dimensionType().ultraWarm()) modifier *= ModConfigs.HydrationConsumption_superhotDimensionRateModifier.get();
            modifier *= hcBiomeMidifier(player.level().getBiome(player.blockPosition()).value());

            float delta = currentFoodExhaustion - lastFoodExhaustion;
            if (delta < 0F && delta >= -4.0F) delta += 4.0F;
            else if (delta < -4.0F) delta = 0.0F;
            delta *= modifier;

            hydration.exhaust(delta);
            hydration.lastFoodExhaustion = currentFoodExhaustion;

            if (hydration.timer >= HYDRATION_DANMAGE_INTERVAL) {
                hydration.timer = 0;
                if (hydration.hydration <= 0) {
                    DamageSource damageSource = new DamageSource(
                        player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PlayerHydration.DAMAGE_DATAPACK_KEY)
                    );
                    player.hurt(damageSource, DEHYDRATED_HURT_AMOUNT);
                }
            }
        }

        DehydratedMOD.NETWORK_CHANNEL.send(
            PacketDistributor.PLAYER.with(() -> player),
            new HydrationSyncMsg(
                hydration.hydration,
                hydration.saturation,
                hydration.exhaustion
            )
        );
    }


    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        original.reviveCaps();

        original.getCapability(PlayerHydration.CAPABILITY_TOKEN).ifPresent(oldData ->
            event.getEntity().getCapability(PlayerHydration.CAPABILITY_TOKEN).ifPresent(newData -> {
                if (event.isWasDeath()) newData.reset();
                else newData.copy(oldData);
            })
        );

        original.invalidateCaps();
    }

    @SubscribeEvent
    public static void onItemUseFinisth(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemHydration itemHydration = ItemHydration.get(player.level().registryAccess(), event.getItem());
        if (itemHydration == null) return;
        player.getCapability(PlayerHydration.CAPABILITY_TOKEN).ifPresent(
            playerHydration -> playerHydration.accumulate(itemHydration.hydration(), itemHydration.saturation())
        );
    }
}
