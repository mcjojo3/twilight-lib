package mc.sayda.twilight_lib.supporter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Supporter-only cosmetics per tier. Each tier lists only what it adds and higher
 * tiers inherit the rest. Admins can still grant anything; morphs aren't part of this.
 */
public class SupporterRegistry {

    public static final String TIER_STONE = "stone";
    public static final String TIER_BRONZE = "bronze";
    public static final String TIER_SILVER = "silver";
    public static final String TIER_GOLD = "gold";
    public static final String TIER_PLATINUM = "platinum";

    // Lowest first
    private static final String[] TIER_ORDER = { TIER_STONE, TIER_BRONZE, TIER_SILVER, TIER_GOLD, TIER_PLATINUM };

    public static final Set<String> STONE_TRAILS = Set.of(
            // None yet
    );

    public static final Set<String> BRONZE_TRAILS = Set.of(
            "hearts"
    );

    public static final Set<String> SILVER_TRAILS = Set.of(
            "ash",
            "sparkles",
            "cherry_blossom"
    );

    public static final Set<String> GOLD_TRAILS = Set.of(
            "white_ash",
            "twilight",
            "stars"
    );

    public static final Set<String> PLATINUM_TRAILS = Set.of(
            // Platinum gets all previous trails, no new exclusives yet
    );

    public static final Set<String> STONE_ADDONS = Set.of(
            // None yet
    );

    public static final Set<String> BRONZE_ADDONS = Set.of(
            // None yet
    );

    public static final Set<String> SILVER_ADDONS = Set.of(
            // None yet
    );

    public static final Set<String> GOLD_ADDONS = Set.of(
            // None yet
    );

    public static final Set<String> PLATINUM_ADDONS = Set.of(
            "tiara"
    );

    public static final Set<String> STONE_EFFECTS = Set.of(
            // None yet
    );

    public static final Set<String> BRONZE_EFFECTS = Set.of(
            // None yet
    );

    public static final Set<String> SILVER_EFFECTS = Set.of(
            // None yet
    );

    public static final Set<String> GOLD_EFFECTS = Set.of(
            "spawn_ethereal",
            "ambient_flame",
            "ambient_frost"
    );

    public static final Set<String> PLATINUM_EFFECTS = Set.of(
            "spawn_rainbow",
            "spawn_portal",
            "spawn_frost",
            "spawn_flame",
            "spawn_nature"
    );

    // Everything each tier gets, lower tiers included
    private static final Map<String, Set<String>> TRAILS_CACHE = inheritTiers(
            STONE_TRAILS, BRONZE_TRAILS, SILVER_TRAILS, GOLD_TRAILS, PLATINUM_TRAILS);
    private static final Map<String, Set<String>> ADDONS_CACHE = inheritTiers(
            STONE_ADDONS, BRONZE_ADDONS, SILVER_ADDONS, GOLD_ADDONS, PLATINUM_ADDONS);
    private static final Map<String, Set<String>> EFFECTS_CACHE = inheritTiers(
            STONE_EFFECTS, BRONZE_EFFECTS, SILVER_EFFECTS, GOLD_EFFECTS, PLATINUM_EFFECTS);

    private static final Set<String> ALL_TRAILS = TRAILS_CACHE.get(TIER_PLATINUM);
    private static final Set<String> ALL_ADDONS = ADDONS_CACHE.get(TIER_PLATINUM);
    private static final Set<String> ALL_EFFECTS = EFFECTS_CACHE.get(TIER_PLATINUM);

    /** Takes one set per tier, in TIER_ORDER, and adds each tier's set to every tier above it. */
    @SafeVarargs
    private static Map<String, Set<String>> inheritTiers(Set<String>... perTier) {
        Map<String, Set<String>> result = new HashMap<>();
        Set<String> unlocked = new HashSet<>();
        for (int i = 0; i < TIER_ORDER.length; i++) {
            unlocked.addAll(perTier[i]);
            result.put(TIER_ORDER[i], Set.copyOf(unlocked));
        }
        return Map.copyOf(result);
    }

    /** All supporter trails for a tier, including those from lower tiers. */
    public static Set<String> getTrailsForTier(String tier) {
        if (tier == null) {
            return Set.of();
        }
        return TRAILS_CACHE.getOrDefault(tier.toLowerCase(), Set.of());
    }

    /** All supporter addons for a tier, including those from lower tiers. */
    public static Set<String> getAddonsForTier(String tier) {
        if (tier == null) {
            return Set.of();
        }
        return ADDONS_CACHE.getOrDefault(tier.toLowerCase(), Set.of());
    }

    /** All supporter effects for a tier, including those from lower tiers. */
    public static Set<String> getEffectsForTier(String tier) {
        if (tier == null) {
            return Set.of();
        }
        return EFFECTS_CACHE.getOrDefault(tier.toLowerCase(), Set.of());
    }

    /** Every supporter-only trail, across all tiers. */
    public static Set<String> getAllSupporterTrails() {
        return ALL_TRAILS;
    }

    /** Every supporter-only addon, across all tiers. */
    public static Set<String> getAllSupporterAddons() {
        return ALL_ADDONS;
    }

    /** Every supporter-only effect, across all tiers. */
    public static Set<String> getAllSupporterEffects() {
        return ALL_EFFECTS;
    }

    public static boolean isTrailSupporterExclusive(String trailId) {
        return getAllSupporterTrails().contains(trailId);
    }

    public static boolean isAddonSupporterExclusive(String addonId) {
        return getAllSupporterAddons().contains(addonId);
    }

    public static boolean isEffectSupporterExclusive(String effectId) {
        return getAllSupporterEffects().contains(effectId);
    }
}
