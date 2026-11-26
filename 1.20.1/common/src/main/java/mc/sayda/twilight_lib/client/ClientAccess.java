package mc.sayda.twilight_lib.client;

import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class ClientAccess {
    public static Level getLevel() {
        return EnvExecutor.getEnvSpecific(() -> () -> Minecraft.getInstance().level, () -> () -> null);
    }

    public static void setScreen(Screen screen) {
        EnvExecutor.runInEnv(Env.CLIENT, () -> () -> Minecraft.getInstance().setScreen(screen));
    }

    public static Player getPlayer() {
        return EnvExecutor.getEnvSpecific(() -> () -> Minecraft.getInstance().player, () -> () -> null);
    }
}
