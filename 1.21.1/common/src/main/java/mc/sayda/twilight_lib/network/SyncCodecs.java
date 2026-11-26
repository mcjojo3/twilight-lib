package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import io.netty.buffer.ByteBuf;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** Shared codecs for the sync packets. Collections are capped by network_max_collection_size when sending. */
@SuppressWarnings("null")
final class SyncCodecs {
    private static final Logger LOGGER = LogUtils.getLogger();

    // Top of the config range. Receiving uses this so a server with a higher cap than the client still works
    private static final int RECEIVE_LIMIT = 2048;
    private static final int DEFAULT_SEND_LIMIT = 128;
    private static final AtomicBoolean WARNED = new AtomicBoolean(false);

    /** Decoded in place of a player UUID that couldn't be read. Handlers drop packets carrying it. */
    static final UUID MALFORMED_ID = new UUID(0, 0);

    static final StreamCodec<ByteBuf, UUID> PLAYER_ID = new StreamCodec<>() {
        @Override
        public UUID decode(ByteBuf buf) {
            try {
                return new UUID(buf.readLong(), buf.readLong());
            } catch (Exception e) {
                LOGGER.warn("How did I?! Uuuughh! Failed to decode a player UUID: {}", e.getMessage());
                return MALFORMED_ID;
            }
        }

        @Override
        public void encode(ByteBuf buf, UUID uuid) {
            buf.writeLong(uuid.getMostSignificantBits());
            buf.writeLong(uuid.getLeastSignificantBits());
        }
    };

    static final StreamCodec<ByteBuf, Set<String>> STRING_SET = new StreamCodec<>() {
        @Override
        public Set<String> decode(ByteBuf buf) {
            int count = ByteBufCodecs.readCount(buf, RECEIVE_LIMIT);
            Set<String> set = new HashSet<>(Math.min(count, 256));
            for (int i = 0; i < count; i++) {
                set.add(ByteBufCodecs.STRING_UTF8.decode(buf));
            }
            return set;
        }

        @Override
        public void encode(ByteBuf buf, Set<String> set) {
            List<String> items = new ArrayList<>(set);
            int count = capped(items.size());
            ByteBufCodecs.writeCount(buf, count, RECEIVE_LIMIT);
            for (int i = 0; i < count; i++) {
                ByteBufCodecs.STRING_UTF8.encode(buf, items.get(i));
            }
        }
    };

    static final StreamCodec<ByteBuf, Map<String, Integer>> STRING_INT_MAP = new StreamCodec<>() {
        @Override
        public Map<String, Integer> decode(ByteBuf buf) {
            int count = ByteBufCodecs.readCount(buf, RECEIVE_LIMIT);
            Map<String, Integer> map = new HashMap<>(Math.min(count, 256));
            for (int i = 0; i < count; i++) {
                String key = ByteBufCodecs.STRING_UTF8.decode(buf);
                map.put(key, ByteBufCodecs.VAR_INT.decode(buf));
            }
            return map;
        }

        @Override
        public void encode(ByteBuf buf, Map<String, Integer> map) {
            List<Map.Entry<String, Integer>> items = new ArrayList<>(map.entrySet());
            int count = capped(items.size());
            ByteBufCodecs.writeCount(buf, count, RECEIVE_LIMIT);
            for (int i = 0; i < count; i++) {
                ByteBufCodecs.STRING_UTF8.encode(buf, items.get(i).getKey());
                ByteBufCodecs.VAR_INT.encode(buf, items.get(i).getValue());
            }
        }
    };

    /** How many of size entries get sent. Extra entries are dropped instead of kicking the receiver. */
    private static int capped(int size) {
        int limit = DEFAULT_SEND_LIMIT;
        try {
            limit = Math.max(1, Math.min(TwilightConfig.NETWORK_MAX_COLLECTION_SIZE.get(), RECEIVE_LIMIT));
        } catch (Exception e) {
            // Config not loaded yet
        }
        if (size > limit && WARNED.compareAndSet(false, true)) {
            LOGGER.warn("Or, what. A sync packet had {} entries but only {} are sent. Raise network_max_collection_size to send more",
                    size, limit);
        }
        return Math.min(size, limit);
    }

    private SyncCodecs() {
    }
}
