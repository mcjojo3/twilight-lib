package mc.sayda.twilight_lib;

import com.mojang.logging.LogUtils;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import mc.sayda.twilight_lib.addon.AddonLogicalInit;
import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IAddons;
import mc.sayda.twilight_lib.capabilities.IEffects;
import mc.sayda.twilight_lib.capabilities.IModelVariant;
import mc.sayda.twilight_lib.capabilities.IMorph;
import mc.sayda.twilight_lib.capabilities.ISerializableData;
import mc.sayda.twilight_lib.capabilities.ITrails;
import mc.sayda.twilight_lib.commands.CosmeticsCommand;
import mc.sayda.twilight_lib.commands.TwilightLibCommands;
import mc.sayda.twilight_lib.config.TwilightConfig;
import mc.sayda.twilight_lib.cosmetics.CosmeticManager;
import mc.sayda.twilight_lib.cosmetics.ModRequirement;
import mc.sayda.twilight_lib.entity.ModEntities;
import mc.sayda.twilight_lib.entity.ModEntityAttributes;
import mc.sayda.twilight_lib.model_variant.ModelVariantRegistry;
import mc.sayda.twilight_lib.morph.MorphRegistry;
import mc.sayda.twilight_lib.network.NetworkHandler;
import mc.sayda.twilight_lib.network.SyncAddonsPacket;
import mc.sayda.twilight_lib.network.SyncEffectsPacket;
import mc.sayda.twilight_lib.network.SyncModelVariantPacket;
import mc.sayda.twilight_lib.network.SyncMorphPacket;
import mc.sayda.twilight_lib.network.SyncTrailsPacket;
import mc.sayda.twilight_lib.particle.ModParticles;
import mc.sayda.twilight_lib.supporter.SupporterService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class TwilightLib {
    public static final String MODID = "twilight_lib";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final Map<UUID, DelayedSyncTask> pendingTasks = new ConcurrentHashMap<>();
    private static final AtomicLong serverTicks = new AtomicLong(0);

    private static class DelayedSyncTask {
        final UUID playerUUID;
        final long executeAtTick;

        DelayedSyncTask(UUID playerUUID, long executeAtTick) {
            this.playerUUID = playerUUID;
            this.executeAtTick = executeAtTick;
        }
    }

    public static void init() {
        LOGGER.info("Yes! This'll be fun! Right? Twilight Lib is loading...");

        ModRequirement.detectMods();
        LOGGER.info("Twilight Lib: Detected {} active integration mods.", ModRequirement.getLoadedMods().size());

        NetworkHandler.register();
        ModEntities.register();
        ModParticles.register();
        ModAttributes.register();
        LOGGER.info("Twilight Lib: Core registries initialized.");

        ModEntityAttributes.register();
        TwilightEventHandler.init();

        AddonRegistry.getInstance();
        AddonLogicalInit.init();
        MorphRegistry.getInstance();
        ModelVariantRegistry.getInstance();

        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) -> {
            TwilightLibCommands.registerCommands(dispatcher);
            CosmeticsCommand.registerCommands(dispatcher);
        });

        PlayerEvent.PLAYER_JOIN.register(TwilightLib::onPlayerLogin);
        PlayerEvent.PLAYER_QUIT.register(TwilightLib::onPlayerLogout);
        PlayerEvent.PLAYER_CLONE.register((oldPlayer, newPlayer, wonGame) -> onPlayerClone(oldPlayer, newPlayer));
        PlayerEvent.CHANGE_DIMENSION.register(TwilightLib::onPlayerChangedDimension);

        // Start tracking and respawn are hooked from the platform modules
        TickEvent.SERVER_POST.register(TwilightLib::onServerTick);

        SupporterService.fetchSupporters();

        LOGGER.info("Hi! My name is Zoe. Twilight Lib initialized (Common).");
    }

    private static void processSupporterCosmetics(ServerPlayer player) {
        // Player data must only be touched on the server thread
        SupporterService.fetchSupporters().thenAccept(v -> player.server.execute(() -> {
            if (player.isRemoved())
                return;

            CosmeticManager.resyncAll(player);
            LOGGER.debug("Twilight Lib: Processed cosmetics for supporter {}", player.getGameProfile().getName());
        }));
    }

    private static void onPlayerLogin(ServerPlayer loggedInPlayer) {
        LOGGER.debug("We are going to be best friends! Player {} logged in",
                loggedInPlayer.getGameProfile().getName());

        // Capability data is already restored by the platform side at this point.
        // The supporter fetch resyncs again once the list is fresh.
        processSupporterCosmetics(loggedInPlayer);
        CosmeticManager.resyncAll(loggedInPlayer);
    }

    private static void onPlayerLogout(ServerPlayer player) {
        UUID playerUUID = player.getUUID();
        pendingTasks.computeIfPresent(playerUUID, (uuid, task) -> {
            LOGGER.debug("Goodbye, my new friend! Cleaning up pending sync task for {} on logout",
                    player.getGameProfile().getName());
            return null;
        });
    }

    private static void onPlayerClone(ServerPlayer oldPlayer, ServerPlayer newPlayer) {
        CompoundTag oldData = DataUtils.getPersistentData(oldPlayer);
        copyOnClone(DataUtils.getMorphData(oldPlayer), DataUtils.getMorphData(newPlayer), oldData, newPlayer,
                TwilightConstants.NBT_MORPH);
        copyOnClone(DataUtils.getAddonsData(oldPlayer), DataUtils.getAddonsData(newPlayer), oldData, newPlayer,
                TwilightConstants.NBT_ADDONS);
        copyOnClone(DataUtils.getTrailsData(oldPlayer), DataUtils.getTrailsData(newPlayer), oldData, newPlayer,
                TwilightConstants.NBT_TRAILS);
        copyOnClone(DataUtils.getEffectsData(oldPlayer), DataUtils.getEffectsData(newPlayer), oldData, newPlayer,
                TwilightConstants.NBT_EFFECTS);
        copyOnClone(DataUtils.getModelVariantData(oldPlayer), DataUtils.getModelVariantData(newPlayer), oldData,
                newPlayer, TwilightConstants.NBT_MODEL_VARIANT);
    }

    // The old player's live data wins, the saved copy is only a fallback
    private static void copyOnClone(ISerializableData from, ISerializableData to, CompoundTag oldData,
            ServerPlayer newPlayer, String key) {
        if (to == null)
            return;
        CompoundTag tag;
        if (from != null) {
            tag = from.serialize();
        } else if (oldData.contains(key, CompoundTag.TAG_COMPOUND)) {
            tag = oldData.getCompound(key);
        } else {
            return;
        }
        to.deserialize(tag);
        DataUtils.getPersistentData(newPlayer).put(key, tag.copy());
    }

    public static void onPlayerRespawn(ServerPlayer player) {
        LOGGER.debug("Time to change! Syncing all data for respawning player {}", player.getGameProfile().getName());
        CosmeticManager.resyncAll(player);
    }

    public static void onStartTracking(ServerPlayer tracker, Entity target) {
        if (!(target instanceof ServerPlayer targetPlayer))
            return;

        IMorph morph = DataUtils.getMorphData(targetPlayer);
        if (morph != null) {
            NetworkHandler.sendToPlayer(tracker,
                    SyncMorphPacket.of(targetPlayer.getUUID(), morph.getEntityType(), morph.isNametagHidden(), morph.getTint()));
        }

        IAddons addons = DataUtils.getAddonsData(targetPlayer);
        if (addons != null) {
            NetworkHandler.sendAddonsToPlayer(tracker,
                    new SyncAddonsPacket(targetPlayer.getUUID(), addons.getActiveAddons(),
                            addons.getExternalGrants(), addons.getAllAddonTints()));
        }

        ITrails trails = DataUtils.getTrailsData(targetPlayer);
        if (trails != null) {
            NetworkHandler.sendTrailsToPlayer(tracker,
                    new SyncTrailsPacket(targetPlayer.getUUID(), trails.getActiveTrails()));
        }

        IEffects effects = DataUtils.getEffectsData(targetPlayer);
        if (effects != null) {
            NetworkHandler.sendEffectsToPlayer(tracker,
                    new SyncEffectsPacket(targetPlayer.getUUID(), effects.getActiveEffects(), false));
        }

        IModelVariant mv = DataUtils.getModelVariantData(targetPlayer);
        if (mv != null) {
            NetworkHandler.sendModelVariantToPlayer(tracker, SyncModelVariantPacket.of(targetPlayer.getUUID(), mv));
        }
    }

    private static void onServerTick(MinecraftServer server) {
        long currentTick = serverTicks.incrementAndGet();

        if (pendingTasks.isEmpty())
            return;

        Iterator<Map.Entry<UUID, DelayedSyncTask>> iterator = pendingTasks.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, DelayedSyncTask> entry = iterator.next();
            DelayedSyncTask task = entry.getValue();

            if (currentTick >= task.executeAtTick) {
                ServerPlayer player = server.getPlayerList().getPlayer(task.playerUUID);
                if (player != null && !player.isRemoved()) {
                    // Don't replay spawn effects on the follow-up sync
                    CosmeticManager.resyncAll(player, false);
                    LOGGER.debug("Twilight Lib: Executed delayed sync for {}", player.getGameProfile().getName());
                }
                iterator.remove();
            }
        }
    }

    private static void onPlayerChangedDimension(ServerPlayer player, ResourceKey<Level> oldLevel,
            ResourceKey<Level> newLevel) {
        CosmeticManager.resyncAll(player, true);

        // The client may not be ready for the first sync, so send it again a bit later
        long delayTicks = TwilightConfig.LOGIN_SYNC_DELAY_TICKS.get();
        pendingTasks.put(player.getUUID(), new DelayedSyncTask(player.getUUID(), serverTicks.get() + delayTicks));

        LOGGER.debug("Time to change! Player {} changed dimensions from {} to {}", player.getGameProfile().getName(), oldLevel.location(), newLevel.location());
    }
}
