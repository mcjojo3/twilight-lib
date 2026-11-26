package mc.sayda.twilight_lib.cosmetics;

import com.mojang.logging.LogUtils;
import dev.architectury.platform.Platform;
import mc.sayda.twilight_lib.config.TwilightConfig;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Set;

/**
 * Tracks loaded mods so cosmetics tied to a mod only load with it. A cosmetic
 * with several mod tags loads if any of them is present.
 *
 * @author SaydaGames (mc_jojo3)
 */
public class ModRequirement {
    private static final Logger LOGGER = LogUtils.getLogger();

    // Filled in by detectMods(), then frozen
    private static Set<String> LOADED_MODS = new HashSet<>();
    private static boolean initialized = false;

    // Mods we have cosmetic integrations for
    private static final String[] KNOWN_MODS = {
            "creraces", // CreRaces - kitsune cosmetics
            "mgrr",
    };

    /** Detects loaded mods. Must run before any cosmetics are registered. */
    public static void detectMods() {
        // A second run would try to add to the frozen set
        if (initialized) {
            LOGGER.warn("Or, what. detectMods() already called - ignoring duplicate call");
            return;
        }

        LOGGER.info("What's your name? Detecting loaded mods for cosmetic filtering...");

        int detected = 0;
        for (String modId : KNOWN_MODS) {
            if (checkMod(modId)) {
                detected++;
            }
        }

        if (detected > 0) {
            LOGGER.info("What's your name? Detected {} compatible mod(s): {}",
                    detected, String.join(", ", LOADED_MODS));
        } else {
            LOGGER.info(
                    "What's your name? No integration mods detected, using default cosmetics only.");
        }

        LOADED_MODS = Set.copyOf(LOADED_MODS);
        initialized = true;
    }

    /** Whether a mod is loaded; remembers it if so. */
    private static boolean checkMod(String modId) {
        if (Platform.isModLoaded(modId)) {
            LOADED_MODS.add(modId);
            LOGGER.info("Hi! My name is Zoe. Found compatible mod: {}", modId);
            return true;
        }
        return false;
    }

    /**
     * Whether a cosmetic with these mod tags should load: always with no tags or
     * FORCE_LOAD_ALL_ADDONS, otherwise when any tagged mod is loaded.
     */
    public static boolean shouldLoad(Set<String> modTags) {
        try {
            if (TwilightConfig.FORCE_LOAD_ALL_ADDONS != null && TwilightConfig.FORCE_LOAD_ALL_ADDONS.get()) {
                LOGGER.debug(
                        "Really?! FORCE_LOAD_ALL_ADDONS is enabled, allowing cosmetic registration for tags: {}",
                        modTags == null ? "none" : String.join(", ", modTags));
                return true;
            }
        } catch (IllegalStateException e) {
            // Addons can register before the config has loaded
            LOGGER.debug("Or, what. Config not ready for shouldLoad (modTags: {}), using default mod-check behavior",
                    modTags == null ? "null" : (modTags.isEmpty() ? "empty" : String.join(", ", modTags)));
        }

        if (modTags == null || modTags.isEmpty()) {
            return true;
        }

        for (String tag : modTags) {
            // The frozen set throws on contains(null)
            if (tag != null && LOADED_MODS.contains(tag)) {
                return true;
            }
        }

        LOGGER.debug("Yeah? Well... Cosmetic requires mods {} but none of them are loaded. Skipping.",
                String.join(", ", modTags));
        return false;
    }

    /** Whether a mod is loaded. */
    public static boolean isModLoaded(String modId) {
        return LOADED_MODS.contains(modId);
    }

    /** A copy of the detected mod ids. */
    public static Set<String> getLoadedMods() {
        return new HashSet<>(LOADED_MODS);
    }
}
