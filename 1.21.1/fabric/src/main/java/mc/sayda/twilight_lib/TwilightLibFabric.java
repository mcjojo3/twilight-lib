package mc.sayda.twilight_lib;

import mc.sayda.twilight_lib.capabilities.FabricModAttachments;
import mc.sayda.twilight_lib.config.fabric.ConfigPlatformImpl;
import mc.sayda.twilight_lib.network.NetworkHandler;
import mc.sayda.twilight_lib.network.SyncAddonsPacket;
import mc.sayda.twilight_lib.network.SyncEffectsPacket;
import mc.sayda.twilight_lib.network.SyncModelVariantPacket;
import mc.sayda.twilight_lib.network.SyncMorphPacket;
import mc.sayda.twilight_lib.network.SyncTrailsPacket;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class TwilightLibFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricModAttachments.init();
        ConfigPlatformImpl.registerConfig();

        TwilightLib.init();

        // Packets go through Fabric directly, Architectury 13.0.8's receiver and sendToPlayer are broken on Fabric
        PayloadTypeRegistry.playS2C().register(SyncMorphPacket.TYPE, SyncMorphPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncAddonsPacket.TYPE, SyncAddonsPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncTrailsPacket.TYPE, SyncTrailsPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncEffectsPacket.TYPE, SyncEffectsPacket.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(SyncModelVariantPacket.TYPE, SyncModelVariantPacket.STREAM_CODEC);

        NetworkHandler.PLATFORM_SEND_TO_PLAYER = (player, pkt) -> ServerPlayNetworking.send(player, pkt);

        // Attributes are added in FabricPlayerAttributeMixin, start-tracking sync in ServerEntityMixin
        ServerPlayerEvents.AFTER_RESPAWN.register(
                (oldPlayer, newPlayer, alive) -> TwilightLib.onPlayerRespawn(newPlayer));
    }
}
