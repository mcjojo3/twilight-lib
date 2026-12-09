package mc.sayda.twilight_lib.api.addon;

import mc.sayda.twilight_lib.addon.BodyPart;
import mc.sayda.twilight_lib.client.model.IAddonModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** A cosmetic model drawn on the player, such as a tail, wings or ears. */
public interface IAddon {
    ResourceLocation getId();

    default AddonType getType() {
        return AddonType.OTHER;
    }

    ModelLayerLocation getLayerLocation();

    Supplier<LayerDefinition> getLayerDefinition();

    ResourceLocation getTexture();

    /**
     * Tint mask, same size as the texture. Pixel alpha sets how strongly the tint
     * applies there; empty means the tint applies evenly.
     */
    default Optional<ResourceLocation> getMaskTexture() {
        return Optional.empty();
    }

    /**
     * Glow mask, same size as the texture. Dark pixels glow in the dark like spider
     * eyes; empty means nothing glows.
     */
    default Optional<ResourceLocation> getGlowMask() {
        return Optional.empty();
    }

    /** Draw with the player's skin instead of {@link #getTexture()}. */
    default boolean usePlayerSkin() {
        return false;
    }

    default boolean isTranslucent() {
        return false;
    }

    /** Hide the base player model while this addon is worn. */
    default boolean hidesPlayerModel() {
        return false;
    }

    /** Draw every other worn addon translucent too, for full-body ghost looks. */
    default boolean forceAllTranslucent() {
        return false;
    }

    /** Player model parts to hide while this addon is worn. */
    default Set<BodyPart> getHiddenBodyParts() {
        return Set.of();
    }

    /** Ids of other addons not drawn while this one is worn. Bare ids mean twilight_lib:. */
    default Set<String> getHiddenAddons() {
        return Set.of();
    }

    /** Mods this addon needs; any one of them is enough. Empty means always available. */
    default Set<String> getRequiredModIds() {
        return Set.of();
    }

    default boolean isVisible(Entity entity) {
        return true;
    }

    /** Creates the model. It must extend EntityModel and implement IAddonModel. */
    IAddonModel createModel(ModelPart root);
}
