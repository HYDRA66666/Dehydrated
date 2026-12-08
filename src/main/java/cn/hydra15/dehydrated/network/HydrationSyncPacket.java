package cn.hydra15.dehydrated.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client snapshot of the hydration values.
 */
public class HydrationSyncPacket
{
    private final int hydration;
    private final float saturation;
    private final float exhaustion;

    public HydrationSyncPacket(int hydration, float saturation, float exhaustion)
    {
        this.hydration = hydration;
        this.saturation = saturation;
        this.exhaustion = exhaustion;
    }

    static HydrationSyncPacket decode(FriendlyByteBuf buffer)
    {
        return new HydrationSyncPacket(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat());
    }

    void encode(FriendlyByteBuf buffer)
    {
        buffer.writeVarInt(hydration);
        buffer.writeFloat(saturation);
        buffer.writeFloat(exhaustion);
    }

    void handle(Supplier<NetworkEvent.Context> context)
    {
        context.get().setPacketHandled(true);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientHydrationSync.apply(hydration, saturation, exhaustion));
    }
}
