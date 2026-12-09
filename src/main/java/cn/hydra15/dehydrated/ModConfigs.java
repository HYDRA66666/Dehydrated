package cn.hydra15.dehydrated;

import net.minecraftforge.common.ForgeConfigSpec;

public class ModConfigs {

    public static final ForgeConfigSpec.Builder serverConfigBuilder = new ForgeConfigSpec.Builder();


    public static class HydrationConsumption {
        public static final ForgeConfigSpec.DoubleValue rateModifier;
        public static final ForgeConfigSpec.DoubleValue superhotDimensionRateModifier;

        static {
            serverConfigBuilder.comment("水量消耗");
            serverConfigBuilder.push("HydrationConsumption");
            
            rateModifier = serverConfigBuilder
                .comment("全局消耗速率乘数。每tick的消耗量将乘以此乘数后累加到 exhaustion 中，修改此配置将影响水量的消耗速度。")
                .defineInRange("rateModifier", 1.0F, 0.0F, Float.MAX_VALUE);
            superhotDimensionRateModifier = serverConfigBuilder
                .comment("用于超热纬度（比如下界）的消耗速率乘数。此乘数将在 rateModifier 的基础上生效。")
                .defineInRange("superhotDimensionRateModifier", 3.0F, 0.0F, Float.MAX_VALUE);
        }
    }
}
