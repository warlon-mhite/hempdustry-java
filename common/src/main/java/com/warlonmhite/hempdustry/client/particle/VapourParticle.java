package com.warlonmhite.hempdustry.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import com.warlonmhite.hempdustry.particle.ColorParticleOption;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Vapour: the vaporizer's exhale and the Infuser's steam. Vanilla's cloud puff in every way that shows (its sprites,
 * its size, its life of 18 to 66 ticks, its random 70–100 % shade, the 0.96 drag), but left alone in the air.
 *
 * <p>Vanilla's own cloud ({@code PlayerCloudParticle}) is not: every tick it finds the nearest player within two
 * blocks and, if it is above that player's feet, moves a fifth of the way down to them. Breathed out at the mouth, a
 * vaporizer's puff was on the floor in about ten ticks, and the Infuser's steam sank to the feet of whoever stood at
 * the pot. This one is pulled by nobody: it rises a little, as warm vapour does, and thins away over the last third
 * of its life.
 */
public class VapourParticle extends TextureSheetParticle {
    /**
     * Negative gravity, a lift of 0.0008 blocks a tick against the 0.96 drag: at most about 0.4 blocks a second, so a
     * puff drifts up a hand's breadth or two before it is gone.
     */
    private static final float LIFT = -0.02f;
    /** The share of its life a puff spends at full strength before it starts to thin. */
    private static final float FADE_FROM = 2.0f / 3.0f;

    /** 1.16.5's particles all lose the same 2% of their speed a tick; this one loses 4%. */
    private static final double EXTRA_DRAG = 0.96 / 0.98;

    private final SpriteSet sprites;

    VapourParticle(ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ,
                   SpriteSet sprites, float red, float green, float blue) {
        super(world, x, y, z, 0.0, 0.0, 0.0);
        this.sprites = sprites;
        this.gravity = LIFT;
        this.hasPhysics = false;
        // The base constructor rolled a random drift; a tenth of it stays, under the velocity the puff was sent with.
        this.xd = this.xd * 0.1 + velocityX;
        this.yd = this.yd * 0.1 + velocityY;
        this.zd = this.zd * 0.1 + velocityZ;
        float shade = 1.0f - this.random.nextFloat() * 0.3f;
        this.setColor(red * shade, green * shade, blue * shade);
        this.quadSize *= 1.875f;
        int life = (int) (8.0 / (this.random.nextFloat() * 0.8 + 0.3));
        this.lifetime = (int) Math.max(life * 2.5f, 1.0f);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.xd *= EXTRA_DRAG;
        this.yd *= EXTRA_DRAG;
        this.zd *= EXTRA_DRAG;
        if (!this.removed) {
            this.setSpriteFromAge(this.sprites);
            float lived = (float) this.age / this.lifetime;
            this.alpha = Mth.clamp((1.0f - lived) / (1.0f - FADE_FROM), 0.0f, 1.0f);
        }
    }

    @Override
    public float getQuadSize(float tickDelta) {
        // Vanilla's cloud swells to full size over its first thirty-second of life.
        return this.quadSize * Mth.clamp((this.age + tickDelta) / this.lifetime * 32.0f, 0.0f, 1.0f);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** {@code hempdustry:vapour}: a load with no terpene to colour it, and the Infuser's steam. */
    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel world, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ) {
            return new VapourParticle(world, x, y, z, velocityX, velocityY, velocityZ, this.sprites, 1.0f, 1.0f, 1.0f);
        }
    }

    /**
     * {@code hempdustry:terpene_vapour}: the same puff in the colour the server sent, already mixed toward white
     * ({@code Smoking.tinted}). The colour multiplies the sprite, under the puff's own random shade.
     */
    public static final class TintedProvider implements ParticleProvider<ColorParticleOption> {
        private final SpriteSet sprites;

        public TintedProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(ColorParticleOption option, ClientLevel world, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ) {
            return new VapourParticle(world, x, y, z, velocityX, velocityY, velocityZ, this.sprites,
                    option.getRed(), option.getGreen(), option.getBlue());
        }
    }
}
