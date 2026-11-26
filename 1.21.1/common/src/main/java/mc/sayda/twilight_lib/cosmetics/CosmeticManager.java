package mc.sayda.twilight_lib.cosmetics;

import mc.sayda.twilight_lib.TwilightConstants;
import mc.sayda.twilight_lib.capabilities.*;
import mc.sayda.twilight_lib.network.*;
import mc.sayda.twilight_lib.supporter.SupporterData;
import mc.sayda.twilight_lib.supporter.SupporterService;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Grants and syncs player cosmetics. */
public class CosmeticManager {

    /** Re-syncs all of a player's cosmetics, including supporter grants, optionally playing spawn effects. */
    public static void resyncAll(ServerPlayer player, boolean triggerSpawnEffects) {
        if (player == null || player.isRemoved())
            return;

        applySupporterGrants(player);

        IMorph morph = DataUtils.getMorphData(player);
        if (morph != null) {
            NetworkHandler.sendMorphToAll(
                    SyncMorphPacket.of(player.getUUID(), morph.getEntityType(), morph.isNametagHidden(), morph.getTint()));
            player.refreshDimensions();
            DataUtils.getPersistentData(player).put(TwilightConstants.NBT_MORPH, morph.serialize());
        }

        IAddons addons = DataUtils.getAddonsData(player);
        if (addons != null) {
            NetworkHandler.sendAddonsToAll(
                    new SyncAddonsPacket(player.getUUID(), addons.getActiveAddons(), addons.getExternalGrants(), addons.getAllAddonTints()));
            DataUtils.getPersistentData(player).put(TwilightConstants.NBT_ADDONS, addons.serialize());
        }

        ITrails trails = DataUtils.getTrailsData(player);
        if (trails != null) {
            NetworkHandler.sendTrailsToAll(new SyncTrailsPacket(player.getUUID(), trails.getActiveTrails()));
            DataUtils.getPersistentData(player).put(TwilightConstants.NBT_TRAILS, trails.serialize());
        }

        IEffects effects = DataUtils.getEffectsData(player);
        if (effects != null) {
            NetworkHandler.sendEffectsToAll(
                    new SyncEffectsPacket(player.getUUID(), effects.getActiveEffects(), triggerSpawnEffects));
            DataUtils.getPersistentData(player).put(TwilightConstants.NBT_EFFECTS, effects.serialize());
        }

        IModelVariant modelVariant = DataUtils.getModelVariantData(player);
        if (modelVariant != null) {
            NetworkHandler.sendModelVariantToAll(SyncModelVariantPacket.of(player.getUUID(), modelVariant));
            DataUtils.getPersistentData(player).put(TwilightConstants.NBT_MODEL_VARIANT, modelVariant.serialize());
        }

        // Catch the player up on everyone else's cosmetics
        NetworkHandler.sendAllMorphsToPlayer(player);
        NetworkHandler.sendAllAddonsToPlayer(player);
        NetworkHandler.sendAllTrailsToPlayer(player);
        NetworkHandler.sendAllEffectsToPlayer(player);
        NetworkHandler.sendAllModelVariantsToPlayer(player);
    }

    public static void resyncAll(ServerPlayer player) {
        resyncAll(player, true);
    }

    /** Brings a supporter's owned trails, addons and effects in line with their tier and manual grants. */
    public static void applySupporterGrants(ServerPlayer player) {
        Optional<SupporterData> supporterData = SupporterService.getSupporterData(player.getStringUUID());

        if (supporterData.isPresent()) {
            SupporterData data = supporterData.get();
            Set<String> allTrails = data.getAllTrails();
            Set<String> allAddons = data.getAllAddons();
            Set<String> allEffects = data.getAllEffects();

            ITrails trails = DataUtils.getTrailsData(player);
            if (trails instanceof TrailsData trailsData) {
                Set<String> currentOwned = new HashSet<>(trails.getTrails());
                currentOwned.stream().filter(t -> !allTrails.contains(t)).forEach(trailsData::removeTrailOwnership);
                allTrails.stream().filter(t -> !currentOwned.contains(t)).forEach(trails::addTrail);
            }

            IAddons addons = DataUtils.getAddonsData(player);
            if (addons instanceof AddonsData addonsData) {
                Set<String> currentOwned = new HashSet<>(addons.getAddons());
                currentOwned.stream().filter(a -> !allAddons.contains(a)).forEach(addonsData::removeAddonOwnership);
                allAddons.stream().filter(a -> !currentOwned.contains(a)).forEach(addons::addAddon);
            }

            IEffects effects = DataUtils.getEffectsData(player);
            if (effects instanceof EffectsData effectsData) {
                Set<String> currentOwned = new HashSet<>(effects.getEffects());
                currentOwned.stream().filter(e -> !allEffects.contains(e)).forEach(effectsData::removeEffectOwnership);
                allEffects.stream().filter(e -> !currentOwned.contains(e)).forEach(effects::addEffect);
            }
        }
    }
}
