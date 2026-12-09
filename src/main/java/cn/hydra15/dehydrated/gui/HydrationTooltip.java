package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.mechanism.ItemHydration;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 物品提示中的饱水度 / 饱和度图标。
 *
 * <p>饱水度用蓝色水滴图标，饱和度用深蓝描边图标；负值用棋盘格打孔的水滴 / 描边表示。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HydrationTooltip {
    /** 负值图标纹理：v=0 为三块水滴，v=9 为四档描边（均为棋盘格打孔）。 */
    public static final ResourceLocation NEG_ICONS =
        ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "textures/gui/hydration_tooltip_neg.png");
    public static final int NEG_TEX_WIDTH = 36;
    public static final int NEG_TEX_HEIGHT = 18;
    public static final int NEG_BORDER_V = 9;

    private static final int ICON = 9;
    private static final int PITCH = 9;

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
            return rows * 10 + 2;
        }

        @Override
        public int getWidth(Font font) {
            int icons = Math.max(
                hydration != 0 ? (int) Math.ceil(Math.abs(hydration) / 2.0) : 0,
                saturation != 0.0F ? (int) Math.ceil(Math.abs(saturation) / 2.0) : 0);
            return icons * PITCH + 2;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            int cursorY = y + 1;
            if (hydration != 0) {
                drawHydration(graphics, x, cursorY, hydration);
                cursorY += 10;
            }
            if (saturation != 0.0F) drawSaturation(graphics, x, cursorY, saturation);

            RenderSystem.disableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        private static void drawHydration(GuiGraphics graphics, int x, int y, int value) {
            boolean negative = value < 0;
            int abs = Math.abs(value);
            int count = (int) Math.ceil(abs / 2.0);
            ResourceLocation tex = negative ? NEG_ICONS : HydrationOverlay.ICONS;
            int texW = negative ? NEG_TEX_WIDTH : HydrationOverlay.TEX_WIDTH;
            int texH = negative ? NEG_TEX_HEIGHT : HydrationOverlay.TEX_HEIGHT;
            for (int i = 0; i < count; i++) {
                int remaining = abs - i * 2;
                int u = remaining >= 2 ? HydrationOverlay.U_FULL : HydrationOverlay.U_HALF;
                graphics.blit(tex, x + i * PITCH, y, u, 0, ICON, ICON, texW, texH);
            }
        }

        private static void drawSaturation(GuiGraphics graphics, int x, int y, float value) {
            boolean negative = value < 0.0F;
            float abs = Math.abs(value);
            int count = (int) Math.ceil(abs / 2.0);
            ResourceLocation tex = negative ? NEG_ICONS : HydrationClientEvents.APPLESKIN_ICONS;
            int v = negative ? NEG_BORDER_V : 0;
            int texW = negative ? NEG_TEX_WIDTH : 256;
            int texH = negative ? NEG_TEX_HEIGHT : 256;
            for (int i = 0; i < count; i++) {
                float effective = (abs / 2.0F) - i;
                int u = 0;
                if (effective >= 1.0F) u = 3 * ICON;
                else if (effective > 0.5F) u = 2 * ICON;
                else if (effective > 0.25F) u = ICON;
                graphics.blit(tex, x + i * PITCH, y, u, v, ICON, ICON, texW, texH);
            }
        }
    }
}
