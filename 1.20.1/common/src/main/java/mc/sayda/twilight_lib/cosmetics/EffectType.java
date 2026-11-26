package mc.sayda.twilight_lib.cosmetics;

import net.minecraft.resources.ResourceLocation;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** All cosmetic effects. A player can have one active effect per category. */
public enum EffectType {
    SPAWN_ETHEREAL("spawn_ethereal", "Ethereal particle burst (soul + portal + enchanting particles)",
            EffectCategory.SPAWN, Set.of()),
    SPAWN_RAINBOW("spawn_rainbow", "Rainbow cycling particles (vibrant multi-color)", EffectCategory.SPAWN, Set.of()),
    SPAWN_PORTAL("spawn_portal", "End portal particles with reverse gravity (mysterious void theme)",
            EffectCategory.SPAWN, Set.of()),
    SPAWN_FROST("spawn_frost", "Snowflake particles (icy winter theme)", EffectCategory.SPAWN, Set.of()),
    SPAWN_FLAME("spawn_flame", "Soul fire particles (blazing fire theme)", EffectCategory.SPAWN, Set.of()),
    SPAWN_NATURE("spawn_nature", "Spore blossom particles (natural floral theme)", EffectCategory.SPAWN, Set.of()),

    AMBIENT_FLAME("ambient_flame", "Continuous flame circle around player's feet", EffectCategory.AMBIENT, Set.of()),
    AMBIENT_FROST("ambient_frost", "Continuous frost circle around player's feet", EffectCategory.AMBIENT, Set.of());

    private final String id;
    private final String description;
    private final EffectCategory category;
    private final Set<String> modTags; // Required mod IDs (empty = always load)

    private static final Map<String, EffectType> ID_CACHE = new HashMap<>();

    static {
        // Availability is checked later through isAvailable(), since config may not be loaded yet
        for (EffectType type : values()) {
            ID_CACHE.put(type.id, type);
        }
    }

    EffectType(String id, String description, EffectCategory category, Set<String> modTags) {
        this.id = id;
        this.description = description;
        this.category = category;
        this.modTags = modTags;
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public EffectCategory getCategory() {
        return category;
    }

    /** Mod ids this effect needs; empty means it's always available. */
    public Set<String> getModTags() {
        return modTags;
    }

    /** Whether the mods this effect needs are loaded. */
    public boolean isAvailable() {
        return ModRequirement.shouldLoad(modTags);
    }

    /** Finds an effect by id (optionally namespaced), or null if there is none. */
    @Nullable
    public static EffectType fromId(String id) {
        EffectType type = ID_CACHE.get(id);
        if (type != null)
            return type;

        // Namespace fallback
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null && (rl.getNamespace().equals("minecraft") || rl.getNamespace().equals("twilight_lib"))) {
            return ID_CACHE.get(rl.getPath());
        }

        return null;
    }
}
