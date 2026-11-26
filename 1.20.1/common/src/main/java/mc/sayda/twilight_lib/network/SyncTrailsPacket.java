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
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncTrailsPacket {
    public static final ResourceLocation ID = new ResourceLocation(TwilightLib.MODID, "sync_trails");

    private static final UUID SENTINEL_UUID = new UUID(0, 0);
    private static final Logger LOGGER = LogUtils.getLogger();

    private final UUID playerId;
    private final Set<String> trails;

    public SyncTrailsPacket(UUID playerId, Set<String> trails) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.trails = trails != null ? trails : Collections.emptySet();
    }

    public SyncTrailsPacket(FriendlyByteBuf buf) {
        UUID id;
        try {
            id = buf.readUUID();
        } catch (Exception e) {
            LOGGER.warn("How did I?! Uuuughh! Failed to decode UUID in SyncTrailsPacket: {}", e.getMessage());
            id = SENTINEL_UUID;
        }
        this.playerId = id;
        int maxColl = TwilightConfig.NETWORK_MAX_COLLECTION_SIZE.get();
        int maxStr = TwilightConfig.NETWORK_MAX_STRING_LENGTH.get();
        this.trails = buf.readCollection(s -> new HashSet<>(Math.min(s, maxColl)), b -> b.readUtf(maxStr));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.playerId);
        buf.writeCollection(this.trails, (b, s) -> b.writeUtf(s != null ? s : ""));
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(this)));
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncTrailsPacket pkt) {
            try {
                if (pkt.playerId.equals(SENTINEL_UUID)) {
                    LOGGER.warn("How did I?! Uuuughh! Received malformed sync_trails packet with invalid UUID");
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

                var data = DataUtils.getTrailsData(player);
                if (data == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get trails data for player {}", pkt.playerId);
                    return;
                }

                data.syncEquippedFromPacket(pkt.trails);
                LOGGER.debug("Want to see something neat? Synced {} active trails for {}", pkt.trails.size(),
                        player.getName().getString());
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync trails for player {}", pkt.playerId, e);
            }
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Set<String> getTrails() {
        return trails;
    }
}
