package cn.hydra15.dehydrated.capability;

import cn.hydra15.dehydrated.config.DehydratedConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Computes the multiplier applied to the vanilla exhaustion increment, based on the climate of
 * the biome the player is standing in.
 *
 * <p>Hot and dry biomes increase the depletion speed, cold and wet ones slow it down. The ratio is
 * kept close to 1.0 for temperate biomes and the result is softly dampened below 1.0 so that wet
 * biomes never trivialise the mechanic.</p>
 */
public final class ClimateModifier
{
    private static final float TEMPERATURE_OFFSET = 0.2F;
    private static final float HUMIDITY_OFFSET = 0.6F;
    private static final float MAX_SOFTENING = 0.5F;

    private ClimateModifier()
    {
    }

    public static float get(Player player)
    {
        Level level = player.level();

        if (level.dimensionType().ultraWarm())
        {
            return (float) DehydratedConfig.netherDepletionModifier();
        }

        Biome biome = level.getBiome(player.blockPosition()).value();

        float humidity = biome.getModifiedClimateSettings().downfall() + HUMIDITY_OFFSET;
        if (humidity <= HUMIDITY_OFFSET)
        {
            // dry biomes: downfall is 0, keep a sensible floor
            humidity += 0.5F;
        }

        float temperature = biome.getBaseTemperature() + TEMPERATURE_OFFSET;
        if (temperature <= 0.0F)
        {
            // snowy biomes go down to -0.5, exp() turns that into 0.6 instead of a negative ratio
            temperature = (float) Math.exp(temperature);
        }
        else if (temperature > 1.0F)
        {
            // desert is 2.0, halve it so the modifier stays reasonable
            temperature /= 2.0F;
        }

        float modifier = (float) DehydratedConfig.depletionModifier() * (temperature / humidity);
        if (modifier < 1.0F)
        {
            modifier = 1.0F - (1.0F - modifier) * MAX_SOFTENING;
        }

        return Mth.clamp(modifier, 0.25F, 5.0F);
    }
}
