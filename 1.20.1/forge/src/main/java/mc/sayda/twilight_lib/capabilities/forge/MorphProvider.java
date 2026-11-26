package mc.sayda.twilight_lib.capabilities.forge;

import mc.sayda.twilight_lib.capabilities.IMorph;
import mc.sayda.twilight_lib.capabilities.MorphData;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class MorphProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<IMorph> MORPH_CAP = CapabilityManager.get(new CapabilityToken<>() {
    });

    private final MorphData morph = new MorphData();
    private LazyOptional<IMorph> optionalMorph = LazyOptional.of(() -> morph);

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (cap == MORPH_CAP) {
            // Hand out a fresh optional if the old one was invalidated, e.g. by a dimension change
            if (!optionalMorph.isPresent()) {
                optionalMorph = LazyOptional.of(() -> morph);
            }
            return optionalMorph.cast();
        }
        return LazyOptional.empty();
    }

    public void invalidate() {
        optionalMorph.invalidate();
    }

    @Override
    public CompoundTag serializeNBT() {
        return morph.serialize();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        morph.deserialize(tag);
    }
}
