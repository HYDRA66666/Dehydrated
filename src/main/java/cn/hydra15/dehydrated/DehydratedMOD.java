package cn.hydra15.dehydrated;

import cn.hydra15.dehydrated.config.DehydratedConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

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
    /** Must match the "mod_id" gradle property and the mods.toml entry. */
    public static final String MODID = "dehydrated";

    // ModLoadingContext.get() is deprecated for removal since 1.21.1. Forge 47.x has no
    // constructor injection yet, so this stays until the mod is ported to a newer loader.
    @SuppressWarnings("removal")
    public DehydratedMOD()
    {
        DehydratedConfig.register(ModLoadingContext.get());
    }
}
