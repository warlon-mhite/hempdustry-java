package com.warlonmhite.hempdustry.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Smoke: what a spliff, a pipe or a bong breathes out. Vanilla's cosy campfire smoke in every way that shows (its
 * sprites, its size, its life of 80 to 129 ticks, its slow wandering rise, the fade over its last 60), but one a Grow
 * Fan's wind carries off ({@link DriftingParticle}), which vanilla's own cannot be.
 *
 * <p>A terpene's colour is already mixed toward white when the server sends it ({@code Smoking.tinted}), and a
 * particle's colour multiplies its sprite, so grey smoke stays grey with a cast of the terpene and never turns into
 * paint.
 */
public class SmokeParticle extends DriftingParticle {
    private static final float MAX_ALPHA = 0.9f;
    private static final int FADE_OUT_TICKS = 60;

    SmokeParticle(ClientLevel world, double x, double y, double z, double velocityX, double velocityY, double velocityZ,
                  SpriteSet sprites, RandomSource random, float red, float green, float blue) {
        super(world, x, y, z, sprites.get(random));
        this.scale(3.0f);
        this.setSize(0.25f, 0.25f);
        this.lifetime = this.random.nextInt(50) + 80;
        // As vanilla's: a fall so slight that the rise it starts with outlives it. No drag at all.
        this.gravity = 3.0E-6f;
        this.xd = velocityX;
        this.yd = velocityY + this.random.nextFloat() / 500.0f;
        this.zd = velocityZ;
        this.alpha = MAX_ALPHA;
        this.setColor(red, green, blue);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        float ahead = drift(FADE_OUT_TICKS);
        if (this.removed) {
            return;
        }
        this.xd += this.random.nextFloat() / 5000.0f * (this.random.nextBoolean() ? 1 : -1);
        this.zd += this.random.nextFloat() / 5000.0f * (this.random.nextBoolean() ? 1 : -1);
        this.yd -= this.gravity;
        this.move(this.xd, this.yd, this.zd);
        this.alpha = ahead * MAX_ALPHA * Mth.clamp((this.lifetime - this.age) / (float) FADE_OUT_TICKS, 0.0f, 1.0f);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    /** {@code hempdustry:smoke}: a load with no terpene to colour it. */
    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel world, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ, RandomSource random) {
            return new SmokeParticle(world, x, y, z, velocityX, velocityY, velocityZ, this.sprites, random, 1.0f, 1.0f, 1.0f);
        }
    }

    /** {@code hempdustry:terpene_smoke}: the same smoke in the colour the server sent. */
    public static final class TintedProvider implements ParticleProvider<ColorParticleOption> {
        private final SpriteSet sprites;

        public TintedProvider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(ColorParticleOption option, ClientLevel world, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ, RandomSource random) {
            return new SmokeParticle(world, x, y, z, velocityX, velocityY, velocityZ, this.sprites, random,
                    option.getRed(), option.getGreen(), option.getBlue());
        }
    }
}
