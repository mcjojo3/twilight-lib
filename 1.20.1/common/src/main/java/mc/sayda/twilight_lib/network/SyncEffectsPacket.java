package mc.sayda.twilight_lib.network;

import com.mojang.logging.LogUtils;
import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.config.TwilightConfig;
import mc.sayda.twilight_lib.cosmetics.SpawnEffectHandler;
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
import java.util.stream.Collectors;

public class SyncEffectsPacket {
    public static final ResourceLocation ID = new ResourceLocation(TwilightLib.MODID, "sync_effects");

    private static final UUID SENTINEL_UUID = new UUID(0, 0);
    private static final Logger LOGGER = LogUtils.getLogger();

    private final UUID playerId;
    private final Set<String> effects;
    private final boolean spawnEffect;

    public SyncEffectsPacket(UUID playerId, Set<String> effects, boolean spawnEffect) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.effects = effects != null ? effects : Collections.emptySet();
        this.spawnEffect = spawnEffect;
    }

    public SyncEffectsPacket(UUID playerId, Set<String> effects) {
        this(playerId, effects, false);
    }

    public SyncEffectsPacket(FriendlyByteBuf buf) {
        UUID id;
        try {
            id = buf.readUUID();
        } catch (Exception e) {
            LOGGER.warn("How did I?! Uuuughh! Failed to decode UUID in SyncEffectsPacket: {}", e.getMessage());
            id = SENTINEL_UUID;
        }
        this.playerId = id;
        int maxColl = TwilightConfig.NETWORK_MAX_COLLECTION_SIZE.get();
        int maxStr = TwilightConfig.NETWORK_MAX_STRING_LENGTH.get();
        this.effects = buf.readCollection(s -> new HashSet<>(Math.min(s, maxColl)), b -> b.readUtf(maxStr));
        this.spawnEffect = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.playerId);
        int maxStr = TwilightConfig.NETWORK_MAX_STRING_LENGTH.get();
        Set<String> safeEffects = this.effects.stream()
                .filter(s -> s != null && s.length() <= maxStr)
                .collect(Collectors.toSet());
        buf.writeCollection(safeEffects, FriendlyByteBuf::writeUtf);
        buf.writeBoolean(this.spawnEffect);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        contextSupplier.get().queue(() -> EnvExecutor.runInEnv(Env.CLIENT, () -> () -> ClientHandler.apply(this)));
    }

    @Environment(EnvType.CLIENT)
    private static final class ClientHandler {
        static void apply(SyncEffectsPacket pkt) {
            try {
                if (pkt.playerId.equals(SENTINEL_UUID)) {
                    LOGGER.warn("How did I?! Uuuughh! Received malformed sync_effects packet with invalid UUID");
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

                var data = DataUtils.getEffectsData(player);
                if (data == null) {
                    LOGGER.error("How did I?! Uuuughh! Failed to get effects data for player {}", pkt.playerId);
                    return;
                }

                data.syncEquippedFromPacket(pkt.effects);
                if (pkt.spawnEffect) {
                    SpawnEffectHandler.scheduleSpawnEffect(player.getUUID());
                }
                LOGGER.debug("Want to see something neat? Synced {} active effects for {}", pkt.effects.size(),
                        player.getName().getString());
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to sync effects for player {}", pkt.playerId, e);
            }
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Set<String> getEffects() {
        return effects;
    }

    public boolean isSpawnEffect() {
        return spawnEffect;
    }
}
