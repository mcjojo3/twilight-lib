package mc.sayda.twilight_lib.client.model.addon;

import mc.sayda.twilight_lib.TwilightLib;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumSet;

/**
 * A siren's true form: a full body that replaces the player, with fins on the head, back and arms,
 * and a long tail in place of the legs. Meant to be registered with the player model hidden.
 * The armor layer reuses the tail bones to draw leggings on the tail and boots on the fluke.
 */
@SuppressWarnings("null")
public class SirenModel<T extends Entity> extends BaseAddonModel<T> implements TailArmorModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "siren"), "main");
    public static final ModelLayerLocation ARMOR_LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "siren_armor"), "main");

    private static final int TAIL_SEGMENTS = 8;
    private static final float TAIL_TOP_Y = 9.5F; // sunk a little into the body to hide the join
    // Segments are 3 tall, so each one sinks well into the one above and the joins don't show
    private static final float SEGMENT_HEIGHT = 3.0F;
    private static final float SEGMENT_STEP = 1.8F;
    // Every other segment is shrunk by 0.1, so overlapping faces of the same size don't z-fight
    private static final float SEGMENT_SHRINK = 0.05F;
    private static final float[] SEGMENT_WIDTHS = { 8, 7, 6, 6, 5, 4, 3, 2 };
    private static final float[] SEGMENT_DEPTHS = { 4, 4, 4, 3, 3, 3, 2, 2 };
    private static final int[][] SEGMENT_UVS = { { 0, 36 }, { 0, 43 }, { 0, 50 }, { 0, 57 }, { 40, 32 },
            { 40, 38 }, { 54, 38 }, { 54, 44 } };

    private static final float FLUKE_WIDTH = 8.0F;
    private static final float FLUKE_LENGTH = 12.0F;
    private static final float FLUKE_SPREAD = 0.85F;
    private static final float FLUKE_TWIST = 0.12F; // stops the lobes z-fighting where they cross
    // Turns the one-sided lobes over so their lit side faces up when the tail lies on the ground
    private static final float FLUKE_FLIP = Mth.PI;

    // Top row of the vanilla leg texture each segment shows; leggings paint rows 20-28, boots 26-31
    private static final int[] ARMOR_ROWS = { 20, 21, 22, 23, 24, 26, 26, 29 };
    private static final int FIRST_BOOTS_SEGMENT = 6;
    private static final float WAIST_ARMOR_INFLATE = 0.5F;
    private static final float TAIL_ARMOR_INFLATE = 0.4F;
    private static final float TAIL_ARMOR_OVERLAP = 0.1F; // keeps shell ends off the segment ends
    private static final float FLUKE_ARMOR_INFLATE = 0.25F;
    private static final float FLUKE_ARMOR_THICKNESS = 0.5F;

    // Animation, in radians and radians per tick
    private static final float TAIL_CURL = 1.38F; // backward arc on land
    private static final float TAIL_CURL_BIAS = 0.15F; // lower = straighter at the hip, tighter near the fluke
    private static final float IDLE_SPEED = 0.07F;
    private static final float IDLE_AMPLITUDE = 0.05F;
    private static final float WALK_SPEED = 0.6662F; // vanilla leg swing frequency
    private static final float WALK_AMPLITUDE = 0.18F;
    private static final float SWIM_SPEED = 0.28F;
    private static final float SWIM_AMPLITUDE = 0.22F;
    private static final float WAVE_PHASE_SPAN = 2.4F; // wave delay from hip to fluke
    private static final float FIN_FLUTTER_SPEED = 0.12F;
    private static final float FIN_FLUTTER = 0.08F;

    // How much of the land curl each joint takes, growing toward the fluke so the siren stands
    // fairly upright and leans on the end of its tail
    private static final float[] LAND_CURL = new float[TAIL_SEGMENTS + 1];

    static {
        float sum = 0.0F;
        for (int i = 0; i < LAND_CURL.length; i++) {
            sum += TAIL_CURL_BIAS + (float) i / (LAND_CURL.length - 1);
        }
        for (int i = 0; i < LAND_CURL.length; i++) {
            LAND_CURL[i] = TAIL_CURL * (TAIL_CURL_BIAS + (float) i / (LAND_CURL.length - 1)) / sum;
        }
    }

    private final ModelPart rightLegProxy;
    private final ModelPart leftLegProxy;
    private final ModelPart waist; // armor layer only
    private final ModelPart chest; // body layer only
    private final ModelPart[] tail = new ModelPart[TAIL_SEGMENTS + 1]; // segments, then the fluke
    private final ModelPart rightEarFin;
    private final ModelPart leftEarFin;
    private final float earFinYaw;

    public SirenModel(ModelPart root) {
        // The armor layer only has the body and tail
        this.head = getChildSafe(root, "Head");
        this.body = root.getChild("Body");
        this.rightArm = getChildSafe(root, "RightArm");
        this.leftArm = getChildSafe(root, "LeftArm");
        this.rightLegProxy = root.getChild("RightLegProxy");
        this.leftLegProxy = root.getChild("LeftLegProxy");
        // PlayerAddonLayer syncs these from the player, so the tail can follow shared leg poses
        this.rightLeg = rightLegProxy;
        this.leftLeg = leftLegProxy;
        this.waist = getChildSafe(body, "Waist");
        this.chest = getChildSafe(body, "Chest");

        ModelPart parent = body;
        for (int i = 0; i < TAIL_SEGMENTS; i++) {
            parent = parent.getChild("Tail" + i);
            tail[i] = parent;
        }
        tail[TAIL_SEGMENTS] = parent.getChild("Fluke");

        this.rightEarFin = head == null ? null : head.getChild("RightEarFin");
        this.leftEarFin = head == null ? null : head.getChild("LeftEarFin");
        this.earFinYaw = leftEarFin == null ? 0.0F : leftEarFin.yRot;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        addLegProxies(root);

        // A size smaller than the player's head, so it doesn't swamp the body
        PartDefinition head = root.addOrReplaceChild("Head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("Crest", sidePlane(32, 0, -4.0F, 4.0F, 8.0F, false),
                PartPose.offsetAndRotation(0.0F, -7.0F, -1.0F, -0.3F, 0.0F, 0.0F));
        head.addOrReplaceChild("RightEarFin", sidePlane(48, 0, -3.0F, 7.0F, 7.0F, false),
                PartPose.offsetAndRotation(-3.5F, -4.5F, -1.0F, 0.15F, -0.6F, 0.1F));
        head.addOrReplaceChild("LeftEarFin", sidePlane(48, 0, -3.0F, 7.0F, 7.0F, true),
                PartPose.offsetAndRotation(3.5F, -4.5F, -1.0F, 0.15F, 0.6F, -0.1F));
        head.addOrReplaceChild("RightGill", sidePlane(32, 32, 0.0F, 3.0F, 4.0F, false),
                PartPose.offsetAndRotation(-3.5F, -2.0F, -2.0F, 0.0F, -0.3F, 0.0F));
        head.addOrReplaceChild("LeftGill", sidePlane(32, 32, 0.0F, 3.0F, 4.0F, true),
                PartPose.offsetAndRotation(3.5F, -2.0F, -2.0F, 0.0F, 0.3F, 0.0F));
        // Finned "hair" hanging down the back of the head
        head.addOrReplaceChild("Veil",
                CubeListBuilder.create().texOffs(48, 50).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 11.0F, 0.0F,
                        EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0.0F, -6.0F, 3.6F, 0.2F, 0.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("Body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 10.0F, 4.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("Chest",
                CubeListBuilder.create().texOffs(0, 30).addBox(-4.0F, -2.0F, -2.0F, 8.0F, 2.0F, 4.0F,
                        new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, 3.5F, -0.9F, 1.1781F, 0.0F, 0.0F));
        // Untilted, so its whole base runs along the back
        body.addOrReplaceChild("DorsalFin", sidePlane(24, 16, 0.0F, 9.0F, 5.0F, false),
                PartPose.offset(0.0F, 1.0F, 2.0F));

        PartDefinition rightArm = root.addOrReplaceChild("RightArm",
                CubeListBuilder.create().texOffs(34, 16).addBox(-2.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        rightArm.addOrReplaceChild("RightArmFin", sidePlane(24, 30, 0.0F, 6.0F, 3.0F, false),
                PartPose.offsetAndRotation(-2.0F, 4.0F, 1.0F, 0.0F, -0.2F, 0.0F));
        PartDefinition leftArm = root.addOrReplaceChild("LeftArm",
                CubeListBuilder.create().texOffs(48, 16).addBox(-1.0F, -2.0F, -2.0F, 3.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        leftArm.addOrReplaceChild("LeftArmFin", sidePlane(24, 30, 0.0F, 6.0F, 3.0F, true),
                PartPose.offsetAndRotation(2.0F, 4.0F, 1.0F, 0.0F, 0.2F, 0.0F));

        addTail(body, false);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Armor shell over the tail, using vanilla armor textures. The side fins poke through. */
    public static LayerDefinition createArmorLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        addLegProxies(root);

        PartDefinition body = root.addOrReplaceChild("Body", CubeListBuilder.create(), PartPose.ZERO);
        // Leggings waistband, using the band vanilla leggings draw on the hips
        body.addOrReplaceChild("Waist", CubeListBuilder.create().texOffs(16, 23)
                .addBox(-4.0F, 5.0F, -2.0F, 8.0F, 5.0F, 4.0F, new CubeDeformation(WAIST_ARMOR_INFLATE)),
                PartPose.ZERO);

        addTail(body, true);
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void addLegProxies(PartDefinition root) {
        root.addOrReplaceChild("RightLegProxy", CubeListBuilder.create(), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("LeftLegProxy", CubeListBuilder.create(), PartPose.offset(1.9F, 12.0F, 0.0F));
    }

    /** Shared by both layers so the tail and its armor always line up. */
    private static void addTail(PartDefinition body, boolean armor) {
        // Each segment hangs off the one above, so bending one bends everything below it
        PartDefinition[] segments = new PartDefinition[TAIL_SEGMENTS];
        PartDefinition parent = body;
        for (int i = 0; i < TAIL_SEGMENTS; i++) {
            parent = parent.addOrReplaceChild("Tail" + i, armor ? segmentArmor(i) : segment(i),
                    PartPose.offset(0.0F, i == 0 ? TAIL_TOP_Y : SEGMENT_STEP, 0.0F));
            segments[i] = parent;
        }

        if (!armor) {
            segments[2].addOrReplaceChild("RightSideFin", flatPlane(22, 44, 5.0F, 6.0F, false, -5.0F),
                    PartPose.offsetAndRotation(-3.0F, 1.5F, 0.0F, 0.0F, 0.0F, -0.35F));
            segments[2].addOrReplaceChild("LeftSideFin", flatPlane(22, 44, 5.0F, 6.0F, true, 0.0F),
                    PartPose.offsetAndRotation(3.0F, 1.5F, 0.0F, 0.0F, 0.0F, 0.35F));
            segments[3].addOrReplaceChild("TailFin", sidePlane(40, 50, 0.0F, 3.0F, 4.0F, false),
                    PartPose.offset(0.0F, 0.0F, 1.5F));
        }

        PartDefinition fluke = parent.addOrReplaceChild("Fluke", CubeListBuilder.create(),
                PartPose.offset(0.0F, SEGMENT_STEP, 0.0F));
        fluke.addOrReplaceChild("FlukeRight", armor ? flukeArmorLobe(false) : flukeLobe(false),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, FLUKE_FLIP + FLUKE_TWIST, FLUKE_SPREAD));
        fluke.addOrReplaceChild("FlukeLeft", armor ? flukeArmorLobe(true) : flukeLobe(true),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, FLUKE_FLIP - FLUKE_TWIST, -FLUKE_SPREAD));
    }

    private static boolean isShrunk(int index) {
        return index % 2 == 0;
    }

    private static CubeListBuilder segment(int index) {
        float width = SEGMENT_WIDTHS[index];
        float depth = SEGMENT_DEPTHS[index];
        return CubeListBuilder.create().texOffs(SEGMENT_UVS[index][0], SEGMENT_UVS[index][1])
                .addBox(-width / 2.0F, 0.0F, -depth / 2.0F, width, SEGMENT_HEIGHT, depth,
                        new CubeDeformation(isShrunk(index) ? -SEGMENT_SHRINK : 0.0F));
    }

    /** Leggings or boots around a segment, keeping the same every-other shrink. */
    private static CubeListBuilder segmentArmor(int index) {
        float grow = TAIL_ARMOR_INFLATE - (isShrunk(index) ? SEGMENT_SHRINK : 0.0F);
        float width = SEGMENT_WIDTHS[index] + 2.0F * grow;
        float depth = SEGMENT_DEPTHS[index] + 2.0F * grow;
        // UV origin is 4 rows above the side faces
        int texV = ARMOR_ROWS[index] - 4;
        return index >= FIRST_BOOTS_SEGMENT ? bootColumn(texV, width, depth) : legHalves(texV, width, depth);
    }

    /** Leggings on a segment: a right and a mirrored left leg column side by side. */
    private static CubeListBuilder legHalves(int texV, float width, float depth) {
        float halfWidth = width / 2.0F;
        float growX = (halfWidth - 4.0F) / 2.0F;
        CubeDeformation deformation = new CubeDeformation(growX, TAIL_ARMOR_OVERLAP, (depth - 4.0F) / 2.0F);
        // Halves meet at x=0 so they don't z-fight
        return CubeListBuilder.create()
                .texOffs(0, texV).addBox(growX - halfWidth, 0.0F, -2.0F, 4.0F, SEGMENT_HEIGHT, 4.0F, deformation)
                .texOffs(0, texV).mirror().addBox(growX, 0.0F, -2.0F, 4.0F, SEGMENT_HEIGHT, 4.0F, deformation);
    }

    /** One leg column, so the narrow end looks like a single boot. */
    private static CubeListBuilder bootColumn(int texV, float width, float depth) {
        CubeDeformation deformation = new CubeDeformation((width - 4.0F) / 2.0F, TAIL_ARMOR_OVERLAP,
                (depth - 4.0F) / 2.0F);
        return CubeListBuilder.create().texOffs(0, texV)
                .addBox(-2.0F, 0.0F, -2.0F, 4.0F, SEGMENT_HEIGHT, 4.0F, deformation);
    }

    /** A fin standing up along Z, seen from the sides. Addons don't cull faces, so one side is enough. */
    private static CubeListBuilder sidePlane(int u, int v, float y, float height, float length, boolean mirror) {
        return CubeListBuilder.create().texOffs(u, v).mirror(mirror)
                .addBox(0.0F, y, 0.0F, 0.0F, height, length, EnumSet.of(Direction.WEST));
    }

    /** A fin lying flat, seen from above. */
    private static CubeListBuilder flatPlane(int u, int v, float width, float length, boolean mirror, float x) {
        return CubeListBuilder.create().texOffs(u, v).mirror(mirror)
                .addBox(x, 0.0F, -2.0F, width, 0.0F, length, EnumSet.of(Direction.UP));
    }

    private static CubeListBuilder flukeLobe(boolean mirror) {
        return CubeListBuilder.create().texOffs(22, 50).mirror(mirror)
                .addBox(-FLUKE_WIDTH / 2.0F, 0.0F, 0.0F, FLUKE_WIDTH, FLUKE_LENGTH, 0.0F,
                        EnumSet.of(Direction.NORTH));
    }

    /** Thin slab over a fluke lobe, stretched from the boot part of the leg texture. */
    private static CubeListBuilder flukeArmorLobe(boolean mirror) {
        float growX = (FLUKE_WIDTH + 2.0F * FLUKE_ARMOR_INFLATE - 4.0F) / 2.0F;
        float growY = (FLUKE_LENGTH + 2.0F * FLUKE_ARMOR_INFLATE - 6.0F) / 2.0F;
        float growZ = (FLUKE_ARMOR_THICKNESS - 4.0F) / 2.0F;
        // Keeps the stretched slab starting at the lobe's root
        float originY = growY - FLUKE_ARMOR_INFLATE;
        return CubeListBuilder.create().texOffs(0, 22).mirror(mirror)
                .addBox(-2.0F, originY, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(growX, growY, growZ));
    }

    /** Lets the chest hide under a chestplate, like the chest addon. */
    public void setChestVisible(boolean visible) {
        if (chest != null) {
            chest.visible = visible;
        }
    }

    @Override
    public void setArmorPieceVisibility(boolean leggings, boolean boots) {
        if (waist != null) {
            waist.visible = leggings;
        }
        // skipDraw still draws children, so the boot segments can show on their own
        for (int i = 0; i < FIRST_BOOTS_SEGMENT; i++) {
            tail[i].skipDraw = !leggings;
        }
        tail[FIRST_BOOTS_SEGMENT].visible = boots;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        float swim = getSwimAmount(entity, ageInTicks);
        float moving = Math.min(limbSwingAmount, 1.0F);
        // Sneaking already leans the body forward, so curl the tail less
        float curlScale = 1.0F - body.xRot / TAIL_CURL;

        for (int i = 0; i < tail.length; i++) {
            float t = (float) i / (tail.length - 1);
            float offset = WAVE_PHASE_SPAN * t;
            float weight = 0.15F + 0.25F * t;

            // Idle sways sideways, since bending the curl would lift the fluke off the ground
            float landPitch = LAND_CURL[i] * curlScale;
            float landRoll = Mth.sin(ageInTicks * IDLE_SPEED - offset) * IDLE_AMPLITUDE * weight
                    + Mth.sin(limbSwing * WALK_SPEED - offset) * WALK_AMPLITUDE * moving * weight;
            float swimPitch = Mth.sin(ageInTicks * SWIM_SPEED - offset) * SWIM_AMPLITUDE * (0.5F + moving) * weight;

            tail[i].xRot = Mth.lerp(swim, landPitch, swimPitch);
            tail[i].zRot = landRoll * (1.0F - swim);
        }

        // Follow poses both legs share, like sitting in a boat
        tail[0].xRot += (rightLegProxy.xRot + leftLegProxy.xRot) * 0.5F;
        tail[0].zRot += (rightLegProxy.zRot + leftLegProxy.zRot) * 0.5F;

        if (rightEarFin != null) {
            float flutter = Mth.sin(ageInTicks * FIN_FLUTTER_SPEED) * FIN_FLUTTER;
            rightEarFin.yRot = -earFinYaw - flutter;
            leftEarFin.yRot = earFinYaw + flutter;
        }
    }

    private static float getSwimAmount(Entity entity, float ageInTicks) {
        if (!(entity instanceof LivingEntity living)) {
            return 0.0F;
        }
        float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        return living.getSwimAmount(partialTick);
    }
}
