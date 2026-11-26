package mc.sayda.twilight_lib.capabilities;

import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nonnull;
import java.util.Set;

/** Player trails: the ones they own and the ones they have equipped. */
public interface ITrails extends ISerializableData {
    /** IDs of the trails the player owns. */
    Set<String> getTrails();

    /** Grants a trail to the player. */
    void addTrail(String trailId);

    /** Removes an owned trail and unequips it. */
    void removeTrail(String trailId);

    /** Whether the player owns this trail. */
    boolean hasTrail(String trailId);

    /** Removes every owned trail and unequips them. */
    void clearTrails();

    /** IDs of the trails currently equipped and rendered. */
    Set<String> getActiveTrails();

    /** Equips or unequips a trail. The player must own it. */
    void setActiveTrail(String trailId, boolean active);

    /** Whether the trail is owned and equipped. */
    boolean isTrailActive(String trailId);

    /** Unequips every trail without touching ownership. */
    void clearActiveTrails();

    @Override
    @Nonnull
    CompoundTag serialize();

    @Override
    void deserialize(@Nonnull CompoundTag tag);

    /** Client side: replaces the equipped trails with the server's. */
    void syncEquippedFromPacket(Set<String> activeTrails);
}
