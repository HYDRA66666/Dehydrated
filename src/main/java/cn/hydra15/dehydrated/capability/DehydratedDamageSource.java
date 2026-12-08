package cn.hydra15.dehydrated.capability;

import cn.hydra15.dehydrated.DehydratedMOD;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Damage source used when hydration reaches zero. The damage type itself is a datapack file at
 * {@code data/dehydrated/damage_type/dehydrate.json}.
 */
public final class DehydratedDamageSource
{
    public static final ResourceKey<DamageType> DEHYDRATE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "dehydrate"));

    private DehydratedDamageSource()
    {
    }

    public static DamageSource dehydrate(Level level)
    {
        return new DamageSource(level.registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DEHYDRATE));
    }
}
