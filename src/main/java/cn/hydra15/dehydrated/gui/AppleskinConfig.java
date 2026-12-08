package cn.hydra15.dehydrated.gui;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Optional AppleSkin integration.
 *
 * <p>The only thing taken from AppleSkin is its set of boolean options, so that its "show
 * saturation / show exhaustion / show held item values" switches also drive our bar. Everything is
 * resolved reflectively: AppleSkin stays a fully optional, compile time independent mod and a
 * missing or renamed field simply falls back to {@code true}.</p>
 */
public final class AppleskinConfig
{
    private static final String MOD_ID = "appleskin";
    private static final String CONFIG_CLASS = "squeek.appleskin.ModConfig";

    private static final Map<String, Optional<Field>> FIELDS = new HashMap<>();

    private AppleskinConfig()
    {
    }

    public static boolean isLoaded()
    {
        return ModList.get() != null && ModList.get().isLoaded(MOD_ID);
    }

    public static boolean exhaustionUnderlay()
    {
        return readBoolean("SHOW_FOOD_EXHAUSTION_UNDERLAY");
    }

    public static boolean saturationOverlay()
    {
        return readBoolean("SHOW_SATURATION_OVERLAY");
    }

    public static boolean heldItemValues()
    {
        return readBoolean("SHOW_FOOD_VALUES_OVERLAY");
    }

    public static boolean heldItemValuesOffhand()
    {
        return readBoolean("SHOW_FOOD_VALUES_OVERLAY_WHEN_OFFHAND");
    }

    public static boolean itemTooltip()
    {
        return readBoolean("SHOW_FOOD_VALUES_TOOLTIP");
    }

    /**
     * @return the value of the given AppleSkin option, or {@code true} when AppleSkin is absent or
     * the option does not exist in the installed version.
     */
    private static boolean readBoolean(String fieldName)
    {
        if (!isLoaded())
        {
            return true;
        }
        try
        {
            Field field = resolve(fieldName);
            if (field != null)
            {
                Object value = field.get(null);
                if (value instanceof ForgeConfigSpec.BooleanValue booleanValue)
                {
                    return booleanValue.get();
                }
            }
        }
        catch (Throwable ignored)
        {
            // AppleSkin changed its option names, keep the default behaviour
        }
        return true;
    }

    @Nullable
    private static Field resolve(String fieldName)
    {
        Optional<Field> cached = FIELDS.get(fieldName);
        if (cached != null)
        {
            return cached.orElse(null);
        }
        Optional<Field> resolved = Optional.empty();
        try
        {
            Field field = Class.forName(CONFIG_CLASS).getField(fieldName);
            field.setAccessible(true);
            resolved = Optional.of(field);
        }
        catch (Throwable ignored)
        {
            // option does not exist in the installed AppleSkin version
        }
        FIELDS.put(fieldName, resolved);
        return resolved.orElse(null);
    }
}
