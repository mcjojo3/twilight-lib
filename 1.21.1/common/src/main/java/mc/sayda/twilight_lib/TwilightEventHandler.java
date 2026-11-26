package mc.sayda.twilight_lib;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public class TwilightEventHandler {

    public static void init() {
    }

    public static boolean onTryToStartFallFlying(Player player) {
        var elytraAttr = ModAttributes.getHolder(ModAttributes.ELYTRA_FLIGHT);
        if (player.getAttributes().hasAttribute(elytraAttr)) {
            var attr = player.getAttribute(elytraAttr);
            if (attr != null && attr.getValue() > 0) {
                boolean canFly = !player.onGround()
                        && !player.isInWater()
                        && !player.hasEffect(MobEffects.LEVITATION);
                if (canFly) {
                    player.startFallFlying();
                    return true;
                }
            }
        }
        return false;
    }
}
