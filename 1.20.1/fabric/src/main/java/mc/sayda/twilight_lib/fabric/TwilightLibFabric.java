package mc.sayda.twilight_lib.fabric;

import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.config.fabric.ConfigPlatformImpl;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

public class TwilightLibFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ConfigPlatformImpl.registerConfig();

        TwilightLib.init();

        // Start-tracking sync lives in ServerEntityMixin
        ServerPlayerEvents.AFTER_RESPAWN.register(
                (oldPlayer, newPlayer, alive) -> TwilightLib.onPlayerRespawn(newPlayer));
    }
}
