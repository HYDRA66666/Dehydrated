package cn.hydra15.dehydrated.capability;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.network.HydrationNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Capability plumbing: attaching, copying, ticking and syncing.
 */
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID)
public final class HydrationEvents
{
    private static final ResourceLocation CAPABILITY_ID =
            ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "hydration");

    private HydrationEvents()
    {
    }

    @SubscribeEvent
    public static void attachCapability(AttachCapabilitiesEvent<Entity> event)
    {
        if (!(event.getObject() instanceof Player player))
        {
            return;
        }
        if (player.getCapability(ModCapabilities.PLAYER_HYDRATION).isPresent())
        {
            return;
        }
        event.addCapability(CAPABILITY_ID, new HydrationProvider());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event)
    {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof ServerPlayer player))
        {
            return;
        }
        player.getCapability(ModCapabilities.PLAYER_HYDRATION).ifPresent(hydration -> hydration.tick(player));
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event)
    {
        Player original = event.getOriginal();
        original.reviveCaps();

        original.getCapability(ModCapabilities.PLAYER_HYDRATION).ifPresent(oldData ->
                event.getEntity().getCapability(ModCapabilities.PLAYER_HYDRATION).ifPresent(newData ->
                {
                    if (event.isWasDeath())
                    {
                        newData.reset();
                    }
                    else
                    {
                        newData.copy(oldData);
                    }
                }));

        original.invalidateCaps();
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event)
    {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event)
    {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event)
    {
        sync(event.getEntity());
    }

    private static void sync(Player player)
    {
        if (player instanceof ServerPlayer serverPlayer)
        {
            HydrationNetwork.sync(serverPlayer);
        }
    }
}
