package mc.sayda.twilight_lib.cosmetics;

import com.mojang.logging.LogUtils;
import dev.architectury.event.events.client.ClientTickEvent;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IEffects;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Client-side particle bursts for spawn effects (login, respawn, dimension change). */
@Environment(EnvType.CLIENT)
public class SpawnEffectHandler {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Random RANDOM = new Random();
    // Effects get scheduled from the network thread
    private static final Map<UUID, Integer> PENDING_EFFECTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> RETRY_COUNTS = new ConcurrentHashMap<>();
    private static final int MAX_RETRIES = 20;

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(mc -> onClientTick());
    }

    /** Drops all pending spawn effects. */
    public static void clear() {
        PENDING_EFFECTS.clear();
        RETRY_COUNTS.clear();
        LOGGER.debug("Goodbye, my new friend! Cleared pending spawn effects from cache.");
    }

    public static void onClientDisconnect() {
        clear();
    }

    public static void onLevelUnload() {
        clear();
    }

    /** Particle count, capped by the config limit if one is set. */
    private static int getClampedParticleCount(int baseCount) {
        int maxParticles = TwilightConfig.MAX_EFFECT_PARTICLES_PER_PLAYER.get();
        if (maxParticles <= 0) {
            return baseCount; // 0 = unlimited
        }
        return Math.min(baseCount, maxParticles);
    }

    /** Queues a spawn effect for a player. Called when effects sync on login, respawn or dimension change. */
    public static void scheduleSpawnEffect(UUID playerId) {
        PENDING_EFFECTS.put(playerId, TwilightConfig.SPAWN_EFFECT_DELAY_TICKS.get());
        LOGGER.debug("Something good is going to happen. With sparkles! Scheduled spawn effect for player UUID: {}",
                playerId);
    }

    private static void onClientTick() {
        if (!TwilightConfig.ENABLE_EFFECTS.get())
            return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null)
            return;

        for (UUID playerId : new ArrayList<>(PENDING_EFFECTS.keySet())) {
            PENDING_EFFECTS.computeIfPresent(playerId, (id, ticksLeft) -> {
                if (ticksLeft > 0)
                    return ticksLeft - 1;

                Player player = mc.level.getPlayerByUUID(id);
                if (player == null) {
                    // Not loaded yet (e.g. mid dimension change), try again in a few ticks
                    int retries = RETRY_COUNTS.getOrDefault(id, 0);
                    if (retries < MAX_RETRIES) {
                        RETRY_COUNTS.put(id, retries + 1);
                        return 5;
                    }
                    RETRY_COUNTS.remove(id);
                    return null;
                }

                RETRY_COUNTS.remove(id);
                if (!player.isInvisible()) {
                    triggerSpawnEffects(player);
                }
                return null;
            });
        }
    }

    private static void triggerSpawnEffects(Player player) {
        IEffects effects = DataUtils.getEffectsData(player);
        if (effects == null)
            return;

        playIfActive(effects, player, "spawn_ethereal", SpawnEffectHandler::spawnEtherealEffect);
        playIfActive(effects, player, "spawn_rainbow", SpawnEffectHandler::spawnRainbowEffect);
        playIfActive(effects, player, "spawn_portal", SpawnEffectHandler::spawnPortalEffect);
        playIfActive(effects, player, "spawn_frost", SpawnEffectHandler::spawnFrostEffect);
        playIfActive(effects, player, "spawn_flame", SpawnEffectHandler::spawnFlameEffect);
        playIfActive(effects, player, "spawn_nature", SpawnEffectHandler::spawnNatureEffect);
    }

    private static void playIfActive(IEffects effects, Player player, String effectId, Consumer<Player> effect) {
        if (!effects.isEffectActive(effectId))
            return;

        try {
            effect.accept(player);
            LOGGER.debug("More sparkles, now! Triggered {} for player {}", effectId, player.getName().getString());
        } catch (Exception e) {
            LOGGER.error("How did I?! Uuuughh! Failed to play {} for player {}", effectId,
                    player.getName().getString(), e);
        }
    }

    private static Vec3 randomInCylinder(double maxRadius, double maxHeight) {
        double angle = RANDOM.nextDouble() * Math.PI * 2;
        double radius = RANDOM.nextDouble() * maxRadius;
        double height = RANDOM.nextDouble() * maxHeight;
        return new Vec3(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    private static Vec3 randomNearCenter(double spread, double maxHeight) {
        return new Vec3(jitter(spread), RANDOM.nextDouble() * maxHeight, jitter(spread));
    }

    /** Random value in [-scale / 2, scale / 2). */
    private static double jitter(double scale) {
        return (RANDOM.nextDouble() - 0.5) * scale;
    }

    private static void addParticle(Player player, ParticleOptions type, Vec3 at, double vx, double vy, double vz) {
        player.level().addParticle(type, at.x, at.y, at.z, vx, vy, vz);
    }

    // Enchant and portal particles swirling up, with souls in the middle
    private static void spawnEtherealEffect(Player player) {
        Vec3 pos = player.position();
        int count = getClampedParticleCount(TwilightConfig.SPAWN_PARTICLE_COUNT.get());
        int centerCount = getClampedParticleCount(TwilightConfig.SPAWN_SOUL_PARTICLE_COUNT.get());
        double maxRadius = TwilightConfig.SPAWN_MAX_RADIUS.get();
        double maxHeight = TwilightConfig.SPAWN_MAX_HEIGHT.get();
        double centerRadius = TwilightConfig.SPAWN_CENTER_RADIUS.get();
        double hVel = TwilightConfig.SPAWN_VELOCITY_HORIZONTAL.get();
        double vVel = TwilightConfig.SPAWN_VELOCITY_VERTICAL.get();
        double portalVel = hVel * 1.5;

        for (int i = 0; i < count; i++) {
            Vec3 at = pos.add(randomInCylinder(maxRadius, maxHeight));
            addParticle(player, ParticleTypes.ENCHANT, at, jitter(hVel), hVel, jitter(hVel));
            if (i % 2 == 0) {
                addParticle(player, ParticleTypes.PORTAL, at, jitter(portalVel), portalVel, jitter(portalVel));
            }
        }

        for (int i = 0; i < centerCount; i++) {
            addParticle(player, ParticleTypes.SOUL, pos.add(randomNearCenter(centerRadius, maxRadius)), 0, vVel, 0);
        }
    }

    private static void spawnRainbowEffect(Player player) {
        Vec3 pos = player.position();
        int count = getClampedParticleCount(TwilightConfig.SPAWN_PARTICLE_COUNT.get());
        double maxRadius = TwilightConfig.SPAWN_MAX_RADIUS.get();
        double maxHeight = TwilightConfig.SPAWN_MAX_HEIGHT.get();
        double hVel = TwilightConfig.SPAWN_VELOCITY_HORIZONTAL.get();
        double vVel = TwilightConfig.SPAWN_VELOCITY_VERTICAL.get();

        Vector3f[] rainbowColors = {
                new Vector3f(1.0f, 0.0f, 0.0f), // red
                new Vector3f(1.0f, 0.5f, 0.0f), // orange
                new Vector3f(1.0f, 1.0f, 0.0f), // yellow
                new Vector3f(0.0f, 1.0f, 0.0f), // green
                new Vector3f(0.0f, 0.5f, 1.0f), // blue
                new Vector3f(0.5f, 0.0f, 1.0f) // purple
        };

        for (int i = 0; i < count; i++) {
            Vec3 at = pos.add(randomInCylinder(maxRadius, maxHeight));
            Vector3f color = rainbowColors[i % rainbowColors.length];
            addParticle(player, new DustParticleOptions(color, 1.0f), at, jitter(hVel), vVel, jitter(hVel));
        }
    }

    // Reverse portal particles rising off the ground, plus some dragon breath
    private static void spawnPortalEffect(Player player) {
        Vec3 pos = player.position();
        int count = (int) (getClampedParticleCount(TwilightConfig.SPAWN_PARTICLE_COUNT.get()) * 1.5);
        int centerCount = getClampedParticleCount(TwilightConfig.SPAWN_SOUL_PARTICLE_COUNT.get());
        double maxRadius = TwilightConfig.SPAWN_MAX_RADIUS.get();
        double maxHeight = TwilightConfig.SPAWN_MAX_HEIGHT.get();
        double centerRadius = TwilightConfig.SPAWN_CENTER_RADIUS.get();
        double vVel = TwilightConfig.SPAWN_VELOCITY_VERTICAL.get();

        for (int i = 0; i < count; i++) {
            Vec3 at = pos.add(randomInCylinder(maxRadius * 1.2, 0.5));
            addParticle(player, ParticleTypes.REVERSE_PORTAL, at, 0, vVel * 2, 0);
        }

        for (int i = 0; i < centerCount; i++) {
            Vec3 at = pos.add(randomNearCenter(centerRadius, maxHeight * 0.5));
            addParticle(player, ParticleTypes.DRAGON_BREATH, at, 0, 0.05, 0);
        }
    }

    private static void spawnFrostEffect(Player player) {
        Vec3 pos = player.position();
        int count = getClampedParticleCount(TwilightConfig.SPAWN_PARTICLE_COUNT.get());
        double maxRadius = TwilightConfig.SPAWN_MAX_RADIUS.get();
        double maxHeight = TwilightConfig.SPAWN_MAX_HEIGHT.get();
        double vVel = TwilightConfig.SPAWN_VELOCITY_VERTICAL.get();

        for (int i = 0; i < count; i++) {
            Vec3 at = pos.add(randomInCylinder(maxRadius, maxHeight));
            addParticle(player, ParticleTypes.SNOWFLAKE, at, jitter(0.05), -0.05, jitter(0.05));
            if (i % 3 == 0) {
                addParticle(player, ParticleTypes.WAX_OFF, at, jitter(0.1), vVel, jitter(0.1));
            }
        }
    }

    // Soul fire with the odd lava spark, and smoke from the middle
    private static void spawnFlameEffect(Player player) {
        Vec3 pos = player.position();
        int count = getClampedParticleCount(TwilightConfig.SPAWN_PARTICLE_COUNT.get());
        int centerCount = getClampedParticleCount(TwilightConfig.SPAWN_SOUL_PARTICLE_COUNT.get());
        double maxRadius = TwilightConfig.SPAWN_MAX_RADIUS.get();
        double maxHeight = TwilightConfig.SPAWN_MAX_HEIGHT.get();
        double centerRadius = TwilightConfig.SPAWN_CENTER_RADIUS.get();
        double vVel = TwilightConfig.SPAWN_VELOCITY_VERTICAL.get();

        for (int i = 0; i < count; i++) {
            Vec3 at = pos.add(randomInCylinder(maxRadius, maxHeight * 0.5)); // keep flames low
            addParticle(player, ParticleTypes.SOUL_FIRE_FLAME, at, jitter(0.05), vVel * 1.5, jitter(0.05));
            if (i % 4 == 0) {
                addParticle(player, ParticleTypes.LAVA, at, jitter(0.2), vVel, jitter(0.2));
            }
        }

        for (int i = 0; i < centerCount; i++) {
            Vec3 at = pos.add(randomNearCenter(centerRadius, 1.0));
            addParticle(player, ParticleTypes.LARGE_SMOKE, at, 0, vVel * 0.5, 0);
        }
    }

    // Spore blossoms and green sparkles, with cherry leaves falling in the middle
    private static void spawnNatureEffect(Player player) {
        Vec3 pos = player.position();
        int count = getClampedParticleCount(TwilightConfig.SPAWN_PARTICLE_COUNT.get());
        int centerCount = getClampedParticleCount(TwilightConfig.SPAWN_SOUL_PARTICLE_COUNT.get());
        double maxRadius = TwilightConfig.SPAWN_MAX_RADIUS.get();
        double maxHeight = TwilightConfig.SPAWN_MAX_HEIGHT.get();
        double centerRadius = TwilightConfig.SPAWN_CENTER_RADIUS.get();
        double vVel = TwilightConfig.SPAWN_VELOCITY_VERTICAL.get();

        for (int i = 0; i < count; i++) {
            Vec3 at = pos.add(randomInCylinder(maxRadius, maxHeight));
            addParticle(player, ParticleTypes.SPORE_BLOSSOM_AIR, at, jitter(0.05), -0.02, jitter(0.05));
            if (i % 2 == 0) {
                addParticle(player, ParticleTypes.HAPPY_VILLAGER, at, jitter(0.1), vVel, jitter(0.1));
            }
        }

        for (int i = 0; i < centerCount; i++) {
            Vec3 at = pos.add(randomNearCenter(centerRadius * 2, maxHeight));
            addParticle(player, ParticleTypes.CHERRY_LEAVES, at, jitter(0.05), -0.05, jitter(0.05));
        }
    }
}
