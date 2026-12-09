package cn.hydra15.dehydrated.mechanism;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import cn.hydra15.dehydrated.DehydratedMOD;
import lombok.NoArgsConstructor;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

@NoArgsConstructor 
public final class PlayerHydration implements ICapabilitySerializable<CompoundTag>
{
    public static final ResourceLocation CAPABILITY_ID = ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "hydration");
    public static final Capability<PlayerHydration> CAPABILITY_TOKEN = CapabilityManager.get(new CapabilityToken<PlayerHydration>() {});

    public static final ResourceKey<DamageType> DAMAGE_DATAPACK_KEY = ResourceKey.create(
        Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(DehydratedMOD.MODID, "dehydrate")
    );

    private static final int MAX_HYDRATION = 20;
    private static final float MAX_SATURATION = 20.0F;
    private static final float MAX_EXHAUSTION = 40.0F;

    private static final int DEFAULT_HYDRATION = MAX_HYDRATION;
    private static final float DEFAULT_SATURATION = 5.0F;
    private static final float DEFAULT_EXHAUSTION = 0.0F;
    private static final float EXHAUSTION_PER_HYDRATION = 4.0F;

    private static final String NBT_HYDRATION = "hydration";
    private static final String NBT_SATURATION = "saturation";

    public int hydration = DEFAULT_HYDRATION;
    public float saturation = DEFAULT_SATURATION;
    public float exhaustion = DEFAULT_EXHAUSTION;

    public Float lastFoodExhaustion = null;
    public int timer = 0;

    private LazyOptional<PlayerHydration> optional = LazyOptional.of(() -> this);

    public PlayerHydration(int hydration, float saturation) { 
        this.hydration = hydration;
        this.saturation = saturation;
    }

    public PlayerHydration(int hydration, float saturation, float exhaustion, Float lastFoodExhaustion) {
        this.hydration = hydration;
        this.saturation = saturation;
        this.exhaustion = exhaustion;
        this.lastFoodExhaustion = lastFoodExhaustion;
    }

    /** 在原有 exhaustion 的基础上累加新值，并按照规则消耗水量 */
    public void exhaust(float exhaustion) {
        this.exhaustion = Mth.clamp(this.exhaustion + exhaustion, 0.0F, MAX_EXHAUSTION);
        while (this.exhaustion > EXHAUSTION_PER_HYDRATION) {
            this.exhaustion -= EXHAUSTION_PER_HYDRATION;
            if (this.saturation > 0.0F) this.saturation = Math.max(0.0F, this.saturation - 1.0F);
            else this.hydration = Math.max(0, this.hydration - 1);
        }
    }

    /** 按增量修改水量 */
    public void accumulate(int hydration, float saturation) {
        this.hydration = Mth.clamp(this.hydration + hydration, 0, MAX_HYDRATION);
        this.saturation = Mth.clamp(this.saturation + saturation, 0.0F, MAX_SATURATION);
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == CAPABILITY_TOKEN ? optional.cast() : LazyOptional.empty();        
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(NBT_HYDRATION, hydration);
        tag.putFloat(NBT_SATURATION, saturation);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        hydration = Mth.clamp(nbt.getInt(NBT_HYDRATION), 0, MAX_HYDRATION);
        saturation = Mth.clamp(nbt.getFloat(NBT_SATURATION), 0.0F, MAX_SATURATION);
    }

    public void copy(PlayerHydration other) { 
        this.hydration = other.hydration;
        this.saturation = other.saturation; 
        this.exhaustion = other.exhaustion;
        this.lastFoodExhaustion = other.lastFoodExhaustion;
    }

    public void reset() { 
        this.hydration = DEFAULT_HYDRATION;
        this.saturation = DEFAULT_SATURATION;
        this.exhaustion = DEFAULT_EXHAUSTION;
        this.lastFoodExhaustion = null;
    }
}
