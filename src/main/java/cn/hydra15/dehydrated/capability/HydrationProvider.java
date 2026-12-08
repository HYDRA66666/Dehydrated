package cn.hydra15.dehydrated.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Capability provider attached to every {@code Player}.
 */
public class HydrationProvider implements ICapabilitySerializable<CompoundTag>
{
    private final PlayerHydration hydration = new PlayerHydration();
    private final LazyOptional<IHydration> optional = LazyOptional.of(() -> hydration);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side)
    {
        return capability == ModCapabilities.PLAYER_HYDRATION ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT()
    {
        return hydration.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag tag)
    {
        hydration.deserializeNBT(tag);
    }

    public void invalidate()
    {
        optional.invalidate();
    }
}
