package mc.sayda.twilight_lib.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.addon.AddonRegistry;
import mc.sayda.twilight_lib.addon.BodyPart;
import mc.sayda.twilight_lib.api.addon.AddonTintOverride;
import mc.sayda.twilight_lib.api.addon.IAddon;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.client.model.IAddonModel;
import mc.sayda.twilight_lib.client.model.addon.ChestArmorModel;
import mc.sayda.twilight_lib.client.model.addon.ChestModel;
import mc.sayda.twilight_lib.client.model.addon.MermaidTailModel;
import mc.sayda.twilight_lib.client.tint.TintTextureCompositor;
import mc.sayda.twilight_lib.config.TwilightConfig;
import mc.sayda.twilight_lib.cosmetics.ModRequirement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PlayerAddonLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** LRU cache of baked addon models, sized by MAX_CACHED_ADDON_MODELS. */
    private final Map<String, Object> bakedModels = Collections
            .synchronizedMap(new LinkedHashMap<String, Object>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Object> eldest) {
                    return size() > TwilightConfig.MAX_CACHED_ADDON_MODELS.get();
                }
            });

    public PlayerAddonLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks,
            float netHeadYaw, float headPitch) {
        if (!TwilightConfig.ENABLE_ADDONS.get() || player.isInvisible()) {
            return;
        }

        var addons = DataUtils.getAddonsData(player);
        if (addons == null) return;
        PlayerModel<AbstractClientPlayer> playerModel = this.getParentModel();

        // One addon can force all the others to render translucent
        boolean forceAllTranslucent = addons.getActiveAddons().stream()
                .map(id -> {
                    if (id == null)
                        return new ResourceLocation("twilight_lib", "unknown");
                    ResourceLocation resLoc = ResourceLocation.tryParse(id);
                    return resLoc != null ? resLoc
                            : new ResourceLocation("twilight_lib", id.toLowerCase());
                })
                .anyMatch(id -> AddonRegistry.getInstance().get(id)
                        .map(IAddon::forceAllTranslucent)
                        .orElse(false));

        for (String addonIdString : addons.getActiveAddons()) {
            if (addonIdString == null)
                continue;
            ResourceLocation parsedId = ResourceLocation.tryParse(addonIdString);
            ResourceLocation addonId = parsedId == null || parsedId.getNamespace().equals("minecraft")
                    ? new ResourceLocation("twilight_lib", addonIdString.toLowerCase())
                    : parsedId;

            var addonOptional = AddonRegistry.getInstance().get(addonId);
            if (addonOptional.isEmpty() && TwilightConfig.VERBOSE_LOGGING.get()) {
                LOGGER.warn("Or, what. Addon not found in registry: {}", addonId);
            }

            addonOptional.ifPresent(addon -> {
                // Checked here rather than at registration, since the config is loaded by now
                if (!ModRequirement.shouldLoad(addon.getRequiredModIds())) {
                    return;
                }

                var addonModel = getOrBakeModel(addonId, addon);

                // Chest addons can be hidden under armor, depending on config
                if (addonModel instanceof ChestModel<?>) {
                    ItemStack chestArmor = player.getItemBySlot(EquipmentSlot.CHEST);
                    if (!chestArmor.isEmpty()) {
                        // Modded armor without a vanilla-style texture, and non-armor items like the elytra,
                        // count as custom
                        boolean customArmor = true;
                        if (chestArmor.getItem() instanceof ArmorItem armorItem) {
                            String materialName = armorItem.getMaterial().getName();
                            String domain = "minecraft";
                            int idx = materialName.indexOf(':');
                            if (idx != -1) {
                                domain = materialName.substring(0, idx);
                                materialName = materialName.substring(idx + 1);
                            }
                            ResourceLocation armorTexture = new ResourceLocation(domain, "textures/models/armor/" + materialName + "_layer_1.png");
                            customArmor = Minecraft.getInstance().getResourceManager().getResource(armorTexture).isEmpty();
                        }

                        boolean hideAddon = customArmor
                                ? TwilightConfig.HIDE_CHEST_IN_CUSTOM_ARMOR.get()
                                : TwilightConfig.HIDE_CHEST_IN_ARMOR.get();
                        if (hideAddon) {
                            return;
                        }
                    }
                }

                // Follow the player's pose
                addonModel.getHead().ifPresent(part -> copyModelPart(playerModel.head, part));
                addonModel.getBody().ifPresent(part -> copyModelPart(playerModel.body, part));
                addonModel.getRightArm().ifPresent(part -> copyModelPart(playerModel.rightArm, part));
                addonModel.getLeftArm().ifPresent(part -> copyModelPart(playerModel.leftArm, part));
                addonModel.getRightLeg().ifPresent(part -> copyModelPart(playerModel.rightLeg, part));
                addonModel.getLeftLeg().ifPresent(part -> copyModelPart(playerModel.leftLeg, part));

                Map<ModelPart, Boolean> visibilityState = new HashMap<>();
                if (addon.hidesPlayerModel()) {
                    hideAll(playerModel, visibilityState);
                } else {
                    for (BodyPart part : addon.getHiddenBodyParts()) {
                        hidePart(playerModel, part, visibilityState);
                    }
                }

                try {
                    if (!(addonModel instanceof EntityModel<?>)) {
                        LOGGER.error(
                                "Is this the best physical representation you can manifest? Addon model {} is not an EntityModel: {}",
                                addonId, addonModel.getClass());
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    EntityModel<Entity> entityModel = (EntityModel<Entity>) addonModel;
                    entityModel.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

                    var textureToUse = addon.usePlayerSkin() ? player.getSkinTextureLocation() : addon.getTexture();

                    // Translucent if this addon is, or if another addon forces it.
                    // The addon doing the forcing stays opaque.
                    boolean shouldBeTranslucent = addon.isTranslucent()
                            || (forceAllTranslucent && !addon.forceAllTranslucent());

                    // Stored tint (0xRRGGBB), unless the caller overrides it for this draw
                    int tintColor = AddonTintOverride.tintOf(addonIdString, addons) & 0x00FFFFFF;

                    // With a mask, bake a per-pixel tinted texture instead of a flat color multiply
                    Optional<ResourceLocation> maskTexture = tintColor != 0xFFFFFF
                            ? addon.getMaskTexture()
                            : Optional.empty();
                    ResourceLocation boundTexture = maskTexture.isPresent()
                            ? TintTextureCompositor.getOrCreate(textureToUse, maskTexture.get(), tintColor)
                            : textureToUse;
                    boolean masked = boundTexture != textureToUse;

                    @SuppressWarnings("null")
                    RenderType renderType = shouldBeTranslucent ? RenderType.entityTranslucent(boundTexture)
                            : RenderType.entityCutoutNoCull(boundTexture);
                    @SuppressWarnings("null")
                    VertexConsumer vertexConsumer = buffer.getBuffer(renderType);

                    int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);

                    final float tintRed = ((tintColor >> 16) & 0xFF) / 255.0F;
                    final float tintGreen = ((tintColor >> 8) & 0xFF) / 255.0F;
                    final float tintBlue = (tintColor & 0xFF) / 255.0F;

                    final float targetAlpha = shouldBeTranslucent
                            ? Math.max(0.0F, Math.min(1.0F, TwilightConfig.TRANSLUCENT_ADDON_ALPHA.get().floatValue()))
                            : 1.0F;
                    // A masked texture already carries the tint, so only alpha goes on top
                    VertexConsumer finalConsumer = masked
                            ? new TintedVertexConsumer(vertexConsumer, 1.0F, 1.0F, 1.0F, targetAlpha)
                            : new TintedVertexConsumer(vertexConsumer, tintRed, tintGreen, tintBlue, targetAlpha);

                    // White here, the wrapper does the tinting
                    entityModel.renderToBuffer(poseStack, finalConsumer, packedLight, overlay,
                            1.0F, 1.0F, 1.0F, 1.0F);

                    // Draw the worn chestplate over chest addons
                    if (addonModel instanceof ChestModel<?>) {
                        ItemStack chestArmor = player.getItemBySlot(EquipmentSlot.CHEST);
                        if (!chestArmor.isEmpty() && chestArmor.getItem() instanceof ArmorItem armorItem) {
                            try {
                                ChestArmorModel<Entity> chestArmorModel = getOrBakeChestArmorModel();
                                chestArmorModel.getBody().ifPresent(part -> copyModelPart(playerModel.body, part));
                                chestArmorModel.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks,
                                        netHeadYaw, headPitch);

                                // Modded armor without a vanilla-style texture is skipped
                                ResourceLocation armorTexture = armorTexture(armorItem, false, null);
                                if (Minecraft.getInstance().getResourceManager().getResource(armorTexture).isEmpty()) {
                                    return;
                                }

                                @SuppressWarnings("null")
                                RenderType armorRenderType = RenderType.entityCutoutNoCull(armorTexture);
                                @SuppressWarnings("null")
                                VertexConsumer armorVertexConsumer = buffer.getBuffer(armorRenderType);
                                chestArmorModel.renderToBuffer(poseStack, armorVertexConsumer, packedLight,
                                        OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
                            } catch (Exception e) {
                                LOGGER.warn("How did I?! Uuuughh! Failed to render armor overlay for {}, skipping",
                                        chestArmor.getItem(), e);
                            }
                        }
                    }

                    // The mermaid tail draws its own leggings and boots
                    if (addonModel instanceof MermaidTailModel<?>) {
                        renderMermaidTailArmor(poseStack, buffer, packedLight, player, playerModel, limbSwing,
                                limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
                    }
                } finally {
                    visibilityState.forEach((part, visible) -> part.visible = visible);
                }
            });
        }
    }

    private IAddonModel getOrBakeModel(ResourceLocation addonId, IAddon addon) {
        return (IAddonModel) bakedModels.computeIfAbsent(addonId.toString(), id -> {
            var context = Minecraft.getInstance().getEntityModels();
            var modelPart = context.bakeLayer(addon.getLayerLocation());
            return addon.createModel(modelPart);
        });
    }

    @SuppressWarnings("unchecked")
    private ChestArmorModel<Entity> getOrBakeChestArmorModel() {
        return (ChestArmorModel<Entity>) bakedModels.computeIfAbsent("__chest_armor_internal__", id -> {
            var context = Minecraft.getInstance().getEntityModels();
            var modelPart = context.bakeLayer(ChestArmorModel.LAYER_LOCATION);
            return new ChestArmorModel<Entity>(modelPart);
        });
    }

    @SuppressWarnings("unchecked")
    private MermaidTailModel<Entity> getOrBakeMermaidTailArmorModel() {
        return (MermaidTailModel<Entity>) bakedModels.computeIfAbsent("__mermaid_tail_armor_internal__", id -> {
            var context = Minecraft.getInstance().getEntityModels();
            var modelPart = context.bakeLayer(MermaidTailModel.ARMOR_LAYER_LOCATION);
            return new MermaidTailModel<Entity>(modelPart);
        });
    }

    /** Draws leggings on the mermaid tail and boots on its fin, without the addon tint. */
    private void renderMermaidTailArmor(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            AbstractClientPlayer player, PlayerModel<AbstractClientPlayer> playerModel, float limbSwing,
            float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack leggings = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        boolean hasLeggings = isArmorFor(leggings, EquipmentSlot.LEGS);
        boolean hasBoots = isArmorFor(boots, EquipmentSlot.FEET);
        if (!hasLeggings && !hasBoots) {
            return;
        }

        MermaidTailModel<Entity> armorModel = getOrBakeMermaidTailArmorModel();
        armorModel.getBody().ifPresent(part -> copyModelPart(playerModel.body, part));
        armorModel.getRightLeg().ifPresent(part -> copyModelPart(playerModel.rightLeg, part));
        armorModel.getLeftLeg().ifPresent(part -> copyModelPart(playerModel.leftLeg, part));
        armorModel.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        try {
            if (hasLeggings) {
                armorModel.setArmorPieceVisibility(true, false);
                renderTailArmorPiece(poseStack, buffer, packedLight, armorModel, leggings, true,
                        player.level().registryAccess());
            }
            if (hasBoots) {
                armorModel.setArmorPieceVisibility(false, true);
                renderTailArmorPiece(poseStack, buffer, packedLight, armorModel, boots, false,
                        player.level().registryAccess());
            }
        } catch (Exception e) {
            LOGGER.warn("How did I?! Uuuughh! Failed to render mermaid tail armor, skipping", e);
        } finally {
            armorModel.setArmorPieceVisibility(true, true);
        }
    }

    private static boolean isArmorFor(ItemStack stack, EquipmentSlot slot) {
        return stack.getItem() instanceof ArmorItem armorItem && armorItem.getEquipmentSlot() == slot;
    }

    /** Draws one armor item on the tail: base texture (dyed for leather), overlay, trim, then glint. */
    private void renderTailArmorPiece(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            MermaidTailModel<Entity> model, ItemStack stack, boolean innerLayer, RegistryAccess registries) {
        ArmorItem armorItem = (ArmorItem) stack.getItem();
        boolean drewBase;
        if (armorItem instanceof DyeableLeatherItem dyeable) {
            int color = dyeable.getColor(stack);
            drewBase = renderTailArmorTexture(poseStack, buffer, packedLight, model,
                    armorTexture(armorItem, innerLayer, null),
                    ((color >> 16) & 0xFF) / 255.0F, ((color >> 8) & 0xFF) / 255.0F, (color & 0xFF) / 255.0F);
            renderTailArmorTexture(poseStack, buffer, packedLight, model,
                    armorTexture(armorItem, innerLayer, "overlay"), 1.0F, 1.0F, 1.0F);
        } else {
            drewBase = renderTailArmorTexture(poseStack, buffer, packedLight, model,
                    armorTexture(armorItem, innerLayer, null), 1.0F, 1.0F, 1.0F);
        }

        if (drewBase) {
            ArmorTrim.getTrim(registries, stack).ifPresent(trim ->
                    renderTailTrim(poseStack, buffer, packedLight, model, armorItem.getMaterial(), trim, innerLayer));
        }

        if (drewBase && stack.hasFoil()) {
            model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorEntityGlint()), packedLight,
                    OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** Draws an armor trim from the trim atlas, like vanilla. */
    @SuppressWarnings("null")
    private void renderTailTrim(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            MermaidTailModel<Entity> model, ArmorMaterial material, ArmorTrim trim, boolean innerLayer) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET)
                .getSprite(innerLayer ? trim.innerTexture(material) : trim.outerTexture(material));
        VertexConsumer consumer = sprite.wrap(buffer.getBuffer(Sheets.armorTrimsSheet()));
        model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Returns false if the texture doesn't exist, e.g. custom armor. */
    @SuppressWarnings("null")
    private boolean renderTailArmorTexture(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
            MermaidTailModel<Entity> model, ResourceLocation texture, float red, float green, float blue) {
        if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
            return false;
        }
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.armorCutoutNoCull(texture)), packedLight,
                OverlayTexture.NO_OVERLAY, red, green, blue, 1.0F);
        return true;
    }

    /** Vanilla armor texture path, e.g. textures/models/armor/iron_layer_2.png. Suffix may be null. */
    private static ResourceLocation armorTexture(ArmorItem armorItem, boolean innerLayer, String suffix) {
        ResourceLocation material = new ResourceLocation(armorItem.getMaterial().getName());
        return new ResourceLocation(material.getNamespace(), "textures/models/armor/" + material.getPath()
                + "_layer_" + (innerLayer ? 2 : 1) + (suffix == null ? "" : "_" + suffix) + ".png");
    }

    private void copyModelPart(ModelPart from, ModelPart to) {
        to.xRot = from.xRot;
        to.yRot = from.yRot;
        to.zRot = from.zRot;
        to.x = from.x;
        to.y = from.y;
        to.z = from.z;
    }

    private void hideAll(PlayerModel<AbstractClientPlayer> model, Map<ModelPart, Boolean> state) {
        for (ModelPart part : List.of(model.head, model.hat, model.body, model.jacket, model.rightArm,
                model.rightSleeve, model.leftArm, model.leftSleeve, model.rightLeg, model.rightPants,
                model.leftLeg, model.leftPants)) {
            hide(part, state);
        }
    }

    private void hidePart(PlayerModel<AbstractClientPlayer> model, BodyPart part, Map<ModelPart, Boolean> state) {
        switch (part) {
            case HEAD -> {
                hide(model.head, state);
                hide(model.hat, state);
            }
            case HAT -> hide(model.hat, state);
            case BODY -> {
                hide(model.body, state);
                hide(model.jacket, state);
            }
            case RIGHT_ARM -> {
                hide(model.rightArm, state);
                hide(model.rightSleeve, state);
            }
            case LEFT_ARM -> {
                hide(model.leftArm, state);
                hide(model.leftSleeve, state);
            }
            case RIGHT_LEG -> {
                hide(model.rightLeg, state);
                hide(model.rightPants, state);
            }
            case LEFT_LEG -> {
                hide(model.leftLeg, state);
                hide(model.leftPants, state);
            }
            case JACKET -> hide(model.jacket, state);
            case LEFT_PANTS -> hide(model.leftPants, state);
            case RIGHT_PANTS -> hide(model.rightPants, state);
            case LEFT_SLEEVE -> hide(model.leftSleeve, state);
            case RIGHT_SLEEVE -> hide(model.rightSleeve, state);
            case HELMET_ARMOR, CHESTPLATE_ARMOR, LEGGINGS_ARMOR, BOOTS_ARMOR -> {
                // Armor overlays are skipped by HumanoidArmorLayerMixin, not here
            }
        }
    }

    /** Hides a part and remembers its old visibility for the restore. */
    private static void hide(ModelPart part, Map<ModelPart, Boolean> state) {
        state.put(part, part.visible);
        part.visible = false;
    }

    /** Multiplies vertex colors by a fixed RGBA factor. */
    private record TintedVertexConsumer(VertexConsumer delegate, float r, float g, float b, float a)
            implements VertexConsumer {
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            return delegate.color(
                    (int) (red * r),
                    (int) (green * g),
                    (int) (blue * b),
                    (int) (alpha * a));
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            return delegate.uv(u, v);
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return delegate.overlayCoords(u, v);
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return delegate.uv2(u, v);
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return delegate.normal(x, y, z);
        }

        @Override
        public void endVertex() {
            delegate.endVertex();
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
            delegate.defaultColor(r, g, b, a);
        }

        @Override
        public void unsetDefaultColor() {
            delegate.unsetDefaultColor();
        }
    }
}
