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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.Set;

public class KitsuneTailsVariantModel<T extends Entity> extends BaseAddonModel<T> {
    public static final ModelLayerLocation LAYER_1_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_1"), "main");
    public static final ModelLayerLocation LAYER_2_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_2"), "main");
    public static final ModelLayerLocation LAYER_3_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_3"), "main");
    public static final ModelLayerLocation LAYER_4_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_4"), "main");
    public static final ModelLayerLocation LAYER_5_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_5"), "main");
    public static final ModelLayerLocation LAYER_6_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_6"), "main");
    public static final ModelLayerLocation LAYER_7_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_7"), "main");
    public static final ModelLayerLocation LAYER_8_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_8"), "main");
    public static final ModelLayerLocation LAYER_9_TAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "kitsune_tails_9"), "main");

    private static final int TAIL_COUNT = 9;

    // Idle sway per tail: x speed, x phase, x amount, z speed, z phase, z amount
    private static final float[][] SWAY = {
            { 0.067F, 0.0F, 0.05F, 0.05F, 0.0F, 0.03F },
            { 0.08F, 1.0F, 0.06F, 0.06F, 0.5F, 0.04F },
            { 0.05F, 0.5F, 0.045F, 0.045F, 0.0F, 0.035F },
            { 0.055F, 2.0F, 0.055F, 0.048F, 1.5F, 0.038F },
            { 0.072F, 0.8F, 0.05F, 0.053F, 0.3F, 0.04F },
            { 0.065F, 1.5F, 0.06F, 0.058F, 1.0F, 0.045F },
            { 0.075F, 0.3F, 0.055F, 0.051F, 2.0F, 0.038F },
            { 0.062F, 1.2F, 0.05F, 0.056F, 0.8F, 0.04F },
            { 0.07F, 2.5F, 0.06F, 0.049F, 1.8F, 0.035F },
    };

    private final ModelPart[] tails = new ModelPart[TAIL_COUNT];
    private final float[] baseRotX = new float[TAIL_COUNT];
    private final float[] baseRotZ = new float[TAIL_COUNT];
    private boolean baseRotationsStored = false;

    // Tail numbers (1-9) shown by this variant
    private final Set<Integer> visibleTails;

    public KitsuneTailsVariantModel(ModelPart root, Set<Integer> visibleTails) {
        this.body = getChildSafe(root, "Body");
        this.visibleTails = visibleTails;

        for (int i = 0; i < TAIL_COUNT; i++) {
            ModelPart tail = body != null ? getChildSafe(body, "Tail" + (i + 1)) : null;
            tails[i] = tail;
            if (tail != null) {
                tail.visible = visibleTails.contains(i + 1);
            }
        }
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        // Grab the rest pose on the first frame, after PlayerAddonLayer has synced the body
        if (!baseRotationsStored) {
            for (int i = 0; i < TAIL_COUNT; i++) {
                if (tails[i] != null) {
                    baseRotX[i] = tails[i].xRot;
                    baseRotZ[i] = tails[i].zRot;
                }
            }
            baseRotationsStored = true;
        }

        for (int i = 0; i < TAIL_COUNT; i++) {
            ModelPart tail = tails[i];
            if (tail == null || !visibleTails.contains(i + 1)) {
                continue;
            }
            float[] sway = SWAY[i];
            tail.xRot = baseRotX[i] + Mth.cos(ageInTicks * sway[0] + sway[1]) * sway[2];
            tail.zRot = baseRotZ[i] + Mth.sin(ageInTicks * sway[3] + sway[4]) * sway[5];
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition Body = partdefinition.addOrReplaceChild("Body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // Root pose of each tail, fanned out around the base
        float[][] tailRotations = {
                { 1.2217F, 0.0F, 0.0F },
                { 1.0917F, 0.1647F, 0.4997F },
                { 1.0917F, -0.1647F, -0.4997F },
                { 1.3908F, -0.3007F, -1.0199F },
                { 1.3996F, -0.3265F, -1.5718F },
                { 1.7508F, -0.3007F, -2.1217F },
                { 1.3908F, 0.3007F, 1.0199F },
                { 1.4007F, 0.3229F, 1.5719F },
                { 1.7508F, 0.3007F, 2.1217F },
        };

        for (int i = 0; i < TAIL_COUNT; i++) {
            float[] rot = tailRotations[i];
            PartDefinition tail = Body.addOrReplaceChild("Tail" + (i + 1), CubeListBuilder.create(),
                    PartPose.offsetAndRotation(0.0F, 10.0F, 2.0F, rot[0], rot[1], rot[2]));

            tail.addOrReplaceChild("Tail_r" + (i + 1),
                    CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -4.5F, 4.0F, 4.0F, 9.0F,
                            new CubeDeformation(0.0F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, 4.5F, 0.0F, 0.0F, -3.1416F));
        }

        return LayerDefinition.create(meshdefinition, 64, 64);
    }
}