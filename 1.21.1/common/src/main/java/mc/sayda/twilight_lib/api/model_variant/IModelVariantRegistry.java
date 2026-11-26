package mc.sayda.twilight_lib.api.model_variant;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Optional;

/** Registry for player model variants. */
public interface IModelVariantRegistry {
    void register(IModelVariant variant);

    Optional<IModelVariant> get(ResourceLocation id);

    Collection<IModelVariant> getAll();

    boolean contains(ResourceLocation id);

    static IModelVariantRegistry getInstance() {
        return ModelVariantRegistryPlaceholder.INSTANCE;
    }

    class ModelVariantRegistryPlaceholder {
        public static IModelVariantRegistry INSTANCE;
    }
}
