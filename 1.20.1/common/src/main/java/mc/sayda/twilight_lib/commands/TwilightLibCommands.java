package mc.sayda.twilight_lib.commands;

import mc.sayda.twilight_lib.TwilightConstants;
import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.capabilities.AddonsData;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.EffectsData;
import mc.sayda.twilight_lib.capabilities.IAddons;
import mc.sayda.twilight_lib.capabilities.IModelVariant;
import mc.sayda.twilight_lib.capabilities.IMorph;
import mc.sayda.twilight_lib.capabilities.TrailsData;
import mc.sayda.twilight_lib.config.TwilightConfig;
import mc.sayda.twilight_lib.cosmetics.CosmeticManager;
import mc.sayda.twilight_lib.cosmetics.EffectType;
import mc.sayda.twilight_lib.cosmetics.TrailType;
import mc.sayda.twilight_lib.network.NetworkHandler;
import mc.sayda.twilight_lib.network.SyncAddonsPacket;
import mc.sayda.twilight_lib.network.SyncEffectsPacket;
import mc.sayda.twilight_lib.network.SyncModelVariantPacket;
import mc.sayda.twilight_lib.network.SyncMorphPacket;
import mc.sayda.twilight_lib.network.SyncTrailsPacket;
import mc.sayda.twilight_lib.supporter.SupporterService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class TwilightLibCommands {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String NO_TARGET_MESSAGE = "This command can only be used by players or must specify a target.";
    private static final String INVALID_COLOR_MESSAGE =
            "Invalid color format. Use hex format: #RRGGBB or RRGGBB (e.g., #FF5733 or FF5733)";

    // Living entity types for morph suggestions, rebuilt when the registry size changes
    private static final Set<ResourceLocation> VALID_LIVING_ENTITIES = Collections.synchronizedSet(new HashSet<>());
    private static volatile boolean cacheInitialized = false;
    private static volatile int cachedRegistrySize = 0;

    private static final SuggestionProvider<CommandSourceStack> ENTITY_SUGGESTIONS = (context, builder) -> {
        var level = context.getSource().getLevel();
        if (level == null) {
            LOGGER.debug("Or, what. Cannot provide entity suggestions - no world context (console/command block)");
            return builder.buildFuture();
        }
        synchronized (TwilightLibCommands.class) {
            if (!cacheInitialized || shouldRefreshCache()) {
                initializeEntityCache(level);
            }
        }
        // A synchronizedSet still has to be locked by hand while streaming it
        synchronized (VALID_LIVING_ENTITIES) {
            return SharedSuggestionProvider.suggestResource(VALID_LIVING_ENTITIES.stream(), builder);
        }
    };

    private static final SuggestionProvider<CommandSourceStack> TRAIL_SUGGESTIONS = (context, builder) -> {
        for (TrailType type : TrailType.values()) {
            builder.suggest(type.getId());
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> EFFECT_SUGGESTIONS = (context, builder) -> {
        for (EffectType type : EffectType.values()) {
            builder.suggest(type.getId());
        }
        return builder.buildFuture();
    };

    public static final SuggestionProvider<CommandSourceStack> ADDON_SUGGESTIONS = (ctx, builder) -> {
        String remaining = builder.getRemaining().toLowerCase();
        for (String id : AddonRegistry.getAllAddonIds()) {
            if (id.toLowerCase().startsWith(remaining)) {
                builder.suggest(id);
            }
        }
        return builder.buildFuture();
    };

    private static final SuggestionProvider<CommandSourceStack> MODEL_VARIANT_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(new String[] { "steve", "alex" }, builder);

    private static boolean shouldRefreshCache() {
        int currentSize = BuiltInRegistries.ENTITY_TYPE.size();
        if (currentSize != cachedRegistrySize) {
            LOGGER.debug(
                    "There is another reality inside all of us. Maybe not you though. Entity registry changed: {} -> {}",
                    cachedRegistrySize, currentSize);
            return true;
        }
        return false;
    }

    /** Caches the living entity types once, and again if the registry size changes. */
    private static synchronized void initializeEntityCache(Level level) {
        if (cacheInitialized && cachedRegistrySize == BuiltInRegistries.ENTITY_TYPE.size()) {
            return;
        }
        if (cacheInitialized) {
            VALID_LIVING_ENTITIES.clear();
        }
        if (level == null) {
            return;
        }

        LOGGER.debug("Hi! My name is Zoe. Initializing entity type cache...");
        for (ResourceLocation rl : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (VALID_LIVING_ENTITIES.size() >= TwilightConfig.MAX_ENTITY_CACHE_SIZE.get()) {
                LOGGER.warn(
                        "Really?! Entity cache size limit reached ({}). Stopping cache initialization to prevent memory issues.",
                        TwilightConfig.MAX_ENTITY_CACHE_SIZE.get());
                break;
            }

            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
            if (type == null || type == EntityType.PLAYER)
                continue;

            // Anything outside MISC is a mob. MISC also has armor stands and such, so test those.
            if (type.getCategory() != MobCategory.MISC) {
                VALID_LIVING_ENTITIES.add(rl);
                continue;
            }

            Entity testEntity = null;
            try {
                testEntity = type.create(level);
                if (testEntity instanceof LivingEntity) {
                    VALID_LIVING_ENTITIES.add(rl);
                }
            } catch (Exception e) {
                // Some entities can't be created this way, just skip them
            } finally {
                if (testEntity != null) {
                    try {
                        testEntity.discard();
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        cachedRegistrySize = BuiltInRegistries.ENTITY_TYPE.size();
        cacheInitialized = true;
        LOGGER.info("What's your name? Entity type cache initialized with {} living entities",
                VALID_LIVING_ENTITIES.size());
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String alias : new String[] { "twilightlib", "tl" }) {
            dispatcher.register(Commands.literal(alias)
                    .requires(src -> src.hasPermission(2))
                    .then(morphCommand())
                    .then(unmorphCommand())
                    .then(morphTintCommand())
                    .then(trailsCommand())
                    .then(effectsCommand())
                    .then(addonsCommand())
                    .then(modelCommand())
                    .then(Commands.literal("reload")
                            .executes(ctx -> executeReload(ctx.getSource()))));
        }
    }

    private static ServerPlayer self(CommandContext<CommandSourceStack> ctx) {
        return CommandUtils.getTargetPlayer(ctx.getSource());
    }

    private static ServerPlayer targetArg(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return EntityArgument.getPlayer(ctx, "target");
    }

    private static LiteralArgumentBuilder<CommandSourceStack> morphCommand() {
        return Commands.literal("morph")
                .then(Commands.argument("entity", ResourceLocationArgument.id())
                        .suggests(ENTITY_SUGGESTIONS)
                        .executes(ctx -> executeMorph(ctx.getSource(), self(ctx),
                                ResourceLocationArgument.getId(ctx, "entity"), false))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> executeMorph(ctx.getSource(), targetArg(ctx),
                                        ResourceLocationArgument.getId(ctx, "entity"), false))
                                .then(Commands.argument("hidenametag", BoolArgumentType.bool())
                                        .executes(ctx -> executeMorph(ctx.getSource(), targetArg(ctx),
                                                ResourceLocationArgument.getId(ctx, "entity"),
                                                BoolArgumentType.getBool(ctx, "hidenametag"))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> unmorphCommand() {
        return Commands.literal("unmorph")
                .executes(ctx -> executeUnmorph(ctx.getSource(), self(ctx)))
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> executeUnmorph(ctx.getSource(), targetArg(ctx))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> morphTintCommand() {
        return Commands.literal("morphtint")
                .then(Commands.argument("color", StringArgumentType.string())
                        .executes(ctx -> executeSetMorphTint(ctx.getSource(), self(ctx),
                                StringArgumentType.getString(ctx, "color"), false))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> executeSetMorphTint(ctx.getSource(), targetArg(ctx),
                                        StringArgumentType.getString(ctx, "color"), false))
                                .then(Commands.argument("persistent", BoolArgumentType.bool())
                                        .executes(ctx -> executeSetMorphTint(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "color"),
                                                BoolArgumentType.getBool(ctx, "persistent"))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> trailsCommand() {
        return Commands.literal("trails")
                .then(Commands.literal("equip")
                        .then(Commands.argument("trail", StringArgumentType.string())
                                .suggests(TRAIL_SUGGESTIONS)
                                .executes(ctx -> executeEquipTrail(ctx.getSource(), self(ctx),
                                        StringArgumentType.getString(ctx, "trail"), false))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> executeEquipTrail(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "trail"), false))
                                        .then(Commands.argument("persistent", BoolArgumentType.bool())
                                                .executes(ctx -> executeEquipTrail(ctx.getSource(), targetArg(ctx),
                                                        StringArgumentType.getString(ctx, "trail"),
                                                        BoolArgumentType.getBool(ctx, "persistent")))))))
                .then(Commands.literal("unequip")
                        .then(Commands.argument("trail", StringArgumentType.string())
                                .suggests(TRAIL_SUGGESTIONS)
                                .executes(ctx -> executeUnequipTrail(ctx.getSource(), self(ctx),
                                        StringArgumentType.getString(ctx, "trail")))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> executeUnequipTrail(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "trail"))))))
                .then(Commands.literal("list")
                        .executes(ctx -> executeListTrails(ctx.getSource())));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> effectsCommand() {
        return Commands.literal("effects")
                .then(Commands.literal("equip")
                        .then(Commands.argument("effect", StringArgumentType.string())
                                .suggests(EFFECT_SUGGESTIONS)
                                .executes(ctx -> executeEquipEffect(ctx.getSource(), self(ctx),
                                        StringArgumentType.getString(ctx, "effect"), false))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> executeEquipEffect(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "effect"), false))
                                        .then(Commands.argument("persistent", BoolArgumentType.bool())
                                                .executes(ctx -> executeEquipEffect(ctx.getSource(), targetArg(ctx),
                                                        StringArgumentType.getString(ctx, "effect"),
                                                        BoolArgumentType.getBool(ctx, "persistent")))))))
                .then(Commands.literal("unequip")
                        .then(Commands.argument("effect", StringArgumentType.string())
                                .suggests(EFFECT_SUGGESTIONS)
                                .executes(ctx -> executeUnequipEffect(ctx.getSource(), self(ctx),
                                        StringArgumentType.getString(ctx, "effect")))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> executeUnequipEffect(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "effect"))))))
                .then(Commands.literal("list")
                        .executes(ctx -> executeListEffects(ctx.getSource())));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> addonsCommand() {
        return Commands.literal("addons")
                .then(Commands.literal("list")
                        .executes(ctx -> executeListAddons(ctx.getSource())))
                .then(Commands.literal("equip")
                        .then(Commands.argument("addon", StringArgumentType.string())
                                .suggests(ADDON_SUGGESTIONS)
                                .executes(ctx -> executeEquipAddon(ctx.getSource(), self(ctx),
                                        StringArgumentType.getString(ctx, "addon"), false))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> executeEquipAddon(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "addon"), false))
                                        .then(Commands.argument("persistent", BoolArgumentType.bool())
                                                .executes(ctx -> executeEquipAddon(ctx.getSource(), targetArg(ctx),
                                                        StringArgumentType.getString(ctx, "addon"),
                                                        BoolArgumentType.getBool(ctx, "persistent")))))))
                .then(Commands.literal("unequip")
                        .then(Commands.argument("addon", StringArgumentType.string())
                                .suggests(ADDON_SUGGESTIONS)
                                .executes(ctx -> executeUnequipAddon(ctx.getSource(), self(ctx),
                                        StringArgumentType.getString(ctx, "addon")))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> executeUnequipAddon(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "addon"))))))
                .then(Commands.literal("clear")
                        .executes(ctx -> executeClearAddons(ctx.getSource(), self(ctx)))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> executeClearAddons(ctx.getSource(), targetArg(ctx)))))
                .then(Commands.literal("tint")
                        .then(Commands.argument("addon", StringArgumentType.string())
                                .suggests(ADDON_SUGGESTIONS)
                                .then(Commands.argument("color", StringArgumentType.string())
                                        .executes(ctx -> executeSetAddonTint(ctx.getSource(), self(ctx),
                                                StringArgumentType.getString(ctx, "addon"),
                                                StringArgumentType.getString(ctx, "color")))
                                        .then(Commands.argument("target", EntityArgument.player())
                                                .executes(ctx -> executeSetAddonTint(ctx.getSource(), targetArg(ctx),
                                                        StringArgumentType.getString(ctx, "addon"),
                                                        StringArgumentType.getString(ctx, "color")))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> modelCommand() {
        return Commands.literal("model")
                .then(Commands.literal("set")
                        .then(Commands.argument("variant", StringArgumentType.string())
                                .suggests(MODEL_VARIANT_SUGGESTIONS)
                                .executes(ctx -> executeSetModelVariant(ctx.getSource(), self(ctx),
                                        StringArgumentType.getString(ctx, "variant")))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> executeSetModelVariant(ctx.getSource(), targetArg(ctx),
                                                StringArgumentType.getString(ctx, "variant"))))))
                .then(Commands.literal("clear")
                        .executes(ctx -> executeClearModelVariant(ctx.getSource(), self(ctx)))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> executeClearModelVariant(ctx.getSource(), targetArg(ctx)))));
    }

    /** Sends the "no target" failure and returns true when there is nobody to act on. */
    private static boolean missingTarget(CommandSourceStack source, ServerPlayer target) {
        if (target == null) {
            source.sendFailure(Component.literal(NO_TARGET_MESSAGE));
            return true;
        }
        return false;
    }

    private static boolean isIdTooLong(CommandSourceStack source, String id, String kind) {
        if (id != null && id.length() <= TwilightConfig.MAX_COSMETIC_ID_LENGTH.get()) {
            return false;
        }
        source.sendFailure(Component.literal("Or, what. " + kind + " ID too long (max "
                + TwilightConfig.MAX_COSMETIC_ID_LENGTH.get() + " characters)"));
        LOGGER.warn("Or, what. Rejected oversized {} ID (length: {}, max: {})", kind.toLowerCase(),
                id == null ? 0 : id.length(), TwilightConfig.MAX_COSMETIC_ID_LENGTH.get());
        return true;
    }

    /** Returns the six hex digits without the optional '#', or null after reporting bad input. */
    private static String parseHexColor(CommandSourceStack source, String colorHex) {
        if (colorHex == null || colorHex.length() > TwilightConfig.MAX_HEX_COLOR_LENGTH.get()) {
            source.sendFailure(Component.literal("Or, what. Hex color string too long (max "
                    + TwilightConfig.MAX_HEX_COLOR_LENGTH.get() + " characters)"));
            LOGGER.warn("Or, what. Rejected oversized hex color string (length: {}, max: {})",
                    colorHex == null ? 0 : colorHex.length(), TwilightConfig.MAX_HEX_COLOR_LENGTH.get());
            return null;
        }

        String hexString = colorHex.startsWith("#") ? colorHex.substring(1) : colorHex;
        if (!hexString.matches("[0-9A-Fa-f]{6}")) {
            source.sendFailure(Component.literal(INVALID_COLOR_MESSAGE));
            return null;
        }
        return hexString;
    }

    private static int executeMorph(CommandSourceStack source, ServerPlayer target, ResourceLocation rl,
            boolean hideNametag) {
        if (missingTarget(source, target)) {
            return 0;
        }

        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
        if (type == null || type == EntityType.PLAYER) {
            source.sendFailure(Component.literal("Invalid entity type: " + rl));
            LOGGER.warn("Or, what. {}", rl);
            return 0;
        }

        // Spawn a throwaway instance to make sure it's actually a LivingEntity
        Entity testEntity = type.create(target.serverLevel());
        if (testEntity == null) {
            source.sendFailure(Component.literal("Failed to create entity: " + rl));
            LOGGER.error("How did I?! Uuuughh! Critical failure creating test entity for type: {}", rl);
            return 0;
        }

        try {
            if (!(testEntity instanceof LivingEntity)) {
                source.sendFailure(Component.literal("Entity must be a LivingEntity."));
                LOGGER.warn("Is this the best physical representation you can manifest? {}", rl);
                return 0;
            }
        } finally {
            try {
                testEntity.discard();
            } catch (Exception e) {
                LOGGER.error("How did I?! Uuuughh! Failed to discard test entity for {}: {}", rl, e.getMessage());
            }
        }

        setMorph(source, target, Optional.of(rl), hideNametag);
        LOGGER.debug("Here you go! {} morphed into {} (nametag hidden: {})",
                target.getGameProfile().getName(), rl, hideNametag);
        return 1;
    }

    private static int executeUnmorph(CommandSourceStack source, ServerPlayer target) {
        if (missingTarget(source, target)) {
            return 0;
        }
        setMorph(source, target, Optional.empty(), false);
        return 1;
    }

    private static void setMorph(CommandSourceStack source, ServerPlayer target, Optional<ResourceLocation> morphType,
            boolean hideNametag) {
        IMorph morph = DataUtils.getMorphData(target);
        if (morph == null) {
            source.sendFailure(Component
                    .literal("Or, what. Player " + target.getName().getString() + " has no morph data!"));
            LOGGER.error("Or, what. Cannot set morph for {} - morph data not present", target.getName().getString());
            return;
        }

        // Still update when only the nametag flag changes
        if (morph.getEntityType().equals(morphType) && morph.isNametagHidden() == hideNametag) {
            LOGGER.debug("Yeah? Well... {} is already morphed as {}, skipping unnecessary update",
                    target.getGameProfile().getName(), morphType.map(ResourceLocation::toString).orElse("none"));
            return;
        }

        morph.setEntityType(morphType);
        morph.setNametagHidden(hideNametag);

        // A temporary tint only lasts for the current morph
        if (morphType.isEmpty() && !morph.isTintPersistent()) {
            morph.setTint(0xFFFFFF, true);
        }

        // serialize() leaves out the entity when unmorphed and any non-persistent tint
        DataUtils.getPersistentData(target).put(TwilightConstants.NBT_MORPH, morph.serialize());
        if (morphType.isEmpty()) {
            LOGGER.debug("Time to change! {} has been unmorphed", target.getGameProfile().getName());
        }

        NetworkHandler.sendMorphToAll(SyncMorphPacket.of(target.getUUID(), morphType, hideNametag, morph.getTint()));
        target.refreshDimensions();

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            if (morphType.isPresent()) {
                String nametagStatus = hideNametag ? " (nametag hidden)" : " (nametag visible)";
                source.sendSuccess(() -> Component.literal(
                        "Morph '" + morphType.get() + "' set for " + target.getGameProfile().getName() + nametagStatus),
                        true);
            } else {
                source.sendSuccess(
                        () -> Component.literal("Morph removed for " + target.getGameProfile().getName()), true);
            }
        }
    }

    private static int executeSetMorphTint(CommandSourceStack source, ServerPlayer target, String colorHex,
            boolean persistent) {
        if (missingTarget(source, target)) {
            return 0;
        }
        String hexString = parseHexColor(source, colorHex);
        if (hexString == null) {
            return 0;
        }
        int color = Integer.parseInt(hexString, 16);

        IMorph morph = DataUtils.getMorphData(target);
        if (morph == null) {
            source.sendFailure(Component
                    .literal("Or, what. Player " + target.getName().getString() + " has no morph data!"));
            LOGGER.error("Or, what. Cannot set morph tint for {} - morph data not present",
                    target.getName().getString());
            return 0;
        }

        morph.setTint(color, persistent);
        DataUtils.getPersistentData(target).put(TwilightConstants.NBT_MORPH, morph.serialize());
        NetworkHandler.sendMorphToAll(
                SyncMorphPacket.of(target.getUUID(), morph.getEntityType(), morph.isNametagHidden(), color));
        LOGGER.debug("Oooooh! Pretty! {} set morph tint to #{} (persistent: {})",
                target.getGameProfile().getName(), hexString.toUpperCase(), persistent);

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            String persistMode = persistent ? " (persistent)" : " (temporary)";
            source.sendSuccess(() -> Component.literal("Morph tint color #" + hexString.toUpperCase()
                    + " set for " + target.getGameProfile().getName() + persistMode), true);
        }
        return 1;
    }

    private static int executeEquipTrail(CommandSourceStack source, ServerPlayer target, String trailId,
            boolean persistent) {
        if (missingTarget(source, target) || isIdTooLong(source, trailId, "Trail")) {
            return 0;
        }

        if (TrailType.fromId(trailId) == null) {
            source.sendFailure(Component.literal("Invalid trail type: " + trailId));
            return 0;
        }

        var trails = DataUtils.getTrailsData(target);
        if (trails == null) {
            source.sendFailure(Component
                    .literal("Or, what. Player " + target.getName().getString() + " has no trails data!"));
            LOGGER.error("Or, what. Cannot equip trail for {} - trails data not present", target.getName().getString());
            return 0;
        }
        if (trails.isTrailActive(trailId)) {
            LOGGER.debug("Yeah? Well... {} already has trail '{}' active, skipping unnecessary update",
                    target.getGameProfile().getName(), trailId);
            return 1;
        }

        ((TrailsData) trails).setActiveTrail(trailId, true, persistent);
        DataUtils.getPersistentData(target).put(TwilightConstants.NBT_TRAILS, trails.serialize());
        NetworkHandler.sendTrailsToAll(new SyncTrailsPacket(target.getUUID(), trails.getActiveTrails()));

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            String persistMode = persistent ? " (persistent)" : " (temporary)";
            source.sendSuccess(() -> Component.literal(
                    "Trail '" + trailId + "' equipped for " + target.getGameProfile().getName() + persistMode), true);
        }
        return 1;
    }

    private static int executeListTrails(CommandSourceStack source) {
        String[] trailIds = Arrays.stream(TrailType.values()).map(TrailType::getId).toArray(String[]::new);
        if (trailIds.length == 0) {
            source.sendSuccess(() -> Component.literal("No trails registered"), false);
        } else {
            source.sendSuccess(() -> Component.literal("Available trails: " + String.join(", ", trailIds)), false);
        }
        return 1;
    }

    private static int executeUnequipTrail(CommandSourceStack source, ServerPlayer target, String trailId) {
        if (missingTarget(source, target) || isIdTooLong(source, trailId, "Trail")) {
            return 0;
        }

        var trails = DataUtils.getTrailsData(target);
        if (trails == null) {
            source.sendFailure(Component
                    .literal("Or, what. Player " + target.getName().getString() + " has no trails data!"));
            LOGGER.error("Or, what. Cannot unequip trail for {} - trails data not present",
                    target.getName().getString());
            return 0;
        }

        // Admins can remove a trail no matter where it came from
        ((TrailsData) trails).forceUnequipTrail(trailId);
        DataUtils.getPersistentData(target).put(TwilightConstants.NBT_TRAILS, trails.serialize());
        NetworkHandler.sendTrailsToAll(new SyncTrailsPacket(target.getUUID(), trails.getActiveTrails()));

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            source.sendSuccess(() -> Component.literal(
                    "Trail '" + trailId + "' unequipped for " + target.getGameProfile().getName()), true);
        }
        return 1;
    }

    private static int executeEquipEffect(CommandSourceStack source, ServerPlayer target, String effectId,
            boolean persistent) {
        if (missingTarget(source, target) || isIdTooLong(source, effectId, "Effect")) {
            return 0;
        }

        if (EffectType.fromId(effectId) == null) {
            source.sendFailure(Component.literal("Invalid effect type: " + effectId));
            LOGGER.warn("Or, what. Unknown effect type requested: {}", effectId);
            return 0;
        }

        var effects = DataUtils.getEffectsData(target);
        if (effects == null) {
            source.sendFailure(Component
                    .literal("Or, what. Player " + target.getName().getString() + " has no effects data!"));
            LOGGER.error("Or, what. Cannot equip effect for {} - effects data not present",
                    target.getName().getString());
            return 0;
        }
        if (effects.isEffectActive(effectId)) {
            LOGGER.debug("Yeah? Well... {} already has effect '{}' active, skipping unnecessary update",
                    target.getGameProfile().getName(), effectId);
            return 1;
        }

        ((EffectsData) effects).setActiveEffect(effectId, true, persistent);
        DataUtils.getPersistentData(target).put(TwilightConstants.NBT_EFFECTS, effects.serialize());
        NetworkHandler.sendEffectsToAll(new SyncEffectsPacket(target.getUUID(), effects.getActiveEffects()));

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            String persistMode = persistent ? " (persistent)" : " (temporary)";
            source.sendSuccess(() -> Component.literal(
                    "Effect '" + effectId + "' equipped for " + target.getGameProfile().getName() + persistMode), true);
        }
        return 1;
    }

    private static int executeUnequipEffect(CommandSourceStack source, ServerPlayer target, String effectId) {
        if (missingTarget(source, target) || isIdTooLong(source, effectId, "Effect")) {
            return 0;
        }

        var effects = DataUtils.getEffectsData(target);
        if (effects == null) {
            source.sendFailure(Component
                    .literal("Or, what. Player " + target.getName().getString() + " has no effects data!"));
            LOGGER.error("Or, what. Cannot unequip effect for {} - effects data not present",
                    target.getName().getString());
            return 0;
        }

        // Admins can remove an effect no matter where it came from
        ((EffectsData) effects).forceUnequipEffect(effectId);
        DataUtils.getPersistentData(target).put(TwilightConstants.NBT_EFFECTS, effects.serialize());
        NetworkHandler.sendEffectsToAll(new SyncEffectsPacket(target.getUUID(), effects.getActiveEffects()));

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            source.sendSuccess(() -> Component.literal(
                    "Effect '" + effectId + "' unequipped for " + target.getGameProfile().getName()), true);
        }
        return 1;
    }

    private static int executeListEffects(CommandSourceStack source) {
        String[] effectIds = Arrays.stream(EffectType.values()).map(EffectType::getId).toArray(String[]::new);
        if (effectIds.length == 0) {
            source.sendSuccess(() -> Component.literal("No effects registered"), false);
        } else {
            source.sendSuccess(() -> Component.literal("Available effects: " + String.join(", ", effectIds)), false);
        }
        return 1;
    }

    private static int executeReload(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("Reloading Twilight Lib..."), true);
        LOGGER.info("Hey, whatcha doing? Admin {} initiated reload command", source.getTextName());

        try {
            source.sendSuccess(() -> Component.literal("Fetching supporter data from GitHub..."), false);
            // The fetch finishes on a worker thread, player data must be touched on the server thread
            SupporterService.forceRefresh().thenRun(() -> source.getServer().execute(() -> {
                source.sendSuccess(() -> Component.literal("✓ Supporter data reloaded successfully!"), false);
                LOGGER.info("Gotcha! Now that was more sparkles. Supporter data reloaded via command");

                List<ServerPlayer> players = source.getServer().getPlayerList().getPlayers();
                for (ServerPlayer player : players) {
                    CosmeticManager.resyncAll(player);
                }
                int count = players.size();
                source.sendSuccess(() -> Component.literal("✓ Re-synced cosmetics for " + count + " online players"),
                        false);
                LOGGER.info("Time to change! Re-synced cosmetics for {} online players", count);
            })).exceptionally(ex -> {
                source.sendFailure(Component.literal("✗ Failed to reload supporter data: " + ex.getMessage()));
                LOGGER.error("Dang! Failed to reload supporter data via command: {}", ex.getMessage());
                return null;
            });

            source.sendSuccess(() -> Component.literal("Refreshing entity cache..."), false);
            synchronized (VALID_LIVING_ENTITIES) {
                VALID_LIVING_ENTITIES.clear();
                cacheInitialized = false;
                cachedRegistrySize = 0;
            }
            if (source.getLevel() != null) {
                initializeEntityCache(source.getLevel());
                source.sendSuccess(() -> Component.literal(
                        "✓ Entity cache refreshed with " + VALID_LIVING_ENTITIES.size() + " living entities"), false);
                LOGGER.info("THAT WAS AWESOME-AWESOME! Right? Entity cache refreshed via command");
            }

            source.sendSuccess(() -> Component.literal("Twilight Lib reload complete!"), true);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("Reload failed: " + e.getMessage()));
            LOGGER.error("Oh, farn it! Reload command failed: {}", e.getMessage(), e);
            return 0;
        }
    }

    private static int executeListAddons(CommandSourceStack source) {
        List<String> addonIds = AddonRegistry.getAllAddonIds();
        if (addonIds.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No addons registered"), false);
        } else {
            source.sendSuccess(() -> Component.literal("Available addons: " + String.join(", ", addonIds)), false);
        }
        return 1;
    }

    private static void saveAndSyncAddons(ServerPlayer target, IAddons addons) {
        DataUtils.getPersistentData(target).put(TwilightConstants.NBT_ADDONS, addons.serialize());
        NetworkHandler.sendAddonsToAll(new SyncAddonsPacket(target.getUUID(), addons.getActiveAddons(),
                addons.getExternalGrants(), addons.getAllAddonTints()));
    }

    private static int executeEquipAddon(CommandSourceStack source, ServerPlayer target, String addonId,
            boolean persistent) {
        if (missingTarget(source, target)) {
            return 0;
        }

        // exists() rather than hasAddon(): the server may not have the addon's
        // required mods (like CreRaces), the client decides whether to render it.
        if (!AddonRegistry.exists(addonId)) {
            source.sendFailure(Component.literal("Unknown addon: " + addonId));
            LOGGER.warn("Or, what. Unknown addon requested: {}", addonId);
            return 0;
        }

        var addons = DataUtils.getAddonsData(target);
        if (addons == null) {
            return 0;
        }
        if (addons.isAddonActive(addonId)) {
            LOGGER.debug("Yeah? Well... {} already has addon '{}' active, skipping unnecessary update",
                    target.getGameProfile().getName(), addonId);
            return 1;
        }

        ((AddonsData) addons).setActiveAddon(addonId, true, persistent);
        saveAndSyncAddons(target, addons);
        LOGGER.debug("Time to change! {} activated addon: {} (persistent: {})",
                target.getGameProfile().getName(), addonId, persistent);

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            String persistMode = persistent ? " (persistent)" : " (temporary)";
            source.sendSuccess(() -> Component.literal(
                    "Addon '" + addonId + "' equipped for " + target.getGameProfile().getName() + persistMode), true);
        }
        return 1;
    }

    private static int executeUnequipAddon(CommandSourceStack source, ServerPlayer target, String addonId) {
        if (missingTarget(source, target)) {
            return 0;
        }
        var addons = DataUtils.getAddonsData(target);
        if (addons == null) {
            return 0;
        }

        // Admins can remove an addon no matter where it came from
        ((AddonsData) addons).forceUnequipAddon(addonId);
        saveAndSyncAddons(target, addons);
        LOGGER.debug("Time to change! {} deactivated addon: {}", target.getGameProfile().getName(), addonId);

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            source.sendSuccess(() -> Component.literal(
                    "Addon '" + addonId + "' unequipped for " + target.getGameProfile().getName()), true);
        }
        return 1;
    }

    private static int executeClearAddons(CommandSourceStack source, ServerPlayer target) {
        if (missingTarget(source, target)) {
            return 0;
        }
        var addons = DataUtils.getAddonsData(target);
        if (addons == null) {
            return 0;
        }

        addons.clearActiveAddons();
        saveAndSyncAddons(target, addons);
        LOGGER.debug("Time to change! Cleared all active addons for {}", target.getGameProfile().getName());

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            source.sendSuccess(() -> Component.literal("All addons cleared for " + target.getGameProfile().getName()),
                    true);
        }
        return 1;
    }

    private static int executeSetModelVariant(CommandSourceStack source, ServerPlayer target, String variant) {
        if (missingTarget(source, target)) {
            return 0;
        }

        String normalized = variant.toLowerCase();
        if (!normalized.equals("steve") && !normalized.equals("alex")) {
            source.sendFailure(Component.literal("Invalid model variant: " + variant + ". Must be 'steve' or 'alex'."));
            return 0;
        }

        IModelVariant modelVariant = DataUtils.getModelVariantData(target);
        if (modelVariant == null) {
            return 0;
        }

        if (modelVariant.hasCustomVariant() && modelVariant.getModelVariant().equals(normalized)) {
            LOGGER.debug("Yeah? Well... {} already has model variant '{}', skipping unnecessary update",
                    target.getGameProfile().getName(), normalized);
            if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
                source.sendSuccess(() -> Component.literal(
                        "Model variant '" + normalized + "' set for " + target.getGameProfile().getName()), true);
            }
            return 1;
        }

        try {
            modelVariant.setModelVariant(normalized);
            DataUtils.getPersistentData(target).put(TwilightConstants.NBT_MODEL_VARIANT, modelVariant.serialize());
            NetworkHandler.sendModelVariantToAll(SyncModelVariantPacket.of(target.getUUID(), modelVariant));
            LOGGER.debug("Time to change! {} changed model variant to {}", target.getGameProfile().getName(),
                    normalized);
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("Error setting model variant: " + e.getMessage()));
            LOGGER.error("How did I?! Uuuughh! Failed to set model variant for {}: {}",
                    target.getGameProfile().getName(), e.getMessage());
        }

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            source.sendSuccess(() -> Component.literal(
                    "Model variant '" + normalized + "' set for " + target.getGameProfile().getName()), true);
        }
        return 1;
    }

    private static int executeClearModelVariant(CommandSourceStack source, ServerPlayer target) {
        if (missingTarget(source, target)) {
            return 0;
        }
        IModelVariant modelVariant = DataUtils.getModelVariantData(target);
        if (modelVariant == null) {
            return 0;
        }

        modelVariant.clearCustomVariant();
        DataUtils.getPersistentData(target).remove(TwilightConstants.NBT_MODEL_VARIANT);
        NetworkHandler.sendModelVariantToAll(SyncModelVariantPacket.of(target.getUUID(), modelVariant));
        LOGGER.debug("Time to change! {} cleared custom model variant", target.getGameProfile().getName());

        if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
            source.sendSuccess(
                    () -> Component.literal("Model variant cleared for " + target.getGameProfile().getName()), true);
        }
        return 1;
    }

    private static int executeSetAddonTint(CommandSourceStack source, ServerPlayer target, String addonId,
            String colorHex) {
        if (missingTarget(source, target)) {
            return 0;
        }
        String hexString = parseHexColor(source, colorHex);
        if (hexString == null) {
            return 0;
        }
        int color = Integer.parseInt(hexString, 16);

        boolean allAddons = addonId.equalsIgnoreCase("all");
        if (!allAddons && !AddonRegistry.exists(addonId)) {
            source.sendFailure(Component.literal("Unknown addon: " + addonId));
            LOGGER.warn("Or, what. Unknown addon requested for tint: {}", addonId);
            return 0;
        }

        var addons = DataUtils.getAddonsData(target);

        if (allAddons) {
            Set<String> activeAddons = addons.getActiveAddons();
            if (activeAddons.isEmpty()) {
                source.sendFailure(Component.literal("No active addons to tint."));
                return 0;
            }

            for (String activeAddon : activeAddons) {
                addons.setAddonTint(activeAddon, color);
            }
            saveAndSyncAddons(target, addons);
            LOGGER.debug("Bulk tint set for {} active addons to #{}", activeAddons.size(), hexString.toUpperCase());

            if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
                source.sendSuccess(() -> Component.literal("Set tint #" + hexString.toUpperCase() + " for "
                        + activeAddons.size() + " active addon(s) on " + target.getGameProfile().getName()), true);
            }
        } else {
            addons.setAddonTint(addonId, color);
            saveAndSyncAddons(target, addons);
            LOGGER.debug("Oooooh! Pretty! {} set tint for addon '{}' to #{}", target.getGameProfile().getName(),
                    addonId, hexString.toUpperCase());

            if (CommandUtils.shouldSendFeedbackToSource(source, target)) {
                source.sendSuccess(() -> Component.literal("Tint color #" + hexString.toUpperCase()
                        + " set for addon '" + addonId + "' on " + target.getGameProfile().getName()), true);
            }
        }
        return 1;
    }
}
