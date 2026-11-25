package com.warlonmhite.hempdustry.block.custom;

import com.mojang.serialization.MapCodec;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.block.custom.Climate.Humidity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The Hygrometer: a dial on a wall, a hemp fibre behind its needle swelling in damp air as the hair of a hair
 * hygrometer does. The needle shows the air of the plants around it ({@link #HUMIDITY}): <b>the dampest plant out
 * of water within a Dehumidifier's reach of the dial</b>, as that plant feels it — the biome, its own bed (a
 * Hydro Tray), the water near it, under a roof a running Dehumidifier. With no plant there, the dial's own spot.
 * So a dial hung high on a hydro room's wall reads the trays below it, not the dry air at its own height. It
 * looks again every second.
 *
 * <p>A comparator reads something else on purpose: <b>that air before any Dehumidifier dries it</b> — nothing in
 * normal or dry air, {@value #DAMP_SIGNAL} when damp, 15 when soaked. Read after the Dehumidifier, a dial wired
 * to one would switch it off the moment it dried the room and on again the moment it stopped, every second; read
 * before, a plain wire from the dial runs a Dehumidifier exactly while the room needs it.
 *
 * <p>A read walks the dial's box once for both answers, and looks for running Dehumidifiers only where a chunk
 * section's palette holds one. Comparators are told only when what they read has changed, as vanilla's own
 * blocks tell them ({@code Level#updateNeighbourForOutputSignal} from a block's state or contents changing);
 * a dial in a steady room costs its one read a second and nothing more.
 */
public class HygrometerBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<HygrometerBlock> CODEC = simpleCodec(HygrometerBlock::new);

    /** The air as the needle shows it. */
    public static final EnumProperty<Humidity> HUMIDITY = EnumProperty.create("humidity", Humidity.class);
    /** How often the dial looks again, in ticks: a daylight detector's second. */
    public static final int READ_EVERY = 20;
    /** A comparator's signal from a dial in a room that is damp of itself. */
    public static final int DAMP_SIGNAL = 8;

    /** The dial for one facing north, on the wall south of it; turned for the rest. */
    private static final VoxelShape NORTH = Block.box(2.0D, 2.0D, 14.0D, 14.0D, 14.0D, 16.0D);
    private static final VoxelShape SOUTH = Block.box(2.0D, 2.0D, 0.0D, 14.0D, 14.0D, 2.0D);
    private static final VoxelShape EAST = Block.box(0.0D, 2.0D, 2.0D, 2.0D, 14.0D, 14.0D);
    private static final VoxelShape WEST = Block.box(14.0D, 2.0D, 2.0D, 16.0D, 14.0D, 14.0D);

    /**
     * Each world's dials, by position, and the comparator signal each gave at its last read: what tells a read
     * whether its comparators need waking. Kept nowhere: after a restart a dial's first read wakes them once.
     */
    private static final Map<Level, Long2ByteMap> LAST_SIGNAL = Collections.synchronizedMap(new WeakHashMap<>());

    public HygrometerBlock(Properties settings) {
        super(settings);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HUMIDITY, Humidity.NORMAL));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HUMIDITY);
    }

    /** Hung on the wall clicked, facing out of it, as a wall sign is; refused on a floor or a ceiling. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction face = ctx.getClickedFace();
        if (face.getAxis().isVertical()) {
            return null;
        }
        BlockState state = this.defaultBlockState().setValue(FACING, face);
        return state.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos wall = pos.relative(facing.getOpposite());
        return world.getBlockState(wall).isFaceSturdy(world, wall, facing);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor world, BlockPos pos, BlockPos neighborPos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(world, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean movedByPiston) {
        if (!old.is(this)) {
            world.scheduleTick(pos, this, 1);
        }
    }

    /** Looks at the air again, and again a second later; wakes its comparators only if their signal moved. */
    @Override
    protected void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        Reading now = read(world, pos);
        if (now.felt() != state.getValue(HUMIDITY)) {
            world.setBlock(pos, state.setValue(HUMIDITY, now.felt()), Block.UPDATE_ALL);
        }
        byte signal = (byte) signalOf(now.own());
        Long2ByteMap last = LAST_SIGNAL.computeIfAbsent(world, level -> new Long2ByteOpenHashMap());
        long key = pos.asLong();
        if (!last.containsKey(key) || last.get(key) != signal) {
            last.put(key, signal);
            world.updateNeighbourForOutputSignal(pos, this);
        }
        world.scheduleTick(pos, this, READ_EVERY);
    }

    @Override
    protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && world instanceof ServerLevel server) {
            Long2ByteMap last = LAST_SIGNAL.get(server);
            if (last != null) {
                last.remove(pos.asLong());
            }
        }
        super.onRemove(state, world, pos, newState, movedByPiston);
    }

    /** The needle of a dial at {@code pos}: the dampest plant around it, any Dehumidifier drying it counted. */
    public static Humidity feltAt(Level world, BlockPos pos) {
        return read(world, pos).felt();
    }

    /** What a comparator reads off a dial at {@code pos}: the same plants' air, before any Dehumidifier dries it. */
    public static Humidity ownAt(Level world, BlockPos pos) {
        return read(world, pos).own();
    }

    /** One read of a dial: the needle's air ({@code felt}) and the comparator's ({@code own}). */
    private record Reading(Humidity felt, Humidity own) {
    }

    /**
     * The air of the dampest plant out of water that a Dehumidifier standing at {@code dial} would reach, each plant
     * read at its root as the mildew roll reads it (its roof, its tray, the water near it): dried by any running
     * Dehumidifier that reaches it for the needle, as it is for the comparator; the dial's own spot when no plant
     * stands there. One walk of the box gives both.
     */
    private static Reading read(Level world, BlockPos dial) {
        GrowClimate climate = GrowClimate.of(world.registryAccess());
        GrowClimate.Drier box = climate.dehumidifier();
        List<BlockPos> running = runningAround(world, dial, box);
        int dampest = Integer.MIN_VALUE;
        int dampestOwn = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = -box.below(); dy <= box.above(); dy++) {
            for (int dx = -box.reach(); dx <= box.reach(); dx++) {
                for (int dz = -box.reach(); dz <= box.reach(); dz++) {
                    at.setWithOffset(dial, dx, dy, dz);
                    BlockState plant = world.getBlockState(at);
                    // Each plant read once, at its root: the bottom of a standing plant, the top of a hanging one.
                    if (!plant.hasProperty(Mildew.PROPERTY) || !TallHemp.isRoot(plant)
                            || Climate.inWater(world, at)) {
                        continue;
                    }
                    boolean roofed = Mildew.roofed(world, at);
                    int own = Climate.ownSteps(world, at, roofed, Climate.onTray(world, at), climate);
                    dampestOwn = Math.max(dampestOwn, own);
                    dampest = Math.max(dampest, roofed && dries(running, at, box) ? own - box.dries() : own);
                }
            }
        }
        if (dampest == Integer.MIN_VALUE) {
            boolean roofed = Mildew.roofed(world, dial);
            return new Reading(Climate.humidity(world, dial, roofed, false, true),
                    Climate.humidity(world, dial, roofed, false, false));
        }
        return new Reading(Humidity.fromNormal(dampest), Humidity.fromNormal(dampestOwn));
    }

    /**
     * Every working Dehumidifier that could dry a plant in the box a Dehumidifier standing at {@code dial} reaches:
     * that box grown by a Dehumidifier's own reach. Found once a read, so no plant walks the box again, and walked
     * only where a section's palette holds a Dehumidifier at all: most dials have none so near.
     */
    private static List<BlockPos> runningAround(Level world, BlockPos dial, GrowClimate.Drier box) {
        List<BlockPos> found = new ArrayList<>();
        int across = 2 * box.reach();
        int up = box.above() + box.below();
        if (!Climate.mayHold(world, dial.offset(-across, -up, -across), dial.offset(across, up, across),
                state -> state.getBlock() instanceof DehumidifierBlock)) {
            return found;
        }
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dy = -up; dy <= up; dy++) {
            for (int dx = -across; dx <= across; dx++) {
                for (int dz = -across; dz <= across; dz++) {
                    at.setWithOffset(dial, dx, dy, dz);
                    if (DehumidifierBlock.working(world, at, world.getBlockState(at))) {
                        found.add(at.immutable());
                    }
                }
            }
        }
        return found;
    }

    /** Whether one of {@code running} reaches the plant rooted at {@code root}, as {@link Climate#drier} finds one. */
    private static boolean dries(List<BlockPos> running, BlockPos root, GrowClimate.Drier box) {
        for (BlockPos drier : running) {
            int dy = drier.getY() - root.getY();
            if (Math.abs(drier.getX() - root.getX()) <= box.reach() && Math.abs(drier.getZ() - root.getZ()) <= box.reach()
                    && dy >= -box.above() && dy <= box.below()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos) {
        return signalOf(ownAt(world, pos));
    }

    private static int signalOf(Humidity own) {
        return switch (own) {
            case DRY, NORMAL -> 0;
            case DAMP -> DAMP_SIGNAL;
            case SOAKED -> 15;
        };
    }
}
