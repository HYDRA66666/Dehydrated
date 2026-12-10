package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 物品提示中的饱水度 / 饱和度图标。
 *
 * <p>两行图标都取自 {@link HydrationOverlay#ICONS}：第四行是 9x9 的水滴（+1 / +2 / -1 / -2），
 * 第五行是 7x7 的饱和度图标（+1 / +2 / -1 / -2）。每 2 点画一个图标，不足 2 点的余数用 1 点图标收尾。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HydrationTooltip {
    private static final int WATER_ICON = HydrationOverlay.ICON_SIZE;
    private static final int WATER_PITCH = 9;
    private static final int SATURATION_ICON = HydrationOverlay.TOOLTIP_SATURATION_SIZE;
    private static final int SATURATION_PITCH = 7;
    /** 每行图标占用的高度；7x7 的饱和度图标垂直居中在 10px 行内。 */
    private static final int ROW_HEIGHT = 10;
    private static final float POINTS_PER_ICON = 2.0F;

    private HydrationTooltip() {
    }

    /** 提示组件数据。 */
    public record Data(int hydration, float saturation) implements TooltipComponent {
    }

    @SubscribeEvent
    public static void register(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(Data.class, Renderer::new);
    }

    /** 图标渲染器。 */
    public static final class Renderer implements ClientTooltipComponent {
        private final int hydration;
        private final float saturation;

        Renderer(Data data) {
            this.hydration = data.hydration();
            this.saturation = data.saturation();
        }

        @Override
        public int getHeight() {
            int rows = (hydration != 0 ? 1 : 0) + (saturation != 0.0F ? 1 : 0);
            return rows * ROW_HEIGHT + 2;
        }

        @Override
        public int getWidth(Font font) {
            int width = 0;
            if (hydration != 0) width = Math.max(width, iconCount(hydration) * WATER_PITCH);
            if (saturation != 0.0F) width = Math.max(width, iconCount(saturation) * SATURATION_PITCH);
            return width + 2;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            int cursorY = y + 1;
            if (hydration != 0) {
                drawWater(graphics, x, cursorY, hydration);
                cursorY += ROW_HEIGHT;
            }
            if (saturation != 0.0F) {
                drawSaturation(graphics, x, cursorY + (ROW_HEIGHT - SATURATION_ICON) / 2, saturation);
            }

            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        /** 每 2 点一个图标，最后一个不足 2 点的用 +1 / -1 图标。 */
        private static void drawWater(GuiGraphics graphics, int x, int y, int value) {
            boolean negative = value < 0;
            int abs = Math.abs(value);
            int count = iconCount(abs);
            for (int i = 0; i < count; i++) {
                boolean full = abs - i * 2 >= 2;
                int u = negative
                    ? (full ? HydrationOverlay.U_TOOLTIP_WATER_SUB_2 : HydrationOverlay.U_TOOLTIP_WATER_SUB_1)
                    : (full ? HydrationOverlay.U_TOOLTIP_WATER_ADD_2 : HydrationOverlay.U_TOOLTIP_WATER_ADD_1);
                graphics.blit(HydrationOverlay.ICONS, x + i * WATER_PITCH, y, u, HydrationOverlay.V_TOOLTIP_WATER,
                    WATER_ICON, WATER_ICON, HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
            }
        }

        /** 每 2 点一个图标，最后一个不足 2 点的用 +1 / -1 图标。 */
        private static void drawSaturation(GuiGraphics graphics, int x, int y, float value) {
            boolean negative = value < 0.0F;
            float abs = Math.abs(value);
            int count = iconCount(abs);
            for (int i = 0; i < count; i++) {
                boolean full = abs - i * 2.0F >= 2.0F;
                int u = negative
                    ? (full ? HydrationOverlay.U_TOOLTIP_SATURATION_SUB_2 : HydrationOverlay.U_TOOLTIP_SATURATION_SUB_1)
                    : (full ? HydrationOverlay.U_TOOLTIP_SATURATION_ADD_2 : HydrationOverlay.U_TOOLTIP_SATURATION_ADD_1);
                graphics.blit(HydrationOverlay.ICONS, x + i * SATURATION_PITCH, y, u,
                    HydrationOverlay.V_TOOLTIP_SATURATION, SATURATION_ICON, SATURATION_ICON,
                    HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
            }
        }

        private static int iconCount(float value) {
            return (int) Math.ceil(Math.abs(value) / POINTS_PER_ICON);
        }
    }
}
