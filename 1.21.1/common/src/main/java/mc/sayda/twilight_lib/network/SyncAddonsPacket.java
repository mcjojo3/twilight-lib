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
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record SyncAddonsPacket(UUID playerId, Set<String> addons, Set<String> externalGrants, Map<String, Integer> tints)
        implements CustomPacketPayload {
    public SyncAddonsPacket {
        Objects.requireNonNull(playerId, "playerId");
        addons = addons != null ? addons : Collections.emptySet();
        externalGrants = externalGrants != null ? externalGrants : Collections.emptySet();
        tints = tints != null ? tints : Collections.emptyMap();
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final CustomPacketPayload.Type<SyncAddonsPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "sync_addons"));

    public static final StreamCodec<ByteBuf, SyncAddonsPacket> STREAM_CODEC = StreamCodec.composite(
            SyncCodecs.PLAYER_ID,
            SyncAddonsPacket::playerId,
            SyncCodecs.STRING_SET,
            SyncAddonsPacket::addons,
            SyncCodecs.STRING_SET,
            SyncAddonsPacket::externalGrants,
            SyncCodecs.STRING_INT_MAP,
            SyncAddonsPacket::tints,
            SyncAddonsPacket::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncAddonsPacket msg, NetworkManager.PacketContext context) {
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(msg)));
    }

    @Environment(EnvType.CLIENT)
    public static void clientApply(SyncAddonsPacket msg) {
        ClientHandler.apply(msg);
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncAddonsPacket msg) {
            try {
                if (msg.playerId().equals(SyncCodecs.MALFORMED_ID)) {
                    LOGGER.error("How did I?! Uuuughh! Received malformed SyncAddonsPacket with invalid UUID");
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

                var addons = DataUtils.getAddonsData(entity);
                if (addons == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get addons data for player {}", msg.playerId());
                    return;
                }

                addons.syncEquippedFromPacket(msg.addons());
                addons.syncExternalGrantsFromPacket(msg.externalGrants());
                addons.syncTintsFromPacket(msg.tints());

                LOGGER.debug("Want to see something neat? Synced {} active addons for {}", msg.addons().size(),
                        entity.getName().getString());
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync addons for player {}", msg.playerId(), e);
            }
        }
    }
}
