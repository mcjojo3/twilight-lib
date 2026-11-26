package mc.sayda.twilight_lib.mixin.fabric;

import mc.sayda.twilight_lib.ModAttributes;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class FabricLocalPlayerMixin {

    @SuppressWarnings("null")
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean twilight$redirectIsElytra(ItemStack stack, Item item) {
        if (item == Items.ELYTRA && twilight$canFly(stack)) {
            return true;
        }
        return stack.is(item);
    }

    @SuppressWarnings("null")
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ElytraItem;isFlyEnabled(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean twilight$redirectIsFlyEnabled(ItemStack stack) {
        return twilight$canFly(stack);
    }

    @Unique
    private boolean twilight$canFly(ItemStack stack) {
        LivingEntity self = (LivingEntity) (Object) this;
        var elytraAttr = self.getAttribute(ModAttributes.ELYTRA_FLIGHT.get());
        if (elytraAttr != null && elytraAttr.getValue() > 0 && !self.isInWater()) {
            return true;
        }
        return ElytraItem.isFlyEnabled(stack);
    }
}
