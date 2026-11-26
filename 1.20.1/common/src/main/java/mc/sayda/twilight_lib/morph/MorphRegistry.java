package mc.sayda.twilight_lib.morph;

import com.mojang.logging.LogUtils;
import mc.sayda.twilight_lib.api.morph.IMorph;
import mc.sayda.twilight_lib.api.morph.IMorphRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class MorphRegistry implements IMorphRegistry {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final MorphRegistry INSTANCE = new MorphRegistry();

    static {
        IMorphRegistry.MorphRegistryPlaceholder.INSTANCE = INSTANCE;
    }

    public static MorphRegistry getInstance() {
        return INSTANCE;
    }

    private final Map<ResourceLocation, IMorph> morphs = new ConcurrentHashMap<>();
    private final Map<ResourceLocation, IMorph> vanillaCache = new ConcurrentHashMap<>();

    @Override
    public void register(IMorph morph) {
        if (morph == null || morph.getId() == null) {
            LOGGER.error("Is this the best physical representation you can manifest? Cannot register null morph or morph with null ID");
            return;
        }
        if (morphs.containsKey(morph.getId())) {
            LOGGER.warn("Or, what. Morph ID '{}' already registered, overwriting...", morph.getId());
        }
        morphs.put(morph.getId(), morph);
    }

    @Override
    public Optional<IMorph> get(ResourceLocation id) {
        IMorph morph = morphs.get(id);
        if (morph != null) {
            return Optional.of(morph);
        }

        // Any entity type works as a morph, wrapped on first use
        return Optional.ofNullable(vanillaCache.computeIfAbsent(id, key -> {
            if (BuiltInRegistries.ENTITY_TYPE.containsKey(key)) {
                return new VanillaMorph(key);
            }
            return null;
        }));
    }

    @Override
    public Collection<IMorph> getAll() {
        return morphs.values();
    }

    @Override
    public boolean contains(ResourceLocation id) {
        return morphs.containsKey(id) || BuiltInRegistries.ENTITY_TYPE.containsKey(id);
    }
}
