package mc.sayda.twilight_lib.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads Slot.container through an accessor so the field name gets remapped on both loaders. */
@Mixin(Slot.class)
public interface SlotAccessor {
    @Accessor("container")
    Container twilight$getContainer();
}
