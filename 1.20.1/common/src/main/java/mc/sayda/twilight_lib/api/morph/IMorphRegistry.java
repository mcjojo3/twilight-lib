package mc.sayda.twilight_lib.api.morph;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.Optional;

/** Registry for morphs. */
public interface IMorphRegistry {
    void register(IMorph morph);

    Optional<IMorph> get(ResourceLocation id);

    Collection<IMorph> getAll();

    boolean contains(ResourceLocation id);

    static IMorphRegistry getInstance() {
        return MorphRegistryPlaceholder.INSTANCE;
    }

    class MorphRegistryPlaceholder {
        public static IMorphRegistry INSTANCE;
    }
}
