package mc.sayda.twilight_lib.fabric;

import mc.sayda.twilight_lib.client.TwilightLibClient;
import mc.sayda.twilight_lib.network.SyncAddonsPacket;
import mc.sayda.twilight_lib.network.SyncEffectsPacket;
import mc.sayda.twilight_lib.network.SyncModelVariantPacket;
import mc.sayda.twilight_lib.network.SyncMorphPacket;
import mc.sayda.twilight_lib.network.SyncTrailsPacket;
import mc.sayda.twilight_lib.particle.BronzeHeartParticle;
import mc.sayda.twilight_lib.particle.GoldHeartParticle;
import mc.sayda.twilight_lib.particle.ModParticles;
import mc.sayda.twilight_lib.particle.PlatinumHeartParticle;
import mc.sayda.twilight_lib.particle.RatvenomParticle;
import mc.sayda.twilight_lib.particle.SilentHoneyParticle;
import mc.sayda.twilight_lib.particle.SilverHeartParticle;
import mc.sayda.twilight_lib.particle.WolfPrintParticle;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;

public class TwilightLibFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TwilightLibClient.init();

        ClientPlayNetworking.registerGlobalReceiver(SyncMorphPacket.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> SyncMorphPacket.clientApply(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SyncAddonsPacket.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> SyncAddonsPacket.clientApply(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SyncTrailsPacket.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> SyncTrailsPacket.clientApply(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SyncEffectsPacket.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> SyncEffectsPacket.clientApply(payload)));
        ClientPlayNetworking.registerGlobalReceiver(SyncModelVariantPacket.TYPE,
                (payload, ctx) -> ctx.client().execute(() -> SyncModelVariantPacket.clientApply(payload)));

        // Particle providers also go through Fabric directly rather than Architectury
        ParticleFactoryRegistry particles = ParticleFactoryRegistry.getInstance();
        particles.register(ModParticles.BRONZE_HEART.get(), BronzeHeartParticle.Provider::new);
        particles.register(ModParticles.SILVER_HEART.get(), SilverHeartParticle.Provider::new);
        particles.register(ModParticles.GOLD_HEART.get(), GoldHeartParticle.Provider::new);
        particles.register(ModParticles.PLATINUM_HEART.get(), PlatinumHeartParticle.Provider::new);
        particles.register(ModParticles.RATVENOM.get(), RatvenomParticle.Provider::new);
        particles.register(ModParticles.SILENT_HONEY.get(), SilentHoneyParticle.Provider::new);
        particles.register(ModParticles.WOLF_PRINT.get(), WolfPrintParticle.Provider::new);
    }
}
