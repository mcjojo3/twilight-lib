package mc.sayda.twilight_lib.forge;

import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.addon.AddonInit;
import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.client.model.PlayerRigModel;
import mc.sayda.twilight_lib.client.model.addon.ChestArmorModel;
import mc.sayda.twilight_lib.client.model.addon.MermaidTailModel;
import mc.sayda.twilight_lib.client.model.addon.SirenModel;
import mc.sayda.twilight_lib.client.renderer.CustomFoxRenderer;
import mc.sayda.twilight_lib.entity.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

// PlayerAddonLayer is added by the common PlayerRendererMixin, not here
@Mod.EventBusSubscriber(modid = TwilightLib.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ForgeClientEvents {

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        TwilightLib.LOGGER.info("Twilight Lib: Manually registering model layer definitions for Forge...");

        // Addons have to exist before their layers can be registered
        AddonInit.registerAddons();

        event.registerLayerDefinition(PlayerRigModel.LAYER_LOCATION, PlayerRigModel::createBodyLayer);
        event.registerLayerDefinition(ChestArmorModel.LAYER_LOCATION, ChestArmorModel::createBodyLayer);
        event.registerLayerDefinition(MermaidTailModel.ARMOR_LAYER_LOCATION, MermaidTailModel::createArmorLayer);
        event.registerLayerDefinition(SirenModel.ARMOR_LAYER_LOCATION, SirenModel::createArmorLayer);

        AddonRegistry.getAllRegisteredAddons().forEach(addon -> {
            try {
                event.registerLayerDefinition(addon.layerLocation(), addon.layerDefinitionSupplier());
            } catch (Exception e) {
                TwilightLib.LOGGER.error("Failed to register layer definition for addon: " + addon.id(), e);
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        TwilightLib.LOGGER.info("Twilight Lib: Manually registering renderers for Forge...");
        List.of(
                ModEntities.WHITE_FOX,
                ModEntities.BLACK_FOX,
                ModEntities.BLUE_FOX,
                ModEntities.YELLOW_FOX,
                ModEntities.ORANGE_FOX,
                ModEntities.PURPLE_FOX,
                ModEntities.RED_FOX,
                ModEntities.GRAY_FOX).forEach(fox -> event.registerEntityRenderer(fox.get(), CustomFoxRenderer::new));
    }
}
