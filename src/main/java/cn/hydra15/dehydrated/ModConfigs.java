package cn.hydra15.dehydrated;

import net.minecraftforge.common.ForgeConfigSpec;

public class ModConfigs {

    public static final ForgeConfigSpec SERVER_SPEC;


    public static final ForgeConfigSpec.DoubleValue HydrationConsumption_rateModifier;
    public static final ForgeConfigSpec.DoubleValue HydrationConsumption_superhotDimensionRateModifier;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("水量消耗");
        builder.push("HydrationConsumption");

        HydrationConsumption_rateModifier = builder
            .comment("全局消耗速率乘数。每tick的消耗量将乘以此乘数后累加到 exhaustion 中，修改此配置将影响水量的消耗速度。")
            .defineInRange("rateModifier", 1.0F, 0.0F, Float.MAX_VALUE);
        HydrationConsumption_superhotDimensionRateModifier = builder
            .comment("用于超热纬度（比如下界）的消耗速率乘数。此乘数将在 rateModifier 的基础上生效。")
            .defineInRange("superhotDimensionRateModifier", 1.2F, 0.0F, Float.MAX_VALUE);

        builder.pop();
        SERVER_SPEC = builder.build();
    }

}
