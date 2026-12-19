package mc.sayda.twilight_lib.cosmetics;

import mc.sayda.twilight_lib.particle.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public enum TrailType {
    // Hearts have no fixed particle, they use the supporter's tier
    HEARTS("hearts", () -> null, 2, TrailSpawnMode.MOVEMENT, Set.of()),
    RATVENOM("ratvenom", ModParticles.RATVENOM::get, 3, TrailSpawnMode.MOVEMENT, Set.of()),
    SPARKLES("sparkles", () -> ParticleTypes.WAX_ON, 3, TrailSpawnMode.MOVEMENT, Set.of()),
    CHERRY_BLOSSOM("cherry_blossom", () -> ParticleTypes.CHERRY_LEAVES, 2, TrailSpawnMode.MOVEMENT, Set.of()),
    TWILIGHT("twilight", () -> ParticleTypes.PORTAL, 2, TrailSpawnMode.MOVEMENT, Set.of(), true),
    STARS("stars", () -> ParticleTypes.END_ROD, 1, TrailSpawnMode.MOVEMENT, Set.of()),
    ASH("ash", () -> ParticleTypes.ASH, 6, TrailSpawnMode.MOVEMENT, Set.of()),
    WHITE_ASH("white_ash", () -> ParticleTypes.WHITE_ASH, 7, TrailSpawnMode.MOVEMENT, Set.of()),
    BUBBLES("bubbles", () -> ParticleTypes.BUBBLE_POP, 4, TrailSpawnMode.MOVEMENT, Set.of()),
    HONEY("honey", ModParticles.SILENT_HONEY::get, 2, TrailSpawnMode.MOVEMENT, Set.of()),

    WOLF_PRINTS("wolf_prints", ModParticles.WOLF_PRINT::get, 1, TrailSpawnMode.FOOTPRINT, Set.of());

    private final String id;
    private final Supplier<ParticleOptions> particleType; // lazy, the particle registry isn't ready yet
    private final int particleCount;
    private final TrailSpawnMode spawnMode;
    private final Set<String> modTags; // Required mod IDs (empty = always load)
    private final boolean scalesWithHeight;

    private static final Map<String, TrailType> ID_CACHE = new HashMap<>();

    static {
        // Availability is checked later through isAvailable(), since config may not be loaded yet
        for (TrailType type : values()) {
            ID_CACHE.put(type.id, type);
        }
    }

    TrailType(String id, Supplier<ParticleOptions> particleType, int particleCount, TrailSpawnMode spawnMode,
            Set<String> modTags) {
        this(id, particleType, particleCount, spawnMode, modTags, false);
    }

    TrailType(String id, Supplier<ParticleOptions> particleType, int particleCount, TrailSpawnMode spawnMode,
            Set<String> modTags, boolean scalesWithHeight) {
        this.id = id;
        this.particleType = particleType;
        this.particleCount = particleCount;
        this.spawnMode = spawnMode;
        this.modTags = modTags;
        this.scalesWithHeight = scalesWithHeight;
    }

    public String getId() {
        return id;
    }

    /** The particle type, or null for tier-based trails like hearts. */
    @Nullable
    public ParticleOptions getParticleType() {
        return particleType.get();
    }

    public int getParticleCount() {
        return particleCount;
    }

    public boolean isTierBased() {
        return particleType.get() == null;
    }

    /** When and how particles spawn. */
    public TrailSpawnMode getSpawnMode() {
        return spawnMode;
    }

    /**
     * Whether this is a footprint trail.
     *
     * @deprecated use getSpawnMode()
     */
    @Deprecated
    public boolean isFootprint() {
        return spawnMode == TrailSpawnMode.FOOTPRINT;
    }

    /**
     * Whether the trail's height and spread follow the player's size, so it comes from the same part
     * of the body on a small or tall player. Otherwise it is the same size for everyone.
     */
    public boolean scalesWithHeight() {
        return scalesWithHeight;
    }

    /** Mod ids this trail needs; empty means it's always available. */
    public Set<String> getModTags() {
        return modTags;
    }

    /** Whether the mods this trail needs are loaded. */
    public boolean isAvailable() {
        return ModRequirement.shouldLoad(modTags);
    }

    /** Finds a trail by id (optionally namespaced), or null if there is none. */
    @Nullable
    public static TrailType fromId(String id) {
        // Old id
        if ("wolf_paw".equals(id)) {
            return WOLF_PRINTS;
        }

        TrailType type = ID_CACHE.get(id);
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
