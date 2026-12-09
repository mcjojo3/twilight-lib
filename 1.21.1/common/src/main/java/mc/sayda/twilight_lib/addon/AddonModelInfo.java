package mc.sayda.twilight_lib.addon;

import mc.sayda.twilight_lib.api.addon.AddonType;
import mc.sayda.twilight_lib.api.addon.IAddon;
import mc.sayda.twilight_lib.client.model.IAddonModel;
import mc.sayda.twilight_lib.client.tint.TintTextureCompositor;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/** A registered addon model and its render options. */
public record AddonModelInfo(
        String id,
        ModelLayerLocation layerLocation,
        Supplier<LayerDefinition> layerDefinitionSupplier,
        Function<ModelPart, ?> modelFactory,
        ResourceLocation texture,
        boolean usePlayerSkin,
        boolean translucent,
        boolean hidePlayerModel,
        boolean forceAllTranslucent,
        Set<String> modTags,
        Set<BodyPart> hiddenBodyParts,
        Set<String> hiddenAddons,
        Optional<ResourceLocation> maskTexture) implements IAddon {

    @Override
    public ResourceLocation getId() {
        // Fallback for ids that don't parse, e.g. ones with upper case letters
        return Optional.ofNullable(ResourceLocation.tryParse(id))
                .orElse(ResourceLocation.fromNamespaceAndPath("twilight_lib", id.toLowerCase()));
    }

    @Override
    public AddonType getType() {
        return AddonType.OTHER;
    }

    @Override
    public ModelLayerLocation getLayerLocation() {
        return layerLocation;
    }

    @Override
    public Supplier<LayerDefinition> getLayerDefinition() {
        return layerDefinitionSupplier;
    }

    @Override
    public ResourceLocation getTexture() {
        return texture;
    }

    @Override
    public Optional<ResourceLocation> getMaskTexture() {
        if (maskTexture.isPresent()) {
            return maskTexture;
        }
        if (usePlayerSkin) {
            // texture is only the shared stub here, so there is no mask to look up
            return Optional.empty();
        }
        return TintTextureCompositor.resolveMask(texture);
    }

    @Override
    public Optional<ResourceLocation> getGlowMask() {
        return usePlayerSkin ? Optional.empty() : TintTextureCompositor.resolveGlowMask(texture);
    }

    @Override
    public boolean usePlayerSkin() {
        return usePlayerSkin;
    }

    @Override
    public boolean isTranslucent() {
        return translucent;
    }

    @Override
    public boolean hidesPlayerModel() {
        return hidePlayerModel;
    }

    @Override
    public Set<String> getRequiredModIds() {
        return modTags;
    }

    @Override
    public Set<BodyPart> getHiddenBodyParts() {
        return hiddenBodyParts;
    }

    @Override
    public Set<String> getHiddenAddons() {
        return hiddenAddons;
    }

    @Override
    public boolean isVisible(Entity entity) {
        return true;
    }

    @Override
    public IAddonModel createModel(ModelPart root) {
        return (IAddonModel) modelFactory.apply(root);
    }
}