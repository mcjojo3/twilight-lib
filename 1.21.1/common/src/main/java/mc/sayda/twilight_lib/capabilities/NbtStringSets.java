package mc.sayda.twilight_lib.capabilities;

import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Set;

/** Reads and writes the string sets the cosmetic data classes store, capped at max_nbt_list_size. */
final class NbtStringSets {
    private NbtStringSets() {
    }

    static void write(CompoundTag tag, String key, Set<String> values, String name) {
        int maxSize = TwilightConfig.MAX_NBT_LIST_SIZE.get();
        if (values.size() > maxSize) {
            throw new IllegalStateException("Or, what. Cannot serialize - " + name + " list too large: "
                    + values.size() + " (max " + maxSize + ")");
        }
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        tag.put(key, list);
    }

    static void read(CompoundTag tag, String key, Set<String> into, String name) {
        if (!tag.contains(key, Tag.TAG_LIST)) {
            return;
        }
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        int maxSize = TwilightConfig.MAX_NBT_LIST_SIZE.get();
        if (list.size() > maxSize) {
            throw new IllegalArgumentException("NBT " + name + " list too large: " + list.size() + " (max "
                    + maxSize + ")");
        }
        for (int i = 0; i < list.size(); i++) {
            into.add(list.getString(i));
        }
    }
}
