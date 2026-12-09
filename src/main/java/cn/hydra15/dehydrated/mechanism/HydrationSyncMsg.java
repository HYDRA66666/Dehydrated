package cn.hydra15.dehydrated.mechanism;

import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record HydrationSyncMsg(int hydration, float saturation, float exhaustion) {

    public static HydrationSyncMsg decode(FriendlyByteBuf buffer) {
        return new HydrationSyncMsg(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat());
    }

    public static void encode(HydrationSyncMsg packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.hydration);
        buffer.writeFloat(packet.saturation);
        buffer.writeFloat(packet.exhaustion);
    }

    public static void clientHandlePacket(HydrationSyncMsg msg, Supplier<NetworkEvent.Context> context) {
        context.get().setPacketHandled(true);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                Player player = Minecraft.getInstance().player;
                if (player == null) return;
                player.getCapability(PlayerHydration.CAPABILITY_TOKEN).ifPresent(data ->
                    {
                        data.hydration = msg.hydration();
                        data.saturation = msg.saturation();
                        data.exhaustion = msg.exhaustion();
                    }
                );
            }
        );
    }
}
