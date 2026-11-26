package mc.sayda.twilight_lib.api.model_variant;

import net.minecraft.resources.ResourceLocation;

/** A player model variant: Steve, Alex or a custom one. */
public interface IModelVariant {
    ResourceLocation getId();

    /** The base player model, "default" (Steve) or "slim" (Alex). */
    String getPlayerModelType();

    default boolean isSlim() {
        return "slim".equals(getPlayerModelType());
    }

    /** Whether players can pick this variant themselves. */
    default boolean isSelectable() {
        return true;
    }
}
