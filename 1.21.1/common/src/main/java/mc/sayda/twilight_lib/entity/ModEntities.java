package mc.sayda.twilight_lib.entity;

import dev.architectury.registry.registries.Registrar;
import dev.architectury.registry.registries.RegistrarManager;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.twilight_lib.TwilightLib;
import mc.sayda.twilight_lib.entity.CustomFoxEntity.FoxColor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;

public class ModEntities {
    public static final Registrar<EntityType<?>> ENTITIES = RegistrarManager.get(TwilightLib.MODID)
            .get(BuiltInRegistries.ENTITY_TYPE);

    public static final RegistrySupplier<EntityType<CustomFoxEntity>> WHITE_FOX = registerFox("white_fox", FoxColor.WHITE);
    public static final RegistrySupplier<EntityType<CustomFoxEntity>> BLACK_FOX = registerFox("black_fox", FoxColor.BLACK);
    public static final RegistrySupplier<EntityType<CustomFoxEntity>> BLUE_FOX = registerFox("blue_fox", FoxColor.BLUE);
    public static final RegistrySupplier<EntityType<CustomFoxEntity>> ORANGE_FOX = registerFox("orange_fox", FoxColor.ORANGE);
    public static final RegistrySupplier<EntityType<CustomFoxEntity>> YELLOW_FOX = registerFox("yellow_fox", FoxColor.YELLOW);
    public static final RegistrySupplier<EntityType<CustomFoxEntity>> PURPLE_FOX = registerFox("purple_fox", FoxColor.PURPLE);
    public static final RegistrySupplier<EntityType<CustomFoxEntity>> RED_FOX = registerFox("red_fox", FoxColor.RED);
    public static final RegistrySupplier<EntityType<CustomFoxEntity>> GRAY_FOX = registerFox("gray_fox", FoxColor.GRAY);

    private static RegistrySupplier<EntityType<CustomFoxEntity>> registerFox(String name, FoxColor color) {
        return ENTITIES.register(ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, name),
                () -> EntityType.Builder.of(
                        (EntityType<CustomFoxEntity> type, Level level) -> new CustomFoxEntity(type, level, color),
                        MobCategory.CREATURE)
                        .sized(0.6F, 0.7F)
                        .clientTrackingRange(8)
                        .build(TwilightLib.MODID + ":" + name));
    }

    public static void register() {
        ENTITIES.getClass(); // forces the static fields above to register
    }
}
