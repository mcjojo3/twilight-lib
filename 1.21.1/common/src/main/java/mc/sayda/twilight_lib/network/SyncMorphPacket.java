package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import io.netty.buffer.ByteBuf;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IMorph;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record SyncMorphPacket(UUID playerId, Optional<ResourceLocation> entity, boolean hideNametag, int tint)
        implements CustomPacketPayload {
    public SyncMorphPacket {
        Objects.requireNonNull(playerId, "playerId");
        entity = entity != null ? entity : Optional.empty();
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final CustomPacketPayload.Type<SyncMorphPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "sync_morph"));

    public static final StreamCodec<ByteBuf, SyncMorphPacket> STREAM_CODEC = StreamCodec.composite(
            SyncCodecs.PLAYER_ID,
            SyncMorphPacket::playerId,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC),
            SyncMorphPacket::entity,
            ByteBufCodecs.BOOL,
            SyncMorphPacket::hideNametag,
            ByteBufCodecs.VAR_INT,
            SyncMorphPacket::tint,
            SyncMorphPacket::new);

    public static SyncMorphPacket of(UUID id, ResourceLocation rlOrNull) {
        return new SyncMorphPacket(id, Optional.ofNullable(rlOrNull), false, 0xFFFFFF);
    }

    public static SyncMorphPacket of(UUID id, Optional<ResourceLocation> entity) {
        return new SyncMorphPacket(id, entity, false, 0xFFFFFF);
    }

    public static SyncMorphPacket of(UUID id, Optional<ResourceLocation> entity, boolean hideNametag) {
        return new SyncMorphPacket(id, entity, hideNametag, 0xFFFFFF);
    }

    public static SyncMorphPacket of(UUID id, Optional<ResourceLocation> entity, boolean hideNametag, int tint) {
        return new SyncMorphPacket(id, entity, hideNametag, tint);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncMorphPacket msg, NetworkManager.PacketContext context) {
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(msg)));
    }

    @Environment(EnvType.CLIENT)
    public static void clientApply(SyncMorphPacket msg) {
        ClientHandler.apply(msg);
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncMorphPacket msg) {
            try {
                if (msg.playerId().equals(SyncCodecs.MALFORMED_ID)) {
                    LOGGER.warn("How did I?! Uuuughh! Received malformed morph packet with invalid UUID");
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

                IMorph morph = DataUtils.getMorphData(entity);
                if (morph == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get morph data for player {}", msg.playerId());
                    return;
                }

                Optional<ResourceLocation> validatedEntity = msg.entity();
                if (validatedEntity.isPresent() && !BuiltInRegistries.ENTITY_TYPE.containsKey(validatedEntity.get())) {
                    LOGGER.warn("Or, what. Rejected invalid morph entity from network: '{}'", validatedEntity.get());
                    validatedEntity = Optional.empty();
                }
                morph.setEntityType(validatedEntity);
                morph.setNametagHidden(msg.hideNametag());
                morph.setTint(msg.tint());
                entity.refreshDimensions();
                LOGGER.debug("Want to see something neat? Synced morph {} (hideNametag={}) for {}", msg.entity(),
                        msg.hideNametag(), entity.getName().getString());
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync morph for player {}", msg.playerId(), e);
            }
        }
    }
}
