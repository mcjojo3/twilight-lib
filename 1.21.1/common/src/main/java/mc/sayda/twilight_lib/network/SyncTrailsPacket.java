package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import io.netty.buffer.ByteBuf;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record SyncTrailsPacket(UUID playerId, Set<String> trails) implements CustomPacketPayload {
    public SyncTrailsPacket {
        Objects.requireNonNull(playerId, "playerId");
        trails = trails != null ? trails : Collections.emptySet();
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final CustomPacketPayload.Type<SyncTrailsPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "sync_trails"));

    public static final StreamCodec<ByteBuf, SyncTrailsPacket> STREAM_CODEC = StreamCodec.composite(
            SyncCodecs.PLAYER_ID,
            SyncTrailsPacket::playerId,
            SyncCodecs.STRING_SET,
            SyncTrailsPacket::trails,
            SyncTrailsPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncTrailsPacket msg, NetworkManager.PacketContext context) {
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(msg)));
    }

    @Environment(EnvType.CLIENT)
    public static void clientApply(SyncTrailsPacket msg) {
        ClientHandler.apply(msg);
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncTrailsPacket msg) {
            try {
                if (msg.playerId().equals(SyncCodecs.MALFORMED_ID)) {
                    LOGGER.error("How did I?! Uuuughh! Received malformed SyncTrailsPacket with invalid UUID");
                    return;
                }

                Player entity = null;
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null && minecraft.player.getUUID().equals(msg.playerId())) {
                    entity = minecraft.player;
                } else if (minecraft.level != null) {
                    entity = minecraft.level.getPlayerByUUID(msg.playerId());
                }
                if (entity == null) {
                    LOGGER.debug("Yeah? Well... Player {} isn't loaded here yet, skipped until they come into view", msg.playerId());
                    return;
                }

                var trails = DataUtils.getTrailsData(entity);
                if (trails == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get trails data for player {}", msg.playerId());
                    return;
                }

                trails.syncEquippedFromPacket(msg.trails());
                LOGGER.debug("Want to see something neat? Synced {} active trails for {}", msg.trails().size(),
                        entity.getName().getString());
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync trails for player {}", msg.playerId(), e);
            }
        }
    }
}
