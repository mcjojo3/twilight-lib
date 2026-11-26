package mc.sayda.twilight_lib.api.addon;

import mc.sayda.twilight_lib.capabilities.IAddons;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws a player with different addon colours without touching their saved data.
 * Use it for previews, clones, statues or short flashes: the colours only last for
 * the draw you wrap, are never saved and never synced.
 *
 * <pre>{@code
 * AddonTintOverride.render(Map.of("opaque_body", 0x33AAFF), () -> renderer.render(...));
 * }</pre>
 */
public final class AddonTintOverride {
    // Per thread, so a draw on one thread can't leak its colours into another
    private static final ThreadLocal<Map<String, Integer>> ACTIVE = ThreadLocal.withInitial(Collections::emptyMap);
    private static final String PREFIX = "twilight_lib:";

    private AddonTintOverride() {
    }

    /**
     * Runs draw with these addon colours (0xRRGGBB, keyed by addon id). Calls can be
     * nested: an inner call adds to the outer one's colours, and the outer colours come
     * back once it finishes, even if draw throws.
     */
    public static void render(Map<String, Integer> tints, Runnable draw) {
        Map<String, Integer> previous = ACTIVE.get();
        Map<String, Integer> merged = new HashMap<>(previous);
        if (tints != null) {
            tints.forEach((id, color) -> {
                if (id != null && color != null) {
                    merged.put(key(id), color & 0x00FFFFFF);
                }
            });
        }
        ACTIVE.set(Collections.unmodifiableMap(merged));
        try {
            draw.run();
        } finally {
            ACTIVE.set(previous);
        }
    }

    /** The colour to draw this addon with: the override if one is active, otherwise the stored tint. */
    public static int tintOf(String addonId, IAddons addons) {
        Map<String, Integer> active = ACTIVE.get();
        Integer override = active.isEmpty() || addonId == null ? null : active.get(key(addonId));
        if (override != null) {
            return override;
        }
        return addons != null ? addons.getAddonTint(addonId) : 0xFFFFFF;
    }

    // Built-in addons are stored as "opaque_body", so "twilight_lib:opaque_body" means the same one
    private static String key(String addonId) {
        return addonId.startsWith(PREFIX) ? addonId.substring(PREFIX.length()) : addonId;
    }

    /** Whether any override is active on this thread right now. */
    public static boolean isActive() {
        return !ACTIVE.get().isEmpty();
    }
}
