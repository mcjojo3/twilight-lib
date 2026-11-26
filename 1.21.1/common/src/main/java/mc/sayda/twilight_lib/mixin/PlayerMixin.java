package mc.sayda.twilight_lib.mixin;

import mc.sayda.twilight_lib.TwilightEventHandler;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {

    protected PlayerMixin(EntityType<? extends LivingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "tryToStartFallFlying()Z", at = @At("HEAD"), cancellable = true)
    public void twilight_lib$tryToStartFallFlying(CallbackInfoReturnable<Boolean> cir) {
        if (TwilightEventHandler.onTryToStartFallFlying((Player) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
