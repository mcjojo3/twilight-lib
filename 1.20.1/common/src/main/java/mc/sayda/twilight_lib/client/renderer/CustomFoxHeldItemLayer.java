package mc.sayda.twilight_lib.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import net.minecraft.client.model.FoxModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

public class CustomFoxHeldItemLayer extends RenderLayer<Fox, FoxModel<Fox>> {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final float YOUNG_FOX_Y_OFFSET = 0.6F;
    private static final float YOUNG_FOX_Z_OFFSET = -0.5F;
    private static final float HEAD_OFFSET = 0.0625F; // one pixel
    private static final float MOUTH_Z_OFFSET = -0.25F;
    private static final float ITEM_X_ROTATION = -90.0F;
    private static final float ITEM_Y_POSITION_FIX = 0.06F;
    private static final float ITEM_Z_POSITION_FIX = 0.21F;

    private final ItemInHandRenderer itemInHandRenderer;

    public CustomFoxHeldItemLayer(RenderLayerParent<Fox, FoxModel<Fox>> parent, ItemInHandRenderer itemRenderer) {
        super(parent);
        this.itemInHandRenderer = itemRenderer;
        LOGGER.debug("Yeah? Well... Initialized CustomFoxHeldItemLayer with custom item rotation");
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
                       Fox fox, float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack itemStack = fox.getItemBySlot(EquipmentSlot.MAINHAND);
        if (itemStack.isEmpty()) return;

        FoxModel<Fox> parentModel = this.getParentModel();
        if (parentModel == null || parentModel.head == null) {
            return;
        }

        poseStack.pushPose();

        // Same mouth position as vanilla's FoxHeldItemLayer
        if (parentModel.young) {
            poseStack.translate(0.0F, YOUNG_FOX_Y_OFFSET, YOUNG_FOX_Z_OFFSET);
        }
        parentModel.head.translateAndRotate(poseStack);
        poseStack.translate(HEAD_OFFSET, HEAD_OFFSET, MOUTH_Z_OFFSET);

        // Our own item rotation, the reason this layer replaces vanilla's
        poseStack.mulPose(Axis.XP.rotationDegrees(ITEM_X_ROTATION));
        poseStack.translate(0.0F, ITEM_Y_POSITION_FIX, ITEM_Z_POSITION_FIX);

        this.itemInHandRenderer.renderItem(fox, itemStack, ItemDisplayContext.GROUND, false, poseStack, buffer,
                packedLight);

        poseStack.popPose();
    }
}
