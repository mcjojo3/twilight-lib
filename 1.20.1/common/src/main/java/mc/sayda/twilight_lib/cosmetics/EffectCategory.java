package mc.sayda.twilight_lib.cosmetics;

/** Effect categories. A player can have one active effect per category, so they don't pile up. */
public enum EffectCategory {
    /** Plays on login, respawn and dimension change. */
    SPAWN("Spawn Effects"),

    /** Plays when crafting. */
    CRAFTING("Crafting Effects"),

    /** Plays during combat. */
    COMBAT("Combat Effects"),

    /** Constant aura around the player. */
    AMBIENT("Ambient Effects");

    private final String displayName;

    EffectCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
