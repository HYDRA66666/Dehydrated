package cn.hydra15.dehydrated.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/**
 * Player hydration data, mirroring the three vanilla food statistics:
 *
 * <ul>
 *     <li>{@code hydration} - the visible value, 0..20 (one point per half droplet)</li>
 *     <li>{@code saturation} - hidden buffer, 0..20 independent of the current hydration</li>
 *     <li>{@code exhaustion} - accumulator fed by vanilla food exhaustion and by item use</li>
 * </ul>
 */
public interface IHydration
{
    int getHydration();

    void setHydration(int value);

    float getSaturation();

    void setSaturation(float value);

    float getExhaustion();

    void setExhaustion(float value);

    /** Adds raw exhaustion, already scaled by the caller. */
    void addExhaustion(float amount);

    /**
     * Applies an item's hydration values. Both deltas are applied independently: a negative
     * hydration delta removes hydration, a negative saturation delta removes saturation, and
     * both results are clamped to their valid range.
     */
    void drink(Player player, HydrationValue value);

    /** Server side tick. */
    void tick(Player player);

    /** Copies every persisted value so the data survives a dimension change. */
    void copy(IHydration other);

    /** Restores the default values (used on death). */
    void reset();

    CompoundTag serializeNBT();

    void deserializeNBT(CompoundTag tag);
}
