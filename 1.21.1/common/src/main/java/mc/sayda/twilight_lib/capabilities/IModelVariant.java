package mc.sayda.twilight_lib.capabilities;

import mc.sayda.twilight_lib.api.model_variant.IModelVariantRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import java.util.Optional;

/** Player model variant override (classic or slim arms). */
public interface IModelVariant extends ISerializableData {
    // The api type shares this interface's name, so it stays fully qualified here
    /** The active variant, or empty if the skin's default is used. */
    Optional<mc.sayda.twilight_lib.api.model_variant.IModelVariant> getVariant();

    /** Sets the model variant, or clears it with an empty Optional. */
    void setVariant(Optional<mc.sayda.twilight_lib.api.model_variant.IModelVariant> variant);

    /** The variant's name, such as "steve" or "alex", or "none" if not set. */
    default String getModelVariant() {
        return getVariant().map(v -> v.getId().getPath()).orElse("none");
    }

    /** Sets the variant by name (case-insensitive). Null or "none" clears it. */
    default void setModelVariant(String variant) {
        if (variant == null || variant.equalsIgnoreCase("none")) {
            clearCustomVariant();
            return;
        }
        setVariant(IModelVariantRegistry.getInstance().get(
                ResourceLocation.fromNamespaceAndPath("twilight_lib", variant.toLowerCase())));
    }

    /** Whether a variant is set, overriding the skin's default. */
    default boolean hasCustomVariant() {
        return getVariant().isPresent();
    }

    /** Goes back to the skin's default variant. */
    default void clearCustomVariant() {
        setVariant(Optional.empty());
    }

    @Override
    @Nonnull
    CompoundTag serialize();

    @Override
    void deserialize(@Nonnull CompoundTag tag);
}