package mc.sayda.twilight_lib.mixin;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.capabilities.IMorph;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Plays the morphed entity's hurt and death sounds. */
@Mixin(value = Player.class)
public class PlayerMorphSoundMixin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<EntityType<?>, LivingEntity> SOUND_PROXY_CACHE = new ConcurrentHashMap<>();

    @Inject(method = "getHurtSound", at = @At("HEAD"), cancellable = true)
    private void twilight_lib$onGetHurtSound(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
        Player player = (Player) (Object) this;
        EntityType<?> morphType = twilight_lib$getMorphType(player);
        if (morphType == null)
            return;

        try {
            LivingEntity proxy = twilight_lib$getSoundProxy(morphType, player.level());
            if (proxy != null) {
                // Invoker, because calling the protected method directly hits a VerifyError on Forge
                SoundEvent morphSound = ((LivingEntityAccessor) proxy).twilight_lib$callGetHurtSound(source);
                if (morphSound != null) {
                    cir.setReturnValue(morphSound);
                }
            }
        } catch (Exception e) {
            LOGGER.error("How did I?! Uuuughh! Failed to get morph hurt sound", e);
        }
    }

    @Inject(method = "getDeathSound", at = @At("HEAD"), cancellable = true)
    private void twilight_lib$onGetDeathSound(CallbackInfoReturnable<SoundEvent> cir) {
        Player player = (Player) (Object) this;
        EntityType<?> morphType = twilight_lib$getMorphType(player);
        if (morphType == null)
            return;

        try {
            LivingEntity proxy = twilight_lib$getSoundProxy(morphType, player.level());
            if (proxy != null) {
                SoundEvent morphSound = ((LivingEntityAccessor) proxy).twilight_lib$callGetDeathSound();
                if (morphSound != null) {
                    cir.setReturnValue(morphSound);
                }
            }
        } catch (Exception e) {
            LOGGER.error("How did I?! Uuuughh! Failed to get morph death sound", e);
        }
    }

    @Unique
    private static EntityType<?> twilight_lib$getMorphType(Player player) {
        IMorph morph = DataUtils.getMorphData(player);
        return morph != null ? morph.getCachedEntityType() : null;
    }

    @Unique
    private static LivingEntity twilight_lib$getSoundProxy(EntityType<?> morphType, Level level) {
        return SOUND_PROXY_CACHE.computeIfAbsent(morphType,
                type -> type.create(level) instanceof LivingEntity living ? living : null);
    }
}
