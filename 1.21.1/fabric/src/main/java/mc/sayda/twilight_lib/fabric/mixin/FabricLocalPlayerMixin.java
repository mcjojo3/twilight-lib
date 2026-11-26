package mc.sayda.twilight_lib.fabric.mixin;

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

// Lets the ELYTRA_FLIGHT attribute start a glide without an elytra, like NeoForgeLocalPlayerMixin
@SuppressWarnings("null")
@Mixin(LocalPlayer.class)
public abstract class FabricLocalPlayerMixin {

    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"), require = 0)
    private boolean twilight_lib$redirectIsElytra(ItemStack stack, Item item) {
        return (item == Items.ELYTRA && twilight_lib$canGlide()) || stack.is(item);
    }

    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ElytraItem;isFlyEnabled(Lnet/minecraft/world/item/ItemStack;)Z"), require = 0)
    private boolean twilight_lib$redirectIsFlyEnabled(ItemStack stack) {
        return twilight_lib$canGlide() || ElytraItem.isFlyEnabled(stack);
    }

    @Unique
    private boolean twilight_lib$canGlide() {
        LivingEntity self = (LivingEntity) (Object) this;
        var attr = self.getAttribute(ModAttributes.getHolder(ModAttributes.ELYTRA_FLIGHT));
        return attr != null && attr.getValue() > 0 && !self.isInWater();
    }
}
