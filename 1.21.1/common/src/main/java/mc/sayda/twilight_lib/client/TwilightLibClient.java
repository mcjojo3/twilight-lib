package mc.sayda.twilight_lib.client;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.platform.Platform;
import dev.architectury.registry.client.level.entity.EntityModelLayerRegistry;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import dev.architectury.registry.client.particle.ParticleProviderRegistry;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.addon.AddonInit;
import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.client.model.PlayerRigModel;
import mc.sayda.twilight_lib.client.model.addon.ChestArmorModel;
import mc.sayda.twilight_lib.client.model.addon.MermaidTailModel;
import mc.sayda.twilight_lib.client.model.addon.SirenModel;
import mc.sayda.twilight_lib.client.renderer.CustomFoxRenderer;
import mc.sayda.twilight_lib.client.renderer.MorphRenderHandler;
import mc.sayda.twilight_lib.cosmetics.AmbientEffectHandler;
import mc.sayda.twilight_lib.cosmetics.SpawnEffectHandler;
import mc.sayda.twilight_lib.cosmetics.TrailRenderer;
import mc.sayda.twilight_lib.entity.ModEntities;
import mc.sayda.twilight_lib.particle.BronzeHeartParticle;
import mc.sayda.twilight_lib.particle.GoldHeartParticle;
import mc.sayda.twilight_lib.particle.ModParticles;
import mc.sayda.twilight_lib.particle.PlatinumHeartParticle;
import mc.sayda.twilight_lib.particle.RatvenomParticle;
import mc.sayda.twilight_lib.particle.SilentHoneyParticle;
import mc.sayda.twilight_lib.particle.SilverHeartParticle;
import mc.sayda.twilight_lib.particle.WolfPrintParticle;
import net.minecraft.client.model.geom.ModelLayerLocation;

import java.util.HashSet;
import java.util.Set;

public class TwilightLibClient {

    public static void init() {
        TwilightLib.LOGGER.info("This is the precipice of a new reality! Client Initializing...");

        // NeoForge registers renderers, layers and particles through its own client events
        boolean isNeoForge = Platform.isModLoaded("neoforge");

        if (!isNeoForge) {
            EntityRendererRegistry.register(ModEntities.WHITE_FOX, CustomFoxRenderer::new);
            EntityRendererRegistry.register(ModEntities.BLACK_FOX, CustomFoxRenderer::new);
            EntityRendererRegistry.register(ModEntities.BLUE_FOX, CustomFoxRenderer::new);
            EntityRendererRegistry.register(ModEntities.YELLOW_FOX, CustomFoxRenderer::new);
            EntityRendererRegistry.register(ModEntities.ORANGE_FOX, CustomFoxRenderer::new);
            EntityRendererRegistry.register(ModEntities.PURPLE_FOX, CustomFoxRenderer::new);
            EntityRendererRegistry.register(ModEntities.RED_FOX, CustomFoxRenderer::new);
            EntityRendererRegistry.register(ModEntities.GRAY_FOX, CustomFoxRenderer::new);

            EntityModelLayerRegistry.register(PlayerRigModel.LAYER_LOCATION, PlayerRigModel::createBodyLayer);
            EntityModelLayerRegistry.register(ChestArmorModel.LAYER_LOCATION, ChestArmorModel::createBodyLayer);
            EntityModelLayerRegistry.register(MermaidTailModel.ARMOR_LAYER_LOCATION, MermaidTailModel::createArmorLayer);
            EntityModelLayerRegistry.register(SirenModel.ARMOR_LAYER_LOCATION, SirenModel::createArmorLayer);
        }

        AddonInit.registerAddons();

        if (!isNeoForge) {
            // Several addons can share a layer, register each one once
            Set<ModelLayerLocation> registeredLayers = new HashSet<>();
            AddonRegistry.getAllRegisteredAddons().forEach(addon -> {
                if (registeredLayers.add(addon.layerLocation())) {
                    EntityModelLayerRegistry.register(addon.layerLocation(), addon.layerDefinitionSupplier());
                }
            });

            ParticleProviderRegistry.register(ModParticles.BRONZE_HEART, BronzeHeartParticle.Provider::new);
            ParticleProviderRegistry.register(ModParticles.SILVER_HEART, SilverHeartParticle.Provider::new);
            ParticleProviderRegistry.register(ModParticles.GOLD_HEART, GoldHeartParticle.Provider::new);
            ParticleProviderRegistry.register(ModParticles.PLATINUM_HEART, PlatinumHeartParticle.Provider::new);
            ParticleProviderRegistry.register(ModParticles.RATVENOM, RatvenomParticle.Provider::new);
            ParticleProviderRegistry.register(ModParticles.SILENT_HONEY, SilentHoneyParticle.Provider::new);
            ParticleProviderRegistry.register(ModParticles.WOLF_PRINT, WolfPrintParticle.Provider::new);
        }

        TrailRenderer.init();
        SpawnEffectHandler.init();
        AmbientEffectHandler.init();
        MorphRenderHandler.init();
        ClientModelVariantCache.init();

        ClientTickEvent.CLIENT_POST.register(MorphRenderHandler::onClientTick);

        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> {
            MorphRenderHandler.onClientDisconnect();
            ClientModelVariantCache.clear();
            SpawnEffectHandler.onClientDisconnect();
            TrailRenderer.onClientDisconnect();
        });
    }
}
