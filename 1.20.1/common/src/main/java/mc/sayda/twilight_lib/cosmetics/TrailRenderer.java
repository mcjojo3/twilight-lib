package mc.sayda.twilight_lib.cosmetics;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.capabilities.ITrails;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.config.TwilightConfig;
import mc.sayda.twilight_lib.particle.ModParticles;
import mc.sayda.twilight_lib.supporter.SupporterService;
import mc.sayda.twilight_lib.supporter.SupporterData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import dev.architectury.event.events.client.ClientTickEvent;

/** Client-side trail particles behind players. */
public class TrailRenderer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Random RANDOM = new Random();
    private static int tickCounter = 0;
    private static final double MOVEMENT_EPSILON = 0.001;
    // A full-size player's eyes, standing
    private static final double STANDING_EYE_HEIGHT = 1.62;

    // Position-based speed works for remote players too, unlike getDeltaMovement()
    private static final Map<UUID, Vec3> lastPositions = new ConcurrentHashMap<>();

    // Which foot goes next per player (true = left)
    private static final Map<UUID, Boolean> footStepTracker = new ConcurrentHashMap<>();

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(mc -> onClientTick());
    }

    public static void onClientDisconnect() {
        lastPositions.clear();
        footStepTracker.clear();
        LOGGER.debug("Goodbye, my new friend! Clearing trail tracking data on disconnect.");
    }

    public static void onLevelUnload() {
        lastPositions.clear();
        footStepTracker.clear();
        LOGGER.debug("I hope this world survives... Clearing trail tracking data on level unload.");
    }

    private static void onClientTick() {
        if (!TwilightConfig.ENABLE_TRAILS.get())
            return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused())
            return;

        tickCounter++;

        // Forget players who left
        if (tickCounter % TwilightConfig.TRAIL_CLEANUP_INTERVAL_TICKS.get() == 0) {
            Set<UUID> currentUUIDs = new HashSet<>();
            for (Player player : mc.level.players()) {
                currentUUIDs.add(player.getUUID());
            }
            lastPositions.keySet().retainAll(currentUUIDs);
            footStepTracker.keySet().retainAll(currentUUIDs);
        }

        for (Player player : mc.level.players()) {
            if (player instanceof AbstractClientPlayer clientPlayer) {
                renderTrailForPlayer(clientPlayer);
            }
        }
    }

    private static void renderTrailForPlayer(AbstractClientPlayer player) {
        if (player.isInvisible()) {
            return;
        }

        // 0 = unlimited
        Minecraft mc = Minecraft.getInstance();
        int maxDistance = TwilightConfig.TRAIL_RENDER_DISTANCE.get();
        if (maxDistance > 0 && mc.player != null && !player.equals(mc.player)) {
            double distanceSq = mc.player.distanceToSqr(player);
            if (distanceSq > maxDistance * maxDistance) {
                return;
            }
        }

        ITrails trails = DataUtils.getTrailsData(player);
        if (trails == null) {
            LOGGER.warn("Or, what. Player {} has no trails data!", player.getName().getString());
            return;
        }

        for (String activeTrailId : trails.getActiveTrails()) {
            TrailType trailType = TrailType.fromId(activeTrailId);
            if (trailType == null || !trailType.isAvailable())
                continue;

            renderSingleTrail(player, trailType);
        }
    }

    private static void renderSingleTrail(AbstractClientPlayer player, TrailType trailType) {
        TrailSpawnMode spawnMode = trailType.getSpawnMode();

        if (spawnMode == TrailSpawnMode.FOOTPRINT && !TwilightConfig.ENABLE_FOOTPRINT_TRAILS.get()) {
            return;
        }
        if (spawnMode != TrailSpawnMode.FOOTPRINT && !TwilightConfig.ENABLE_PARTICLE_TRAILS.get()) {
            return;
        }

        Vec3 currentPos = player.position();
        Vec3 lastPos = lastPositions.get(player.getUUID());
        double dx;
        double dz;
        if (lastPos != null) {
            dx = currentPos.x - lastPos.x;
            dz = currentPos.z - lastPos.z;
        } else {
            Vec3 move = player.getDeltaMovement();
            dx = move.x;
            dz = move.z;
        }
        double horizontalSpeed = Math.sqrt(dx * dx + dz * dz);

        // Updated every tick, even when we don't spawn anything, so the speed stays accurate
        lastPositions.put(player.getUUID(), currentPos);

        // Footprints have their own frequency to keep the steps evenly spaced
        int updateFrequency = (spawnMode == TrailSpawnMode.FOOTPRINT) ? TwilightConfig.FOOTPRINT_UPDATE_FREQUENCY.get()
                : Math.max(1, TwilightConfig.TRAIL_UPDATE_FREQUENCY.get());
        if (tickCounter % updateFrequency != 0)
            return;

        if (spawnMode != TrailSpawnMode.CONTINUOUS && horizontalSpeed < TwilightConfig.TRAIL_MIN_SPEED.get())
            return;
        if ((spawnMode == TrailSpawnMode.FOOTPRINT || spawnMode == TrailSpawnMode.GROUNDED) && !player.onGround())
            return;

        ParticleOptions particleType;
        if (trailType.isTierBased()) {
            Optional<SupporterData> supporterData = SupporterService.getSupporterData(player.getStringUUID());
            String tier = supporterData
                    .map(SupporterData::getTier)
                    .filter(t -> !t.equalsIgnoreCase("none"))
                    .orElse("bronze")
                    .toLowerCase();

            particleType = switch (tier) {
                case "platinum" -> ModParticles.PLATINUM_HEART.get();
                case "gold" -> ModParticles.GOLD_HEART.get();
                case "silver" -> ModParticles.SILVER_HEART.get();
                default -> ModParticles.BRONZE_HEART.get();
            };
        } else {
            particleType = trailType.getParticleType();
        }

        if (particleType == null) {
            LOGGER.warn("How did I?! Uuuughh! Particle type is null for trail {}", trailType.getId());
            return;
        }

        if (TwilightConfig.VERBOSE_LOGGING.get()) {
            LOGGER.info("Twilight Lib: Spawning particle for trail {} for player {}", trailType.getId(),
                    player.getName().getString());
        }

        // position() is at the feet, so this works for morphs of any height
        Vec3 pos = player.position();
        double offsetY = TwilightConfig.TRAIL_FEET_OFFSET_Y.get();

        if (spawnMode == TrailSpawnMode.FOOTPRINT) {
            double dirX = dx;
            double dirZ = dz;

            double epsilon = MOVEMENT_EPSILON;
            try {
                epsilon = TwilightConfig.TRAIL_MOVEMENT_EPSILON.get();
            } catch (Exception ignored) {
                // config not loaded, keep the default
            }

            if (horizontalSpeed > epsilon) {
                dirX /= horizontalSpeed;
                dirZ /= horizontalSpeed;
            }

            boolean isLeftFoot = footStepTracker.getOrDefault(player.getUUID(), true);
            footStepTracker.put(player.getUUID(), !isLeftFoot);

            // Step sideways, perpendicular to the walking direction
            double footOffset = TwilightConfig.TRAIL_FOOTPRINT_OFFSET_LATERAL.get();
            double lateralOffset = isLeftFoot ? -footOffset : footOffset;
            double footX = pos.x + (-dirZ * lateralOffset);
            double footZ = pos.z + (dirX * lateralOffset);

            // The particle reads the walking direction from its velocity to rotate the print
            for (int i = 0; i < trailType.getParticleCount(); i++) {
                player.level().addParticle(particleType, footX, pos.y + TwilightConfig.TRAIL_FOOTPRINT_OFFSET_Y.get(),
                        footZ, dirX, 0, dirZ);
            }
        } else {
            // Measured standing, so crouching or swimming doesn't move the trail
            double scale = trailType.scalesWithHeight()
                    ? player.getEyeHeight(Pose.STANDING) / STANDING_EYE_HEIGHT
                    : 1.0;
            double spread = TwilightConfig.TRAIL_SPREAD_HORIZONTAL.get() * scale;
            for (int i = 0; i < trailType.getParticleCount(); i++) {
                double offsetX = (RANDOM.nextDouble() - 0.5) * spread;
                double offsetZ = (RANDOM.nextDouble() - 0.5) * spread;
                double randomY = RANDOM.nextDouble() * TwilightConfig.TRAIL_SPREAD_VERTICAL.get();

                player.level().addParticle(
                        particleType,
                        pos.x + offsetX,
                        pos.y + (offsetY + randomY) * scale,
                        pos.z + offsetZ,
                        0, 0, 0);
            }
        }
    }
}
