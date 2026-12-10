package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.mechanism.ItemHydration;
import cn.hydra15.dehydrated.mechanism.PlayerHydration;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.datafixers.util.Either;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端饱水度显示：HUD 装饰（灰色疲劳值底纹、饱和度边框、手持物品预览）与物品提示。
 *
 * <p>整个 HUD 都挂在 {@code minecraft:food_level} 的 {@code RenderGuiOverlayEvent.Post}
 * 上：此刻饥饿条刚画完、其它叠加层都还没画，{@code rightHeight} 稳定停在它上方那一行，
 * 水滴条因此不会被 ParCool 等 mod 的能量条顶来顶去。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT)
public final class HydrationClientEvents {
    private static final int ICON_SIZE = HydrationOverlay.ICON_SIZE;
    private static final int BAR_WIDTH = 81;          // 10 个图标 × 8px 间距 + 1，同时也是疲劳底纹的宽度
    private static final float FLASH_STEP = 0.125F;

    private static int barLeft;
    private static int barTop;
    private static float flashAlpha;
    private static float rawFlashAlpha;
    private static byte flashDirection = 1;

    // ------------------------------------------------------------------ 事件

    /**
     * 饥饿条渲染完之后立刻画出饱水度 HUD。
     *
     * <p>此时 {@link ForgeGui#rightHeight} 恰好是饥饿条上方那一行，且之后的叠加层（空气条、
     * 其它 mod 的状态条）都会因为我们追加了 {@code ROW_HEIGHT} 而叠在饱水度之上。</p>
     */
    @SubscribeEvent
    public static void onRenderFoodOverlay(RenderGuiOverlayEvent.Post event) {
        if (!isFoodOverlay(event)) return;

        Minecraft minecraft = Minecraft.getInstance();
        ForgeGui gui = (ForgeGui) minecraft.gui;
        if (!HydrationOverlay.shouldRender(minecraft, gui)) return;
        PlayerHydration hydration = hydration(minecraft);
        if (hydration == null) return;

        GuiGraphics graphics = event.getGuiGraphics();
        int width = event.getWindow().getGuiScaledWidth();
        int height = event.getWindow().getGuiScaledHeight();
        barLeft = HydrationOverlay.left(width);
        barTop = HydrationOverlay.top(gui, height);

        drawExhaustion(graphics, hydration);
        HydrationOverlay.render(gui, graphics, width, height);
        drawSaturation(graphics, 0.0F, hydration.saturation, 1.0F);
        drawHeldItemPreview(minecraft, graphics, hydration);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        rawFlashAlpha += flashDirection * FLASH_STEP;
        if (rawFlashAlpha >= 1.5F) {
            flashDirection = -1;
        } else if (rawFlashAlpha <= -0.5F) {
            flashDirection = 1;
        }
        flashAlpha = Mth.clamp(rawFlashAlpha, 0.0F, 1.0F) * 0.65F;
    }

    @SubscribeEvent
    public static void onGatherTooltipComponents(RenderTooltipEvent.GatherComponents event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        Level level = Minecraft.getInstance().level;
        if (level == null) return;

        ItemHydration value = ItemHydration.get(level.registryAccess(), stack);
        if (value == null) return;
        if (value.hydration() == 0 && value.saturation() == 0.0F) return;

        event.getTooltipElements().add(Either.right(new HydrationTooltip.Data(value.hydration(), value.saturation())));
    }

    // ------------------------------------------------------------------ 绘制

    /** 灰色疲劳值底纹：贴着右边缘，随 exhaustion 增长向左延伸。 */
    private static void drawExhaustion(GuiGraphics graphics, PlayerHydration hydration) {
        float ratio = Mth.clamp(hydration.exhaustion / HydrationOverlay.EXHAUSTION_PER_HYDRATION, 0.0F, 1.0F);
        int width = (int) (ratio * BAR_WIDTH);
        if (width <= 0) return;

        enableAlpha(0.75F);
        graphics.blit(HydrationOverlay.ICONS, barLeft - width, barTop, BAR_WIDTH - width, HydrationOverlay.V_EXHAUSTION,
            width, ICON_SIZE, HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
        disableAlpha();
    }

    /**
     * 饱和度边框：为 [startSaturation, endSaturation) 区间内的水滴描边。
     *
     * <p>边框档位只看每格内的饱和度（单格上限 2.0，每 0.4 一档），所以预览时取
     * 区间与该格的交集长度。</p>
     */
    private static void drawSaturation(GuiGraphics graphics, float startSaturation, float endSaturation, float alpha) {
        float from = Mth.clamp(startSaturation, 0.0F, HydrationOverlay.MAX_HYDRATION);
        float to = Mth.clamp(endSaturation, 0.0F, HydrationOverlay.MAX_HYDRATION);
        if (to <= from) return;

        int firstSlot = (int) (from / HydrationOverlay.SATURATION_PER_SLOT);
        int lastSlot = Mth.ceil(to / HydrationOverlay.SATURATION_PER_SLOT);

        enableAlpha(alpha);
        for (int i = firstSlot; i < lastSlot && i < HydrationOverlay.ICON_COUNT; i++) {
            float slotStart = Math.max(from, i * HydrationOverlay.SATURATION_PER_SLOT);
            float slotEnd = Math.min(to, (i + 1) * HydrationOverlay.SATURATION_PER_SLOT);
            int u = HydrationOverlay.saturationBorderU(slotEnd - slotStart);
            if (u < 0) continue;
            graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, i), barTop, u,
                HydrationOverlay.V_SATURATION, ICON_SIZE, ICON_SIZE,
                HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
        }
        disableAlpha();
    }

    /** 手持物品预览：闪烁显示将增加的水滴与饱和度边框。 */
    private static void drawHeldItemPreview(Minecraft minecraft, GuiGraphics graphics, PlayerHydration hydration) {
        if (flashAlpha <= 0.01F) return;
        Player player = minecraft.player;
        if (player == null) return;

        ItemStack stack = player.getMainHandItem();
        ItemHydration value = ItemHydration.get(player.level().registryAccess(), stack);
        if (value == null) {
            stack = player.getOffhandItem();
            value = ItemHydration.get(player.level().registryAccess(), stack);
        }
        if (value == null) return;

        float alpha = flashAlpha * 0.75F;

        // 增加的水滴图标
        if (value.hydration() > 0) {
            int level = hydration.hydration;
            int result = Mth.clamp(level + value.hydration(), 0, HydrationOverlay.MAX_HYDRATION);
            enableAlpha(alpha);
            for (int points = level + 1; points <= result; points++) {
                int icon = (points - 1) / 2;
                graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, icon), barTop,
                    HydrationOverlay.waterU(points - icon * 2), HydrationOverlay.V_WATER,
                    ICON_SIZE, ICON_SIZE, HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
            }
            disableAlpha();
        }

        // 增加的饱和度边框
        if (value.saturation() > 0) drawSaturation(graphics, hydration.saturation, hydration.saturation + value.saturation(), alpha);
    }

    // ------------------------------------------------------------------ 工具

    private static void enableAlpha(float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
    }

    private static void disableAlpha() {
        RenderSystem.disableBlend();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static boolean isFoodOverlay(RenderGuiOverlayEvent event) {
        NamedGuiOverlay overlay = event.getOverlay();
        return overlay != null && VanillaGuiOverlay.FOOD_LEVEL.id().equals(overlay.id());
    }

    private static PlayerHydration hydration(Minecraft minecraft) {
        Player player = minecraft.player;
        return player == null ? null : player.getCapability(PlayerHydration.CAPABILITY_TOKEN).orElse(null);
    }
}
