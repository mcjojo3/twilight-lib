package mc.sayda.twilight_lib.mixin;

import mc.sayda.twilight_lib.ModAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {

    protected LivingEntityMixin(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"), require = 0)
    private boolean twilight_lib$redirectIsElytra(ItemStack stack, Item item) {
        return (item == Items.ELYTRA && twilight_lib$canGlide()) || stack.is(item);
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ElytraItem;isFlyEnabled(Lnet/minecraft/world/item/ItemStack;)Z"), require = 0)
    private boolean twilight_lib$redirectIsFlyEnabled(ItemStack stack) {
        return twilight_lib$canGlide() || ElytraItem.isFlyEnabled(stack);
    }

    @Redirect(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"), require = 0)
    private void twilight_lib$redirectHurtAndBreak(ItemStack stack, int amount, LivingEntity entity,
            EquipmentSlot slot) {
        var attr = entity.getAttribute(ModAttributes.getHolder(ModAttributes.ELYTRA_FLIGHT));
        if (attr != null && attr.getValue() > 0) {
            return; // no real elytra to wear down
        }
        stack.hurtAndBreak(amount, entity, slot);
    }

    @Inject(method = "travel", at = @At("HEAD"))
    private void twilight_lib$onTravel(Vec3 input, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isFallFlying()) {
            var attr = self.getAttribute(ModAttributes.getHolder(ModAttributes.ELYTRA_FLIGHT));
            double flightValue = attr != null ? attr.getValue() : 0;
            if (flightValue > 0 && !self.isInWater()) {
                // Forward input boosts along the look direction, backward input brakes
                if (input.z > 0) {
                    Vec3 look = this.getLookAngle();
                    Vec3 move = this.getDeltaMovement();
                    double boost = flightValue * 0.001;
                    this.setDeltaMovement(move.add(look.x * boost, look.y * boost, look.z * boost));
                } else if (input.z < 0) {
                    this.setDeltaMovement(this.getDeltaMovement().scale(0.95));
                }
            }
        }
    }

    @Unique
    private boolean twilight_lib$canGlide() {
        LivingEntity self = (LivingEntity) (Object) this;
        var attr = self.getAttribute(ModAttributes.getHolder(ModAttributes.ELYTRA_FLIGHT));
        return attr != null && attr.getValue() > 0 && !self.isInWater();
    }
}
