package mc.sayda.twilight_lib.client.model.addon;

import mc.sayda.twilight_lib.TwilightLib;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Generic wing model for 10x14 textures, with idle and flying animations.
 */
public class WingsModel<T extends Entity> extends BaseAddonModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, "wings"), "main");

    private static final float IDLE_ANGLE = 1.0472F; // 60 degrees

    private final ModelPart leftWing;
    private final ModelPart rightWing;

    public WingsModel(ModelPart root) {
        this.body = getChildSafe(root, "Body");
        if (this.body != null) {
            this.leftWing = getChildSafe(this.body, "left_wing");
            this.rightWing = getChildSafe(this.body, "right_wing");
        } else {
            this.leftWing = null;
            this.rightWing = null;
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition Body = partdefinition.addOrReplaceChild("Body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 0.0F, 0.0F));

        // Front face is u 0-10, back face u 10-20
        Body.addOrReplaceChild("right_wing",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-10.0F, -14.0F, 0.0F, 10.0F, 14.0F, 0.0F, new CubeDeformation(0.01F)),
                PartPose.offsetAndRotation(-0.5F, 11.0F, 2.0F, 0.0F, IDLE_ANGLE, 0.0F));

        // Mirrored so it uses the same texture as the right wing, flipped
        Body.addOrReplaceChild("left_wing",
                CubeListBuilder.create()
                        .mirror()
                        .texOffs(0, 0)
                        .addBox(0.0F, -14.0F, 0.0F, 10.0F, 14.0F, 0.0F, new CubeDeformation(0.01F)),
                PartPose.offsetAndRotation(0.5F, 11.0F, 2.0F, 0.0F, -IDLE_ANGLE, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        if (leftWing == null || rightWing == null) {
            return;
        }

        boolean flying = (entity instanceof LivingEntity living && living.isFallFlying())
                || (!entity.onGround() && !entity.isInWater());

        if (flying) {
            // Fast flap between roughly 23 and 80 degrees
            float flap = 0.9F + Mth.cos(ageInTicks * 1.2F) * 0.5F;
            rightWing.yRot = flap;
            leftWing.yRot = -flap;
        } else {
            float sway = Mth.cos(ageInTicks * 0.05F) * 0.25F;
            rightWing.yRot = IDLE_ANGLE + sway;
            leftWing.yRot = -IDLE_ANGLE - sway;
        }
    }
}
