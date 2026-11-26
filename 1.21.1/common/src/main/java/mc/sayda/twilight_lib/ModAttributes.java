package mc.sayda.twilight_lib;

import com.mojang.logging.LogUtils;
import dev.architectury.registry.registries.Registrar;
import dev.architectury.registry.registries.RegistrarManager;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.jetbrains.annotations.NotNull;

/**
 * Mod-added attributes.
 *
 * TODO: dispensers equip armor through ArmorItem.dispenseArmor, which skips the armor restrictions.
 */
public class ModAttributes {
    public static final Registrar<Attribute> ATTRIBUTES = RegistrarManager.get(TwilightLib.MODID)
            .get(Registries.ATTRIBUTE);

    public static final RegistrySupplier<Attribute> MINING_PENALTY = register("mining_penalty", 1.0, 0.0, 1.0);
    public static final RegistrySupplier<Attribute> FOV_MODIFIER = register("fov_modifier", 1.0, 0.0, 1.0);
    public static final RegistrySupplier<Attribute> ALLOW_HELMET = register("allow_helmet", 1.0, 0.0, 1.0);
    public static final RegistrySupplier<Attribute> ALLOW_CHESTPLATE = register("allow_chestplate", 1.0, 0.0, 1.0);
    public static final RegistrySupplier<Attribute> ALLOW_LEGGINGS = register("allow_leggings", 1.0, 0.0, 1.0);
    public static final RegistrySupplier<Attribute> ALLOW_BOOTS = register("allow_boots", 1.0, 0.0, 1.0);
    public static final RegistrySupplier<Attribute> ELYTRA_FLIGHT = register("elytra_flight", 0.0, 0.0, 1024.0);

    private static RegistrySupplier<Attribute> register(String name, double defaultValue, double min, double max) {
        return ATTRIBUTES.register(ResourceLocation.fromNamespaceAndPath(TwilightLib.MODID, name),
                () -> new RangedAttribute("attribute.name.twilight_lib." + name, defaultValue, min, max)
                        .setSyncable(true));
    }

    public static @NotNull Holder<Attribute> getHolder(RegistrySupplier<Attribute> supplier) {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(supplier.get());
    }

    public static void register() {
        LogUtils.getLogger().info("Yes! This'll be fun! Registering Twilight Attributes...");
        ATTRIBUTES.getClass(); // forces the static fields above to register
    }
}
