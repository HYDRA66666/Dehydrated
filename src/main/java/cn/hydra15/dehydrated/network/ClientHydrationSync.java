package cn.hydra15.dehydrated.network;

import cn.hydra15.dehydrated.capability.ModCapabilities;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Client side half of {@link HydrationSyncPacket}: the client capability is only a mirror, it is
 * never ticked on the client.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientHydrationSync
{
    private ClientHydrationSync()
    {
    }

    public static void apply(int hydration, float saturation, float exhaustion)
    {
        Player player = Minecraft.getInstance().player;
        if (player == null)
        {
            return;
        }
        player.getCapability(ModCapabilities.PLAYER_HYDRATION).ifPresent(data ->
        {
            data.setHydration(hydration);
            data.setSaturation(saturation);
            data.setExhaustion(exhaustion);
        });
    }
}
