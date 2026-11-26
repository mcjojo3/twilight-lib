package mc.sayda.twilight_lib.client.model;

import net.minecraft.client.model.geom.ModelPart;

import java.util.Optional;

/**
 * Exposes an addon model's body parts so they can be synced with the player model.
 * Most addons only define a few parts, so the rest stay empty.
 */
public interface IAddonModel {
    default Optional<ModelPart> getHead() { return Optional.empty(); }
    default Optional<ModelPart> getBody() { return Optional.empty(); }
    default Optional<ModelPart> getRightArm() { return Optional.empty(); }
    default Optional<ModelPart> getLeftArm() { return Optional.empty(); }
    default Optional<ModelPart> getRightLeg() { return Optional.empty(); }
    default Optional<ModelPart> getLeftLeg() { return Optional.empty(); }
}
