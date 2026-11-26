package mc.sayda.twilight_lib.capabilities;

import mc.sayda.twilight_lib.api.morph.IMorphRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Player morph into another living entity. Admin-only, and kept through death
 * and dimension changes.
 */
public interface IMorph extends ISerializableData {
    /** The active morph, or empty if not morphed. */
    Optional<mc.sayda.twilight_lib.api.morph.IMorph> getMorph();

    /** Sets the active morph, or clears it with an empty Optional. */
    void setMorph(Optional<mc.sayda.twilight_lib.api.morph.IMorph> morph);

    /** The morphed entity type, or empty if not morphed. */
    default Optional<ResourceLocation> getEntityType() {
        return getMorph().map(mc.sayda.twilight_lib.api.morph.IMorph::getId);
    }

    /** Sets the morphed entity type, or clears the morph with an empty Optional. */
    default void setEntityType(Optional<ResourceLocation> type) {
        setMorph(type.flatMap(rl -> IMorphRegistry.getInstance().get(rl)));
    }

    /** Cached EntityType so rendering skips the registry lookup. Null if not morphed. */
    @Nullable
    default EntityType<?> getCachedEntityType() {
        return getMorph().map(mc.sayda.twilight_lib.api.morph.IMorph::getEntityType).orElse(null);
    }

    /** Whether the nametag is hidden while morphed. Visible by default. */
    boolean isNametagHidden();

    void setNametagHidden(boolean hidden);

    /** Morph tint as 0xRRGGBB, 0xFFFFFF if untinted. */
    int getTint();

    /** Sets the morph tint (0xRRGGBB, 0xFFFFFF clears it) without changing whether it's saved. */
    void setTint(int tint);

    /** Sets the morph tint (0xRRGGBB, 0xFFFFFF clears it). Non-persistent tints aren't saved. */
    void setTint(int tint, boolean persistent);

    /**
     * Whether the tint last set via {@link #setTint(int, boolean)} is persistent.
     * Decides if the tint is cleared on unmorph or carried to the next morph.
     */
    boolean isTintPersistent();

    @Override
    @Nonnull
    CompoundTag serialize();

    @Override
    void deserialize(@Nonnull CompoundTag tag);
}
