package mc.sayda.twilight_lib.addon;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.api.addon.IAddon;
import mc.sayda.twilight_lib.api.addon.IAddonRegistry;
import mc.sayda.twilight_lib.cosmetics.ModRequirement;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Registry of player addon models (tails, wings, ears and so on).
 *
 * @author SaydaGames (mc_jojo3)
 */
public class AddonRegistry implements IAddonRegistry {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AddonRegistry INSTANCE = new AddonRegistry();

    static {
        IAddonRegistry.AddonRegistryPlaceholder.INSTANCE = INSTANCE;
    }

    public static AddonRegistry getInstance() {
        return INSTANCE;
    }

    // Models registered through the static registerAddon methods
    private static final Map<String, AddonModelInfo> ADDONS = new ConcurrentHashMap<>();
    // Server-safe metadata, filled on both sides
    private static final Map<String, LogicalAddon> LOGICAL_ADDONS = new ConcurrentHashMap<>();

    private final Map<ResourceLocation, IAddon> apiAddons = new ConcurrentHashMap<>();

    // Hardcoded since the config isn't loaded yet during mod construction
    private static final int MAX_ID_LENGTH = 128;
    private static final int MAX_REGISTRY_SIZE = 1000;

    /** Registers an addon, optionally textured with the player's skin. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, false, false,
                false, Set.of());
    }

    /** Registers an addon with its own texture. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, false, false, false, false,
                Set.of());
    }

    /** Registers an addon, optionally skin-textured and translucent. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, translucent,
                false, false, Set.of());
    }

    /** Registers an addon with the common render options. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent,
            boolean hidePlayerModel) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, translucent,
                hidePlayerModel, false, Set.of());
    }

    /** Registers an addon with every render option but no required mods. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent,
            boolean hidePlayerModel,
            boolean forceAllTranslucent) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, translucent,
                hidePlayerModel, forceAllTranslucent, Set.of());
    }

    /** Registers an addon with render options and required mods. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent,
            boolean hidePlayerModel,
            boolean forceAllTranslucent,
            Set<String> modTags) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, translucent,
                hidePlayerModel, forceAllTranslucent, modTags, Set.of());
    }

    /** Registers an addon that hides no other addons and has no tint mask. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent,
            boolean hidePlayerModel,
            boolean forceAllTranslucent,
            Set<String> modTags,
            Set<BodyPart> hiddenBodyParts) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, translucent,
                hidePlayerModel, forceAllTranslucent, modTags, hiddenBodyParts, Set.of());
    }

    /** Registers an addon without a tint mask. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent,
            boolean hidePlayerModel,
            boolean forceAllTranslucent,
            Set<String> modTags,
            Set<BodyPart> hiddenBodyParts,
            Set<String> hiddenAddons) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, translucent,
                hidePlayerModel, forceAllTranslucent, modTags, hiddenBodyParts, hiddenAddons, null);
    }

    /** Registers an addon with a tint mask that hides no other addons. */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent,
            boolean hidePlayerModel,
            boolean forceAllTranslucent,
            Set<String> modTags,
            Set<BodyPart> hiddenBodyParts,
            ResourceLocation maskTexture) {
        registerAddon(id, layerLocation, layerDefinitionSupplier, modelFactory, texture, usePlayerSkin, translucent,
                hidePlayerModel, forceAllTranslucent, modTags, hiddenBodyParts, Set.of(), maskTexture);
    }

    /**
     * Registers an addon with every option.
     *
     * @param texture             addon texture, ignored when usePlayerSkin is set
     * @param usePlayerSkin       draw it with the player's skin instead
     * @param translucent         draw it at 50% opacity
     * @param hidePlayerModel     hide the player model (name tag and shadow stay)
     * @param forceAllTranslucent draw every other active addon at 50% opacity
     * @param modTags             mods it needs, any one is enough (empty = always loads)
     * @param hiddenBodyParts     player parts hidden while it's worn
     * @param hiddenAddons        other addons not drawn while it's worn (bare ids mean twilight_lib:)
     * @param maskTexture         tint mask (alpha = tint strength), or null for a flat tint
     */
    public static void registerAddon(String id, ModelLayerLocation layerLocation,
            Supplier<LayerDefinition> layerDefinitionSupplier,
            Function<ModelPart, ?> modelFactory,
            ResourceLocation texture,
            boolean usePlayerSkin,
            boolean translucent,
            boolean hidePlayerModel,
            boolean forceAllTranslucent,
            Set<String> modTags,
            Set<BodyPart> hiddenBodyParts,
            Set<String> hiddenAddons,
            ResourceLocation maskTexture) {
        if (id == null || id.trim().isEmpty()) {
            LOGGER.error("Or, what. Cannot register addon with null or empty ID");
            return;
        }

        if (id.length() > MAX_ID_LENGTH) {
            LOGGER.error("Or, what. Addon ID too long: {} chars (max {})", id.length(), MAX_ID_LENGTH);
            return;
        }

        if (ADDONS.size() >= MAX_REGISTRY_SIZE && !ADDONS.containsKey(id)) {
            LOGGER.error("Really?! Addon registry full ({} addons). Cannot register '{}'", ADDONS.size(), id);
            return;
        }

        // Fill in metadata from the logical registration so AddonInit doesn't have to repeat it
        LogicalAddon logical = LOGICAL_ADDONS.get(id);
        Set<String> effectiveModTags = modTags;
        Set<BodyPart> effectiveHiddenParts = hiddenBodyParts;

        if (logical != null) {
            if (effectiveModTags.isEmpty())
                effectiveModTags = logical.modTags();
            if (effectiveHiddenParts.isEmpty())
                effectiveHiddenParts = logical.hiddenBodyParts();
        } else {
            // Addons from other mods may only register here, so the server still needs to know about them
            registerLogical(id, modTags, hiddenBodyParts);
        }

        if (ADDONS.containsKey(id)) {
            LOGGER.warn("Really?! Addon '{}' already registered, overwriting...", id);
        }

        ADDONS.put(id, new AddonModelInfo(id, layerLocation, layerDefinitionSupplier, modelFactory, texture,
                usePlayerSkin, translucent, hidePlayerModel, forceAllTranslucent, effectiveModTags,
                effectiveHiddenParts, hiddenAddons, Optional.ofNullable(maskTexture)));

        String modInfo = effectiveModTags.isEmpty() ? "all mods" : String.join(", ", effectiveModTags);
        String partsInfo = effectiveHiddenParts.isEmpty() ? "none"
                : effectiveHiddenParts.stream().map(Enum::name).collect(Collectors.joining(", "));
        LOGGER.debug("What's your name? Registered addon: {} (mods: {}, hidden parts: {})", id, modInfo, partsInfo);
    }

    /** Registers only an addon's metadata. Safe to call on both server and client. */
    public static void registerLogical(String id, Set<String> modTags, Set<BodyPart> hiddenBodyParts) {
        if (id == null || id.trim().isEmpty())
            return;
        if (id.length() > MAX_ID_LENGTH)
            return;
        LOGICAL_ADDONS.put(id, new LogicalAddon(id, modTags, hiddenBodyParts));
    }

    @Override
    public void register(IAddon addon) {
        if (addon == null || addon.getId() == null) {
            LOGGER.error("Cannot register null addon or addon with null ID");
            return;
        }

        if (apiAddons.containsKey(addon.getId())) {
            LOGGER.warn("Addon '{}' already registered, overwriting...", addon.getId());
        }

        apiAddons.put(addon.getId(), addon);

        registerLogical(addon.getId().toString(), addon.getRequiredModIds(), addon.getHiddenBodyParts());
        // Built-in addons are also looked up by their bare path
        if (addon.getId().getNamespace().equals("twilight_lib")) {
            registerLogical(addon.getId().getPath(), addon.getRequiredModIds(), addon.getHiddenBodyParts());
        }
    }

    @Override
    public Optional<IAddon> get(ResourceLocation id) {
        IAddon addon = apiAddons.get(id);
        if (addon != null) {
            return Optional.of(addon);
        }

        if (ADDONS.containsKey(id.toString())) {
            AddonModelInfo info = ADDONS.get(id.toString());
            if (ModRequirement.shouldLoad(info.modTags())) {
                return Optional.of(info);
            }
        }

        // Ids without a namespace parse as minecraft:, so fall back to our own
        if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("twilight_lib")) {
            ResourceLocation twilightId = ResourceLocation.fromNamespaceAndPath("twilight_lib", id.getPath());
            if (apiAddons.containsKey(twilightId)) {
                return Optional.of(apiAddons.get(twilightId));
            }
            if (ADDONS.containsKey(twilightId.toString())) {
                AddonModelInfo info = ADDONS.get(twilightId.toString());
                if (ModRequirement.shouldLoad(info.modTags())) {
                    return Optional.of(info);
                }
            }
            if (ADDONS.containsKey(id.getPath())) {
                AddonModelInfo info = ADDONS.get(id.getPath());
                if (ModRequirement.shouldLoad(info.modTags())) {
                    return Optional.of(info);
                }
            }
        }

        return Optional.empty();
    }

    @Override
    public Collection<IAddon> getAll() {
        Set<IAddon> allAddons = new HashSet<>(apiAddons.values());
        ADDONS.values().stream()
                .filter(info -> ModRequirement.shouldLoad(info.modTags()))
                .forEach(allAddons::add);
        return new ArrayList<>(allAddons);
    }

    @Override
    public boolean contains(ResourceLocation id) {
        if (apiAddons.containsKey(id))
            return true;
        if (ADDONS.containsKey(id.toString()))
            return true;
        if (LOGICAL_ADDONS.containsKey(id.toString()))
            return true;
        if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("twilight_lib")) {
            String path = id.getPath();
            if (ADDONS.containsKey(path) || LOGICAL_ADDONS.containsKey(path))
                return true;
            ResourceLocation twilightId = ResourceLocation.fromNamespaceAndPath("twilight_lib", path);
            if (apiAddons.containsKey(twilightId))
                return true;
        }
        return false;
    }

    /** Looks up a model addon by string id, skipping ones whose required mods aren't loaded. */
    public static Optional<AddonModelInfo> getAddon(String id) {
        AddonModelInfo info = ADDONS.get(id);
        if (info != null && ModRequirement.shouldLoad(info.modTags())) {
            return Optional.of(info);
        }

        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null && (rl.getNamespace().equals("minecraft") || rl.getNamespace().equals("twilight_lib"))) {
            info = ADDONS.get(rl.getPath());
            if (info != null && ModRequirement.shouldLoad(info.modTags())) {
                return Optional.of(info);
            }
        }

        return Optional.empty();
    }

    /** Addon ids whose required mods are loaded, for autocomplete and player-facing lists. */
    public static List<String> getAllAddonIds() {
        Set<String> ids = new HashSet<>();

        ADDONS.entrySet().stream()
                .filter(entry -> ModRequirement.shouldLoad(entry.getValue().modTags()))
                .map(Map.Entry::getKey)
                .forEach(ids::add);

        LOGICAL_ADDONS.entrySet().stream()
                .filter(entry -> ModRequirement.shouldLoad(entry.getValue().modTags()))
                .map(Map.Entry::getKey)
                .forEach(ids::add);

        INSTANCE.apiAddons.entrySet().stream()
                .filter(entry -> ModRequirement.shouldLoad(entry.getValue().getRequiredModIds()))
                .map(entry -> entry.getKey().toString())
                .forEach(ids::add);

        // Built-in addons are listed by their short path too
        INSTANCE.apiAddons.entrySet().stream()
                .filter(entry -> entry.getKey().getNamespace().equals("twilight_lib"))
                .filter(entry -> ModRequirement.shouldLoad(entry.getValue().getRequiredModIds()))
                .map(entry -> entry.getKey().getPath())
                .forEach(ids::add);

        return ids.stream().sorted().toList();
    }

    /** Every registered addon id, even ones whose required mods aren't loaded. */
    public static Set<String> getAllAddonIdsUnfiltered() {
        Set<String> ids = new HashSet<>(ADDONS.keySet());
        ids.addAll(LOGICAL_ADDONS.keySet());
        INSTANCE.apiAddons.keySet().forEach(rl -> {
            ids.add(rl.toString());
            if (rl.getNamespace().equals("twilight_lib")) {
                ids.add(rl.getPath());
            }
        });
        return ids;
    }

    /** Model addons whose required mods are loaded. */
    public static Collection<AddonModelInfo> getAllAddons() {
        return ADDONS.values().stream()
                .filter(info -> ModRequirement.shouldLoad(info.modTags()))
                .collect(Collectors.toList());
    }

    /** Every model addon, unfiltered. Used when registering layers. */
    public static Collection<AddonModelInfo> getAllRegisteredAddons() {
        return new ArrayList<>(ADDONS.values());
    }

    /** Whether an addon is registered and its required mods are loaded. */
    public static boolean hasAddon(String id) {
        LogicalAddon logical = LOGICAL_ADDONS.get(id);
        if (logical != null) {
            return ModRequirement.shouldLoad(logical.modTags());
        }

        AddonModelInfo info = ADDONS.get(id);
        if (info != null) {
            return ModRequirement.shouldLoad(info.modTags());
        }

        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null) {
            IAddon addon = INSTANCE.apiAddons.get(rl);
            if (addon != null) {
                return ModRequirement.shouldLoad(addon.getRequiredModIds());
            }

            if (rl.getNamespace().equals("minecraft") || rl.getNamespace().equals("twilight_lib")) {
                String path = rl.getPath();

                LogicalAddon logicalPath = LOGICAL_ADDONS.get(path);
                if (logicalPath != null) {
                    return ModRequirement.shouldLoad(logicalPath.modTags());
                }
                AddonModelInfo infoPath = ADDONS.get(path);
                if (infoPath != null) {
                    return ModRequirement.shouldLoad(infoPath.modTags());
                }

                IAddon twilightAddon = INSTANCE.apiAddons
                        .get(ResourceLocation.fromNamespaceAndPath("twilight_lib", path));
                if (twilightAddon != null) {
                    return ModRequirement.shouldLoad(twilightAddon.getRequiredModIds());
                }
            }
        }

        IAddon pathOnly = INSTANCE.apiAddons.get(ResourceLocation.fromNamespaceAndPath("twilight_lib", id));
        if (pathOnly != null) {
            return ModRequirement.shouldLoad(pathOnly.getRequiredModIds());
        }

        return false;
    }

    /** Whether an addon is registered at all, ignoring mod requirements. */
    public static boolean exists(String id) {
        if (LOGICAL_ADDONS.containsKey(id) || ADDONS.containsKey(id)) {
            return true;
        }

        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null) {
            if (INSTANCE.apiAddons.containsKey(rl))
                return true;

            if (rl.getNamespace().equals("minecraft") || rl.getNamespace().equals("twilight_lib")) {
                String path = rl.getPath();
                if (LOGICAL_ADDONS.containsKey(path) || ADDONS.containsKey(path))
                    return true;
                if (INSTANCE.apiAddons.containsKey(ResourceLocation.fromNamespaceAndPath("twilight_lib", path)))
                    return true;
            }
        }

        return INSTANCE.apiAddons.containsKey(ResourceLocation.fromNamespaceAndPath("twilight_lib", id));
    }

    /** Clears every registration, for reloading. */
    public static void clear() {
        ADDONS.clear();
        LOGICAL_ADDONS.clear();
        INSTANCE.apiAddons.clear();
        LOGGER.debug("Time to change! Cleared all addon registrations");
    }
}
