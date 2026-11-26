package mc.sayda.twilight_lib.capabilities;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.cosmetics.EffectCategory;
import mc.sayda.twilight_lib.cosmetics.EffectType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.Set;

public class EffectsData implements IEffects {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NBT_EFFECTS = "Effects";
    private static final String NBT_PLAYER_SELECTIONS = "PlayerSelections";
    private static final String NBT_EXTERNAL_GRANTS = "ExternalGrants";

    private final Set<String> effects = new HashSet<>(); // owned, from supporter status
    private final Set<String> equippedEffects = new HashSet<>();
    // Picked by the player via /tlcosmetics, re-equipped on load only while still owned
    private final Set<String> playerSelections = new HashSet<>();
    // Granted by admins or other mods, kept regardless of ownership
    private final Set<String> externalGrants = new HashSet<>();

    @Override
    public synchronized Set<String> getEffects() {
        return new HashSet<>(effects);
    }

    @Override
    public synchronized void addEffect(String effectId) {
        effects.add(effectId);
    }

    @Override
    public synchronized void removeEffect(String effectId) {
        effects.remove(effectId);
        equippedEffects.remove(effectId);
    }

    /** Revokes ownership but leaves the effect equipped, so external grants survive a supporter sync. */
    public synchronized void removeEffectOwnership(String effectId) {
        effects.remove(effectId);
    }

    @Override
    public synchronized boolean hasEffect(String effectId) {
        return effects.contains(resolveOwnedId(effectId));
    }

    /** Matches "foo" and "twilight_lib:foo" against each other, returning the ID as owned. */
    private String resolveOwnedId(String effectId) {
        if (effects.contains(effectId)) {
            return effectId;
        }
        ResourceLocation rl = ResourceLocation.tryParse(effectId);
        if (rl != null) {
            String path = rl.getPath();
            if (effects.contains(path)) {
                return path;
            }
            String namespaced = "twilight_lib:" + path;
            if (effects.contains(namespaced)) {
                return namespaced;
            }
        }
        return effectId;
    }

    @Override
    public synchronized void clearEffects() {
        effects.clear();
        equippedEffects.clear();
    }

    @Override
    public synchronized Set<String> getActiveEffects() {
        return new HashSet<>(equippedEffects);
    }

    @Override
    public synchronized void setActiveEffect(String effectId, boolean active) {
        String id = resolveOwnedId(effectId);
        if (active) {
            if (!effects.contains(id)) {
                return;
            }
            // One effect per category: drop the player's other pick in this one
            EffectType newType = EffectType.fromId(id);
            if (newType != null) {
                EffectCategory category = newType.getCategory();
                playerSelections.removeIf(otherId -> {
                    EffectType otherType = EffectType.fromId(otherId);
                    if (otherType != null && otherType.getCategory() == category && !otherId.equals(id)) {
                        equippedEffects.remove(otherId);
                        return true;
                    }
                    return false;
                });
            }
            equippedEffects.add(id);
            playerSelections.add(id);
            externalGrants.remove(id);
        } else if (playerSelections.contains(id)) {
            // Players can only take off what they picked, not external grants
            equippedEffects.remove(id);
            playerSelections.remove(id);
        }
    }

    /**
     * Admin equip. Persistent survives logout and death, otherwise it's a temporary
     * preview. Equipping turns off other effects in the same category.
     */
    public synchronized void setActiveEffect(String effectId, boolean active, boolean persistent) {
        if (!active) {
            forceUnequipEffect(effectId);
            return;
        }
        EffectType newType = EffectType.fromId(effectId);
        if (newType != null) {
            EffectCategory category = newType.getCategory();
            equippedEffects.removeIf(otherId -> {
                EffectType otherType = EffectType.fromId(otherId);
                if (otherType != null && otherType.getCategory() == category && !otherId.equals(effectId)) {
                    playerSelections.remove(otherId);
                    externalGrants.remove(otherId);
                    return true;
                }
                return false;
            });
        }
        equippedEffects.add(effectId);
        playerSelections.remove(effectId);
        if (persistent) {
            externalGrants.add(effectId);
        } else {
            externalGrants.remove(effectId);
        }
    }

    /** Admin unequip that also clears the player's own selection and any external grant. */
    public synchronized void forceUnequipEffect(String effectId) {
        equippedEffects.remove(effectId);
        playerSelections.remove(effectId);
        externalGrants.remove(effectId);
    }

    @Override
    public synchronized boolean isEffectActive(String effectId) {
        return equippedEffects.contains(effectId);
    }

    @Override
    public synchronized void clearActiveEffects() {
        equippedEffects.clear();
        playerSelections.clear();
        externalGrants.clear();
    }

    /** Client side: replaces the equipped set with the server's, dropping unknown IDs. */
    @Override
    public synchronized void syncEquippedFromPacket(Set<String> equipped) {
        equippedEffects.clear();
        for (String effectId : new HashSet<>(equipped)) {
            if (EffectType.fromId(effectId) != null) {
                equippedEffects.add(effectId);
            } else {
                LOGGER.warn("Or, what. Filtered invalid effect ID from sync packet: {}", effectId);
            }
        }
    }

    @Override
    @Nonnull
    public synchronized CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        NbtStringSets.write(tag, NBT_EFFECTS, effects, "effects");
        NbtStringSets.write(tag, NBT_PLAYER_SELECTIONS, playerSelections, "player selections");
        NbtStringSets.write(tag, NBT_EXTERNAL_GRANTS, externalGrants, "external grants");
        return tag;
    }

    @Override
    public synchronized void deserialize(@Nonnull CompoundTag tag) {
        effects.clear();
        equippedEffects.clear();
        playerSelections.clear();
        externalGrants.clear();

        // Owned effects are re-synced from GitHub on login anyway
        NbtStringSets.read(tag, NBT_EFFECTS, effects, "effects");
        NbtStringSets.read(tag, NBT_PLAYER_SELECTIONS, playerSelections, "player selections");
        NbtStringSets.read(tag, NBT_EXTERNAL_GRANTS, externalGrants, "external grants");

        // Player picks only come back while still owned, external grants always do
        for (String effect : playerSelections) {
            if (effects.contains(effect)) {
                equippedEffects.add(effect);
            } else {
                LOGGER.warn(
                        "Wait... they aren't coming back? Effect selection '{}' could not be re-equipped (lost ownership, supporter status may have expired)",
                        effect);
            }
        }
        equippedEffects.addAll(externalGrants);
    }
}
