package com.warlonmhite.hempdustry.haze;

import com.warlonmhite.hempdustry.block.custom.FanWind;
import com.warlonmhite.hempdustry.block.custom.GrowFanBlock;
import com.warlonmhite.hempdustry.util.ModTags;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The air smoke can reach from a point, counted block by block: whether a room is closed is a matter of how much air
 * is in it, not of light or of what its walls are made of. So a greenhouse holds smoke as a cellar does.
 *
 * <p>What closes a way is the rule a Grow Fan's wind stops by ({@link FanWind}), asked of each half of a block: a
 * half whose collision shape covers at least three quarters of the face lets nothing past it. So a closed door, a
 * closed trapdoor, a glass-pane window, a slab ceiling and a carpet each close their own side and leave the rest of
 * their block to the air, and an open door closes nothing. What the wind goes through smoke goes through too
 * ({@code #hempdustry:fan_passes_through}: bars, fences, copper grates), and no smoke passes water.
 *
 * @param air    the blocks of air reached, each as {@link BlockPos#asLong()}; empty when the starting block holds none
 * @param closed whether that is all there is: at most the count asked for, with no way into land that is not loaded
 *               or out of the world
 * @param fanned whether a Grow Fan is running in it
 */
public record RoomAir(LongOpenHashSet air, boolean closed, boolean fanned) {
    private static final Direction[] WAYS = Direction.values();
    /** A half closed on every side: nothing of this block is air. */
    private static final int SOLID = 0b111111;
    private static final byte UNKNOWN = -1;

    /** Which sides each state closes, a bit for each {@link Direction#ordinal()}; {@link #UNKNOWN} until worked out. */
    private static volatile byte[] closes;

    /** The air around {@code from}, given up on as open once it is more than {@code most} blocks. */
    public static RoomAir around(Level world, BlockPos from, int most) {
        LongOpenHashSet air = new LongOpenHashSet();
        int first = world.hasChunk(from.getX() >> 4, from.getZ() >> 4) ? closes(world, from, world.getBlockState(from)) : SOLID;
        if (first == SOLID) {
            return new RoomAir(air, false, false);
        }
        LongArrayList reached = new LongArrayList();
        air.add(from.asLong());
        reached.add(from.asLong());
        boolean fanned = false;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        for (int i = 0; i < reached.size(); i++) {
            at.set(reached.getLong(i));
            BlockState state = world.getBlockState(at);
            fanned |= GrowFanBlock.running(state);
            int shut = closes(world, at, state);
            for (Direction way : WAYS) {
                if ((shut & bit(way)) != 0) {
                    continue;
                }
                next.setWithOffset(at, way);
                if (air.contains(next.asLong())) {
                    continue;
                }
                if (world.isOutsideBuildHeight(next) || !world.hasChunk(next.getX() >> 4, next.getZ() >> 4)) {
                    return new RoomAir(air, false, fanned);
                }
                if ((closes(world, next, world.getBlockState(next)) & bit(way.getOpposite())) != 0) {
                    continue;
                }
                if (air.size() == most) {
                    return new RoomAir(air, false, fanned);
                }
                air.add(next.asLong());
                reached.add(next.asLong());
            }
        }
        return new RoomAir(air, true, fanned);
    }

    /** Whether the block standing as {@code state} at {@code pos} holds any air for smoke to hang in. */
    static boolean holdsAir(Level world, BlockPos pos) {
        return world.hasChunk(pos.getX() >> 4, pos.getZ() >> 4) && closes(world, pos, world.getBlockState(pos)) != SOLID;
    }

    private static int bit(Direction side) {
        return 1 << side.ordinal();
    }

    /**
     * The sides of {@code state} at {@code pos} smoke cannot cross. Worked out once per state and kept, as
     * {@link FanWind#cover} keeps its own, except for blocks whose shape depends on where they stand.
     */
    private static int closes(BlockGetter world, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return 0;
        }
        if (!state.getFluidState().isEmpty()) {
            return SOLID;
        }
        // Tags can change on a reload, so this is asked every time and never kept.
        if (state.is(ModTags.Blocks.FAN_PASSES_THROUGH)) {
            return 0;
        }
        if (state.getBlock().hasDynamicShape()) {
            return closes(state.getCollisionShape(world, pos, CollisionContext.empty()));
        }
        byte[] kept = closes;
        if (kept == null) {
            kept = new byte[Block.BLOCK_STATE_REGISTRY.size()];
            java.util.Arrays.fill(kept, UNKNOWN);
            closes = kept;
        }
        int id = Block.getId(state);
        if (id >= 0 && id < kept.length && kept[id] != UNKNOWN) {
            return kept[id];
        }
        int shut = closes(state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()));
        if (id >= 0 && id < kept.length) {
            kept[id] = (byte) shut;
        }
        return shut;
    }

    /** The sides whose half of the block {@code shape} covers, as the wind measures a wall. */
    private static int closes(VoxelShape shape) {
        int shut = 0;
        if (!shape.isEmpty()) {
            for (Direction side : WAYS) {
                boolean far = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
                if (FanWind.closes(FanWind.cover(shape, side.getAxis(), far ? 0.5 : 0.0, far ? 1.0 : 0.5))) {
                    shut |= bit(side);
                }
            }
        }
        return shut;
    }
}
