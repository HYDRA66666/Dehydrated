package cn.hydra15.dehydrated.mechanism;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 客户端同步包处理。拆成独立的客户端类，避免专用服务端在注册网络包时链接到客户端类
 * （{@code Minecraft}/{@code LocalPlayer}）而崩溃。
 */
@OnlyIn(Dist.CLIENT)
final class ClientHydrationSync {

    static void handlePacket(HydrationSyncMsg msg) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        player.getCapability(PlayerHydration.CAPABILITY_TOKEN).ifPresent(data -> {
            data.hydration = msg.hydration();
            data.saturation = msg.saturation();
            data.exhaustion = msg.exhaustion();
        });
    }
}
