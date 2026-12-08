package cn.hydra15.dehydrated.capability;

import cn.hydra15.dehydrated.DehydratedMOD;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModCapabilities
{
    public static final Capability<IHydration> PLAYER_HYDRATION = CapabilityManager.get(new CapabilityToken<>()
    {
    });

    private ModCapabilities()
    {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event)
    {
        event.register(IHydration.class);
    }
}
