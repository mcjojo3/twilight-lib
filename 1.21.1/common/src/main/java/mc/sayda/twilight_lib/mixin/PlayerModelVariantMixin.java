package mc.sayda.twilight_lib.mixin;

import mc.sayda.twilight_lib.api.model_variant.IModelVariant;
import mc.sayda.twilight_lib.api.model_variant.IModelVariantRegistry;
import mc.sayda.twilight_lib.capabilities.DataUtils;
import mc.sayda.twilight_lib.client.ClientModelVariantCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.UUID;

@Mixin(PlayerInfo.class)
public class PlayerModelVariantMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void twilightlib$overridePlayerSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        PlayerInfo playerInfo = (PlayerInfo) (Object) this;
        UUID playerUUID = playerInfo.getProfile().getId();
        PlayerSkin originalSkin = cir.getReturnValue();

        if (originalSkin == null)
            return;

        // The local player reads its own data, so first person is right before any sync arrives
        Minecraft minecraftInstance = Minecraft.getInstance();
        if (minecraftInstance.player != null && minecraftInstance.player.getUUID().equals(playerUUID)) {
            var modelVariantData = DataUtils.getModelVariantData(minecraftInstance.player);
            if (modelVariantData != null && modelVariantData.hasCustomVariant()) {
                cir.setReturnValue(twilight_lib$withVariant(originalSkin, modelVariantData.getVariant()));
                return;
            }
        }

        ResourceLocation cachedVariantId = ClientModelVariantCache.getModelVariant(playerUUID);
        if (cachedVariantId != null) {
            cir.setReturnValue(twilight_lib$withVariant(originalSkin,
                    IModelVariantRegistry.getInstance().get(cachedVariantId)));
        }
    }

    @Unique
    private static PlayerSkin twilight_lib$withVariant(PlayerSkin skin, Optional<IModelVariant> variant) {
        PlayerSkin.Model model = variant
                .map(v -> v.isSlim() ? PlayerSkin.Model.SLIM : PlayerSkin.Model.WIDE)
                .orElse(skin.model());
        return new PlayerSkin(skin.texture(), skin.textureUrl(), skin.capeTexture(), skin.elytraTexture(),
                model, skin.secure());
    }
}
