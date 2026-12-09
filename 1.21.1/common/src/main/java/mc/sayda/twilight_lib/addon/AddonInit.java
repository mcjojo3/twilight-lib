package mc.sayda.twilight_lib.addon;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.TwilightConstants;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.client.model.addon.BeanieModel;
import mc.sayda.twilight_lib.client.model.addon.ChestModel;
import mc.sayda.twilight_lib.client.model.addon.HarpyLegsAltModel;
import mc.sayda.twilight_lib.client.model.addon.HarpyLegsModel;
import mc.sayda.twilight_lib.client.model.addon.HarpyThighsAltModel;
import mc.sayda.twilight_lib.client.model.addon.HarpyThighsModel;
import mc.sayda.twilight_lib.client.model.addon.HarpyWingsModel;
import mc.sayda.twilight_lib.client.model.addon.HatModel;
import mc.sayda.twilight_lib.client.model.addon.KitsuneEarsModel;
import mc.sayda.twilight_lib.client.model.addon.KitsuneSnoutModel;
import mc.sayda.twilight_lib.client.model.addon.KitsuneTailsVariantModel;
import mc.sayda.twilight_lib.client.model.addon.MermaidTailModel;
import mc.sayda.twilight_lib.client.model.addon.NymphModel;
import mc.sayda.twilight_lib.client.model.addon.OpaqueModel;
import mc.sayda.twilight_lib.client.model.addon.ShortTorsoModel;
import mc.sayda.twilight_lib.client.model.addon.SirenModel;
import mc.sayda.twilight_lib.client.model.addon.SuccubusWingsModel;
import mc.sayda.twilight_lib.client.model.addon.TeemoHatModel;
import mc.sayda.twilight_lib.client.model.addon.TiaraModel;
import mc.sayda.twilight_lib.client.model.addon.WingsModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.Map;
import java.util.Set;

/** Registers the built-in addons. Called during client setup. */
public class AddonInit {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> CRERACES = Set.of("creraces");
    private static final Set<BodyPart> LEGS = Set.of(BodyPart.RIGHT_LEG, BodyPart.LEFT_LEG, BodyPart.LEFT_PANTS,
            BodyPart.RIGHT_PANTS);

    private static boolean initialized = false;

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "textures/addon/" + name + ".png");
    }

    public static void registerAddons() {
        if (initialized) {
            LOGGER.warn("Really?! Addons already registered, skipping duplicate initialization");
            return;
        }
        initialized = true;

        LOGGER.info("What's your name? Registering built-in addons...");

        AddonRegistry.registerAddon("tiara", TiaraModel.LAYER_LOCATION, TiaraModel::createBodyLayer,
                TiaraModel::new, texture("tiara"));
        AddonRegistry.registerAddon("succubus_wings", SuccubusWingsModel.LAYER_LOCATION,
                SuccubusWingsModel::createBodyLayer, SuccubusWingsModel::new, texture("succubus_wings"));
        AddonRegistry.registerAddon("beanie", BeanieModel.LAYER_LOCATION, BeanieModel::createBodyLayer,
                BeanieModel::new, texture("beanie"));

        // The nymph model is shared by several addons with different textures
        AddonRegistry.registerAddon("dryad_body", NymphModel.LAYER_LOCATION, NymphModel::createBodyLayer,
                NymphModel::new, texture("dryad_body"), false, false, false, false, CRERACES, Set.of());
        AddonRegistry.registerAddon("oread_body", NymphModel.LAYER_LOCATION, NymphModel::createBodyLayer,
                NymphModel::new, texture("oread_body"), false, false, false, false, CRERACES, Set.of());
        AddonRegistry.registerAddon("naiad_body", NymphModel.LAYER_LOCATION, NymphModel::createBodyLayer,
                NymphModel::new, texture("naiad_body"), false, true, false, false, CRERACES, Set.of());
        AddonRegistry.registerAddon("aurai_body", NymphModel.LAYER_LOCATION, NymphModel::createBodyLayer,
                NymphModel::new, texture("aurai_body"), false, true, false, false, CRERACES, Set.of());
        AddonRegistry.registerAddon("moss", NymphModel.LAYER_LOCATION, NymphModel::createBodyLayer,
                NymphModel::new, texture("moss"));

        AddonRegistry.registerAddon("golden_laurel", HatModel.LAYER_LOCATION, HatModel::createBodyLayer,
                HatModel::new, texture("golden_laurel"));
        AddonRegistry.registerAddon("moonlit_tiara", HatModel.LAYER_LOCATION, HatModel::createBodyLayer,
                HatModel::new, texture("moonlit_tiara"));
        AddonRegistry.registerAddon("teemo_hat", TeemoHatModel.LAYER_LOCATION, TeemoHatModel::createBodyLayer,
                TeemoHatModel::new, texture("teemo_hat"));

        AddonRegistry.registerAddon("chest", ChestModel.LAYER_LOCATION, ChestModel::createBodyLayer,
                ChestModel::new, texture("stub"), true);

        for (int i = 1; i <= 4; i++) {
            AddonRegistry.registerAddon("wings_" + i, WingsModel.LAYER_LOCATION, WingsModel::createBodyLayer,
                    WingsModel::new, texture("wings_" + i), false, true, false, false, CRERACES);
        }
        AddonRegistry.registerAddon("wings_pixie", WingsModel.LAYER_LOCATION, WingsModel::createBodyLayer,
                WingsModel::new, texture("wings_pixie"), false, true, false, false, CRERACES);
        AddonRegistry.registerAddon("wings_flandre", WingsModel.LAYER_LOCATION, WingsModel::createBodyLayer,
                WingsModel::new, texture("wings_flandre"));

        // Harpy legs are the digitigrade lower legs, the thighs are separate addons
        AddonRegistry.registerAddon("harpy_legs", HarpyLegsModel.LAYER_LOCATION, HarpyLegsModel::createBodyLayer,
                HarpyLegsModel::new, texture("harpy_legs"), false, false, false, false, CRERACES, LEGS);
        AddonRegistry.registerAddon("harpy_thighs", HarpyThighsModel.LAYER_LOCATION,
                HarpyThighsModel::createBodyLayer, HarpyThighsModel::new, texture("harpy_legs"),
                false, false, false, false, CRERACES, Set.of());
        AddonRegistry.registerAddon("harpy_wings", HarpyWingsModel.LAYER_LOCATION,
                HarpyWingsModel::createBodyLayer, HarpyWingsModel::new, texture("harpy_wings"),
                false, false, false, false, CRERACES, Set.of());
        AddonRegistry.registerAddon("harpy_legs_alt", HarpyLegsAltModel.LAYER_LOCATION,
                HarpyLegsAltModel::createBodyLayer, HarpyLegsAltModel::new, texture("harpy_legs"),
                false, false, false, false, CRERACES, LEGS);
        AddonRegistry.registerAddon("harpy_thighs_alt", HarpyThighsAltModel.LAYER_LOCATION,
                HarpyThighsAltModel::createBodyLayer, HarpyThighsAltModel::new, texture("harpy_legs"),
                false, false, false, false, CRERACES, Set.of());

        // Leg armor is hidden too; PlayerAddonLayer draws leggings on the tail and boots on the fin
        AddonRegistry.registerAddon("mermaid_tail", MermaidTailModel.LAYER_LOCATION,
                MermaidTailModel::createBodyLayer, MermaidTailModel::new, texture("mermaid_tail"),
                false, false, false, false, CRERACES,
                Set.of(BodyPart.RIGHT_LEG, BodyPart.LEFT_LEG, BodyPart.LEFT_PANTS, BodyPart.RIGHT_PANTS,
                        BodyPart.LEGGINGS_ARMOR, BodyPart.BOOTS_ARMOR));

        // Replaces the whole player and has its own chest. The tail draws leggings and boots like the mermaid's
        AddonRegistry.registerAddon("siren_body", SirenModel.LAYER_LOCATION, SirenModel::createBodyLayer,
                SirenModel::new, texture("siren_body"), false, false, true, false, CRERACES,
                Set.of(BodyPart.LEGGINGS_ARMOR, BodyPart.BOOTS_ARMOR), Set.of("chest"));

        // 10 pixel tall body drawn with the player's skin
        AddonRegistry.registerAddon("short_torso", ShortTorsoModel.LAYER_LOCATION, ShortTorsoModel::createBodyLayer,
                ShortTorsoModel::new, texture("stub"), true, false, false, false, Set.of(),
                Set.of(BodyPart.BODY, BodyPart.JACKET));

        // Hides the player and makes every other worn addon translucent too
        AddonRegistry.registerAddon("opaque_body", OpaqueModel.LAYER_LOCATION, OpaqueModel::createBodyLayer,
                OpaqueModel::new, texture("stub"), true, true, true, true);

        AddonRegistry.registerAddon("slime_body", NymphModel.LAYER_LOCATION, NymphModel::createBodyLayer,
                NymphModel::new, texture("slime_body"), false, true, false, false, CRERACES, Set.of());

        registerKitsuneVariants();

        LOGGER.info("What's your name? {} addons registered.", AddonRegistry.getAllAddonIds().size());
    }

    private static void registerKitsuneVariants() {
        // Which of the nine tails are visible for each tail count
        Map<Integer, Set<Integer>> tailVariants = Map.of(
                1, Set.of(1),
                2, Set.of(2, 3),
                3, Set.of(1, 2, 3),
                4, Set.of(2, 3, 4, 7),
                5, Set.of(1, 2, 3, 4, 7),
                6, Set.of(2, 3, 4, 5, 7, 8),
                7, Set.of(1, 2, 3, 4, 5, 7, 8),
                8, Set.of(2, 3, 4, 5, 6, 7, 8, 9),
                9, Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9));

        Map<Integer, Set<Integer>> tailVariantsAlt = Map.of(
                1, Set.of(1),
                2, Set.of(2, 3),
                3, Set.of(1, 4, 7),
                4, Set.of(2, 3, 5, 8),
                5, Set.of(1, 4, 6, 7, 9),
                6, Set.of(2, 3, 4, 5, 7, 8),
                7, Set.of(1, 2, 3, 4, 5, 7, 8),
                8, Set.of(2, 3, 4, 5, 6, 7, 8, 9),
                9, Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9));

        Map<Integer, ModelLayerLocation> layerLocations = Map.of(
                1, KitsuneTailsVariantModel.LAYER_1_TAIL,
                2, KitsuneTailsVariantModel.LAYER_2_TAIL,
                3, KitsuneTailsVariantModel.LAYER_3_TAIL,
                4, KitsuneTailsVariantModel.LAYER_4_TAIL,
                5, KitsuneTailsVariantModel.LAYER_5_TAIL,
                6, KitsuneTailsVariantModel.LAYER_6_TAIL,
                7, KitsuneTailsVariantModel.LAYER_7_TAIL,
                8, KitsuneTailsVariantModel.LAYER_8_TAIL,
                9, KitsuneTailsVariantModel.LAYER_9_TAIL);

        int totalAddons = 0;

        for (String color : TwilightConstants.Addon.KITSUNE_COLORS) {
            String earId = "kitsune_ears_" + color;
            AddonRegistry.registerAddon(earId, KitsuneEarsModel.LAYER_LOCATION, KitsuneEarsModel::createBodyLayer,
                    KitsuneEarsModel::new, texture("kitsune_ears_" + color), false, false, false, false, CRERACES);
            LOGGER.debug("What's your name? Registered kitsune addon: {}", earId);
            totalAddons++;

            String earAltId = "kitsune_ears_" + color + "_alt";
            AddonRegistry.registerAddon(earAltId, KitsuneEarsModel.LAYER_LOCATION_ALT,
                    KitsuneEarsModel::createBodyLayerAlt, KitsuneEarsModel::new, texture("kitsune_ears_" + color),
                    false, false, false, false, CRERACES);
            LOGGER.debug("What's your name? Registered kitsune addon: {}", earAltId);
            totalAddons++;

            String snoutId = "kitsune_snout_" + color;
            AddonRegistry.registerAddon(snoutId, KitsuneSnoutModel.LAYER_LOCATION,
                    KitsuneSnoutModel::createBodyLayer, KitsuneSnoutModel::new, texture("kitsune_snout_" + color),
                    false, false, false, false, CRERACES);
            LOGGER.debug("What's your name? Registered kitsune addon: {}", snoutId);
            totalAddons++;

            for (int count = 1; count <= 9; count++) {
                Set<Integer> visibleTails = tailVariants.get(count);
                Set<Integer> visibleTailsAlt = tailVariantsAlt.get(count);
                ModelLayerLocation layerLocation = layerLocations.get(count);

                String tailId = "kitsune_tails_" + count + "_" + color;
                AddonRegistry.registerAddon(tailId, layerLocation, KitsuneTailsVariantModel::createBodyLayer,
                        root -> new KitsuneTailsVariantModel<>(root, visibleTails),
                        texture("kitsune_tail_" + color), false, false, false, false, CRERACES);
                LOGGER.debug("What's your name? Registered kitsune addon: {}", tailId);
                totalAddons++;

                // Only 3 to 5 tails have a layout that differs from the standard one
                if (count >= 3 && count <= 5) {
                    String tailAltId = "kitsune_tails_" + count + "_" + color + "_alt";
                    AddonRegistry.registerAddon(tailAltId, layerLocation, KitsuneTailsVariantModel::createBodyLayer,
                            root -> new KitsuneTailsVariantModel<>(root, visibleTailsAlt),
                            texture("kitsune_tail_" + color), false, false, false, false, CRERACES);
                    LOGGER.debug("What's your name? Registered kitsune addon: {}", tailAltId);
                    totalAddons++;
                }
            }
        }

        LOGGER.info("What's your name? Registered {} kitsune variants.", totalAddons);
    }
}
