package cn.hydra15.dehydrated.gui;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.capability.HydrationValue;
import cn.hydra15.dehydrated.capability.HydrationValues;
import cn.hydra15.dehydrated.config.DehydratedConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Locale;

/**
 * Adds the hydration values of an item to its tooltip.
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, value = Dist.CLIENT)
public final class HydrationTooltipHandler
{
    private HydrationTooltipHandler()
    {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event)
    {
        if (!DehydratedConfig.showItemTooltip() || !AppleskinConfig.itemTooltip())
        {
            return;
        }
        if (event.getItemStack().isEmpty())
        {
            return;
        }

        Level level = event.getEntity() != null ? event.getEntity().level() : Minecraft.getInstance().level;
        if (level == null)
        {
            return;
        }

        HydrationValue value = HydrationValues.get(level, event.getItemStack());
        if (value == null || value.isEmpty())
        {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        tooltip.add(Component.empty());

        if (value.hydration() != 0)
        {
            tooltip.add(Component.translatable("tooltip.dehydrated.hydration", signed(value.hydration()))
                    .withStyle(value.hydration() > 0 ? ChatFormatting.BLUE : ChatFormatting.RED));
        }
        if (value.saturation() != 0.0F)
        {
            tooltip.add(Component.translatable("tooltip.dehydrated.saturation", signed(value.saturation()))
                    .withStyle(value.saturation() > 0.0F ? ChatFormatting.GOLD : ChatFormatting.RED));
        }
    }

    private static String signed(int value)
    {
        return (value > 0 ? "+" : "") + value;
    }

    private static String signed(float value)
    {
        return (value > 0.0F ? "+" : "") + format(value);
    }

    private static String format(float value)
    {
        return value == (float) Math.floor(value)
                ? String.valueOf((int) value)
                : String.format(Locale.ROOT, "%.1f", value);
    }
}
