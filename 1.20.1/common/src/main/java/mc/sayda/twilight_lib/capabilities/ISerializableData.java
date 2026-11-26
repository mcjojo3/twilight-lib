package mc.sayda.twilight_lib.capabilities;

import net.minecraft.nbt.CompoundTag;

/** Player data that is saved to and loaded from NBT. */
public interface ISerializableData {
    /** Writes this data to a new tag. */
    CompoundTag serialize();

    /** Replaces this data with the contents of the tag. */
    void deserialize(CompoundTag tag);
}
