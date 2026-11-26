package mc.sayda.twilight_lib.neoforge;

import mc.sayda.twilight_lib.ModAttributes;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.client.TwilightLibClient;
import mc.sayda.twilight_lib.neoforge.capabilities.ModAttachments;
import mc.sayda.twilight_lib.neoforge.config.TwilightLibConfigNeoForge;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;

@Mod(TwilightLib.MODID)
public class TwilightLibNeoForge {
    public TwilightLibNeoForge(IEventBus modBus) {
        if (modBus == null) {
            throw new IllegalArgumentException("Mod event bus cannot be null");
        }
        ModAttachments.ATTACHMENT_TYPES.register(modBus);
        TwilightLibConfigNeoForge.registerConfig();

        TwilightLib.init();

        modBus.addListener(this::onAttributeModification);

        // Runs here rather than in client setup so the model layer hooks are queued in time
        if (FMLEnvironment.dist == Dist.CLIENT) {
            TwilightLibClient.init();
        }
    }

    private void onAttributeModification(final EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, ModAttributes.getHolder(ModAttributes.MINING_PENALTY));
        event.add(EntityType.PLAYER, ModAttributes.getHolder(ModAttributes.FOV_MODIFIER));
        event.add(EntityType.PLAYER, ModAttributes.getHolder(ModAttributes.ALLOW_HELMET));
        event.add(EntityType.PLAYER, ModAttributes.getHolder(ModAttributes.ALLOW_CHESTPLATE));
        event.add(EntityType.PLAYER, ModAttributes.getHolder(ModAttributes.ALLOW_LEGGINGS));
        event.add(EntityType.PLAYER, ModAttributes.getHolder(ModAttributes.ALLOW_BOOTS));
        event.add(EntityType.PLAYER, ModAttributes.getHolder(ModAttributes.ELYTRA_FLIGHT));
    }
}
