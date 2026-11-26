package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncAddonsPacket {
    public static final ResourceLocation ID = new ResourceLocation(TwilightLib.MODID, "sync_addons");

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final UUID SENTINEL_UUID = new UUID(0, 0);

    private final UUID playerId;
    private final Set<String> addons;
    private final Set<String> externalGrants;
    private final Map<String, Integer> tints;

    public SyncAddonsPacket(UUID playerId, Set<String> addons, Set<String> externalGrants, Map<String, Integer> tints) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.addons = addons != null ? addons : Collections.emptySet();
        this.externalGrants = externalGrants != null ? externalGrants : Collections.emptySet();
        this.tints = tints != null ? tints : Collections.emptyMap();
    }

    public SyncAddonsPacket(FriendlyByteBuf buf) {
        UUID id;
        try {
            id = buf.readUUID();
        } catch (Exception e) {
            LOGGER.warn("How did I?! Uuuughh! Failed to decode UUID in SyncAddonsPacket: {}", e.getMessage());
            id = SENTINEL_UUID;
        }
        this.playerId = id;
        int maxColl = TwilightConfig.NETWORK_MAX_COLLECTION_SIZE.get();
        int maxStr = TwilightConfig.NETWORK_MAX_STRING_LENGTH.get();

        this.addons = buf.readCollection(s -> new HashSet<>(Math.min(s, maxColl)), b -> b.readUtf(maxStr));
        this.externalGrants = buf.readCollection(s -> new HashSet<>(Math.min(s, maxColl)), b -> b.readUtf(maxStr));

        // Entries past the cap still have to be read off the buffer
        int rawTintSize = buf.readVarInt();
        int tintSize = Math.min(rawTintSize, maxColl);
        this.tints = new HashMap<>();
        for (int i = 0; i < tintSize; i++) {
            this.tints.put(buf.readUtf(maxStr), buf.readInt());
        }
        for (int i = tintSize; i < rawTintSize; i++) {
            buf.readUtf(maxStr);
            buf.readInt();
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.playerId);
        buf.writeCollection(this.addons, (b, s) -> b.writeUtf(s != null ? s : ""));
        buf.writeCollection(this.externalGrants, (b, s) -> b.writeUtf(s != null ? s : ""));
        buf.writeVarInt(this.tints.size());
        this.tints.forEach((k, v) -> {
            buf.writeUtf(k != null ? k : "unknown");
            buf.writeInt(v != null ? v : 0xFFFFFF);
        });
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(this)));
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncAddonsPacket pkt) {
            try {
                if (pkt.playerId.equals(SENTINEL_UUID)) {
                    LOGGER.warn("How did I?! Uuuughh! Received malformed SyncAddonsPacket with invalid UUID");
                    return;
                }

                Minecraft minecraft = Minecraft.getInstance();
                Player player = null;
                if (minecraft.player != null && minecraft.player.getUUID().equals(pkt.playerId)) {
                    player = minecraft.player;
                } else if (minecraft.level != null) {
                    player = minecraft.level.getPlayerByUUID(pkt.playerId);
                }

                if (player == null) {
                    LOGGER.debug("Yeah? Well... Player {} isn't loaded here yet, skipped until they come into view", pkt.playerId);
                    return;
                }

                var data = DataUtils.getAddonsData(player);
                if (data == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get addons data for player {}", pkt.playerId);
                    return;
                }

                data.syncEquippedFromPacket(pkt.addons);
                data.syncExternalGrantsFromPacket(pkt.externalGrants);
                data.syncTintsFromPacket(pkt.tints);

                LOGGER.debug("Want to see something neat? Synced {} active addons for {}", pkt.addons.size(),
                        player.getName().getString());
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync addons for player {}", pkt.playerId, e);
            }
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Set<String> getAddons() {
        return addons;
    }

    public Map<String, Integer> getTints() {
        return tints;
    }
}
