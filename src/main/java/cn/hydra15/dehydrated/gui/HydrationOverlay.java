package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.mechanism.PlayerHydration;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.gui.overlay.ForgeGui;

/**
 * 饱水度 HUD：紧挨饥饿值上方绘制的一排 10 个水滴图标。
 *
 * <p>绘制挂在 {@code minecraft:food_level} 的 {@code RenderGuiOverlayEvent.Post} 上（见
 * {@link HydrationClientEvents}），而不是单独注册一个叠加层。饥饿条渲染完时
 * {@code rightHeight} 恰好停在它上方那一行，且此刻其它 mod 的叠加层都还没画，
 * 因此水滴条能稳定占住这一行——其它条（如 ParCool 的能量条）只能叠在它上面，
 * 它们显示/隐藏时也不会再把水滴条顶来顶去。</p>
 *
 * <p>布局完全对齐原版饥饿条：同一右边缘、每格 8px 间距，空气条随 rightHeight 自动上移一行。
 * 疲劳值底纹、饱和度边框与手持物品预览见 {@link HydrationClientEvents}。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class HydrationOverlay {
    /** 唯一的图标贴图：81x43，五行分别对应水滴 / 饱和度边框 / 疲劳底纹 / 提示水量 / 提示饱和度。 */
    public static final ResourceLocation ICONS =
        ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "textures/gui/thirst_icons.png");
    public static final ResourceLocation VANILLA_ICONS =
        ResourceLocation.withDefaultNamespace("textures/gui/icons.png");

    public static final int ICON_COUNT = 10;
    public static final int ICON_SIZE = 9;
    public static final int ICON_PITCH = 8;
    public static final int ROW_HEIGHT = 10;
    public static final int MAX_HYDRATION = 20;
    public static final float EXHAUSTION_PER_HYDRATION = 4.0F;

    public static final int TEX_WIDTH = 81;
    public static final int TEX_HEIGHT = 43;

    /** 每个格子的图案左侧有 1px 透明边；取图时跳过它，使图案与槽位左边缘对齐。 */
    public static final int ICON_ART_OFFSET = 1;

    /** 一行水滴 9x9，分别表示该格水量为 0 / 1 / 2。 */
    public static final int V_WATER = 0;
    public static final int U_WATER_EMPTY = 0 + ICON_ART_OFFSET;
    public static final int U_WATER_HALF = 9 + ICON_ART_OFFSET;
    public static final int U_WATER_FULL = 18 + ICON_ART_OFFSET;

    /** 二行饱和度边框 9x9，四档：0.4~0.8 / 0.8~1.2 / 1.2~1.6 / 1.6~2.0（低于 0.4 不画）。 */
    public static final int V_SATURATION = 9;
    public static final int SATURATION_BORDER_COUNT = 4;
    public static final float SATURATION_PER_SLOT = 2.0F;
    public static final float SATURATION_BORDER_STEP = 0.4F;
    public static final float SATURATION_BORDER_MIN = 0.4F;

    /** 三行疲劳值（exhaustion）底纹，整条 81x9。 */
    public static final int V_EXHAUSTION = 18;

    /** 四行提示框水量图标 9x9：+1 / +2 / -1 / -2。 */
    public static final int V_TOOLTIP_WATER = 27;
    public static final int U_TOOLTIP_WATER_ADD_1 = 0 + ICON_ART_OFFSET;
    public static final int U_TOOLTIP_WATER_ADD_2 = 9 + ICON_ART_OFFSET;
    public static final int U_TOOLTIP_WATER_SUB_1 = 18 + ICON_ART_OFFSET;
    public static final int U_TOOLTIP_WATER_SUB_2 = 27 + ICON_ART_OFFSET;

    /** 五行提示框饱和度图标 7x7：+1 / +2 / -1 / -2。 */
    public static final int V_TOOLTIP_SATURATION = 36;
    public static final int TOOLTIP_SATURATION_SIZE = 7;
    public static final int U_TOOLTIP_SATURATION_ADD_1 = 0 + ICON_ART_OFFSET;
    public static final int U_TOOLTIP_SATURATION_ADD_2 = 7 + ICON_ART_OFFSET;
    public static final int U_TOOLTIP_SATURATION_SUB_1 = 14 + ICON_ART_OFFSET;
    public static final int U_TOOLTIP_SATURATION_SUB_2 = 21 + ICON_ART_OFFSET;

    private static final RandomSource RANDOM = RandomSource.create();

    /** 抖动间隔：水量越低抖得越频繁，但整体大幅放慢（空水时约 2 秒一次）。 */
    private static final int SHAKE_TICKS_PER_LEVEL = 10;
    private static final int SHAKE_BASE_TICKS = 40;

    /** 由 {@link HydrationClientEvents} 在饥饿条渲染完之后调用。 */
    public static void render(ForgeGui gui, GuiGraphics graphics, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) return;

        PlayerHydration hydration = player.getCapability(PlayerHydration.CAPABILITY_TOKEN).orElse(null);
        if (hydration == null) return;

        int left = left(screenWidth);
        int top = top(gui, screenHeight);
        gui.rightHeight += ROW_HEIGHT;

        boolean shake = hydration.saturation <= 0.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        for (int i = 0; i < ICON_COUNT; i++) {
            int x = iconX(left, i);
            int y = top;
            if (shake && gui.getGuiTicks() % (hydration.hydration * SHAKE_TICKS_PER_LEVEL + SHAKE_BASE_TICKS) == 0) y += RANDOM.nextInt(3) - 1;

            graphics.blit(ICONS, x, y, waterU(slotHydration(hydration.hydration, i)), V_WATER,
                ICON_SIZE, ICON_SIZE, TEX_WIDTH, TEX_HEIGHT);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.setShaderTexture(0, VANILLA_ICONS);
    }

    /** 与原版饥饿条一致的显示条件。 */
    public static boolean shouldRender(Minecraft minecraft, ForgeGui gui) {
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui) return false;
        if (!gui.shouldDrawSurvivalElements() || !player.isAlive()) return false;
        return !(player.getVehicle() instanceof LivingEntity);
    }

    public static int left(int screenWidth) {
        return screenWidth / 2 + 91;
    }

    /** 必须在 {@link ForgeGui#rightHeight} 增加之前调用，否则位置会整体下移一行。 */
    public static int top(ForgeGui gui, int screenHeight) {
        return screenHeight - gui.rightHeight;
    }

    /** 第 {@code index} 个水滴的 X 坐标（从右往左数）。 */
    public static int iconX(int left, int index) {
        return left - index * ICON_PITCH - ICON_SIZE;
    }

    /** 第 {@code index} 格的水量：0 / 1 / 2。 */
    public static int slotHydration(int hydration, int index) {
        return Mth.clamp(hydration - index * 2, 0, 2);
    }

    /** 与该格水量对应的水滴图标 u 偏移（空 / 半 / 满）。 */
    public static int waterU(int slotHydration) {
        return switch (Mth.clamp(slotHydration, 0, 2)) {
            case 0 -> U_WATER_EMPTY;
            case 1 -> U_WATER_HALF;
            default -> U_WATER_FULL;
        };
    }

    /**
     * 该格饱和度对应的边框图标 u 偏移。
     *
     * @return 1 / 10 / 19 / 28（与水滴同样跳过 1px 透明边），或 {@code -1} 表示该格饱和度不足 0.4、不画边框
     */
    public static int saturationBorderU(float slotSaturation) {
        if (slotSaturation < SATURATION_BORDER_MIN) return -1;
        int band = Mth.floor((slotSaturation - SATURATION_BORDER_MIN) / SATURATION_BORDER_STEP + 1.0E-4F);
        return ICON_ART_OFFSET + Mth.clamp(band, 0, SATURATION_BORDER_COUNT - 1) * ICON_SIZE;
    }
}
