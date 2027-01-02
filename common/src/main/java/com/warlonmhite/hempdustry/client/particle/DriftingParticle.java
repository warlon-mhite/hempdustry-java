package com.warlonmhite.hempdustry.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Smoke, vapour or haze: something light enough for a running Grow Fan to carry off. In the lane of one it is taken up
 * by the wind, drifts down it at the fan's breeze, and thins away over the last of it, gone at the lane's far edge or at
 * the wall that stops the wind ({@link Drafts}).
 */
abstract class DriftingParticle extends SingleQuadParticle {
    /** Blocks a tick, the breeze of {@link FanPuffParticle}. */
    private static final double BREEZE = 0.15;
    /** The share of the way to the wind's own speed a particle makes up each tick. */
    private static final double CATCH = 0.12;
    /** It thins away over this many blocks before the end of the wind. */
    private static final double THIN_OVER = 2.0;
    /** How often a particle in still air feels for a wind. */
    private static final int FEEL_EVERY = 4;

    private Drafts.@Nullable Draft draft;

    DriftingParticle(ClientLevel world, double x, double y, double z, double velocityX, double velocityY,
                     double velocityZ, TextureAtlasSprite sprite) {
        super(world, x, y, z, velocityX, velocityY, velocityZ, sprite);
    }

    DriftingParticle(ClientLevel world, double x, double y, double z, TextureAtlasSprite sprite) {
        super(world, x, y, z, sprite);
    }

    /**
     * Moves the particle's speed towards the wind it is in, if any; called before the tick that moves it. While the
     * wind carries it, it keeps at least {@code fade} ticks of life, so that it dies of the wind's end and not midway.
     *
     * @return how much of it the wind has left to see, from 1 (still air, or well inside the lane) to 0
     */
    protected float drift(int fade) {
        if (draft != null || age % FEEL_EVERY == 0) {
            draft = Drafts.at(level, x, y, z);
        }
        if (draft == null) {
            return 1.0F;
        }
        xd += (draft.blows().getStepX() * BREEZE - xd) * CATCH;
        zd += (draft.blows().getStepZ() * BREEZE - zd) * CATCH;
        yd *= 1.0 - CATCH;
        if (draft.ahead() < BREEZE) {
            remove();
            return 0.0F;
        }
        lifetime = Math.max(lifetime, age + fade + 1);
        return (float) Mth.clamp(draft.ahead() / THIN_OVER, 0.0, 1.0);
    }
}
