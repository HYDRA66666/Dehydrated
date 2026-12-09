package cn.hydra15.dehydrated;

import cn.hydra15.dehydrated.mechanism.HydrationSyncMsg;
import cn.hydra15.dehydrated.mechanism.ItemHydration;
import cn.hydra15.dehydrated.mechanism.PlayerHydration;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.registries.DataPackRegistryEvent;

@EventBusSubscriber(modid = DehydratedMOD.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModEventHandler {

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerHydration.class);
    }

    @SubscribeEvent
    public static void registerRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(ItemHydration.DATAPACK_KEY, ItemHydration.CODEC, ItemHydration.CODEC);
    }

    @SubscribeEvent
    public static void commonSetup(FMLCommonSetupEvent event) {
        // 让可饮用药水（含水瓶）可堆叠到 16，依赖 accesstransformer.cfg 放开 maxStackSize
        Items.POTION.maxStackSize = 16;

        DehydratedMOD.NETWORK_CHANNEL.messageBuilder(
            HydrationSyncMsg.class, 
            DehydratedMOD.NETWORK_MSGTYPE_NEXTID, NetworkDirection.PLAY_TO_CLIENT
        )
            .encoder(HydrationSyncMsg::encode)
            .decoder(HydrationSyncMsg::decode)
            .consumerMainThread(HydrationSyncMsg::clientHandlePacket)
            .add();
    }
}
