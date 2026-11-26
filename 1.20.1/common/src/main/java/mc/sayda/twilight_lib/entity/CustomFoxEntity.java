package mc.sayda.twilight_lib.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.level.Level;

public class CustomFoxEntity extends Fox {
    private final FoxColor foxColor;
    private volatile boolean forceSleeping = false;
    private volatile int tint = 0xFFFFFF;

    public CustomFoxEntity(EntityType<? extends Fox> type, Level level, FoxColor color) {
        super(type, level);
        if (color == null) {
            throw new IllegalArgumentException("FoxColor cannot be null");
        }
        this.foxColor = color;
    }

    public FoxColor getFoxColor() {
        return foxColor;
    }

    /** Keeps the sleeping pose on for morphs, whatever the fox AI says. */
    public void setForceSleeping(boolean sleeping) {
        this.forceSleeping = sleeping;
    }

    public int getTint() {
        return tint;
    }

    /** Set each frame from the player's morph tint; CustomFoxRenderer uses it for the masked texture. */
    public void setTint(int tint) {
        this.tint = tint & 0x00FFFFFF;
    }

    @Override
    public boolean isSleeping() {
        return forceSleeping || super.isSleeping();
    }

    public enum FoxColor {
        WHITE,
        BLACK,
        BLUE,
        YELLOW,
        ORANGE,
        PURPLE,
        RED,
        GRAY
    }
}
