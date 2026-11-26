package mc.sayda.twilight_lib.supporter;

import java.util.HashSet;
import java.util.Set;

/**
 * A supporter's cosmetics. Tier unlocks come from SupporterRegistry; manual
 * cosmetics stay even if the tier expires.
 */
public class SupporterData {
    private final String uuid;
    private final String name;
    private final String tier; // null or "none" means no active tier
    private final Set<String> manualTrails;
    private final Set<String> manualAddons;
    private final Set<String> manualEffects;

    public SupporterData(String uuid, String name, String tier, Set<String> manualTrails, Set<String> manualAddons,
            Set<String> manualEffects) {
        if (uuid == null || uuid.trim().isEmpty()) {
            throw new IllegalArgumentException("Or, what. UUID cannot be null or empty");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Or, what. Name cannot be null or empty");
        }

        this.uuid = uuid;
        this.name = name;
        this.tier = tier;
        this.manualTrails = manualTrails != null ? new HashSet<>(manualTrails) : new HashSet<>();
        this.manualAddons = manualAddons != null ? new HashSet<>(manualAddons) : new HashSet<>();
        this.manualEffects = manualEffects != null ? new HashSet<>(manualEffects) : new HashSet<>();
    }

    public String getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public String getTier() {
        return tier;
    }

    /** Whether this user has a tier right now. */
    public boolean isActiveSupporter() {
        return tier != null && !tier.equalsIgnoreCase("none");
    }

    /** Tier unlocks plus manual trails. */
    public Set<String> getAllTrails() {
        Set<String> all = new HashSet<>(manualTrails);
        if (isActiveSupporter()) {
            all.addAll(SupporterRegistry.getTrailsForTier(tier));
        }
        return all;
    }

    /** Tier unlocks plus manual addons. */
    public Set<String> getAllAddons() {
        Set<String> all = new HashSet<>(manualAddons);
        if (isActiveSupporter()) {
            all.addAll(SupporterRegistry.getAddonsForTier(tier));
        }
        return all;
    }

    /** Tier unlocks plus manual effects. */
    public Set<String> getAllEffects() {
        Set<String> all = new HashSet<>(manualEffects);
        if (isActiveSupporter()) {
            all.addAll(SupporterRegistry.getEffectsForTier(tier));
        }
        return all;
    }

    public Set<String> getManualTrails() {
        return new HashSet<>(manualTrails);
    }

    public Set<String> getManualAddons() {
        return new HashSet<>(manualAddons);
    }

    public Set<String> getManualEffects() {
        return new HashSet<>(manualEffects);
    }
}
