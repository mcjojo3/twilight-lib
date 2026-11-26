package mc.sayda.twilight_lib.capabilities;

import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nonnull;
import java.util.Set;

/**
 * Player effects: the ones they own and the ones they have equipped. Only one
 * effect per category can be active.
 */
public interface IEffects extends ISerializableData {
    /** IDs of the effects the player owns. */
    Set<String> getEffects();

    /** Grants an effect to the player. */
    void addEffect(String effectId);

    /** Removes an owned effect and unequips it. */
    void removeEffect(String effectId);

    /** Whether the player owns this effect. */
    boolean hasEffect(String effectId);

    /** Removes every owned effect and unequips them. */
    void clearEffects();

    /** IDs of the effects currently equipped. */
    Set<String> getActiveEffects();

    /**
     * Equips or unequips an effect. The player must own it. Equipping turns off
     * other effects in the same category.
     */
    void setActiveEffect(String effectId, boolean active);

    /** Whether the effect is owned and equipped. */
    boolean isEffectActive(String effectId);

    /** Unequips every effect without touching ownership. */
    void clearActiveEffects();

    @Override
    @Nonnull
    CompoundTag serialize();

    @Override
    void deserialize(@Nonnull CompoundTag tag);

    /** Client side: replaces the equipped effects with the server's. */
    void syncEquippedFromPacket(Set<String> activeEffects);
}
