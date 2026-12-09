package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.mechanism.ItemHydration;
import cn.hydra15.dehydrated.mechanism.PlayerHydration;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.datafixers.util.Either;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端饱水度显示：AppleSkin 风格的 HUD 装饰（灰色消耗进度条、蓝色饱和度描边、
 * 手持物品预览）与物品提示。AppleSkin 的开关通过反射读取，未安装时默认全部开启。
 *
 * <p>整个 HUD 都挂在 {@code minecraft:food_level} 的 {@code RenderGuiOverlayEvent.Post}
 * 上：此刻饥饿条刚画完、其它叠加层都还没画，{@code rightHeight} 稳定停在它上方那一行，
 * 水滴条因此不会被 ParCool 等 mod 的能量条顶来顶去。</p>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT)
public final class HydrationClientEvents {
    /** 饱和度蓝色描边（v=0）与消耗进度条（v=18）纹理，采用 AppleSkin 的图标布局。 */
    public static final ResourceLocation APPLESKIN_ICONS =
        ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "textures/gui/appleskin_icons.png");

    private static final int ICON_SIZE = HydrationOverlay.ICON_SIZE;
    private static final int BAR_WIDTH = 81;          // 10 个图标 × 8px 间距 + 1
    private static final int EXHAUSTION_BAR_V = 18;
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

        if (appleskinExhaustionUnderlay()) drawExhaustion(graphics, hydration);
        HydrationOverlay.render(gui, graphics, width, height);
        if (appleskinSaturationOverlay()) drawSaturation(graphics, 0.0F, hydration.saturation, 1.0F);
        if (appleskinHeldItemValues()) drawHeldItemPreview(minecraft, graphics, hydration);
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
        if (!appleskinItemTooltip()) return;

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

    /** 灰色消耗进度条：贴着右边缘，随 exhaustion 增长向左延伸（AppleSkin 底纹）。 */
    private static void drawExhaustion(GuiGraphics graphics, PlayerHydration hydration) {
        float ratio = Mth.clamp(hydration.exhaustion / HydrationOverlay.EXHAUSTION_PER_HYDRATION, 0.0F, 1.0F);
        int width = (int) (ratio * BAR_WIDTH);
        if (width <= 0) return;

        RenderSystem.setShaderTexture(0, APPLESKIN_ICONS);
        enableAlpha(0.75F);
        graphics.blit(APPLESKIN_ICONS, barLeft - width, barTop, BAR_WIDTH - width, EXHAUSTION_BAR_V, width, ICON_SIZE);
        disableAlpha();
        RenderSystem.setShaderTexture(0, HydrationOverlay.VANILLA_ICONS);
    }

    /** 饱和度金色描边：为 [startLevel, endLevel) 区间内的水滴描上金边。 */
    private static void drawSaturation(GuiGraphics graphics, float startLevel, float endLevel, float alpha) {
        float from = Mth.clamp(startLevel, 0.0F, 20.0F);
        float to = Mth.clamp(endLevel, 0.0F, 20.0F);
        if (to <= from) return;

        int startBar = (int) (from / 2.0F);
        int endBar = (int) Math.ceil(to / 2.0F);

        RenderSystem.setShaderTexture(0, APPLESKIN_ICONS);
        enableAlpha(alpha);
        for (int i = startBar; i < endBar; i++) {
            int x = HydrationOverlay.iconX(barLeft, i);
            float effective = (to / 2.0F) - i;
            int u = 0;
            if (effective >= 1.0F) u = 3 * ICON_SIZE;
            else if (effective > 0.5F) u = 2 * ICON_SIZE;
            else if (effective > 0.25F) u = ICON_SIZE;
            graphics.blit(APPLESKIN_ICONS, x, barTop, u, 0, ICON_SIZE, ICON_SIZE);
        }
        disableAlpha();
        RenderSystem.setShaderTexture(0, HydrationOverlay.VANILLA_ICONS);
    }

    /** 手持物品预览：闪烁显示将增加的水滴与饱和度金边。 */
    private static void drawHeldItemPreview(Minecraft minecraft, GuiGraphics graphics, PlayerHydration hydration) {
        if (flashAlpha <= 0.01F) return;
        Player player = minecraft.player;
        if (player == null) return;

        ItemStack stack = player.getMainHandItem();
        ItemHydration value = ItemHydration.get(player.level().registryAccess(), stack);
        if (value == null && appleskinHeldItemValuesOffhand()) {
            stack = player.getOffhandItem();
            value = ItemHydration.get(player.level().registryAccess(), stack);
        }
        if (value == null) return;

        float alpha = flashAlpha * 0.75F;

        // 增加的水滴图标
        if (value.hydration() > 0) {
            int level = hydration.hydration;
            int result = Mth.clamp(level + value.hydration(), 0, HydrationOverlay.MAX_HYDRATION);
            RenderSystem.setShaderTexture(0, HydrationOverlay.ICONS);
            enableAlpha(alpha);
            for (int points = level + 1; points <= result; points++) {
                int icon = (points - 1) / 2;
                int u = points % 2 == 0 ? HydrationOverlay.U_FULL : HydrationOverlay.U_HALF;
                graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, icon), barTop,
                        u, 0, ICON_SIZE, ICON_SIZE, HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
            }
            disableAlpha();
        }

        // 增加的饱和度金边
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

    // ------------------------------------------------------------------ AppleSkin

    private static final String APPLESKIN_MOD_ID = "appleskin";
    private static final String APPLESKIN_CONFIG_CLASS = "squeek.appleskin.ModConfig";
    private static final Map<String, Optional<Field>> APPLESKIN_FIELDS = new HashMap<>();

    private static boolean appleskinExhaustionUnderlay() {
        return readBoolean("SHOW_FOOD_EXHAUSTION_UNDERLAY");
    }

    private static boolean appleskinSaturationOverlay() {
        return readBoolean("SHOW_SATURATION_OVERLAY");
    }

    private static boolean appleskinHeldItemValues() {
        return readBoolean("SHOW_FOOD_VALUES_OVERLAY");
    }

    private static boolean appleskinHeldItemValuesOffhand() {
        return readBoolean("SHOW_FOOD_VALUES_OVERLAY_WHEN_OFFHAND");
    }

    private static boolean appleskinItemTooltip() {
        return readBoolean("SHOW_FOOD_VALUES_TOOLTIP");
    }

    /** 读取 AppleSkin 的布尔配置项；未安装 AppleSkin 或字段不存在时返回 true。 */
    private static boolean readBoolean(String fieldName) {
        if (ModList.get() == null || !ModList.get().isLoaded(APPLESKIN_MOD_ID)) return true;
        try {
            Field field = resolve(fieldName);
            if (field != null) {
                Object value = field.get(null);
                if (value instanceof ForgeConfigSpec.BooleanValue booleanValue) return booleanValue.get();
            }
        } catch (Throwable ignored) {
            // AppleSkin 改动了字段，保持默认行为
        }
        return true;
    }

    private static Field resolve(String fieldName) {
        Optional<Field> cached = APPLESKIN_FIELDS.get(fieldName);
        if (cached != null) return cached.orElse(null);

        Optional<Field> resolved = Optional.empty();
        try {
            Field field = Class.forName(APPLESKIN_CONFIG_CLASS).getField(fieldName);
            field.setAccessible(true);
            resolved = Optional.of(field);
        } catch (Throwable ignored) {
            // 当前 AppleSkin 版本没有该选项
        }
        APPLESKIN_FIELDS.put(fieldName, resolved);
        return resolved.orElse(null);
    }
}
