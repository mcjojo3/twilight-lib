package mc.sayda.twilight_lib.client.model.addon;

/** A tail model with a second armor layer built on the same bones, for leggings and boots. */
public interface TailArmorModel {
    /** Picks which armor piece the armor layer draws. Reset with (true, true). */
    void setArmorPieceVisibility(boolean leggings, boolean boots);
}
