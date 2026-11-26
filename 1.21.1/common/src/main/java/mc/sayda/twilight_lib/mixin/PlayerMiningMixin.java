package mc.sayda.twilight_lib.mixin;

import mc.sayda.twilight_lib.ModAttributes;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Undoes the vanilla water and airborne mining slowdown when the MINING_PENALTY attribute is off. */
@Mixin(Player.class)
public class PlayerMiningMixin {

    private static volatile Holder<Enchantment> aquaAffinity = null;
    private static boolean aquaAffinityLookupFailed = false;

    @Inject(method = "getDigSpeed", // NeoForge-added method
            at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void twilightlib$onGetDigSpeed(BlockState state, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        twilightlib$onGetDestroySpeed(state, cir);
    }

    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void twilightlib$onGetDestroySpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;

        if (player.getAttributeValue(ModAttributes.getHolder(ModAttributes.MINING_PENALTY)) > 0) {
            return;
        }

        float currentSpeed = cir.getReturnValue();
        double multiplier = 1.0;

        boolean inWater = player.isEyeInFluid(FluidTags.WATER);
        boolean onGround = player.onGround();

        if (aquaAffinity == null && !aquaAffinityLookupFailed) {
            try {
                aquaAffinity = player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                        .getHolderOrThrow(Enchantments.AQUA_AFFINITY);
            } catch (Exception e) {
                aquaAffinityLookupFailed = true;
                return;
            }
        }

        boolean hasAquaAffinity = EnchantmentHelper.getEnchantmentLevel(aquaAffinity, player) > 0;

        if (inWater && !hasAquaAffinity) {
            double waterMultiplier = TwilightConfig.MINING_WATER_SLOWDOWN_MULTIPLIER.get();
            if (waterMultiplier >= 1.0 && waterMultiplier <= 100.0) {
                multiplier *= waterMultiplier;
            }
        }

        if (!onGround) {
            double flightMultiplier = TwilightConfig.MINING_FLIGHT_SLOWDOWN_MULTIPLIER.get();
            if (flightMultiplier >= 1.0 && flightMultiplier <= 100.0) {
                multiplier *= flightMultiplier;
            }
        }

        if (multiplier > 1.0) {
            cir.setReturnValue((float) (currentSpeed * multiplier));
        }
    }
}
