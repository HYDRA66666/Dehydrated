package cn.hydra15.dehydrated.network;

import cn.hydra15.dehydrated.DehydratedMOD;
import cn.hydra15.dehydrated.capability.ModCapabilities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Channel used to mirror the server side hydration values on the client.
 */
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HydrationNetwork
{
    private static final String PROTOCOL_VERSION = "1";
    private static int nextId = 0;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private HydrationNetwork()
    {
    }

    @SubscribeEvent
    public static void init(FMLCommonSetupEvent event)
    {
        CHANNEL.messageBuilder(HydrationSyncPacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HydrationSyncPacket::encode)
                .decoder(HydrationSyncPacket::decode)
                .consumerMainThread(HydrationSyncPacket::handle)
                .add();
    }

    /** Sends the current values of the given player to its own client. */
    public static void sync(ServerPlayer player)
    {
        player.getCapability(ModCapabilities.PLAYER_HYDRATION).ifPresent(hydration ->
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new HydrationSyncPacket(hydration.getHydration(),
                                hydration.getSaturation(),
                                hydration.getExhaustion())));
    }
}
