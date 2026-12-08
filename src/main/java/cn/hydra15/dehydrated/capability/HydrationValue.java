package cn.hydra15.dehydrated.capability;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The hydration values assigned to a single item, loaded from a datapack json file.
 *
 * <pre>
 * data/&lt;namespace&gt;/hydration/&lt;path&gt;.json
 * {
 *   "hydration": 6,
 *   "saturation": 8.0
 * }
 * </pre>
 *
 * <p>The entry id is the item id, so the values of {@code minecraft:apple} are read from
 * {@code data/minecraft/hydration/apple.json}. A datapack only has to provide a file with the
 * same id to override an existing value, or a file in its own namespace to add values for a
 * modded item.</p>
 *
 * <p>Both values are deltas and may be negative, in which case they reduce the current value.
 * They are applied independently of each other and each one is clamped to the valid range of
 * the statistic it modifies.</p>
 *
 * <p>The values are deltas and accept the full range of their type, the upper limit being
 * {@link Integer#MAX_VALUE} for hydration and {@link Float#MAX_VALUE} for saturation, so
 * datapacks and addons are free to use any magnitude. Only the resulting player statistic is
 * clamped.</p>
 *
 * @param hydration  change of the hydration value, e.g. {@code 6} or {@code -3}
 * @param saturation change of the saturation value, e.g. {@code 8.0} or {@code -2.5}
 */
public record HydrationValue(int hydration, float saturation)
{
    public static final Codec<HydrationValue> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
                    .fieldOf("hydration")
                    .forGetter(HydrationValue::hydration),
            Codec.floatRange(-Float.MAX_VALUE, Float.MAX_VALUE)
                    .optionalFieldOf("saturation", 0.0F)
                    .forGetter(HydrationValue::saturation)
    ).apply(instance, HydrationValue::new));

    public boolean isEmpty()
    {
        return hydration == 0 && saturation == 0.0F;
    }
}
