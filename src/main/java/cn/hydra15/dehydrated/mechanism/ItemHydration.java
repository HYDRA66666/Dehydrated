package cn.hydra15.dehydrated.mechanism;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import cn.hydra15.dehydrated.DehydratedMOD;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public record ItemHydration(int hydration, float saturation) {
    public static final Codec<ItemHydration> CODEC = RecordCodecBuilder.create(
        instance -> instance.group(
            Codec.intRange(Integer.MIN_VALUE, Integer.MAX_VALUE)
                    .fieldOf("hydration")
                    .forGetter(ItemHydration::hydration),
            Codec.floatRange(-Float.MAX_VALUE, Float.MAX_VALUE)
                    .optionalFieldOf("saturation", 0.0F)
                    .forGetter(ItemHydration::saturation)
    ).apply(instance, ItemHydration::new));

    public static final ResourceKey<Registry<ItemHydration>> DATAPACK_KEY = ResourceKey.createRegistryKey(
        ResourceLocation.withDefaultNamespace(DehydratedMOD.MODID)
    );

    public static ItemHydration get(RegistryAccess registryAccess, ItemStack item) {
        if (item.isEmpty()) return null;

        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(item.getItem());
        if (itemId == null) return null;

        Registry<ItemHydration> registry = registryAccess.registry(DATAPACK_KEY).orElse(null);
        if (registry == null) return null;

        return registry.get(itemId);
    }


}
