package cn.hydra15.dehydrated.capability;

import cn.hydra15.dehydrated.DehydratedMOD;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Applies the datapack values when a player finishes eating or drinking something.
 *
 * <p>{@link LivingEntityUseItemEvent.Finish} is fired by Forge from
 * {@code LivingEntity#completeUsingItem}, which covers food, potions and every modded consumable
 * without touching any edible property of the item.</p>
 */
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID)
public final class HydrationConsumptionHandler
{
    private HydrationConsumptionHandler()
    {
    }

    @SubscribeEvent
    public static void onItemUseFinished(LivingEntityUseItemEvent.Finish event)
    {
        if (!(event.getEntity() instanceof ServerPlayer player))
        {
            return;
        }

        ItemStack stack = event.getItem();
        if (stack.isEmpty())
        {
            return;
        }

        HydrationValue value = HydrationValues.get(player.level(), stack);
        if (value == null || value.isEmpty())
        {
            return;
        }

        player.getCapability(ModCapabilities.PLAYER_HYDRATION)
                .ifPresent(hydration -> hydration.drink(player, value));
    }
}
