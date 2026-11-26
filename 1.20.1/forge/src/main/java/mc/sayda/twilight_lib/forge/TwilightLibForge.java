package mc.sayda.twilight_lib.forge;

import dev.architectury.platform.forge.EventBuses;
import mc.sayda.twilight_lib.ModAttributes;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.capabilities.*;
import mc.sayda.twilight_lib.capabilities.forge.*;
import mc.sayda.twilight_lib.client.TwilightLibClient;
import mc.sayda.twilight_lib.forge.config.TwilightLibConfigForge;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(TwilightLib.MODID)
public class TwilightLibForge {
    public TwilightLibForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        EventBuses.registerModEventBus(TwilightLib.MODID, modBus);
        TwilightLibConfigForge.registerConfig();

        TwilightLib.init();

        // Has to run before EntityRenderersEvent so Architectury can queue its layer hooks in time
        if (FMLEnvironment.dist == Dist.CLIENT) {
            TwilightLibClient.init();
        }

        modBus.addListener(this::onRegisterCapabilities);
        modBus.addListener(this::onAttributeModification);
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class, this::attachEntityCaps);
    }

    private void onAttributeModification(final EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, ModAttributes.MINING_PENALTY.get());
        event.add(EntityType.PLAYER, ModAttributes.FOV_MODIFIER.get());
        event.add(EntityType.PLAYER, ModAttributes.ALLOW_HELMET.get());
        event.add(EntityType.PLAYER, ModAttributes.ALLOW_CHESTPLATE.get());
        event.add(EntityType.PLAYER, ModAttributes.ALLOW_LEGGINGS.get());
        event.add(EntityType.PLAYER, ModAttributes.ALLOW_BOOTS.get());
        event.add(EntityType.PLAYER, ModAttributes.ELYTRA_FLIGHT.get());
    }

    private void onRegisterCapabilities(final RegisterCapabilitiesEvent evt) {
        evt.register(IMorph.class);
        evt.register(IAddons.class);
        evt.register(ITrails.class);
        evt.register(IEffects.class);
        evt.register(IModelVariant.class);
    }

    private void attachEntityCaps(final AttachCapabilitiesEvent<Entity> evt) {
        if (evt.getObject() instanceof Player) {
            evt.addCapability(new ResourceLocation(TwilightLib.MODID, "morph"), new MorphProvider());
            evt.addCapability(new ResourceLocation(TwilightLib.MODID, "addons"), new AddonsProvider());
            evt.addCapability(new ResourceLocation(TwilightLib.MODID, "trails"), new TrailsProvider());
            evt.addCapability(new ResourceLocation(TwilightLib.MODID, "effects"), new EffectsProvider());
            evt.addCapability(new ResourceLocation(TwilightLib.MODID, "model_variant"), new ModelVariantProvider());
        }
    }
}
