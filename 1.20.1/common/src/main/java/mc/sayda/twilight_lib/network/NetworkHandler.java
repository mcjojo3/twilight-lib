package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import dev.architectury.utils.GameInstance;
import io.netty.buffer.Unpooled;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IMorph;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.slf4j.Logger;

import java.util.Optional;
import java.util.function.Consumer;

public class NetworkHandler {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static void register() {
        EnvExecutor.runInEnv(Env.CLIENT, () -> () -> {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncMorphPacket.ID,
                    (buf, context) -> new SyncMorphPacket(buf).handle(() -> context));
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncAddonsPacket.ID,
                    (buf, context) -> new SyncAddonsPacket(buf).handle(() -> context));
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncTrailsPacket.ID,
                    (buf, context) -> new SyncTrailsPacket(buf).handle(() -> context));
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncEffectsPacket.ID,
                    (buf, context) -> new SyncEffectsPacket(buf).handle(() -> context));
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, SyncModelVariantPacket.ID,
                    (buf, context) -> new SyncModelVariantPacket(buf).handle(() -> context));
        });

        LOGGER.info("What's your name? Network payloads registered.");
    }

    private static void send(ServerPlayer player, ResourceLocation id, Consumer<FriendlyByteBuf> encoder) {
        try {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            encoder.accept(buf);
            NetworkManager.sendToPlayer(player, id, buf);
        } catch (Exception e) {
            LOGGER.warn("How did I?! Uuuughh! Failed to send {} to {}", id, player.getGameProfile().getName(), e);
        }
    }

    private static void sendToAll(ResourceLocation id, Consumer<FriendlyByteBuf> encoder) {
        MinecraftServer server = GameInstance.getServer();
        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                send(player, id, encoder);
            }
        }
    }

    public static void sendMorphToAll(SyncMorphPacket pkt) {
        sendToAll(SyncMorphPacket.ID, pkt::encode);
    }

    public static void sendToPlayer(Player player, SyncMorphPacket pkt) {
        if (player instanceof ServerPlayer sp) {
            send(sp, SyncMorphPacket.ID, pkt::encode);
        }
    }

    public static void sendAllMorphsToPlayer(Player recipient) {
        if (recipient.level() == null)
            return;
        for (Player p : recipient.level().players()) {
            IMorph morph = DataUtils.getMorphData(p);
            if (morph != null) {
                morph.getEntityType().ifPresent(rl -> sendToPlayer(recipient,
                        SyncMorphPacket.of(p.getUUID(), Optional.of(rl), morph.isNametagHidden(), morph.getTint())));
            }
        }
    }

    public static void sendAddonsToAll(SyncAddonsPacket pkt) {
        sendToAll(SyncAddonsPacket.ID, pkt::encode);
    }

    public static void sendAddonsToPlayer(Player player, SyncAddonsPacket pkt) {
        if (player instanceof ServerPlayer sp) {
            send(sp, SyncAddonsPacket.ID, pkt::encode);
        }
    }

    public static void sendAllAddonsToPlayer(Player recipient) {
        if (recipient.level() == null)
            return;
        for (Player p : recipient.level().players()) {
            var addons = DataUtils.getAddonsData(p);
            if (addons != null && !addons.getActiveAddons().isEmpty()) {
                sendAddonsToPlayer(recipient,
                        new SyncAddonsPacket(p.getUUID(), addons.getActiveAddons(), addons.getExternalGrants(), addons.getAllAddonTints()));
            }
        }
    }

    public static void sendTrailsToAll(SyncTrailsPacket pkt) {
        sendToAll(SyncTrailsPacket.ID, pkt::encode);
    }

    public static void sendTrailsToPlayer(Player player, SyncTrailsPacket pkt) {
        if (player instanceof ServerPlayer sp) {
            send(sp, SyncTrailsPacket.ID, pkt::encode);
        }
    }

    public static void sendAllTrailsToPlayer(Player recipient) {
        if (recipient.level() == null)
            return;
        for (Player p : recipient.level().players()) {
            var trails = DataUtils.getTrailsData(p);
            if (trails != null && !trails.getActiveTrails().isEmpty()) {
                sendTrailsToPlayer(recipient, new SyncTrailsPacket(p.getUUID(), trails.getActiveTrails()));
            }
        }
    }

    public static void sendEffectsToAll(SyncEffectsPacket pkt) {
        sendToAll(SyncEffectsPacket.ID, pkt::encode);
    }

    public static void sendEffectsToPlayer(Player player, SyncEffectsPacket pkt) {
        if (player instanceof ServerPlayer sp) {
            send(sp, SyncEffectsPacket.ID, pkt::encode);
        }
    }

    public static void sendAllEffectsToPlayer(Player recipient) {
        if (recipient.level() == null)
            return;
        for (Player p : recipient.level().players()) {
            var effects = DataUtils.getEffectsData(p);
            if (effects != null && !effects.getActiveEffects().isEmpty()) {
                sendEffectsToPlayer(recipient, new SyncEffectsPacket(p.getUUID(), effects.getActiveEffects(), false));
            }
        }
    }

    public static void sendModelVariantToAll(SyncModelVariantPacket pkt) {
        sendToAll(SyncModelVariantPacket.ID, pkt::encode);
    }

    public static void sendModelVariantToPlayer(Player player, SyncModelVariantPacket pkt) {
        if (player instanceof ServerPlayer sp) {
            send(sp, SyncModelVariantPacket.ID, pkt::encode);
        }
    }

    public static void sendAllModelVariantsToPlayer(Player recipient) {
        if (recipient.level() == null)
            return;
        for (Player p : recipient.level().players()) {
            var mv = DataUtils.getModelVariantData(p);
            if (mv != null) {
                sendModelVariantToPlayer(recipient, SyncModelVariantPacket.of(p.getUUID(), mv));
            }
        }
    }
}
