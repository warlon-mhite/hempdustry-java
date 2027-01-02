package com.warlonmhite.hempdustry.client.particle;

import com.warlonmhite.hempdustry.config.ClientConfig;
import com.warlonmhite.hempdustry.haze.HazeOption;
import com.warlonmhite.hempdustry.haze.Hotbox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * One cloud of the haze in a smoky room ({@link HazeOption}): wide, thin and nearly still, it swells in and thins out
 * over a life short enough that an opened room is clear in seconds. In a Grow Fan's wind it goes the way all smoke does.
 *
 * <p>Up close a cloud is thinner still, so that walking through the haze never fills the screen with one grey square.
 * It skips the world's collision query: it starts inside a block of air and hardly moves.
 */
public class HazeParticle extends DriftingParticle {
    private static final float MAX_ALPHA = 0.4f;
    /** The share of its life a cloud takes to come in, and again to go. */
    private static final float FADE = 0.4f;
    /** A cloud nearer the eye than this is thinned, to nothing at half a block. */
    private static final double NEAR = 2.5;

    /** Ticks still to wait, so that the clouds sent together do not come in together. */
    private int wait;

    HazeParticle(ClientLevel world, double x, double y, double z, SpriteSet sprites, RandomSource random, int colour) {
        super(world, x, y, z, sprites.get(random));
        this.hasPhysics = false;
        this.gravity = 0.0f;
        this.friction = 1.0f;
        this.xd = (this.random.nextDouble() - 0.5) * 0.008;
        this.yd = (this.random.nextDouble() - 0.4) * 0.004;
        this.zd = (this.random.nextDouble() - 0.5) * 0.008;
        this.quadSize = 0.85f + this.random.nextFloat() * 0.4f;
        this.roll = this.random.nextInt(4) * Mth.HALF_PI;
        this.oRoll = this.roll;
        this.lifetime = HazeOption.LIFE;
        this.wait = this.random.nextInt(Hotbox.STEP);
        this.alpha = 0.0f;
        this.setColor((colour >> 16 & 0xFF) / 255.0f, (colour >> 8 & 0xFF) / 255.0f, (colour & 0xFF) / 255.0f);
    }

    @Override
    public void tick() {
        if (this.wait > 0) {
            this.wait--;
            return;
        }
        float ahead = drift((int) (this.lifetime * FADE));
        super.tick();
        if (!this.removed) {
            float lived = this.age / (float) this.lifetime;
            float seen = Math.clamp(Math.min(lived, 1.0f - lived) / FADE, 0.0f, 1.0f);
            Vec3 eye = Minecraft.getInstance().gameRenderer.mainCamera().position();
            double off = Math.sqrt(eye.distanceToSqr(this.x, this.y, this.z));
            this.alpha = MAX_ALPHA * ahead * seen * (float) Math.clamp((off - 0.5) / (NEAR - 0.5), 0.0, 1.0);
        }
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    /** Hangs every cloud sent; none where this client's player turned the haze off ({@code client.haze}). */
    public static final class Provider implements ParticleProvider<HazeOption> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(HazeOption option, ClientLevel world, double x, double y, double z,
                                       double velocityX, double velocityY, double velocityZ, RandomSource random) {
            if (ClientConfig.get().haze()) {
                for (HazeOption.Cloud cloud : option.clouds()) {
                    Minecraft.getInstance().particleEngine.add(new HazeParticle(world,
                            x + cloud.x() + random.nextDouble() - 0.5, y + cloud.y() + random.nextDouble() - 0.5,
                            z + cloud.z() + random.nextDouble() - 0.5, this.sprites, random, cloud.colour()));
                }
            }
            return null;
        }
    }
}
