package mc.sayda.twilight_lib.capabilities;

import mc.sayda.twilight_lib.api.model_variant.IModelVariantRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import java.util.Optional;

public class ModelVariantData implements IModelVariant {
    private static final String NBT_VARIANT = "modelVariant";

    private Optional<mc.sayda.twilight_lib.api.model_variant.IModelVariant> variant = Optional.empty();

    @Override
    public synchronized Optional<mc.sayda.twilight_lib.api.model_variant.IModelVariant> getVariant() {
        return variant;
    }

    @Override
    public synchronized void setVariant(Optional<mc.sayda.twilight_lib.api.model_variant.IModelVariant> variant) {
        this.variant = variant;
    }

    @Override
    @Nonnull
    public synchronized CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        getVariant().ifPresent(v -> tag.putString(NBT_VARIANT, v.getId().toString()));
        return tag;
    }

    @Override
    public synchronized void deserialize(@Nonnull CompoundTag tag) {
        if (tag.contains(NBT_VARIANT, Tag.TAG_STRING)) {
            try {
                String val = tag.getString(NBT_VARIANT);
                // Bare names like "steve" belong to twilight_lib
                ResourceLocation rl = val.contains(":")
                        ? ResourceLocation.parse(val)
                        : ResourceLocation.fromNamespaceAndPath("twilight_lib", val.toLowerCase());
                setVariant(IModelVariantRegistry.getInstance().get(rl));
            } catch (Exception e) {
                setVariant(Optional.empty());
            }
        } else {
            setVariant(Optional.empty());
        }
    }
}