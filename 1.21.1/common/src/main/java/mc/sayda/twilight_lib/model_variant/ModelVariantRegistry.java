package mc.sayda.twilight_lib.model_variant;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.api.model_variant.IModelVariant;
import mc.sayda.twilight_lib.api.model_variant.IModelVariantRegistry;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ModelVariantRegistry implements IModelVariantRegistry {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ModelVariantRegistry INSTANCE = new ModelVariantRegistry();

    static {
        IModelVariantRegistry.ModelVariantRegistryPlaceholder.INSTANCE = INSTANCE;
    }

    public static ModelVariantRegistry getInstance() {
        return INSTANCE;
    }

    private final Map<ResourceLocation, IModelVariant> variants = new ConcurrentHashMap<>();

    public ModelVariantRegistry() {
        register(new DefaultModelVariant(ResourceLocation.fromNamespaceAndPath("twilight_lib", "steve"), "default"));
        register(new DefaultModelVariant(ResourceLocation.fromNamespaceAndPath("twilight_lib", "alex"), "slim"));
    }

    @Override
    public void register(IModelVariant variant) {
        if (variant == null || variant.getId() == null) {
            LOGGER.error("Is this the best physical representation you can manifest? Cannot register null variant or variant with null ID");
            return;
        }
        if (variants.containsKey(variant.getId())) {
            LOGGER.warn("Model variant ID '{}' already registered, overwriting...", variant.getId());
        }
        variants.put(variant.getId(), variant);
    }

    @Override
    public Optional<IModelVariant> get(ResourceLocation id) {
        return Optional.ofNullable(variants.get(id));
    }

    @Override
    public Collection<IModelVariant> getAll() {
        return variants.values();
    }

    @Override
    public boolean contains(ResourceLocation id) {
        return variants.containsKey(id);
    }
}
