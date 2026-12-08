package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.capability.IHydration;
import cn.hydra15.dehydrated.capability.ModCapabilities;
import cn.hydra15.dehydrated.config.DehydratedConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Draws the ten droplets of the hydration bar.
 *
 * <p>Layout mirrors the vanilla food bar: anchored at the same right edge, 8 pixels of pitch, and
 * the air bar is pushed up by one row so that both bars never overlap.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class HydrationOverlay implements IGuiOverlay
{
    public static final HydrationOverlay INSTANCE = new HydrationOverlay();

    public static final ResourceLocation ICONS =
            ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "textures/gui/hydration_icons.png");
    public static final ResourceLocation VANILLA_ICONS =
            ResourceLocation.withDefaultNamespace("textures/gui/icons.png");

    public static final int ICON_COUNT = 10;
    public static final int ICON_SIZE = 9;
    public static final int ICON_PITCH = 8;
    public static final int ROW_HEIGHT = 10;
    public static final int MAX_HYDRATION = 20;

    /** Texture layout: 25x9, three 9x9 tiles. */
    public static final int TEX_WIDTH = 25;
    public static final int TEX_HEIGHT = 9;
    public static final int U_EMPTY = 0;
    public static final int U_HALF = 8;
    public static final int U_FULL = 16;

    private static final RandomSource RANDOM = RandomSource.create();

    /** True when the bar was actually drawn during the current frame. */
    public static boolean renderedThisFrame = false;

    private HydrationOverlay()
    {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight)
    {
        renderedThisFrame = false;

        Minecraft minecraft = Minecraft.getInstance();
        if (!shouldRender(minecraft, gui))
        {
            return;
        }

        Player player = minecraft.player;
        IHydration hydration = player.getCapability(ModCapabilities.PLAYER_HYDRATION).orElse(null);
        if (hydration == null)
        {
            return;
        }

        int left = left(screenWidth);
        int top = top(gui, screenHeight);
        gui.rightHeight += ROW_HEIGHT;

        int level = hydration.getHydration();
        boolean shake = hydration.getSaturation() <= 0.0F;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        for (int i = 0; i < ICON_COUNT; i++)
        {
            int index = i * 2 + 1;
            int x = iconX(left, i);
            int y = top;

            if (shake && gui.getGuiTicks() % (level * 3 + 1) == 0)
            {
                y += RANDOM.nextInt(3) - 1;
            }

            graphics.blit(ICONS, x, y, U_EMPTY, 0, ICON_SIZE, ICON_SIZE, TEX_WIDTH, TEX_HEIGHT);

            if (index < level)
            {
                graphics.blit(ICONS, x, y, U_FULL, 0, ICON_SIZE, ICON_SIZE, TEX_WIDTH, TEX_HEIGHT);
            }
            else if (index == level)
            {
                graphics.blit(ICONS, x, y, U_HALF, 0, ICON_SIZE, ICON_SIZE, TEX_WIDTH, TEX_HEIGHT);
            }
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
        RenderSystem.setShaderTexture(0, VANILLA_ICONS);

        renderedThisFrame = true;
    }

    /** Mirrors the visibility rules of the vanilla food bar. */
    public static boolean shouldRender(Minecraft minecraft, ForgeGui gui)
    {
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui)
        {
            return false;
        }
        if (!gui.shouldDrawSurvivalElements() || !player.isAlive())
        {
            return false;
        }
        return !(player.getVehicle() instanceof LivingEntity);
    }

    public static int left(int screenWidth)
    {
        return screenWidth / 2 + 91 + DehydratedConfig.barXOffset();
    }

    /** Must be called before {@link ForgeGui#rightHeight} is increased by this overlay. */
    public static int top(ForgeGui gui, int screenHeight)
    {
        return screenHeight - gui.rightHeight + DehydratedConfig.barYOffset();
    }

    /** X position of the droplet at {@code index}, counted from the right edge. */
    public static int iconX(int left, int index)
    {
        return left - index * ICON_PITCH - ICON_SIZE;
    }
}
