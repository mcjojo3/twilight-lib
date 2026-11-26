package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import io.netty.buffer.ByteBuf;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.api.model_variant.IModelVariantRegistry;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IModelVariant;
import mc.sayda.twilight_lib.client.ClientModelVariantCache;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.Objects;
import java.util.UUID;

/** Syncs a player's model variant to clients. Sent on login, respawn and whenever it changes. */
public record SyncModelVariantPacket(UUID playerId, ResourceLocation modelVariant, boolean hasCustomVariant)
        implements CustomPacketPayload {
    private static final ResourceLocation DEFAULT_VARIANT = ResourceLocation.fromNamespaceAndPath("twilight_lib", "steve");

    public SyncModelVariantPacket {
        Objects.requireNonNull(playerId, "playerId");
        if (modelVariant == null) {
            modelVariant = DEFAULT_VARIANT;
        }
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final CustomPacketPayload.Type<SyncModelVariantPacket> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "sync_model_variant"));

    public static final StreamCodec<ByteBuf, SyncModelVariantPacket> STREAM_CODEC = StreamCodec.composite(
            SyncCodecs.PLAYER_ID,
            SyncModelVariantPacket::playerId,
            ResourceLocation.STREAM_CODEC,
            SyncModelVariantPacket::modelVariant,
            ByteBufCodecs.BOOL,
            SyncModelVariantPacket::hasCustomVariant,
            SyncModelVariantPacket::new);

    public static SyncModelVariantPacket of(UUID id, IModelVariant modelVariant) {
        return new SyncModelVariantPacket(
                id,
                modelVariant.getVariant().map(mc.sayda.twilight_lib.api.model_variant.IModelVariant::getId)
                        .orElse(DEFAULT_VARIANT),
                modelVariant.hasCustomVariant());
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncModelVariantPacket msg, NetworkManager.PacketContext context) {
        context.queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(msg)));
    }

    @Environment(EnvType.CLIENT)
    public static void clientApply(SyncModelVariantPacket msg) {
        ClientHandler.apply(msg);
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncModelVariantPacket msg) {
            try {
                if (msg.playerId().equals(SyncCodecs.MALFORMED_ID)) {
                    LOGGER.warn("How did I?! Uuuughh! Received malformed model variant packet with invalid UUID");
                    return;
                }

                ResourceLocation validatedVariant = msg.modelVariant();
                if (IModelVariantRegistry.getInstance().get(validatedVariant).isEmpty()) {
                    LOGGER.warn("Or, what. Rejected invalid model variant from network: '{}'", validatedVariant);
                    validatedVariant = DEFAULT_VARIANT;
                }

                // Cached even when the player isn't loaded yet, so it applies once they are
                ClientModelVariantCache.setModelVariant(msg.playerId(),
                        msg.hasCustomVariant() ? validatedVariant : null);

                Player entity = null;
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null && minecraft.player.getUUID().equals(msg.playerId())) {
                    entity = minecraft.player;
                } else if (minecraft.level != null) {
                    entity = minecraft.level.getPlayerByUUID(msg.playerId());
                }
                if (entity == null) {
                    LOGGER.debug("I wonder who's around. Player {} isn't loaded here yet, variant cached", msg.playerId());
                    return;
                }

                IModelVariant modelVariant = DataUtils.getModelVariantData(entity);
                if (modelVariant == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get model variant data for player {}", msg.playerId());
                    return;
                }

                if (!msg.hasCustomVariant()) {
                    modelVariant.clearCustomVariant();
                } else {
                    modelVariant.setVariant(IModelVariantRegistry.getInstance().get(validatedVariant));
                }
                LOGGER.debug("Want to see something neat? Synced model variant {} for {}", validatedVariant,
                        entity.getName().getString());
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync model variant for player {}", msg.playerId(), e);
            }
        }
    }
}