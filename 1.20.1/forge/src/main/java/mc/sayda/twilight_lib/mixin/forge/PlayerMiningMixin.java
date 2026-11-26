package mc.sayda.twilight_lib.mixin.forge;

import mc.sayda.twilight_lib.ModAttributes;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMiningMixin {

    @Inject(method = "getDigSpeed", at = @At("RETURN"), remap = false, cancellable = true)
    private void twilight_lib$modifyDigSpeed(BlockState state, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        float original = cir.getReturnValue();
        Player player = (Player) (Object) this;
        Attribute penalty = ModAttributes.MINING_PENALTY.get();
        if (penalty == null || player.getAttributeValue(penalty) > 0)
            return;

        double multiplier = 1.0;
        if (player.isEyeInFluid(FluidTags.WATER) && !EnchantmentHelper.hasAquaAffinity(player)) {
            multiplier *= TwilightConfig.MINING_WATER_SLOWDOWN_MULTIPLIER.get();
        }
        if (!player.onGround()) {
            multiplier *= TwilightConfig.MINING_FLIGHT_SLOWDOWN_MULTIPLIER.get();
        }

        if (multiplier > 1.0) {
            cir.setReturnValue(original * (float) multiplier);
        }
    }
}
