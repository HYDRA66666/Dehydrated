package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.mechanism.PlayerHydration;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 饱水度 HUD：紧挨饥饿值上方绘制的一排 10 个水滴图标。
 *
 * <p>布局完全对齐原版饥饿条：同一右边缘、每格 8px 间距，空气条随 rightHeight 自动上移一行。
 * AppleSkin 风格的消耗暗条、饱和度描边与手持物品预览见 {@link HydrationClientEvents}。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HydrationOverlay implements IGuiOverlay {
    public static final HydrationOverlay INSTANCE = new HydrationOverlay();

    public static final ResourceLocation OVERLAY_ID =
        ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "hydration_level");
    public static final ResourceLocation ICONS =
        ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "textures/gui/hydration_icons.png");
    public static final ResourceLocation VANILLA_ICONS =
        ResourceLocation.withDefaultNamespace("textures/gui/icons.png");

    public static final int ICON_COUNT = 10;
    public static final int ICON_SIZE = 9;
    public static final int ICON_PITCH = 8;
    public static final int ROW_HEIGHT = 10;
    public static final int MAX_HYDRATION = 20;
    public static final float EXHAUSTION_PER_HYDRATION = 4.0F;

    /** 纹理 25x9，三块 9x9：空 / 半 / 满。 */
    public static final int TEX_WIDTH = 25;
    public static final int TEX_HEIGHT = 9;
    public static final int U_EMPTY = 0;
    public static final int U_HALF = 8;
    public static final int U_FULL = 16;

    private static final RandomSource RANDOM = RandomSource.create();

    /** 抖动间隔：水量越低抖得越频繁，但整体大幅放慢（空水时约 2 秒一次）。 */
    private static final int SHAKE_TICKS_PER_LEVEL = 10;
    private static final int SHAKE_BASE_TICKS = 40;

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "hydration_level", INSTANCE);
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!shouldRender(minecraft, gui)) return;

        Player player = minecraft.player;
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
            int level = i * 2 + 1;
            int x = iconX(left, i);
            int y = top;
            if (shake && gui.getGuiTicks() % (hydration.hydration * SHAKE_TICKS_PER_LEVEL + SHAKE_BASE_TICKS) == 0) y += RANDOM.nextInt(3) - 1;

            graphics.blit(ICONS, x, y, U_EMPTY, 0, ICON_SIZE, ICON_SIZE, TEX_WIDTH, TEX_HEIGHT);

            if (level < hydration.hydration)
                graphics.blit(ICONS, x, y, U_FULL, 0, ICON_SIZE, ICON_SIZE, TEX_WIDTH, TEX_HEIGHT);
            else if (level == hydration.hydration)
                graphics.blit(ICONS, x, y, U_HALF, 0, ICON_SIZE, ICON_SIZE, TEX_WIDTH, TEX_HEIGHT);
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
}
