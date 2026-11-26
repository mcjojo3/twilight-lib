package mc.sayda.twilight_lib.client;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Model variants synced from the server, read by PlayerInfoMixin. Cleared when
 * leaving a world.
 *
 * @author SaydaGames (mc_jojo3)
 */
public class ClientModelVariantCache {
    private static final Logger LOGGER = LogUtils.getLogger();

    // Concurrent because packets and rendering run on different threads
    private static final Map<UUID, ResourceLocation> MODEL_VARIANTS = new ConcurrentHashMap<>();

    public static void init() {
    }

    /** Stores a player's model variant when the sync packet arrives. */
    public static void setModelVariant(UUID playerUUID, ResourceLocation modelVariant) {
        if (modelVariant == null) {
            MODEL_VARIANTS.remove(playerUUID);
            LOGGER.debug("Want to see something neat? Cleared model variant for player {}", playerUUID);
        } else {
            MODEL_VARIANTS.put(playerUUID, modelVariant);
            LOGGER.debug("Want to see something neat? Cached model variant {} for player {}", modelVariant, playerUUID);
        }
    }

    /** A player's model variant, or null if not cached. */
    public static ResourceLocation getModelVariant(UUID playerUUID) {
        return MODEL_VARIANTS.get(playerUUID);
    }

    /** Removes a player's entry, e.g. when they disconnect. */
    public static void removePlayer(UUID playerUUID) {
        MODEL_VARIANTS.remove(playerUUID);
        LOGGER.debug("Goodbye, my new friend! Removed model variant cache for player {}", playerUUID);
    }

    /** Clears the cache when leaving a world or server. */
    public static void clear() {
        int size = MODEL_VARIANTS.size();
        MODEL_VARIANTS.clear();
        LOGGER.debug("Goodbye, my new friend! Cleared {} model variants from cache", size);
    }

    public static int getCacheSize() {
        return MODEL_VARIANTS.size();
    }
}
