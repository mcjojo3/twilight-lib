package mc.sayda.twilight_lib.forge;

import mc.sayda.twilight_lib.TwilightConstants;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.ISerializableData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TwilightLib.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeEventHandler {

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer tracker) {
            TwilightLib.onStartTracking(tracker, target);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TwilightLib.onPlayerRespawn(player);
        }
    }

    // Runs before the common clone handler, which reads the saved copy on Forge
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer newPlayer
                && event.getOriginal() instanceof ServerPlayer oldPlayer) {
            // The old player's capabilities are closed by now, reopen them to save the latest data
            boolean closed = DataUtils.getMorphData(oldPlayer) == null;
            if (closed) {
                oldPlayer.reviveCaps();
            }
            try {
                CompoundTag saved = DataUtils.getPersistentData(oldPlayer);
                save(saved, TwilightConstants.NBT_MORPH, DataUtils.getMorphData(oldPlayer));
                save(saved, TwilightConstants.NBT_ADDONS, DataUtils.getAddonsData(oldPlayer));
                save(saved, TwilightConstants.NBT_TRAILS, DataUtils.getTrailsData(oldPlayer));
                save(saved, TwilightConstants.NBT_EFFECTS, DataUtils.getEffectsData(oldPlayer));
                save(saved, TwilightConstants.NBT_MODEL_VARIANT, DataUtils.getModelVariantData(oldPlayer));
            } finally {
                if (closed) {
                    oldPlayer.invalidateCaps();
                }
            }

            // Forge doesn't always keep getPersistentData across a clone
            CompoundTag oldForgeData = oldPlayer.getPersistentData();
            if (oldForgeData.contains("TwilightPersistentData", 10)) {
                newPlayer.getPersistentData().put("TwilightPersistentData",
                        oldForgeData.getCompound("TwilightPersistentData").copy());
            }

            TwilightLib.LOGGER.debug("Twilight Lib: (Forge) Cloned persistent data for {}",
                    newPlayer.getGameProfile().getName());
        }
    }

    private static void save(CompoundTag saved, String key, ISerializableData data) {
        if (data != null) {
            saved.put(key, data.serialize());
        }
    }
}
