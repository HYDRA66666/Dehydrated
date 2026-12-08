package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.capability.HydrationValue;
import cn.hydra15.dehydrated.capability.HydrationValues;
import cn.hydra15.dehydrated.capability.IHydration;
import cn.hydra15.dehydrated.capability.ModCapabilities;
import cn.hydra15.dehydrated.capability.PlayerHydration;
import cn.hydra15.dehydrated.config.DehydratedConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * AppleSkin style decorations drawn on top of the hydration bar:
 *
 * <ul>
 *     <li>a dark underlay that grows while exhaustion approaches the next lost point,</li>
 *     <li>a golden outline marking the icons currently covered by saturation,</li>
 *     <li>a flashing preview of the hydration change of the held item.</li>
 * </ul>
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT)
public final class HydrationOverlayExtras
{
    private static final ResourceLocation OVERLAY_ID =
            ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "hydration_level");

    private static final float FLASH_STEP = 0.125F;

    private static int barLeft;
    private static int barTop;
    private static float flashAlpha;
    private static float rawFlashAlpha;
    private static byte flashDirection = 1;

    private HydrationOverlayExtras()
    {
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onRenderPre(RenderGuiOverlayEvent.Pre event)
    {
        if (!isHydrationOverlay(event))
        {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ForgeGui gui = (ForgeGui) minecraft.gui;
        barLeft = HydrationOverlay.left(event.getWindow().getGuiScaledWidth());
        barTop = HydrationOverlay.top(gui, event.getWindow().getGuiScaledHeight());

        if (!HydrationOverlay.shouldRender(minecraft, gui))
        {
            return;
        }

        IHydration hydration = hydration(minecraft);
        if (hydration == null)
        {
            return;
        }

        if (DehydratedConfig.showExhaustionUnderlay() && AppleskinConfig.exhaustionUnderlay())
        {
            drawExhaustionUnderlay(event.getGuiGraphics(), hydration);
        }
    }

    @SubscribeEvent
    public static void onRenderPost(RenderGuiOverlayEvent.Post event)
    {
        if (!isHydrationOverlay(event) || !HydrationOverlay.renderedThisFrame)
        {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        IHydration hydration = hydration(minecraft);
        if (hydration == null)
        {
            return;
        }

        if (DehydratedConfig.showSaturationOverlay() && AppleskinConfig.saturationOverlay())
        {
            drawSaturationOverlay(event.getGuiGraphics(), hydration);
        }

        if (DehydratedConfig.showHeldItemPreview() && AppleskinConfig.heldItemValues())
        {
            drawHeldItemPreview(minecraft, event.getGuiGraphics(), hydration);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event)
    {
        if (event.phase != TickEvent.Phase.END)
        {
            return;
        }
        rawFlashAlpha += flashDirection * FLASH_STEP;
        if (rawFlashAlpha >= 1.5F)
        {
            flashDirection = -1;
        }
        else if (rawFlashAlpha <= -0.5F)
        {
            flashDirection = 1;
        }
        flashAlpha = Mth.clamp(rawFlashAlpha, 0.0F, 1.0F) * 0.65F;
    }

    // ------------------------------------------------------------------ drawing

    private static void drawExhaustionUnderlay(GuiGraphics graphics, IHydration hydration)
    {
        float ratio = Mth.clamp(hydration.getExhaustion() / PlayerHydration.EXHAUSTION_THRESHOLD, 0.0F, 1.0F);
        int level = hydration.getHydration();
        if (ratio <= 0.0F || level <= 0)
        {
            return;
        }

        int filledIcons = (level + 1) / 2;
        int x0 = HydrationOverlay.iconX(barLeft, filledIcons - 1);
        int alpha = (int) (ratio * 0x66) << 24;

        graphics.fill(x0, barTop, barLeft, barTop + HydrationOverlay.ICON_SIZE, alpha);
    }

    private static void drawSaturationOverlay(GuiGraphics graphics, IHydration hydration)
    {
        float saturation = hydration.getSaturation();
        if (saturation <= 0.0F)
        {
            return;
        }

        int covered = Math.min(Mth.ceil(saturation / 2.0F), HydrationOverlay.ICON_COUNT);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 0.85F, 0.25F, 0.85F);

        for (int i = 0; i < covered; i++)
        {
            graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, i), barTop,
                    HydrationOverlay.U_EMPTY, 0,
                    HydrationOverlay.ICON_SIZE, HydrationOverlay.ICON_SIZE,
                    HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.setShaderTexture(0, HydrationOverlay.VANILLA_ICONS);
    }

    private static void drawHeldItemPreview(Minecraft minecraft, GuiGraphics graphics, IHydration hydration)
    {
        if (flashAlpha <= 0.01F)
        {
            return;
        }

        Player player = minecraft.player;
        if (player == null)
        {
            return;
        }

        ItemStack stack = player.getMainHandItem();
        HydrationValue value = HydrationValues.get(player.level(), stack);
        if (value == null && AppleskinConfig.heldItemValuesOffhand())
        {
            stack = player.getOffhandItem();
            value = HydrationValues.get(player.level(), stack);
        }
        if (value == null || value.isEmpty())
        {
            return;
        }

        int level = hydration.getHydration();
        int result = Mth.clamp(level + value.hydration(), 0, HydrationOverlay.MAX_HYDRATION);
        if (result == level)
        {
            return;
        }

        float alpha = flashAlpha * 0.75F;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        if (result > level)
        {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
            for (int points = level + 1; points <= result; points++)
            {
                int icon = (points - 1) / 2;
                int u = points % 2 == 0 ? HydrationOverlay.U_FULL : HydrationOverlay.U_HALF;
                graphics.blit(HydrationOverlay.ICONS, HydrationOverlay.iconX(barLeft, icon), barTop,
                        u, 0, HydrationOverlay.ICON_SIZE, HydrationOverlay.ICON_SIZE,
                        HydrationOverlay.TEX_WIDTH, HydrationOverlay.TEX_HEIGHT);
            }
        }
        else
        {
            RenderSystem.setShaderColor(0.9F, 0.2F, 0.2F, alpha);
            int firstIcon = result / 2;
            int lastIcon = Math.min((level - 1) / 2, HydrationOverlay.ICON_COUNT - 1);
            for (int icon = firstIcon; icon <= lastIcon; icon++)
            {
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

    // ------------------------------------------------------------------ helpers

    private static boolean isHydrationOverlay(RenderGuiOverlayEvent event)
    {
        NamedGuiOverlay overlay = event.getOverlay();
        return overlay != null && OVERLAY_ID.equals(overlay.id());
    }

    private static IHydration hydration(Minecraft minecraft)
    {
        Player player = minecraft.player;
        return player == null ? null : player.getCapability(ModCapabilities.PLAYER_HYDRATION).orElse(null);
    }
}
