package cn.hydra15.dehydrated.capability;

import cn.hydra15.dehydrated.DehydratedMOD;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.Level;
import net.minecraft.core.RegistryAccess;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DataPackRegistryEvent;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * Datapack registry holding the hydration values of consumable items.
 *
 * <p>Files are read from {@code data/<namespace>/hydration/<path>.json} and the entry id is the
 * item id. Registering the codec twice makes Forge sync the registry to the client, which the
 * HUD preview and the tooltips rely on.</p>
 */
@Mod.EventBusSubscriber(modid = DehydratedMOD.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HydrationValues
{
    public static final ResourceKey<Registry<HydrationValue>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "hydration"));

    private HydrationValues()
    {
    }

    @SubscribeEvent
    public static void registerRegistry(DataPackRegistryEvent.NewRegistry event)
    {
        event.dataPackRegistry(REGISTRY_KEY, HydrationValue.CODEC, HydrationValue.CODEC);
    }

    @Nullable
    public static HydrationValue get(Level level, ItemStack stack)
    {
        return get(level.registryAccess(), stack);
    }

    @Nullable
    public static HydrationValue get(RegistryAccess registryAccess, ItemStack stack)
    {
        if (stack.isEmpty())
        {
            return null;
        }
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemId == null)
        {
            return null;
        }

        Registry<HydrationValue> registry;
        try
        {
            registry = registryAccess.registryOrThrow(REGISTRY_KEY);
        }
        catch (IllegalStateException exception)
        {
            // registry not available yet (e.g. the datapack sync did not happen)
            return null;
        }

        // potions may define their own entry, e.g. minecraft:potion/water
        if (stack.is(Items.POTION))
        {
            ResourceLocation potionId = BuiltInRegistries.POTION.getKey(PotionUtils.getPotion(stack));
            if (potionId != null)
            {
                HydrationValue variant = registry.get(ResourceLocation.fromNamespaceAndPath(
                        itemId.getNamespace(), itemId.getPath() + "/" + potionId.getPath()));
                if (variant != null)
                {
                    return variant;
                }
            }
        }

        return registry.get(itemId);
    }
}
