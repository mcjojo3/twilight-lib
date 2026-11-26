package mc.sayda.twilight_lib.particle;

import dev.architectury.registry.registries.Registrar;
import dev.architectury.registry.registries.RegistrarManager;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.twilight_lib.TwilightLib;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public class ModParticles {
    public static final Registrar<ParticleType<?>> PARTICLE_TYPES = RegistrarManager.get(TwilightLib.MODID)
            .get(BuiltInRegistries.PARTICLE_TYPE);

    public static final RegistrySupplier<SimpleParticleType> BRONZE_HEART = register("bronze_heart");
    public static final RegistrySupplier<SimpleParticleType> SILVER_HEART = register("silver_heart");
    public static final RegistrySupplier<SimpleParticleType> GOLD_HEART = register("gold_heart");
    public static final RegistrySupplier<SimpleParticleType> PLATINUM_HEART = register("platinum_heart");
    public static final RegistrySupplier<SimpleParticleType> RATVENOM = register("ratvenom");
    public static final RegistrySupplier<SimpleParticleType> SILENT_HONEY = register("silent_honey");
    public static final RegistrySupplier<SimpleParticleType> WOLF_PRINT = register("wolf_print");

    private static RegistrySupplier<SimpleParticleType> register(String name) {
        // Anonymous subclass because the constructor is protected
        return PARTICLE_TYPES.register(ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, name),
                () -> new SimpleParticleType(false) {});
    }

    public static void register() {
        // Touching the class is enough to run the static initializers above
        PARTICLE_TYPES.getClass();
    }
}