package mc.sayda.twilight_lib.capabilities;

import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.Set;

/** Player addons: the ones they own and the ones they have equipped. */
public interface IAddons extends ISerializableData {
    /** IDs of the addons the player owns. */
    Set<String> getAddons();

    /** Grants an addon to the player. */
    void addAddon(String addonId);

    /** Removes an owned addon and unequips it. */
    void removeAddon(String addonId);

    /** Whether the player owns this addon. */
    boolean hasAddon(String addonId);

    /** Removes every owned addon and unequips them. */
    void clearAddons();

    /** IDs of the addons currently equipped and rendered. */
    Set<String> getActiveAddons();

    /** Equips or unequips an addon. The player must own it. */
    void setActiveAddon(String addonId, boolean active);

    /** Whether the addon is owned and equipped. */
    boolean isAddonActive(String addonId);

    /** Unequips every addon without touching ownership. */
    void clearActiveAddons();

    /** Tint color as 0xRRGGBB, 0xFFFFFF (no tint) by default. */
    int getAddonTint(String addonId);

    /** Sets the tint color (0xRRGGBB, 0xFFFFFF = no tint). Saved per player. */
    void setAddonTint(String addonId, int color);

    /** Addon ID to tint, for addons that aren't white. */
    Map<String, Integer> getAllAddonTints();

    @Override
    @Nonnull
    CompoundTag serialize();

    @Override
    void deserialize(@Nonnull CompoundTag tag);

    /** Client side: replaces the equipped addons with the server's. */
    void syncEquippedFromPacket(Set<String> activeAddons);

    /** Addons equipped by mod or race logic rather than the player, via setActiveAddon(id, true, true). */
    Set<String> getExternalGrants();

    /** Client side: replaces the external grants with the server's. */
    void syncExternalGrantsFromPacket(@Nonnull Set<String> externalGrants);

    /** Client side: replaces the tints with the server's. */
    void syncTintsFromPacket(Map<String, Integer> tints);
}