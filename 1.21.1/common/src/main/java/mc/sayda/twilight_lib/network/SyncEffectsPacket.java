package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import io.netty.buffer.ByteBuf;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.cosmetics.SpawnEffectHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record SyncEffectsPacket(UUID playerId, Set<String> effects, boolean triggerSpawnEffect)
        implements CustomPacketPayload {
    public SyncEffectsPacket {
        Objects.requireNonNull(playerId, "playerId");
        effects = effects != null ? effects : Collections.emptySet();
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final CustomPacketPayload.Type<SyncEffectsPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "sync_effects"));

    public static final StreamCodec<ByteBuf, SyncEffectsPacket> STREAM_CODEC = StreamCodec.composite(
            SyncCodecs.PLAYER_ID,
            SyncEffectsPacket::playerId,
            SyncCodecs.STRING_SET,
            SyncEffectsPacket::effects,
            ByteBufCodecs.BOOL,
            SyncEffectsPacket::triggerSpawnEffect,
            SyncEffectsPacket::new);

    public SyncEffectsPacket(UUID playerId, Set<String> effects) {
        this(playerId, effects, false);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncEffectsPacket msg, NetworkManager.PacketContext context) {
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(msg)));
    }

    @Environment(EnvType.CLIENT)
    public static void clientApply(SyncEffectsPacket msg) {
        ClientHandler.apply(msg);
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncEffectsPacket msg) {
            try {
                if (msg.playerId().equals(SyncCodecs.MALFORMED_ID)) {
                    LOGGER.error("How did I?! Uuuughh! Received malformed SyncEffectsPacket with invalid UUID");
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

                var effects = DataUtils.getEffectsData(entity);
                if (effects == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get effects data for player {}", msg.playerId());
                    return;
                }

                effects.syncEquippedFromPacket(msg.effects());
                LOGGER.debug("Want to see something neat? Synced {} active effects for {}", msg.effects().size(),
                        entity.getName().getString());

                if (msg.triggerSpawnEffect() && !msg.effects().isEmpty()) {
                    LOGGER.debug("More sparkles, now! Scheduling spawn effect for player {}",
                            entity.getName().getString());
                    SpawnEffectHandler.scheduleSpawnEffect(msg.playerId());
                }
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync effects for player {}", msg.playerId(), e);
            }
        }
    }
}
