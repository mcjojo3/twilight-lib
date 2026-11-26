package mc.sayda.twilight_lib.capabilities;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.cosmetics.TrailType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.Set;

public class TrailsData implements ITrails {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NBT_TRAILS = "Trails";
    private static final String NBT_PLAYER_SELECTIONS = "PlayerSelections";
    private static final String NBT_EXTERNAL_GRANTS = "ExternalGrants";

    private final Set<String> trails = new HashSet<>(); // owned, from supporter status
    private final Set<String> equippedTrails = new HashSet<>();
    // Picked by the player via /tlcosmetics, re-equipped on load only while still owned
    private final Set<String> playerSelections = new HashSet<>();
    // Granted by admins or other mods, kept regardless of ownership
    private final Set<String> externalGrants = new HashSet<>();

    @Override
    public synchronized Set<String> getTrails() {
        return new HashSet<>(trails);
    }

    @Override
    public synchronized void addTrail(String trailId) {
        trails.add(trailId);
    }

    @Override
    public synchronized void removeTrail(String trailId) {
        trails.remove(trailId);
        equippedTrails.remove(trailId);
    }

    /** Revokes ownership but leaves the trail equipped, so external grants survive a supporter sync. */
    public synchronized void removeTrailOwnership(String trailId) {
        trails.remove(trailId);
    }

    @Override
    public synchronized boolean hasTrail(String trailId) {
        return trails.contains(resolveOwnedId(trailId));
    }

    /** Matches "foo" and "twilight_lib:foo" against each other, returning the ID as owned. */
    private String resolveOwnedId(String trailId) {
        if (trails.contains(trailId)) {
            return trailId;
        }
        ResourceLocation rl = ResourceLocation.tryParse(trailId);
        if (rl != null) {
            String path = rl.getPath();
            if (trails.contains(path)) {
                return path;
            }
            String namespaced = "twilight_lib:" + path;
            if (trails.contains(namespaced)) {
                return namespaced;
            }
        }
        return trailId;
    }

    @Override
    public synchronized void clearTrails() {
        trails.clear();
        equippedTrails.clear();
    }

    @Override
    public synchronized Set<String> getActiveTrails() {
        return new HashSet<>(equippedTrails);
    }

    @Override
    public synchronized void setActiveTrail(String trailId, boolean active) {
        String id = resolveOwnedId(trailId);
        if (active) {
            if (trails.contains(id)) {
                equippedTrails.add(id);
                playerSelections.add(id);
                externalGrants.remove(id);
            }
        } else if (playerSelections.contains(id)) {
            // Players can only take off what they picked, not external grants
            equippedTrails.remove(id);
            playerSelections.remove(id);
        }
    }

    /** Admin equip. Persistent survives logout and death, otherwise it's a temporary preview. */
    public synchronized void setActiveTrail(String trailId, boolean active, boolean persistent) {
        if (!active) {
            forceUnequipTrail(trailId);
            return;
        }
        equippedTrails.add(trailId);
        playerSelections.remove(trailId);
        if (persistent) {
            externalGrants.add(trailId);
        } else {
            externalGrants.remove(trailId);
        }
    }

    /** Admin unequip that also clears the player's own selection and any external grant. */
    public synchronized void forceUnequipTrail(String trailId) {
        equippedTrails.remove(trailId);
        playerSelections.remove(trailId);
        externalGrants.remove(trailId);
    }

    @Override
    public synchronized boolean isTrailActive(String trailId) {
        return equippedTrails.contains(trailId);
    }

    @Override
    public synchronized void clearActiveTrails() {
        equippedTrails.clear();
        playerSelections.clear();
        externalGrants.clear();
    }

    /** Client side: replaces the equipped set with the server's, dropping unknown IDs. */
    @Override
    public synchronized void syncEquippedFromPacket(Set<String> equipped) {
        equippedTrails.clear();
        for (String trailId : new HashSet<>(equipped)) {
            if (TrailType.fromId(trailId) != null) {
                equippedTrails.add(trailId);
            } else {
                LOGGER.warn("Or, what. Filtered invalid trail ID from sync packet: {}", trailId);
            }
        }
    }

    @Override
    @Nonnull
    public synchronized CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        NbtStringSets.write(tag, NBT_TRAILS, trails, "trails");
        NbtStringSets.write(tag, NBT_PLAYER_SELECTIONS, playerSelections, "player selections");
        NbtStringSets.write(tag, NBT_EXTERNAL_GRANTS, externalGrants, "external grants");
        return tag;
    }

    @Override
    public synchronized void deserialize(@Nonnull CompoundTag tag) {
        trails.clear();
        equippedTrails.clear();
        playerSelections.clear();
        externalGrants.clear();

        // Owned trails are re-synced from GitHub on login anyway
        NbtStringSets.read(tag, NBT_TRAILS, trails, "trails");
        NbtStringSets.read(tag, NBT_PLAYER_SELECTIONS, playerSelections, "player selections");
        NbtStringSets.read(tag, NBT_EXTERNAL_GRANTS, externalGrants, "external grants");

        // Player picks only come back while still owned, external grants always do
        for (String trail : playerSelections) {
            if (trails.contains(trail)) {
                equippedTrails.add(trail);
            } else {
                LOGGER.warn(
                        "Wait... they aren't coming back? Player selection '{}' could not be re-equipped (lost ownership, supporter status may have expired)",
                        trail);
            }
        }
        equippedTrails.addAll(externalGrants);
    }
}
