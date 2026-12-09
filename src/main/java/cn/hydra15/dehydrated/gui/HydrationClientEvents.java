package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.mechanism.ItemHydration;
import cn.hydra15.dehydrated.mechanism.PlayerHydration;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端饱水度显示：AppleSkin 风格的 HUD 装饰（消耗暗条、饱和度描边、手持物品预览）
 * 与物品提示。AppleSkin 的开关通过反射读取，未安装 AppleSkin 时默认全部开启。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT)
public final class HydrationClientEvents {
    private static final float FLASH_STEP = 0.125F;

    private static int barLeft;
    private static int barTop;
    private static float flashAlpha;
    private static float rawFlashAlpha;
    private static byte flashDirection = 1;

    // ------------------------------------------------------------------ 事件

    @SubscribeEvent
    public static void onRenderPre(RenderGuiOverlayEvent.Pre event) {
        if (!isHydrationOverlay(event)) return;

        Minecraft minecraft = Minecraft.getInstance();
        ForgeGui gui = (ForgeGui) minecraft.gui;
        barLeft = HydrationOverlay.left(event.getWindow().getGuiScaledWidth());
        barTop = HydrationOverlay.top(gui, event.getWindow().getGuiScaledHeight());

        if (!HydrationOverlay.shouldRender(minecraft, gui)) return;
        PlayerHydration hydration = hydration(minecraft);
        if (hydration == null) return;

        if (appleskinExhaustionUnderlay()) drawExhaustionUnderlay(event.getGuiGraphics(), hydration);
    }

    @SubscribeEvent
    public static void onRenderPost(RenderGuiOverlayEvent.Post event) {
        if (!isHydrationOverlay(event)) return;

        Minecraft minecraft = Minecraft.getInstance();
        ForgeGui gui = (ForgeGui) minecraft.gui;
        if (!HydrationOverlay.shouldRender(minecraft, gui)) return;
        PlayerHydration hydration = hydration(minecraft);
        if (hydration == null) return;

        if (appleskinSaturationOverlay()) drawSaturationOverlay(event.getGuiGraphics(), hydration);
        if (appleskinHeldItemValues()) drawHeldItemPreview(minecraft, event.getGuiGraphics(), hydration);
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
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (!appleskinItemTooltip()) return;

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        Level level = event.getEntity() != null ? event.getEntity().level() : Minecraft.getInstance().level;
        if (level == null) return;

        ItemHydration value = ItemHydration.get(level.registryAccess(), stack);
        if (value == null) return;

        List<Component> tooltip = event.getToolTip();
        tooltip.add(Component.empty());

        if (value.hydration() != 0) {
            tooltip.add(Component.translatable("tooltip.dehydrated.hydration", signed(value.hydration()))
                    .withStyle(value.hydration() > 0 ? ChatFormatting.BLUE : ChatFormatting.RED));
        }
        if (value.saturation() != 0.0F) {
            tooltip.add(Component.translatable("tooltip.dehydrated.saturation", signed(value.saturation()))
                    .withStyle(value.saturation() > 0.0F ? ChatFormatting.GOLD : ChatFormatting.RED));
        }
    }

    // ------------------------------------------------------------------ 绘制

    private static void drawExhaustionUnderlay(GuiGraphics graphics, PlayerHydration hydration) {
        float ratio = Mth.clamp(hydration.exhaustion / HydrationOverlay.EXHAUSTION_PER_HYDRATION, 0.0F, 1.0F);
        if (ratio <= 0.0F || hydration.hydration <= 0) return;

        int filledIcons = (hydration.hydration + 1) / 2;
        int x0 = HydrationOverlay.iconX(barLeft, filledIcons - 1);
        int alpha = (int) (ratio * 0x66) << 24;

        graphics.fill(x0, barTop, barLeft, barTop + HydrationOverlay.ICON_SIZE, alpha);
    }

    private static void drawSaturationOverlay(GuiGraphics graphics, PlayerHydration hydration) {
        if (hydration.saturation <= 0.0F) return;
        int covered = Math.min(Mth.ceil(hydration.saturation / 2.0F), HydrationOverlay.ICON_COUNT);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 0.85F, 0.25F, 0.85F);

        for (int i = 0; i < covered; i++) {
            graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, i), barTop,
                    HydrationOverlay.U_EMPTY, 0,
                    HydrationOverlay.ICON_SIZE, HydrationOverlay.ICON_SIZE,
                    HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.setShaderTexture(0, HydrationOverlay.VANILLA_ICONS);
    }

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

        int level = hydration.hydration;
        int result = Mth.clamp(level + value.hydration(), 0, HydrationOverlay.MAX_HYDRATION);
        if (result == level) return;

        float alpha = flashAlpha * 0.75F;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        if (result > level) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
            for (int points = level + 1; points <= result; points++) {
                int icon = (points - 1) / 2;
                int u = points % 2 == 0 ? HydrationOverlay.U_FULL : HydrationOverlay.U_HALF;
                graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, icon), barTop,
                        u, 0, HydrationOverlay.ICON_SIZE, HydrationOverlay.ICON_SIZE,
                        HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
            }
        } else {
            RenderSystem.setShaderColor(0.9F, 0.2F, 0.2F, alpha);
            int firstIcon = result / 2;
            int lastIcon = Math.min((level - 1) / 2, HydrationOverlay.ICON_COUNT - 1);
            for (int icon = firstIcon; icon <= lastIcon; icon++) {
                graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, icon), barTop,
                        HydrationOverlay.U_FULL, 0,
                        HydrationOverlay.ICON_SIZE, HydrationOverlay.ICON_SIZE,
                        HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
            }
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.setShaderTexture(0, HydrationOverlay.VANILLA_ICONS);
    }

    // ------------------------------------------------------------------ 工具

    private static boolean isHydrationOverlay(RenderGuiOverlayEvent event) {
        NamedGuiOverlay overlay = event.getOverlay();
        return overlay != null && HydrationOverlay.OVERLAY_ID.equals(overlay.id());
    }

    private static PlayerHydration hydration(Minecraft minecraft) {
        Player player = minecraft.player;
        return player == null ? null : player.getCapability(PlayerHydration.CAPABILITY_TOKEN).orElse(null);
    }

    private static String signed(int value) {
        return (value > 0 ? "+" : "") + value;
    }

    private static String signed(float value) {
        return (value > 0.0F ? "+" : "") + format(value);
    }

    private static String format(float value) {
        return value == (float) Math.floor(value)
                ? String.valueOf((int) value)
                : String.format(Locale.ROOT, "%.1f", value);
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
