package mc.sayda.twilight_lib.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

import java.util.concurrent.ThreadLocalRandom;

/** Falling honey drip like vanilla's, minus the landing sound. */
public class SilentHoneyParticle extends TextureSheetParticle {

    public static Provider provider(SpriteSet spriteSet) {
        return new Provider(spriteSet);
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z,
                double xSpeed, double ySpeed, double zSpeed) {
            return new SilentHoneyParticle(worldIn, x, y, z, this.spriteSet);
        }
    }

    private int hangTime;

    protected SilentHoneyParticle(ClientLevel world, double x, double y, double z, SpriteSet spriteSet) {
        super(world, x, y, z);

        // Same values as vanilla's falling honey
        this.setSize(0.01f, 0.01f);
        this.gravity = 0.06f;
        this.lifetime = (int) (128.0 / (ThreadLocalRandom.current().nextDouble() * 0.8 + 0.2));
        this.hasPhysics = false;

        this.rCol = 0.976f;
        this.gCol = 0.714f;
        this.bCol = 0.051f;
        this.alpha = 0.8f;

        // Hangs for 10-15 ticks before it starts to fall
        this.hangTime = 10 + world.random.nextInt(6);

        this.pickSprite(spriteSet);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.lifetime-- <= 0) {
            this.remove();
            return;
        }

        if (this.hangTime > 0) {
            this.hangTime--;
            this.xd *= 0.02;
            this.zd *= 0.02;
        } else {
            this.yd -= this.gravity;
        }

        this.move(this.xd, this.yd, this.zd);

        this.xd *= 0.98;
        this.yd *= 0.98;
        this.zd *= 0.98;

        // Vanilla plays a sound here; we just disappear
        if (this.onGround) {
            this.remove();
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
