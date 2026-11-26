package mc.sayda.twilight_lib.model_variant;

import mc.sayda.twilight_lib.api.model_variant.IModelVariant;
import net.minecraft.resources.ResourceLocation;

/** Built-in player model variant (Steve or Alex). */
public class DefaultModelVariant implements IModelVariant {
    private final ResourceLocation id;
    private final String modelType;

    public DefaultModelVariant(ResourceLocation id, String modelType) {
        this.id = id;
        this.modelType = modelType;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public String getPlayerModelType() {
        return modelType;
    }
}
