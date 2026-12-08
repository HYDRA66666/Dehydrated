package cn.hydra15.dehydrated.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/**
 * Configuration of the hydration mechanic.
 *
 * <p>Gameplay values live in the COMMON config (they are read on the logical server),
 * purely cosmetic HUD options live in the CLIENT config.</p>
 */
public final class DehydratedConfig
{
    private static final ForgeConfigSpec.Builder COMMON_BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder CLIENT_BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.Builder SERVER_BUILDER = new ForgeConfigSpec.Builder();

    // ------------------------------------------------------------------ common

    public static final ForgeConfigSpec.DoubleValue DEPLETION_MODIFIER;
    public static final ForgeConfigSpec.DoubleValue NETHER_DEPLETION_MODIFIER;
    public static final ForgeConfigSpec.BooleanValue DEPLETE_IN_PEACEFUL;
    public static final ForgeConfigSpec.BooleanValue PEACEFUL_REGENERATION;
    public static final ForgeConfigSpec.BooleanValue EMPTY_HYDRATION_DAMAGE;
    public static final ForgeConfigSpec.IntValue EMPTY_HYDRATION_DAMAGE_INTERVAL;
    public static final ForgeConfigSpec.DoubleValue EMPTY_HYDRATION_DAMAGE_AMOUNT;

    // ------------------------------------------------------------------ client

    public static final ForgeConfigSpec.IntValue BAR_X_OFFSET;
    public static final ForgeConfigSpec.IntValue BAR_Y_OFFSET;
    public static final ForgeConfigSpec.BooleanValue SHOW_EXHAUSTION_UNDERLAY;
    public static final ForgeConfigSpec.BooleanValue SHOW_SATURATION_OVERLAY;
    public static final ForgeConfigSpec.BooleanValue SHOW_HELD_ITEM_PREVIEW;
    public static final ForgeConfigSpec.BooleanValue SHOW_ITEM_TOOLTIP;

    // ------------------------------------------------------------------ server

    public static final ForgeConfigSpec.DoubleValue WATER_CONSUMPTION_RATE;

    private static final ForgeConfigSpec COMMON_SPEC;
    private static final ForgeConfigSpec CLIENT_SPEC;
    private static final ForgeConfigSpec SERVER_SPEC;

    static
    {
        COMMON_BUILDER.comment("Hydration depletion").push("depletion");
        DEPLETION_MODIFIER = COMMON_BUILDER
                .comment("Global multiplier applied to the biome based exhaustion modifier.",
                        "Vanilla exhaustion gain is multiplied by this value and by the biome temperature/humidity ratio.")
                .defineInRange("depletionModifier", 1.2D, 0.0D, 10.0D);
        NETHER_DEPLETION_MODIFIER = COMMON_BUILDER
                .comment("Modifier used in ultra warm dimensions (the Nether) instead of the biome based one.")
                .defineInRange("netherDepletionModifier", 3.0D, 0.0D, 20.0D);
        DEPLETE_IN_PEACEFUL = COMMON_BUILDER
                .comment("Whether hydration is allowed to drop below saturation on Peaceful difficulty.")
                .define("depletesInPeaceful", false);
        PEACEFUL_REGENERATION = COMMON_BUILDER
                .comment("Slowly regenerate hydration while playing on Peaceful difficulty.")
                .define("peacefulRegeneration", true);
        COMMON_BUILDER.pop();

        COMMON_BUILDER.comment("Damage taken at zero hydration").push("damage");
        EMPTY_HYDRATION_DAMAGE = COMMON_BUILDER
                .comment("Whether the player takes damage while hydration is empty.")
                .define("emptyHydrationDamage", true);
        EMPTY_HYDRATION_DAMAGE_INTERVAL = COMMON_BUILDER
                .comment("Interval in ticks between two dehydration damage hits.")
                .defineInRange("emptyHydrationDamageInterval", 40, 1, 1200);
        EMPTY_HYDRATION_DAMAGE_AMOUNT = COMMON_BUILDER
                .comment("Amount of damage dealt by one dehydration hit.")
                .defineInRange("emptyHydrationDamageAmount", 1.0D, 0.0D, 20.0D);
        COMMON_BUILDER.pop();

        CLIENT_BUILDER.comment("Hydration bar placement").push("bar");
        BAR_X_OFFSET = CLIENT_BUILDER
                .comment("Horizontal offset of the hydration bar, in GUI pixels.")
                .defineInRange("barXOffset", 0, -100, 100);
        BAR_Y_OFFSET = CLIENT_BUILDER
                .comment("Vertical offset of the hydration bar, in GUI pixels.")
                .defineInRange("barYOffset", 0, -100, 100);
        SHOW_EXHAUSTION_UNDERLAY = CLIENT_BUILDER
                .comment("Shade the bar while exhaustion builds up (AppleSkin style).")
                .define("showExhaustionUnderlay", true);
        SHOW_SATURATION_OVERLAY = CLIENT_BUILDER
                .comment("Draw a golden outline over the icons covered by saturation (AppleSkin style).")
                .define("showSaturationOverlay", true);
        SHOW_HELD_ITEM_PREVIEW = CLIENT_BUILDER
                .comment("Flash a preview of the hydration change of the held item (AppleSkin style).")
                .define("showHeldItemPreview", true);
        SHOW_ITEM_TOOLTIP = CLIENT_BUILDER
                .comment("Show hydration values in item tooltips.")
                .define("showItemTooltip", true);
        CLIENT_BUILDER.pop();

        SERVER_BUILDER.comment("Water consumption").push("consumption");
        WATER_CONSUMPTION_RATE = SERVER_BUILDER
                .comment("Speed at which the exhaustion value accumulates.",
                        "The exhaustion increment is multiplied by this value before it is added,",
                        "so it only affects the drain speed and never changes hydration or",
                        "saturation values directly. 1.0 = normal speed, 2.0 = twice as fast.")
                .defineInRange("waterConsumptionRate", 1.0D, 0.0D, 20.0D);
        SERVER_BUILDER.pop();

        COMMON_SPEC = COMMON_BUILDER.build();
        CLIENT_SPEC = CLIENT_BUILDER.build();
        SERVER_SPEC = SERVER_BUILDER.build();
    }

    /** Multiplier applied to the exhaustion increment before it is accumulated. */
    public static double waterConsumptionRate()
    {
        return WATER_CONSUMPTION_RATE.get();
    }

    private DehydratedConfig()
    {
    }

    public static void register(ModLoadingContext context)
    {
        context.registerConfig(ModConfig.Type.COMMON, COMMON_SPEC);
        context.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
        context.registerConfig(ModConfig.Type.SERVER, SERVER_SPEC);
    }

    public static double depletionModifier()
    {
        return DEPLETION_MODIFIER.get();
    }

    public static double netherDepletionModifier()
    {
        return NETHER_DEPLETION_MODIFIER.get();
    }

    public static boolean depleteInPeaceful()
    {
        return DEPLETE_IN_PEACEFUL.get();
    }

    public static boolean peacefulRegeneration()
    {
        return PEACEFUL_REGENERATION.get();
    }

    public static boolean emptyHydrationDamage()
    {
        return EMPTY_HYDRATION_DAMAGE.get();
    }

    public static int emptyHydrationDamageInterval()
    {
        return EMPTY_HYDRATION_DAMAGE_INTERVAL.get();
    }

    public static float emptyHydrationDamageAmount()
    {
        return EMPTY_HYDRATION_DAMAGE_AMOUNT.get().floatValue();
    }

    public static int barXOffset()
    {
        return BAR_X_OFFSET.get();
    }

    public static int barYOffset()
    {
        return BAR_Y_OFFSET.get();
    }

    public static boolean showExhaustionUnderlay()
    {
        return SHOW_EXHAUSTION_UNDERLAY.get();
    }

    public static boolean showSaturationOverlay()
    {
        return SHOW_SATURATION_OVERLAY.get();
    }

    public static boolean showHeldItemPreview()
    {
        return SHOW_HELD_ITEM_PREVIEW.get();
    }

    public static boolean showItemTooltip()
    {
        return SHOW_ITEM_TOOLTIP.get();
    }
}
