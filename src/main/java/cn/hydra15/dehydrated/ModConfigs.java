package cn.hydra15.dehydrated;

import net.minecraftforge.common.ForgeConfigSpec;

public class ModConfigs {

    public static final ForgeConfigSpec SERVER_SPEC;


    public static final ForgeConfigSpec.DoubleValue globalConsumptionRateModifier;
    public static final ForgeConfigSpec.DoubleValue superhotDimConsumptionRateModifier;

    public static final ForgeConfigSpec.DoubleValue T_SCALE;
    public static final ForgeConfigSpec.DoubleValue T_SHIFT;
    public static final ForgeConfigSpec.DoubleValue T_MULTIPLIE;
    public static final ForgeConfigSpec.DoubleValue T_CONSTANT;
    public static final ForgeConfigSpec.DoubleValue T_MIN;
    public static final ForgeConfigSpec.DoubleValue T_MAX;

    public static final ForgeConfigSpec.DoubleValue R_SCALE;
    public static final ForgeConfigSpec.DoubleValue R_SHIFT;
    public static final ForgeConfigSpec.DoubleValue R_MULTIPLIE;
    public static final ForgeConfigSpec.DoubleValue R_CONSTANT;
    public static final ForgeConfigSpec.DoubleValue R_MIN;
    public static final ForgeConfigSpec.DoubleValue R_MAX;
    

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("水量消耗倍率");
        builder.push("HydrationConsumptionModifier");
        globalConsumptionRateModifier = builder
            .comment("全局消耗速率乘数。每tick的消耗量将乘以此乘数后累加到 exhaustion 中，修改此配置将影响水量的消耗速度。")
            .defineInRange("globalModifier", 1.0D, 0.0D, Float.MAX_VALUE);
        superhotDimConsumptionRateModifier = builder
            .comment("用于超热纬度（比如下界）的消耗速率乘数。此乘数将在 rateModifier 的基础上生效。")
            .defineInRange("superhotDimensionModifier", 1.5D, 0.0D, Float.MAX_VALUE);
        builder.pop();

        builder.comment("水量消耗倍率的详细设定。")
            .comment("修改这些数值可以对水量消耗量做更精细的自定义，水量消耗的详细计算公式参见 README.md。")
            .comment("除非你清楚自己在做什么，否则你不应该修改此设定。");
        builder.push("DetailedConsumptionRateModifier");

        T_SCALE = builder.defineInRange("T_SCALE", 1.2D, 0.0D, 10.0D);
        T_SHIFT = builder.defineInRange("T_SHIFT", -0.84D, -10.0D, 10.0D);
        T_MULTIPLIE = builder.defineInRange("T_MULTIPLIE", 0.5D, 0.0D, 10.0D);
        T_CONSTANT = builder.defineInRange("T_CONSTANT", 1.0D, -10.0D, 10.0D);
        T_MIN = builder.defineInRange("T_MIN", 0.3D, 0.0D, 10.0D);
        T_MAX = builder.defineInRange("T_MAX", 5.0D, 0.0D, 10.0D);

        R_SCALE = builder.defineInRange("R_SCALE", 3.0D, 0.0D, 10.0D);
        R_SHIFT = builder.defineInRange("R_SHIFT", -1.5D, -10.0D, 10.0D);
        R_MULTIPLIE = builder.defineInRange("R_MULTIPLIE", 1.0D, 0.0D, 10.0D);
        R_CONSTANT = builder.defineInRange("R_CONSTANT", 0.5D, -10.0D, 10.0D);
        R_MIN = builder.defineInRange("R_MIN", 0.3D, 0.0D, 10.0D);
        R_MAX = builder.defineInRange("R_MAX", 5.0D, 0.0D, 10.0D);

        builder.pop();

        SERVER_SPEC = builder.build();
    }

}
