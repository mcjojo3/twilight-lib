package mc.sayda.twilight_lib.api.morph;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/** A morph that turns the player into another entity. */
public interface IMorph {
    ResourceLocation getId();

    /** The entity to morph into. Defaults to the entity type with the same id. */
    default EntityType<?> getEntityType() {
        return BuiltInRegistries.ENTITY_TYPE.get(getId());
    }

    default boolean shouldHideNametag() {
        return false;
    }

    /** Custom hitbox width, or empty to use the entity's own. */
    default Optional<Float> getWidthOverride(Player player) {
        return Optional.empty();
    }

    /** Custom hitbox height, or empty to use the entity's own. */
    default Optional<Float> getHeightOverride(Player player) {
        return Optional.empty();
    }
}
