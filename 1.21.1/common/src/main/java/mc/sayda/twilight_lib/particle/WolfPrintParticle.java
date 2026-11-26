package mc.sayda.twilight_lib.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.twilight_lib.config.TwilightConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

public class WolfPrintParticle extends TextureSheetParticle {

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z,
                double xSpeed, double ySpeed, double zSpeed) {
            return new WolfPrintParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
        }
    }

    private final float rotationYaw;

    protected WolfPrintParticle(ClientLevel world, double x, double y, double z, double vx, double vy, double vz,
            SpriteSet spriteSet) {
        super(world, x, y, z);
        this.setSize(0.25f, 0.25f);
        this.lifetime = TwilightConfig.FOOTPRINT_LIFETIME_TICKS.get();
        this.gravity = 0.0f;
        this.hasPhysics = false;

        this.xd = 0;
        this.yd = 0;
        this.zd = 0;

        // The spawn velocity is really the walking direction. The PI / 2 turns the
        // top of the texture to face that way.
        this.rotationYaw = (float) (Math.atan2(vz, vx) - Math.PI / 2);

        this.pickSprite(spriteSet);
    }

    @Override
    public void tick() {
        super.tick();

        // Fade out over the lifetime
        if (this.lifetime > 0) {
            this.alpha = 1.0f - (float) this.age / (float) this.lifetime;
        } else {
            this.alpha = 0.0f;
        }
    }

    // Drawn flat on the ground and turned to the walking direction, instead of billboarded
    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        float size = this.getQuadSize(partialTicks);

        float x = (float) (Mth.lerp(partialTicks, this.xo, this.x) - camera.getPosition().x);
        float y = (float) (Mth.lerp(partialTicks, this.yo, this.y) - camera.getPosition().y);
        float z = (float) (Mth.lerp(partialTicks, this.zo, this.z) - camera.getPosition().z);

        float cos = (float) Math.cos(this.rotationYaw);
        float sin = (float) Math.sin(this.rotationYaw);

        float minU = this.getU0();
        float maxU = this.getU1();
        float minV = this.getV0();
        float maxV = this.getV1();
        int light = this.getLightColor(partialTicks);

        corner(buffer, x, y, z, cos, sin, -size, -size, minU, maxV, light);
        corner(buffer, x, y, z, cos, sin, -size, size, minU, minV, light);
        corner(buffer, x, y, z, cos, sin, size, size, maxU, minV, light);
        corner(buffer, x, y, z, cos, sin, size, -size, maxU, maxV, light);
    }

    private void corner(VertexConsumer buffer, float x, float y, float z, float cos, float sin,
            float offX, float offZ, float u, float v, int light) {
        buffer.addVertex(x + (offX * cos - offZ * sin), y, z + (offX * sin + offZ * cos))
                .setUv(u, v).setColor(this.rCol, this.gCol, this.bCol, this.alpha).setLight(light);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
