package mc.sayda.twilight_lib.api.addon;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Optional;

/** Lets other mods register their own tails, wings and other addons. */
public interface IAddonRegistry {
    void register(IAddon addon);

    Optional<IAddon> get(ResourceLocation id);

    Collection<IAddon> getAll();

    boolean contains(ResourceLocation id);

    static IAddonRegistry getInstance() {
        return AddonRegistryPlaceholder.INSTANCE;
    }

    /** Set by Twilight Lib when its registry loads, so the API doesn't depend on the implementation. */
    class AddonRegistryPlaceholder {
        public static IAddonRegistry INSTANCE;
    }
}
