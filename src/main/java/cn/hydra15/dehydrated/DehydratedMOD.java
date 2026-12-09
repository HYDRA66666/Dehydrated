package cn.hydra15.dehydrated;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Entry point of the Dehydrated mod.
 *
 * <p>All gameplay logic lives in the {@code capability} package and is executed on the
 * logical server only. Client side rendering and input related code lives in {@code gui},
 * and everything that has to travel between the two sides lives in {@code network}.</p>
 */
@Mod(DehydratedMOD.MODID)
public class DehydratedMOD
{
    public static final String MODID = "dehydrated";

    @SuppressWarnings("removal")
    public DehydratedMOD() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ModConfigs.serverConfigBuilder.build());
    }

    public static final String NETWORK_PROTOCOL_VERSION = "dehydrated:1";
    public static final int NETWORK_MSGTYPE_NEXTID = 0;

    public static final SimpleChannel NETWORK_CHANNEL = NetworkRegistry.newSimpleChannel(
        ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "main"),
        () -> NETWORK_PROTOCOL_VERSION,
        NETWORK_PROTOCOL_VERSION::equals,
        NETWORK_PROTOCOL_VERSION::equals
    );
}
