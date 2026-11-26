package mc.sayda.twilight_lib.cosmetics;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.concurrent.ThreadLocalRandom;

import dev.architectury.event.events.client.ClientTickEvent;

/** Client-side ambient particles that follow players around, like the flame ring at their feet. */
public class AmbientEffectHandler {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static int cachedParticlesPerTick = 10;

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(mc -> onClientTick());
    }

    private static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused())
            return;

        cachedParticlesPerTick = TwilightConfig.AMBIENT_PARTICLES_PER_TICK.get();

        for (AbstractClientPlayer player : mc.level.players()) {
            if (player.isInvisible())
                continue;

            var effects = DataUtils.getEffectsData(player);
            if (effects == null)
                continue;

            for (String effectId : effects.getActiveEffects()) {
                EffectType effectType = EffectType.fromId(effectId);
                if (effectType != null && effectType.getCategory() == EffectCategory.AMBIENT) {
                    renderAmbientEffect(player, effectId, mc.level);
                }
            }
        }
    }

    private static void renderAmbientEffect(AbstractClientPlayer player, String effectId, Level level) {
        switch (effectId) {
            case "ambient_flame" -> renderFlameCircle(player, level);
            case "ambient_frost" -> renderFrostCircle(player, level);
            default -> LOGGER.warn("Or, what. Unknown ambient effect: {}", effectId);
        }
    }

    /** Spawns a ring of particles around the player's feet, plus an optional random second particle. */
    private static void renderParticleCircle(AbstractClientPlayer player, Level level,
            ParticleOptions mainParticle, double mainVelocity,
            ParticleOptions secondaryParticle, double secondaryVelocity,
            double secondaryProbability) {
        Vec3 playerPos = player.position();
        double radius = TwilightConfig.AMBIENT_CIRCLE_RADIUS.get();
        double y = playerPos.y + TwilightConfig.AMBIENT_HEIGHT_OFFSET.get();

        for (int i = 0; i < cachedParticlesPerTick; i++) {
            double angle = ThreadLocalRandom.current().nextDouble() * 2 * Math.PI;
            double x = playerPos.x + Math.cos(angle) * radius;
            double z = playerPos.z + Math.sin(angle) * radius;

            level.addParticle(mainParticle, x, y, z, 0.0, mainVelocity, 0.0);

            if (secondaryParticle != null && ThreadLocalRandom.current().nextDouble() < secondaryProbability) {
                level.addParticle(secondaryParticle, x, y, z, 0.0, secondaryVelocity, 0.0);
            }
        }
    }

    private static void renderFlameCircle(AbstractClientPlayer player, Level level) {
        renderParticleCircle(player, level,
                ParticleTypes.FLAME, TwilightConfig.AMBIENT_FLAME_VELOCITY.get(),
                ParticleTypes.SMALL_FLAME, TwilightConfig.AMBIENT_SMALL_FLAME_VELOCITY.get(),
                TwilightConfig.AMBIENT_SMALL_FLAME_CHANCE.get());
    }

    private static void renderFrostCircle(AbstractClientPlayer player, Level level) {
        renderParticleCircle(player, level,
                ParticleTypes.SNOWFLAKE, TwilightConfig.AMBIENT_SNOW_VELOCITY.get(),
                ParticleTypes.WHITE_ASH, TwilightConfig.AMBIENT_ASH_VELOCITY.get(),
                TwilightConfig.AMBIENT_ASH_CHANCE.get());
    }
}
