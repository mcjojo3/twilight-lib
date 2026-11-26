package mc.sayda.twilight_lib.fabric;

import mc.sayda.twilight_lib.client.TwilightLibClient;
import net.fabricmc.api.ClientModInitializer;

public class TwilightLibFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // PlayerAddonLayer is added by the common PlayerRendererMixin
        TwilightLibClient.init();
    }
}
