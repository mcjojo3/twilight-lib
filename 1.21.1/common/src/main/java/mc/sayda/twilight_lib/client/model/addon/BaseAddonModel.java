package mc.sayda.twilight_lib.client.model.addon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.client.model.IAddonModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Base class for addon models. Subclasses only fill in the body parts they
 * actually define; rendering and syncing skip the rest.
 */
public abstract class BaseAddonModel<T extends Entity> extends EntityModel<T> implements IAddonModel {
    private static final Logger LOGGER = LogUtils.getLogger();
    protected ModelPart head;
    protected ModelPart body;
    protected ModelPart rightArm;
    protected ModelPart leftArm;
    protected ModelPart rightLeg;
    protected ModelPart leftLeg;

    // Filled on first render so we don't allocate every frame
    private final List<ModelPart> renderParts = new ArrayList<>(6);
    private boolean renderPartsInitialized = false;

    /** Returns the named child, or null if this model doesn't define it. */
    protected ModelPart getChildSafe(ModelPart root, String name) {
        try {
            return root.getChild(name);
        } catch (NoSuchElementException e) {
            return null;
        }
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        // Called after PlayerAddonLayer copies the player's pose. Override to add idle animation on top.
    }

    private void initializeRenderParts() {
        renderParts.clear();
        for (ModelPart part : new ModelPart[] { head, body, rightArm, leftArm, rightLeg, leftLeg }) {
            if (part != null) {
                renderParts.add(part);
            }
        }
        renderPartsInitialized = true;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay,
            int color) {
        if (!renderPartsInitialized) {
            initializeRenderParts();
        }

        for (ModelPart part : renderParts) {
            // Tinting is done by the VertexConsumer, so render in plain white
            part.render(poseStack, vertexConsumer, packedLight, packedOverlay, 0xFFFFFFFF);
        }
        if (renderParts.isEmpty()) {
            LOGGER.warn("Is this the best physical representation you can manifest? No parts to render for model: {}",
                    this.getClass().getSimpleName());
        }
    }

    @Override
    public Optional<ModelPart> getHead() {
        return Optional.ofNullable(head);
    }

    @Override
    public Optional<ModelPart> getBody() {
        return Optional.ofNullable(body);
    }

    @Override
    public Optional<ModelPart> getRightArm() {
        return Optional.ofNullable(rightArm);
    }

    @Override
    public Optional<ModelPart> getLeftArm() {
        return Optional.ofNullable(leftArm);
    }

    @Override
    public Optional<ModelPart> getRightLeg() {
        return Optional.ofNullable(rightLeg);
    }

    @Override
    public Optional<ModelPart> getLeftLeg() {
        return Optional.ofNullable(leftLeg);
    }
}