package mc.sayda.twilight_lib.mixin.fabric;

import mc.sayda.twilight_lib.TwilightLib;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Fabric's START_TRACKING fires before the spawn packet, so the client would drop our sync
@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
    @Shadow @Final private Entity entity;

    @Inject(method = "addPairing", at = @At("TAIL"))
    private void twilight_lib$afterAddPairing(ServerPlayer tracker, CallbackInfo ci) {
        if (this.entity instanceof ServerPlayer) {
            TwilightLib.onStartTracking(tracker, this.entity);
        }
    }
}
