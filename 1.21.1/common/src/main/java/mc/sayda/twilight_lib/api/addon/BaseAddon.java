package mc.sayda.twilight_lib.api.addon;

import mc.sayda.twilight_lib.addon.BodyPart;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;
import java.util.function.Supplier;

/** Stores the common {@link IAddon} properties so subclasses only need to create the model. */
public abstract class BaseAddon implements IAddon {
    private final ResourceLocation id;
    private final AddonType type;
    private final ModelLayerLocation layerLocation;
    private final Supplier<LayerDefinition> layerDefinition;
    private final ResourceLocation texture;
    private final Set<String> requiredModIds;
    private final Set<BodyPart> hiddenBodyParts;
    private final Set<String> hiddenAddons;

    protected BaseAddon(ResourceLocation id, AddonType type, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinition, ResourceLocation texture) {
        this(id, type, layerLocation, layerDefinition, texture, Set.of(), Set.of());
    }

    protected BaseAddon(ResourceLocation id, AddonType type, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinition, ResourceLocation texture,
            Set<String> requiredModIds) {
        this(id, type, layerLocation, layerDefinition, texture, requiredModIds, Set.of());
    }

    protected BaseAddon(ResourceLocation id, AddonType type, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinition, ResourceLocation texture,
            Set<String> requiredModIds, Set<BodyPart> hiddenBodyParts) {
        this(id, type, layerLocation, layerDefinition, texture, requiredModIds, hiddenBodyParts, Set.of());
    }

    protected BaseAddon(ResourceLocation id, AddonType type, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinition, ResourceLocation texture,
            Set<String> requiredModIds, Set<BodyPart> hiddenBodyParts, Set<String> hiddenAddons) {
        this.id = id;
        this.type = type;
        this.layerLocation = layerLocation;
        this.layerDefinition = layerDefinition;
        this.texture = texture;
        this.requiredModIds = requiredModIds;
        this.hiddenBodyParts = hiddenBodyParts;
        this.hiddenAddons = hiddenAddons;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public AddonType getType() {
        return type;
    }

    @Override
    public ModelLayerLocation getLayerLocation() {
        return layerLocation;
    }

    @Override
    public Supplier<LayerDefinition> getLayerDefinition() {
        return layerDefinition;
    }

    @Override
    public ResourceLocation getTexture() {
        return texture;
    }

    @Override
    public Set<String> getRequiredModIds() {
        return requiredModIds;
    }

    @Override
    public Set<BodyPart> getHiddenBodyParts() {
        return hiddenBodyParts;
    }

    @Override
    public Set<String> getHiddenAddons() {
        return hiddenAddons;
    }
}
