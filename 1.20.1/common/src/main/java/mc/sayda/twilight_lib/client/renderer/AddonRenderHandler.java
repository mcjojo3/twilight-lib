package mc.sayda.twilight_lib.client.renderer;

import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.addon.BodyPart;
import mc.sayda.twilight_lib.api.addon.IAddon;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Hides the player model parts and armor that active addons ask to hide. */
public class AddonRenderHandler {
    // Visibility saved in Pre, per thread and per renderer (default and slim)
    private static final ThreadLocal<Map<PlayerRenderer, VisibilityState>> STASH = ThreadLocal
            .withInitial(WeakHashMap::new);

    /** Armor slots hidden for the player being rendered, read by HumanoidArmorLayerMixin. */
    private static final ThreadLocal<HiddenArmor> HIDDEN_ARMOR = new ThreadLocal<>();

    private record HiddenArmor(Object parentModel, Set<EquipmentSlot> slots) {
    }

    public static void init() {
        // Registered via AddonRenderMixin in common
    }

    /** Whether the armor layer for parentModel should skip this slot. */
    public static boolean isArmorSlotHidden(Object parentModel, EquipmentSlot slot) {
        HiddenArmor hidden = HIDDEN_ARMOR.get();
        return hidden != null && hidden.parentModel() == parentModel && hidden.slots().contains(slot);
    }

    public static void onRenderPlayerPre(Player player, PlayerRenderer renderer) {
        // Clear leftovers from a render that never reached Post
        HIDDEN_ARMOR.remove();

        if (player.isInvisible()) {
            return;
        }

        var playerModel = renderer.getModel();

        // Restored in Post
        STASH.get().put(renderer, new VisibilityState(playerModel));

        Set<BodyPart> allHiddenParts = new HashSet<>();
        boolean hideEntireModel = false;

        var addons = DataUtils.getAddonsData(player);
        if (addons != null) {
            for (String addonIdString : addons.getActiveAddons()) {
                ResourceLocation addonId = ResourceLocation.tryParse(addonIdString);
                if (addonId == null) {
                    addonId = new ResourceLocation("twilight_lib", addonIdString.toLowerCase());
                }

                IAddon addon = AddonRegistry.getInstance().get(addonId).orElse(null);
                if (addon != null) {
                    allHiddenParts.addAll(addon.getHiddenBodyParts());
                    hideEntireModel |= addon.hidesPlayerModel();
                }
            }
        }

        // Armor to skip, even when the whole model is hidden
        Set<EquipmentSlot> hiddenArmorSlots = EnumSet.noneOf(EquipmentSlot.class);
        for (BodyPart part : allHiddenParts) {
            if (part.getArmorSlot() != null) {
                hiddenArmorSlots.add(part.getArmorSlot());
            }
        }
        if (!hiddenArmorSlots.isEmpty()) {
            HIDDEN_ARMOR.set(new HiddenArmor(playerModel, hiddenArmorSlots));
        }

        if (hideEntireModel) {
            playerModel.head.visible = false;
            playerModel.hat.visible = false;
            playerModel.body.visible = false;
            playerModel.rightArm.visible = false;
            playerModel.leftArm.visible = false;
            playerModel.rightLeg.visible = false;
            playerModel.leftLeg.visible = false;
            playerModel.rightSleeve.visible = false;
            playerModel.leftSleeve.visible = false;
            playerModel.rightPants.visible = false;
            playerModel.leftPants.visible = false;
            playerModel.jacket.visible = false;
        } else {
            for (BodyPart part : allHiddenParts) {
                switch (part) {
                    case HEAD -> {
                        playerModel.head.visible = false;
                        playerModel.hat.visible = false;
                    }
                    case HAT -> playerModel.hat.visible = false;
                    case BODY -> {
                        playerModel.body.visible = false;
                        playerModel.jacket.visible = false;
                    }
                    case JACKET -> playerModel.jacket.visible = false;
                    case LEFT_ARM -> {
                        playerModel.leftArm.visible = false;
                        playerModel.leftSleeve.visible = false;
                    }
                    case LEFT_SLEEVE -> playerModel.leftSleeve.visible = false;
                    case RIGHT_ARM -> {
                        playerModel.rightArm.visible = false;
                        playerModel.rightSleeve.visible = false;
                    }
                    case RIGHT_SLEEVE -> playerModel.rightSleeve.visible = false;
                    case LEFT_LEG -> {
                        playerModel.leftLeg.visible = false;
                        playerModel.leftPants.visible = false;
                    }
                    case LEFT_PANTS -> playerModel.leftPants.visible = false;
                    case RIGHT_LEG -> {
                        playerModel.rightLeg.visible = false;
                        playerModel.rightPants.visible = false;
                    }
                    case RIGHT_PANTS -> playerModel.rightPants.visible = false;
                    case HELMET_ARMOR, CHESTPLATE_ARMOR, LEGGINGS_ARMOR, BOOTS_ARMOR -> {
                        // Armor overlays are skipped by HumanoidArmorLayerMixin, not here
                    }
                }
            }
        }
    }

    public static void onRenderPlayerPost(PlayerRenderer renderer) {
        HIDDEN_ARMOR.remove();

        VisibilityState stashed = STASH.get().remove(renderer);
        if (stashed != null) {
            stashed.apply(renderer.getModel());
        }
    }

    private static class VisibilityState {
        final boolean head, hat, body, rightArm, leftArm, rightLeg, leftLeg;
        final boolean rightSleeve, leftSleeve, rightPants, leftPants, jacket;

        VisibilityState(PlayerModel<?> model) {
            this.head = model.head.visible;
            this.hat = model.hat.visible;
            this.body = model.body.visible;
            this.rightArm = model.rightArm.visible;
            this.leftArm = model.leftArm.visible;
            this.rightLeg = model.rightLeg.visible;
            this.leftLeg = model.leftLeg.visible;
            this.rightSleeve = model.rightSleeve.visible;
            this.leftSleeve = model.leftSleeve.visible;
            this.rightPants = model.rightPants.visible;
            this.leftPants = model.leftPants.visible;
            this.jacket = model.jacket.visible;
        }

        void apply(PlayerModel<?> model) {
            model.head.visible = head;
            model.hat.visible = hat;
            model.body.visible = body;
            model.rightArm.visible = rightArm;
            model.leftArm.visible = leftArm;
            model.rightLeg.visible = rightLeg;
            model.leftLeg.visible = leftLeg;
            model.rightSleeve.visible = rightSleeve;
            model.leftSleeve.visible = leftSleeve;
            model.rightPants.visible = rightPants;
            model.leftPants.visible = leftPants;
            model.jacket.visible = jacket;
        }
    }
}
