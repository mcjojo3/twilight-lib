package mc.sayda.twilight_lib.capabilities;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class AddonsData implements IAddons {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NBT_ADDONS = "Addons";
    private static final String NBT_PLAYER_SELECTIONS = "PlayerSelections";
    private static final String NBT_EXTERNAL_GRANTS = "ExternalGrants";
    private static final String NBT_ADDON_TINTS = "AddonTints";

    private final Set<String> addons = new HashSet<>(); // owned, from supporter status
    private final Set<String> equippedAddons = new HashSet<>();
    // Picked by the player via /tlcosmetics, re-equipped on load only while still owned
    private final Set<String> playerSelections = new HashSet<>();
    // Granted by admins or other mods, kept regardless of ownership
    private final Set<String> externalGrants = new HashSet<>();
    private final Map<String, Integer> addonTints = new HashMap<>(); // white is left out

    @Override
    public synchronized Set<String> getAddons() {
        return new HashSet<>(addons);
    }

    @Override
    public synchronized void addAddon(String addonId) {
        addons.add(addonId);
    }

    @Override
    public synchronized void removeAddon(String addonId) {
        addons.remove(addonId);
        equippedAddons.remove(addonId);
    }

    /** Revokes ownership but leaves the addon equipped, so external grants survive a supporter sync. */
    public synchronized void removeAddonOwnership(String addonId) {
        addons.remove(addonId);
    }

    @Override
    public synchronized boolean hasAddon(String addonId) {
        return addons.contains(resolveOwnedId(addonId));
    }

    /** Matches "foo" and "twilight_lib:foo" against each other, returning the ID as owned. */
    private String resolveOwnedId(String addonId) {
        if (addons.contains(addonId)) {
            return addonId;
        }
        ResourceLocation rl = ResourceLocation.tryParse(addonId);
        if (rl != null) {
            String path = rl.getPath();
            if (addons.contains(path)) {
                return path;
            }
            String namespaced = "twilight_lib:" + path;
            if (addons.contains(namespaced)) {
                return namespaced;
            }
        }
        return addonId;
    }

    @Override
    public synchronized void clearAddons() {
        addons.clear();
        equippedAddons.clear();
    }

    @Override
    public synchronized Set<String> getActiveAddons() {
        return new HashSet<>(equippedAddons);
    }

    @Override
    public synchronized void setActiveAddon(String addonId, boolean active) {
        String id = resolveOwnedId(addonId);
        if (active) {
            if (addons.contains(id)) {
                equippedAddons.add(id);
                playerSelections.add(id);
                externalGrants.remove(id);
            }
        } else if (playerSelections.contains(id)) {
            // Players can only take off what they picked, not external grants
            equippedAddons.remove(id);
            playerSelections.remove(id);
        }
    }

    /** Admin equip. Persistent survives logout and death, otherwise it's a temporary preview. */
    public synchronized void setActiveAddon(String addonId, boolean active, boolean persistent) {
        if (!active) {
            forceUnequipAddon(addonId);
            return;
        }
        equippedAddons.add(addonId);
        playerSelections.remove(addonId);
        if (persistent) {
            externalGrants.add(addonId);
        } else {
            externalGrants.remove(addonId);
        }
    }

    /** Admin unequip that also clears the player's own selection and any external grant. */
    public synchronized void forceUnequipAddon(String addonId) {
        equippedAddons.remove(addonId);
        playerSelections.remove(addonId);
        externalGrants.remove(addonId);
    }

    @Override
    public synchronized boolean isAddonActive(String addonId) {
        return equippedAddons.contains(addonId);
    }

    @Override
    public synchronized void clearActiveAddons() {
        equippedAddons.clear();
        playerSelections.clear();
        externalGrants.clear();
    }

    @Override
    public synchronized Set<String> getExternalGrants() {
        return new HashSet<>(externalGrants);
    }

    /** Client side: replaces the equipped set with the server's, dropping unknown IDs. */
    @Override
    public synchronized void syncEquippedFromPacket(Set<String> equipped) {
        equippedAddons.clear();
        for (String addonId : new HashSet<>(equipped)) {
            if (AddonRegistry.exists(addonId)) {
                equippedAddons.add(addonId);
            } else {
                LOGGER.warn("Or, what. Filtered invalid addon ID from sync packet: {}", addonId);
            }
        }
    }

    @Override
    public synchronized void syncExternalGrantsFromPacket(@Nonnull Set<String> external) {
        externalGrants.clear();
        for (String addonId : new HashSet<>(external)) {
            if (AddonRegistry.exists(addonId)) {
                externalGrants.add(addonId);
            } else {
                LOGGER.warn("This will be fine! Things break all the time. Filtered invalid external grant ID from sync packet: {}", addonId);
            }
        }
    }

    @Override
    public synchronized int getAddonTint(String addonId) {
        int tint = addonTints.getOrDefault(addonId, 0xFFFFFF);
        return tint == 0 ? 0xFFFFFF : tint; // 0 means unset
    }

    @Override
    public synchronized void setAddonTint(String addonId, int color) {
        if (color == 0xFFFFFF) {
            addonTints.remove(addonId);
        } else {
            addonTints.put(addonId, color);
        }
    }

    @Override
    public synchronized Map<String, Integer> getAllAddonTints() {
        return new HashMap<>(addonTints);
    }

    /** Client side: replaces all tints with the server's. */
    @Override
    public synchronized void syncTintsFromPacket(Map<String, Integer> tints) {
        addonTints.clear();
        tints.forEach((k, v) -> {
            if (k != null && v != null && v != 0) {
                addonTints.put(k, v);
            }
        });
    }

    @Override
    @Nonnull
    public synchronized CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        NbtStringSets.write(tag, NBT_ADDONS, addons, "addons");
        NbtStringSets.write(tag, NBT_PLAYER_SELECTIONS, playerSelections, "player selections");
        NbtStringSets.write(tag, NBT_EXTERNAL_GRANTS, externalGrants, "external grants");

        CompoundTag tintsTag = new CompoundTag();
        addonTints.forEach(tintsTag::putInt);
        tag.put(NBT_ADDON_TINTS, tintsTag);
        return tag;
    }

    @Override
    public synchronized void deserialize(@Nonnull CompoundTag tag) {
        addons.clear();
        equippedAddons.clear();
        playerSelections.clear();
        externalGrants.clear();
        addonTints.clear();

        // Owned addons are re-synced from GitHub on login anyway
        NbtStringSets.read(tag, NBT_ADDONS, addons, "addons");
        NbtStringSets.read(tag, NBT_PLAYER_SELECTIONS, playerSelections, "player selections");
        NbtStringSets.read(tag, NBT_EXTERNAL_GRANTS, externalGrants, "external grants");

        if (tag.contains(NBT_ADDON_TINTS, Tag.TAG_COMPOUND)) {
            CompoundTag tintsTag = tag.getCompound(NBT_ADDON_TINTS);
            Set<String> keys = tintsTag.getAllKeys();
            if (keys.size() > TwilightConfig.MAX_NBT_LIST_SIZE.get()) {
                throw new IllegalArgumentException("NBT addon tints map too large: " + keys.size() + " (max "
                        + TwilightConfig.MAX_NBT_LIST_SIZE.get() + ")");
            }
            for (String key : keys) {
                if (key == null) continue;
                int tint = tintsTag.getInt(key);
                if (tint != 0) {
                    addonTints.put(key, tint);
                }
            }
        }

        // Player picks only come back while still owned, external grants always do
        for (String addon : playerSelections) {
            if (addons.contains(addon)) {
                equippedAddons.add(addon);
            } else {
                LOGGER.warn(
                        "Wait... they aren't coming back? Player selection '{}' could not be re-equipped (lost ownership, supporter status may have expired)",
                        addon);
            }
        }
        equippedAddons.addAll(externalGrants);
    }
}