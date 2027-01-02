package com.warlonmhite.hempdustry.client.particle;

import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.block.custom.Climate;
import com.warlonmhite.hempdustry.block.custom.FanWind;
import com.warlonmhite.hempdustry.block.custom.GrowFanBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The wind of the Grow Fans around, as the smoke in the air feels it. The fans are looked for only while something
 * drifts, around what asks, and the answer is kept for half a second: a section of the world whose palette holds no fan
 * is passed over unread, so a room with no fan costs a few palette checks.
 */
final class Drafts {
    private static final int KEPT_TICKS = 10;

    /** A wind blowing {@code blows}, with {@code ahead} blocks of it still to go. */
    record Draft(Direction blows, double ahead) {
    }

    private static final List<BlockPos> FANS = new ArrayList<>();
    private static @Nullable ClientLevel lookedIn;
    private static BlockPos lookedAround = BlockPos.ZERO;
    private static long lookedAt;

    private Drafts() {
    }

    /** The wind at a point, the one with the most still ahead where two fans blow; {@code null} in still air. */
    static @Nullable Draft at(ClientLevel level, double x, double y, double z) {
        GrowClimate.Fan lane = GrowClimate.of(level.registryAccess()).fan();
        BlockPos pos = BlockPos.containing(x, y, z);
        long now = level.getGameTime();
        // Looked again once the answer is old, or when asked from further off than the last look went past the lane.
        if (level != lookedIn || now < lookedAt || now - lookedAt >= KEPT_TICKS || pos.distChessboard(lookedAround) > 16) {
            look(level, pos, lane.ahead() + lane.side() + 16);
            lookedIn = level;
            lookedAround = pos;
            lookedAt = now;
        }
        Draft best = null;
        Vec3 at = new Vec3(x, y, z);
        for (BlockPos fan : FANS) {
            BlockState state = level.getBlockState(fan);
            if (!GrowFanBlock.running(state)) {
                continue;
            }
            double ahead = FanWind.ahead(level, fan, GrowFanBlock.blows(state), lane, at);
            if (ahead > 0.0 && (best == null || ahead > best.ahead())) {
                best = new Draft(GrowFanBlock.blows(state), ahead);
            }
        }
        return best;
    }

    private static void look(ClientLevel level, BlockPos around, int reach) {
        FANS.clear();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (SectionPos section : SectionPos.betweenClosedStream(
                (around.getX() - reach) >> 4, (around.getY() - reach) >> 4, (around.getZ() - reach) >> 4,
                (around.getX() + reach) >> 4, (around.getY() + reach) >> 4, (around.getZ() + reach) >> 4).toList()) {
            BlockPos from = section.origin();
            if (!Climate.mayHold(level, from, from.offset(15, 15, 15), GrowFanBlock::running)) {
                continue;
            }
            for (int i = 0; i < 4096; i++) {
                at.setWithOffset(from, i & 15, i >> 8, i >> 4 & 15);
                if (GrowFanBlock.running(level.getBlockState(at))) {
                    FANS.add(at.immutable());
                }
            }
        }
    }
}
