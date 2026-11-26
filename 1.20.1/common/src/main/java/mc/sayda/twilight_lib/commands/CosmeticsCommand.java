package mc.sayda.twilight_lib.commands;

import mc.sayda.twilight_lib.TwilightConstants;
import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IAddons;
import mc.sayda.twilight_lib.capabilities.IEffects;
import mc.sayda.twilight_lib.capabilities.ITrails;
import mc.sayda.twilight_lib.cosmetics.EffectType;
import mc.sayda.twilight_lib.cosmetics.TrailType;
import mc.sayda.twilight_lib.network.NetworkHandler;
import mc.sayda.twilight_lib.network.SyncAddonsPacket;
import mc.sayda.twilight_lib.network.SyncEffectsPacket;
import mc.sayda.twilight_lib.network.SyncTrailsPacket;
import mc.sayda.twilight_lib.supporter.SupporterData;
import mc.sayda.twilight_lib.supporter.SupporterRegistry;
import mc.sayda.twilight_lib.supporter.SupporterService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Player-facing /cosmetics command for equipping the trails, addons and effects a player owns. */
public class CosmeticsCommand {

        private static final String[][] TIER_LABELS = {
                        { "bronze", "🥉 Bronze: " },
                        { "silver", "🥈 Silver: " },
                        { "gold", "🥇 Gold: " },
                        { "platinum", "💎 Platinum: " }
        };

        private static final SuggestionProvider<CommandSourceStack> PLAYER_TRAILS_SUGGESTIONS = (context, builder) -> {
                if (context.getSource().getEntity() instanceof ServerPlayer player) {
                        ITrails trails = DataUtils.getTrailsData(player);
                        if (trails != null) {
                                SharedSuggestionProvider.suggest(trails.getTrails().stream(), builder);
                        }
                }
                return builder.buildFuture();
        };

        private static final SuggestionProvider<CommandSourceStack> PLAYER_ADDONS_SUGGESTIONS = (context, builder) -> {
                if (context.getSource().getEntity() instanceof ServerPlayer player) {
                        IAddons addons = DataUtils.getAddonsData(player);
                        if (addons != null) {
                                SharedSuggestionProvider.suggest(addons.getAddons().stream(), builder);
                        }
                }
                return builder.buildFuture();
        };

        private static final SuggestionProvider<CommandSourceStack> PLAYER_EFFECTS_SUGGESTIONS = (context, builder) -> {
                if (context.getSource().getEntity() instanceof ServerPlayer player) {
                        IEffects effects = DataUtils.getEffectsData(player);
                        if (effects != null) {
                                SharedSuggestionProvider.suggest(effects.getEffects().stream(), builder);
                        }
                }
                return builder.buildFuture();
        };

        public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
                for (String alias : new String[] { "cosmetics", "tlc", "tlcosmetics", "twilightlibcosmetics" }) {
                        dispatcher.register(Commands.literal(alias)
                                        .then(Commands.literal("trails")
                                                        .then(Commands.literal("equip")
                                                                        .then(Commands.argument("type",
                                                                                        StringArgumentType.string())
                                                                                        .suggests(PLAYER_TRAILS_SUGGESTIONS)
                                                                                        .executes(CosmeticsCommand::equipTrail)))
                                                        .then(Commands.literal("unequip")
                                                                        .then(Commands.argument("type",
                                                                                        StringArgumentType.string())
                                                                                        .suggests(PLAYER_TRAILS_SUGGESTIONS)
                                                                                        .executes(CosmeticsCommand::unequipTrail)))
                                                        .then(Commands.literal("list")
                                                                        .executes(CosmeticsCommand::listTrails)))
                                        .then(Commands.literal("addons")
                                                        .then(Commands.literal("equip")
                                                                        .then(Commands.argument("addon",
                                                                                        StringArgumentType.string())
                                                                                        .suggests(PLAYER_ADDONS_SUGGESTIONS)
                                                                                        .executes(CosmeticsCommand::equipAddon)))
                                                        .then(Commands.literal("unequip")
                                                                        .then(Commands.argument("addon",
                                                                                        StringArgumentType.string())
                                                                                        .suggests(PLAYER_ADDONS_SUGGESTIONS)
                                                                                        .executes(CosmeticsCommand::unequipAddon)))
                                                        .then(Commands.literal("list")
                                                                        .executes(CosmeticsCommand::listAddons)))
                                        .then(Commands.literal("effects")
                                                        .then(Commands.literal("equip")
                                                                        .then(Commands.argument("type",
                                                                                        StringArgumentType.string())
                                                                                        .suggests(PLAYER_EFFECTS_SUGGESTIONS)
                                                                                        .executes(CosmeticsCommand::equipEffect)))
                                                        .then(Commands.literal("unequip")
                                                                        .then(Commands.argument("type",
                                                                                        StringArgumentType.string())
                                                                                        .suggests(PLAYER_EFFECTS_SUGGESTIONS)
                                                                                        .executes(CosmeticsCommand::unequipEffect)))
                                                        .then(Commands.literal("list")
                                                                        .executes(CosmeticsCommand::listEffects)))
                                        .then(Commands.literal("info")
                                                        .executes(CosmeticsCommand::showInfo)));
                }
        }

        private static int equipTrail(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                String trailId = StringArgumentType.getString(ctx, "type");
                ITrails trails = DataUtils.getTrailsData(player);
                if (trails == null) {
                        player.sendSystemMessage(Component.literal("❌ Trail data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!trails.hasTrail(trailId)) {
                        player.sendSystemMessage(Component.literal("❌ You don't have access to that trail!")
                                        .withStyle(ChatFormatting.RED));
                        player.sendSystemMessage(Component.literal("Use /cosmetics trails list to see available trails")
                                        .withStyle(ChatFormatting.GRAY));
                        return 0;
                }

                if (trails.getActiveTrails().contains(trailId)) {
                        player.sendSystemMessage(Component.literal("⚠ Trail '" + trailId + "' is already equipped!")
                                        .withStyle(ChatFormatting.YELLOW));
                        return 0;
                }

                // Player selection, so it gets dropped if the trail is revoked later
                trails.setActiveTrail(trailId, true);
                DataUtils.getPersistentData(player).put(TwilightConstants.NBT_TRAILS, trails.serialize());
                NetworkHandler.sendTrailsToAll(new SyncTrailsPacket(player.getUUID(), trails.getActiveTrails()));

                player.sendSystemMessage(Component.literal("Trail '" + trailId + "' equipped")
                                .withStyle(ChatFormatting.GREEN));

                return 1;
        }

        private static int unequipTrail(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                String trailId = StringArgumentType.getString(ctx, "type");
                ITrails trails = DataUtils.getTrailsData(player);
                if (trails == null) {
                        player.sendSystemMessage(Component.literal("❌ Trail data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!trails.hasTrail(trailId)) {
                        player.sendSystemMessage(Component.literal("❌ You don't have access to that trail!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!trails.getActiveTrails().contains(trailId)) {
                        player.sendSystemMessage(Component.literal("❌ Trail '" + trailId + "' is not equipped!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                trails.setActiveTrail(trailId, false);
                DataUtils.getPersistentData(player).put(TwilightConstants.NBT_TRAILS, trails.serialize());
                NetworkHandler.sendTrailsToAll(new SyncTrailsPacket(player.getUUID(), trails.getActiveTrails()));

                player.sendSystemMessage(Component.literal("Trail '" + trailId + "' unequipped")
                                .withStyle(ChatFormatting.GREEN));

                return 1;
        }

        private static int listTrails(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                var trails = DataUtils.getTrailsData(player);
                if (trails == null) {
                        player.sendSystemMessage(Component.literal("❌ Trail data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                // Everything owned, including manual grants that aren't in the registry
                Set<String> ownedTrails = trails.getTrails();

                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                player.sendSystemMessage(Component.literal("    ✨ Your Supporter Trails")
                                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));

                if (ownedTrails.isEmpty()) {
                        player.sendSystemMessage(Component.literal("  No supporter trails available yet!")
                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("💜 Support to unlock exclusive trails!")
                                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                } else {
                        Set<String> activeTrails = trails.getActiveTrails();

                        for (String trailId : ownedTrails) {
                                TrailType type = TrailType.fromId(trailId);
                                if (type != null && !type.isAvailable())
                                        continue;

                                boolean isActive = activeTrails.contains(trailId);
                                String marker = isActive ? "✓ " : "  • ";
                                ChatFormatting color = isActive ? ChatFormatting.GOLD : ChatFormatting.WHITE;
                                player.sendSystemMessage(Component.literal(marker + trailId)
                                                .withStyle(color));
                        }
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(
                                        Component.literal("Use /cosmetics trails equip <type> to equip a trail")
                                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(
                                        Component.literal("Use /cosmetics trails unequip <type> to unequip a trail")
                                                        .withStyle(ChatFormatting.GRAY));
                }

                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("💜 Supporter Trail Tiers:")
                                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                sendTierList(player, SupporterRegistry::getTrailsForTier);
                player.sendSystemMessage(Component.literal(""));

                return 1;
        }

        private static int listAddons(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                IAddons addons = DataUtils.getAddonsData(player);
                if (addons == null) {
                        player.sendSystemMessage(Component.literal("❌ Addon data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                Set<String> ownedAddons = addons.getAddons();
                Set<String> activeAddons = addons.getActiveAddons();

                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                player.sendSystemMessage(Component.literal("    🎨 Your Supporter Addons")
                                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));

                if (ownedAddons.isEmpty()) {
                        player.sendSystemMessage(Component.literal("  No supporter addons available yet!")
                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("💜 Support to unlock exclusive addons!")
                                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                } else {
                        for (String addon : ownedAddons) {
                                if (!isAddonAvailable(addon))
                                        continue;

                                boolean isEquipped = activeAddons.contains(addon);
                                String marker = isEquipped ? "✓ " : "  • ";
                                ChatFormatting color = isEquipped ? ChatFormatting.GOLD : ChatFormatting.WHITE;
                                player.sendSystemMessage(Component.literal(marker + addon)
                                                .withStyle(color));
                        }
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("Use /cosmetics addons equip <type> to add an addon")
                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(
                                        Component.literal("Use /cosmetics addons unequip <type> to remove an addon")
                                                        .withStyle(ChatFormatting.GRAY));
                }

                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("💜 Supporter Addon Tiers:")
                                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                sendTierList(player, SupporterRegistry::getAddonsForTier);
                player.sendSystemMessage(Component.literal(""));

                return 1;
        }

        private static int listEffects(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                IEffects effects = DataUtils.getEffectsData(player);
                if (effects == null) {
                        player.sendSystemMessage(Component.literal("❌ Effect data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                Set<String> ownedEffects = effects.getEffects();
                Set<String> activeEffects = effects.getActiveEffects();

                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                player.sendSystemMessage(Component.literal("    💫 Your Supporter Effects")
                                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));

                if (ownedEffects.isEmpty()) {
                        player.sendSystemMessage(Component.literal("  No supporter effects available yet!")
                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("💜 Support to unlock exclusive effects!")
                                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                } else {
                        for (String effectId : ownedEffects) {
                                EffectType type = EffectType.fromId(effectId);
                                if (type != null && !type.isAvailable())
                                        continue;

                                boolean isEquipped = activeEffects.contains(effectId);
                                String marker = isEquipped ? "✓ " : "  • ";
                                ChatFormatting color = isEquipped ? ChatFormatting.GOLD : ChatFormatting.WHITE;
                                player.sendSystemMessage(Component.literal(marker + effectId)
                                                .withStyle(color));
                        }
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(
                                        Component.literal("Use /cosmetics effects equip <type> to equip an effect")
                                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(
                                        Component.literal("Use /cosmetics effects unequip <type> to unequip an effect")
                                                        .withStyle(ChatFormatting.GRAY));
                }

                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("💜 Supporter Effect Tiers:")
                                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                sendTierList(player, SupporterRegistry::getEffectsForTier);
                player.sendSystemMessage(Component.literal(""));

                return 1;
        }

        private static int equipEffect(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                String effectId = StringArgumentType.getString(ctx, "type");
                IEffects effects = DataUtils.getEffectsData(player);
                if (effects == null) {
                        player.sendSystemMessage(Component.literal("❌ Effect data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!effects.hasEffect(effectId)) {
                        player.sendSystemMessage(Component.literal("❌ You don't own '" + effectId + "'!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (effects.isEffectActive(effectId)) {
                        player.sendSystemMessage(Component.literal("⚠ Effect '" + effectId + "' is already equipped!")
                                        .withStyle(ChatFormatting.YELLOW));
                        return 0;
                }

                effects.setActiveEffect(effectId, true);
                DataUtils.getPersistentData(player).put(TwilightConstants.NBT_EFFECTS, effects.serialize());
                NetworkHandler.sendEffectsToAll(new SyncEffectsPacket(player.getUUID(), effects.getActiveEffects()));

                player.sendSystemMessage(Component.literal("Effect '" + effectId + "' equipped")
                                .withStyle(ChatFormatting.GREEN));

                return 1;
        }

        private static int unequipEffect(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                String effectId = StringArgumentType.getString(ctx, "type");
                IEffects effects = DataUtils.getEffectsData(player);
                if (effects == null) {
                        player.sendSystemMessage(Component.literal("❌ Effect data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!effects.hasEffect(effectId)) {
                        player.sendSystemMessage(Component.literal("❌ You don't own '" + effectId + "'!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!effects.isEffectActive(effectId)) {
                        player.sendSystemMessage(Component.literal("❌ Effect '" + effectId + "' is not equipped!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                effects.setActiveEffect(effectId, false);
                DataUtils.getPersistentData(player).put(TwilightConstants.NBT_EFFECTS, effects.serialize());
                NetworkHandler.sendEffectsToAll(new SyncEffectsPacket(player.getUUID(), effects.getActiveEffects()));

                player.sendSystemMessage(Component.literal("Effect '" + effectId + "' unequipped")
                                .withStyle(ChatFormatting.GREEN));

                return 1;
        }

        private static int showInfo(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                Optional<SupporterData> supporterData = SupporterService.getSupporterData(player.getStringUUID());

                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                player.sendSystemMessage(Component.literal("    💜 Twilight Lib Cosmetics")
                                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
                player.sendSystemMessage(Component.literal("═══════════════════════════")
                                .withStyle(ChatFormatting.LIGHT_PURPLE));

                if (supporterData.isPresent()) {
                        SupporterData data = supporterData.get();

                        if (data.isActiveSupporter()) {
                                String tier = data.getTier();
                                String tierDisplay = switch (tier.toLowerCase()) {
                                        case "stone" -> "🏅 Stone";
                                        case "bronze" -> "🥉 Bronze";
                                        case "silver" -> "🥈 Silver";
                                        case "gold" -> "🥇 Gold";
                                        case "platinum" -> "💎 Platinum";
                                        default -> tier;
                                };

                                player.sendSystemMessage(
                                                Component.literal("✨ Supporter Tier: ").withStyle(ChatFormatting.WHITE)
                                                                .append(Component.literal(tierDisplay).withStyle(
                                                                                ChatFormatting.GOLD,
                                                                                ChatFormatting.BOLD)));
                                player.sendSystemMessage(Component.literal(""));
                                player.sendSystemMessage(Component.literal("Thank you for supporting development! 💜")
                                                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
                        } else {
                                player.sendSystemMessage(Component.literal("Supporter Tier: Expired/Gift")
                                                .withStyle(ChatFormatting.GRAY));
                                player.sendSystemMessage(Component.literal(""));
                                player.sendSystemMessage(Component.literal("You have manual cosmetic grants!")
                                                .withStyle(ChatFormatting.YELLOW));
                        }

                        ITrails trails = DataUtils.getTrailsData(player);
                        IAddons addons = DataUtils.getAddonsData(player);
                        IEffects effects = DataUtils.getEffectsData(player);

                        // Counts include manual grants that aren't in the registry
                        int trailCount = trails != null ? trails.getTrails().size() : 0;
                        int trailEquippedCount = trails != null ? trails.getActiveTrails().size() : 0;
                        int addonCount = addons != null ? addons.getAddons().size() : 0;
                        int addonEquippedCount = addons != null ? addons.getActiveAddons().size() : 0;
                        int effectCount = effects != null ? effects.getEffects().size() : 0;
                        int effectEquippedCount = effects != null ? effects.getActiveEffects().size() : 0;

                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("Your Cosmetics:")
                                        .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
                        player.sendSystemMessage(Component
                                        .literal("  ✨ Trails: " + trailEquippedCount + " equipped / " + trailCount
                                                        + " owned")
                                        .withStyle(ChatFormatting.AQUA));
                        player.sendSystemMessage(Component
                                        .literal("  🎨 Addons: " + addonEquippedCount + " equipped / "
                                                        + addonCount + " owned")
                                        .withStyle(ChatFormatting.AQUA));
                        player.sendSystemMessage(Component
                                        .literal("  💫 Effects: " + effectEquippedCount + " equipped / "
                                                        + effectCount + " owned")
                                        .withStyle(ChatFormatting.AQUA));
                        player.sendSystemMessage(Component.literal("  Total: " + (trailCount + addonCount + effectCount))
                                        .withStyle(ChatFormatting.GREEN));

                        if (!data.isActiveSupporter()) {
                                Set<String> manualTrails = trails != null
                                                ? trails.getTrails().stream()
                                                                .filter(SupporterRegistry::isTrailSupporterExclusive)
                                                                .collect(Collectors.toSet())
                                                : Collections.emptySet();
                                Set<String> manualAddons = addons != null
                                                ? addons.getAddons().stream()
                                                                .filter(SupporterRegistry::isAddonSupporterExclusive)
                                                                .collect(Collectors.toSet())
                                                : Collections.emptySet();
                                Set<String> manualEffects = effects != null
                                                ? effects.getEffects().stream()
                                                                .filter(SupporterRegistry::isEffectSupporterExclusive)
                                                                .collect(Collectors.toSet())
                                                : Collections.emptySet();

                                if (!manualTrails.isEmpty() || !manualAddons.isEmpty() || !manualEffects.isEmpty()) {
                                        player.sendSystemMessage(Component.literal(""));
                                        player.sendSystemMessage(Component.literal("Manual Grants:")
                                                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));

                                        if (!manualTrails.isEmpty()) {
                                                player.sendSystemMessage(Component
                                                                .literal("  Trails: " + String.join(", ", manualTrails))
                                                                .withStyle(ChatFormatting.GRAY));
                                        }
                                        if (!manualAddons.isEmpty()) {
                                                player.sendSystemMessage(Component
                                                                .literal("  Addons: " + String.join(", ", manualAddons))
                                                                .withStyle(ChatFormatting.GRAY));
                                        }
                                        if (!manualEffects.isEmpty()) {
                                                player.sendSystemMessage(Component
                                                                .literal("  Effects: " + String.join(", ", manualEffects))
                                                                .withStyle(ChatFormatting.GRAY));
                                        }
                                }
                        }
                } else {
                        player.sendSystemMessage(Component.literal("Supporter Status: Not Active")
                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(Component.literal(""));
                        player.sendSystemMessage(Component.literal("Support development to unlock:")
                                        .withStyle(ChatFormatting.YELLOW));
                        player.sendSystemMessage(Component.literal("  ✨ Particle trails")
                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(Component.literal("  🎨 Exclusive addon variants")
                                        .withStyle(ChatFormatting.GRAY));
                        player.sendSystemMessage(Component.literal("  💫 Special effects")
                                        .withStyle(ChatFormatting.GRAY));
                }

                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("Commands:")
                                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
                player.sendSystemMessage(Component.literal("  /cosmetics trails list - View your trails")
                                .withStyle(ChatFormatting.GRAY));
                player.sendSystemMessage(Component.literal("  /cosmetics addons list - View your addons")
                                .withStyle(ChatFormatting.GRAY));
                player.sendSystemMessage(Component.literal("  /cosmetics effects list - View your effects")
                                .withStyle(ChatFormatting.GRAY));

                player.sendSystemMessage(Component.literal(""));
                player.sendSystemMessage(Component.literal("💜 All cosmetics are purely visual!")
                                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
                player.sendSystemMessage(Component.literal(""));

                return 1;
        }

        private static void sendTierList(ServerPlayer player, Function<String, Set<String>> cosmeticsForTier) {
                for (String[] tier : TIER_LABELS) {
                        Set<String> ids = cosmeticsForTier.apply(tier[0]);
                        if (!ids.isEmpty()) {
                                player.sendSystemMessage(Component.literal(tier[1] + String.join(", ", ids))
                                                .withStyle(ChatFormatting.GRAY));
                        }
                }
        }

        /** False when the addon needs a mod this server doesn't have. Unregistered ids pass. */
        private static boolean isAddonAvailable(String addonId) {
                return !AddonRegistry.exists(addonId) || AddonRegistry.hasAddon(addonId);
        }

        private static void saveAndSyncAddons(ServerPlayer player, IAddons addons) {
                DataUtils.getPersistentData(player).put(TwilightConstants.NBT_ADDONS, addons.serialize());
                NetworkHandler.sendAddonsToAll(
                                new SyncAddonsPacket(player.getUUID(), addons.getActiveAddons(),
                                                addons.getExternalGrants(), addons.getAllAddonTints()));
        }

        private static int equipAddon(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                String addonId = StringArgumentType.getString(ctx, "addon");
                IAddons addons = DataUtils.getAddonsData(player);
                if (addons == null) {
                        player.sendSystemMessage(Component.literal("❌ Addon data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!addons.hasAddon(addonId)) {
                        player.sendSystemMessage(Component.literal("❌ You don't own '" + addonId + "'!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!isAddonAvailable(addonId)) {
                        player.sendSystemMessage(Component.literal("❌ That addon requires a mod that isn't loaded on this server!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (addons.isAddonActive(addonId)) {
                        player.sendSystemMessage(Component.literal("⚠ Addon '" + addonId + "' is already equipped!")
                                        .withStyle(ChatFormatting.YELLOW));
                        return 0;
                }

                addons.setActiveAddon(addonId, true);
                saveAndSyncAddons(player, addons);

                player.sendSystemMessage(Component.literal("Addon '" + addonId + "' equipped")
                                .withStyle(ChatFormatting.GREEN));

                return 1;
        }

        private static int unequipAddon(CommandContext<CommandSourceStack> ctx) {
                if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        return 0;
                }

                String addonId = StringArgumentType.getString(ctx, "addon");
                IAddons addons = DataUtils.getAddonsData(player);
                if (addons == null) {
                        player.sendSystemMessage(Component.literal("❌ Addon data not initialized!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!addons.hasAddon(addonId)) {
                        player.sendSystemMessage(Component.literal("❌ You don't own '" + addonId + "'!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                if (!addons.isAddonActive(addonId)) {
                        player.sendSystemMessage(Component.literal("❌ Addon '" + addonId + "' is not equipped!")
                                        .withStyle(ChatFormatting.RED));
                        return 0;
                }

                addons.setActiveAddon(addonId, false);
                saveAndSyncAddons(player, addons);

                player.sendSystemMessage(Component.literal("Addon '" + addonId + "' unequipped")
                                .withStyle(ChatFormatting.GREEN));

                return 1;
        }
}
