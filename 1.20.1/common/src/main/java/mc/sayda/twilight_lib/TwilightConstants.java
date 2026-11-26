package mc.sayda.twilight_lib;

import java.util.UUID;

/**
 * Shared constants, grouped by feature.
 *
 * @author SaydaGames (mc_jojo3)
 */
public class TwilightConstants {

    /** NBT keys for saved cosmetic data. Prefixed so they don't clash with other mods. */
    public static final String NBT_MORPH = "TwilightLibMorph";
    public static final String NBT_ADDONS = "TwilightLibAddons";
    public static final String NBT_TRAILS = "TwilightLibTrails";
    public static final String NBT_EFFECTS = "TwilightLibEffects";
    public static final String NBT_MODEL_VARIANT = "TwilightLibModelVariant";
    public static final UUID MORPH_STEP_HEIGHT_MODIFIER_UUID = UUID.fromString("d8c9e2c7-ac2b-4c2b-ac2b-2b3c4d5e6f7a");

    /** Tail and addon animation values. */
    public static final class Animation {
        /** Base tail swing speed, in radians per tick. */
        public static final float TAIL_SWING_BASE = 0.053F;

        /** How far the tail swings from center, in radians. */
        public static final float TAIL_SWING_AMPLITUDE = 0.3F;

        /** Phase offset between segments of a multi-segment tail. */
        public static final float TAIL_WAVE_MODIFIER = 0.04F;
    }

    /** Default player height in blocks, used to scale morphs. */
    public static final float PLAYER_DEFAULT_HEIGHT = 1.8f;

    /** Spawn effect particle settings. */
    public static final class SpawnEffect {
        public static final int PARTICLE_COUNT = 50;
        public static final int SOUL_PARTICLE_COUNT = 20;

        /** Radius and height of the effect, in blocks. */
        public static final double MAX_RADIUS = 2.0;
        public static final double MAX_HEIGHT = 3.0;

        /** Initial burst velocity, in blocks per tick. */
        public static final double PARTICLE_VELOCITY_HORIZONTAL = 0.2;
        public static final double PARTICLE_VELOCITY_VERTICAL = 0.1;

        public static final double CENTER_SPAWN_RADIUS = 0.5;
    }

    /** Trail particle settings. */
    public static final class Trail {
        /** Minimum horizontal speed (blocks per tick) for trails, so they don't pile up while idle. */
        public static final double MIN_HORIZONTAL_SPEED = 0.01;

        /** Spawn slightly above the feet so particles don't clip into the ground. */
        public static final double FEET_OFFSET_Y = 0.1;

        public static final double PARTICLE_SPREAD_HORIZONTAL = 0.4;
        public static final double PARTICLE_SPREAD_VERTICAL = 0.3;
    }

    /** Limits for fetching supporter data. The config can override them. */
    public static final class Supporter {
        /** Used if the primary URL fails. */
        public static final String DEFAULT_BACKUP_URL = "https://raw.githubusercontent.com/mcjojo3/twilight-database/main/supporters.json";

        public static final int DEFAULT_MAX_JSON_SIZE_MB = 10;
        public static final int DEFAULT_CACHE_DURATION_MINUTES = 60;
        public static final int DEFAULT_CONNECT_TIMEOUT_MS = 5000;
        public static final int DEFAULT_READ_TIMEOUT_MS = 5000;
        public static final int DEFAULT_MAX_SUPPORTERS = 100000;
        public static final int DEFAULT_MAX_RETRIES = 3;
        public static final int DEFAULT_RETRY_DELAY_MS = 2000;
    }

    /** Ambient particle settings. These run every tick, so keep counts low. */
    public static final class AmbientEffect {
        public static final double PARTICLE_HEIGHT_ABOVE_GROUND = 0.05;

        /** Upward velocities are in blocks per tick. */
        public static final double FLAME_UPWARD_VELOCITY = 0.02;
        public static final double SMALL_FLAME_UPWARD_VELOCITY = 0.01;

        /** Chance (0-1) of a small flame instead of a regular one. */
        public static final double SMALL_FLAME_SPAWN_PROBABILITY = 0.3;

        public static final double SNOWFLAKE_UPWARD_VELOCITY = 0.01;
        public static final double WHITE_ASH_UPWARD_VELOCITY = 0.02;

        /** Chance (0-1) of white ash instead of a snowflake. */
        public static final double WHITE_ASH_SPAWN_PROBABILITY = 0.4;
    }

    /** Built-in addon variant names. */
    public static final class Addon {
        /** Kitsune colors shared by the ears, tails and legs, in registration order. */
        public static final String[] KITSUNE_COLORS = {
                "white", "black", "blue", "yellow", "orange", "purple", "red", "gray"
        };
    }
}
