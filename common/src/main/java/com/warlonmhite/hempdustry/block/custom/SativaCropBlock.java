package com.warlonmhite.hempdustry.block.custom;

import net.minecraft.world.InteractionResult;
import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import com.warlonmhite.hempdustry.block.ItemUse;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.advancement.HarvestHempCriterion;
import com.warlonmhite.hempdustry.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.List;
import com.google.common.collect.ImmutableList;
import java.util.Random;
import com.warlonmhite.hempdustry.util.BlockFlags;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * The Lemon Haze crop: a <em>three</em>-tall plant, built on the same pattern as the two-tall
 * {@link IndicaCropBlock} but with a {@link #SEGMENT} property (LOWER/MIDDLE/UPPER) in place of
 * vanilla's LOWER/UPPER {@code DoubleBlockHalf}, which can't describe three blocks.
 *
 * <p>As with indica the canonical {@code age 0..7} lives on the LOWER segment and the segments
 * above mirror it; only the LOWER random-ticks and drops loot, and bone meal on any segment feeds it.
 * The plant gets taller as it matures, which is the whole point of the strain — sativa needs headroom:
 *
 * <table>
 *   <tr><th>age</th><th>shape</th></tr>
 *   <tr><td>0–3</td><td>a single stalk (LOWER only)</td></tr>
 *   <tr><td>4–5</td><td>two tall (LOWER + UPPER)</td></tr>
 *   <tr><td>6–7</td><td>three tall (LOWER + MIDDLE + UPPER)</td></tr>
 * </table>
 *
 * <p>Reaching the next height needs the space free. If it isn't, the plant keeps ageing but stays
 * at the height it can fit and fills in later — the shape is reconciled against the age on every
 * growth step rather than being edge-triggered at one exact age, which is what made the pre-rewrite
 * indica crop unrecoverable.
 */
public class SativaCropBlock extends CropBlock implements ItemUse, Mildew.Host, RecordOnTheRoot, Defoliation.Trimmable {
    public static final EnumProperty<TriplePlantSegment> SEGMENT =
            EnumProperty.create("segment", TriplePlantSegment.class);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_7;
    /** Highest age value; a LOWER segment at this age is mature. Matches {@code BlockStateProperties.AGE_7}. */
    public static final int MAX_AGE = 7;

    /** From this age the plant wants a second block (LOWER + UPPER). */
    public static final int TWO_TALL_AGE = 4;
    /** From this age it wants a third (LOWER + MIDDLE + UPPER); the old UPPER becomes the MIDDLE. */
    public static final int THREE_TALL_AGE = 6;

    /**
     * One in this many bonemeal applications does nothing (but is still consumed): the built-in number. A world
     * reads its own, {@code bone_meal_fails_one_in} in its grow climate, at each use.
     */
    public static final int BONEMEAL_FAILURE_CHANCE = GrowClimate.BUILT_IN.boneMealFailsOneIn();

    /**
     * Divisor in the random-tick growth roll. Vanilla wheat — and indica — use 25.0F; the higher
     * value here makes each tick roughly 40% less likely to advance the plant, so Lemon Haze takes
     * noticeably longer to finish than Purple Kush. That mirrors the real thing (sativas flower
     * over a much longer season than indicas) and pays for the strain's better effects.
     */
    private static final float GROWTH_RESISTANCE = 35.0F;

    private static final VoxelShape[] LOWER_SHAPE_BY_AGE = new VoxelShape[]{
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 5.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 11.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D)};
    private static final VoxelShape MIDDLE_SHAPE =
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape UPPER_SHAPE =
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 13.0D, 16.0D);

    public SativaCropBlock(Properties settings) {
        super(settings);
        // Defoliation.unworked is load-bearing: a BooleanProperty left out of the default state
        // resolves to *true*, which would plant every seed pre-trimmed. See its javadoc.
        this.registerDefaultState(Defoliation.unworked(this.stateDefinition.any()
                .setValue(this.getAgeProperty(), 0)
                .setValue(SEGMENT, TriplePlantSegment.LOWER)));
    }

    private static boolean isLower(BlockState state) {
        return state.getValue(SEGMENT) == TriplePlantSegment.LOWER;
    }

    private BlockState stateFor(int age, TriplePlantSegment segment) {
        return this.defaultBlockState().setValue(this.getAgeProperty(), age).setValue(SEGMENT, segment);
    }

    /** The segments a plant of {@code age} stands as with room to grow, LOWER first ({@link TallHemp#standing}). */
    List<BlockState> standing(int age) {
        if (age < TWO_TALL_AGE) {
            return ImmutableList.of(this.stateFor(age, TriplePlantSegment.LOWER));
        }
        if (age < THREE_TALL_AGE) {
            return ImmutableList.of(this.stateFor(age, TriplePlantSegment.LOWER), this.stateFor(age, TriplePlantSegment.UPPER));
        }
        return ImmutableList.of(this.stateFor(age, TriplePlantSegment.LOWER), this.stateFor(age, TriplePlantSegment.MIDDLE),
                this.stateFor(age, TriplePlantSegment.UPPER));
    }

    /**
     * A segment above the LOWER, carrying a copy of the plant's records — its light and its mildew —
     * from {@code lower}, for the same reason as on {@link IndicaCropBlock}: whatever draws a block
     * reads only that block.
     */
    private BlockState stateFor(int age, TriplePlantSegment segment, BlockState lower) {
        return this.stateFor(age, segment).setValue(GrowLight.PROPERTY, lower.getValue(GrowLight.PROPERTY))
                .setValue(Mildew.PROPERTY, lower.getValue(Mildew.PROPERTY));
    }

    /** Farmland, or one of the mod's beds — a Grow Pot or a Hydro Tray. */
    @Override
    public boolean mayPlaceOn(BlockState floor, BlockGetter world, BlockPos pos) {
        return super.mayPlaceOn(floor, world, pos) || floor.getBlock() instanceof GrowMedium;
    }

    @Override
    public ItemLike getBaseSeedId() {
        return ModItems.SATIVA_SEEDS;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(SEGMENT)) {
            case UPPER -> UPPER_SHAPE;
            case MIDDLE -> MIDDLE_SHAPE;
            case LOWER -> LOWER_SHAPE_BY_AGE[Math.min(this.getAge(state), LOWER_SHAPE_BY_AGE.length - 1)];
        };
    }

    // ----- support / placement -----
    // Every segment above the bottom only survives on top of the right partner, so removing any
    // one of them makes the ones above it unsupported. BushBlock's updateShape
    // (inherited) turns an unsupported segment into air, so the removal cascades upwards on its
    // own. The LOWER segment uses the standard crop rule (enough light + farmland below), which
    // is also what stops a seed being planted onto an existing plant.
    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.below());
        // A segment also asks the LOWER's age: another mod that harvests and replants the root inside a
        // block update (Just Dire Things' goo soil) leaves the old segments standing, because the update
        // that would break them is queued until the outer one ends, and by then a seedling stands under
        // them. Only its age tells that they are not its own.
        return switch (state.getValue(SEGMENT)) {
            // The UPPER sits on the LOWER while the plant is two tall, and on the MIDDLE once
            // it is three tall, so it accepts either.
            case UPPER -> below.is(this) && switch (below.getValue(SEGMENT)) {
                case MIDDLE -> true;
                case LOWER -> this.getAge(below) >= TWO_TALL_AGE;
                case UPPER -> false;
            };
            case MIDDLE -> below.is(this) && below.getValue(SEGMENT) == TriplePlantSegment.LOWER
                    && this.getAge(below) >= THREE_TALL_AGE;
            case LOWER -> super.canSurvive(state, world, pos);
        };
    }

    /**
     * A block that carries a segment goes when that segment is taken by anything but the plant's own rules
     * ({@link TallHemp#lostItsTop}), as on {@link IndicaCropBlock#updateShape}: the MIDDLE when its UPPER goes,
     * the root once it is two tall. A MIDDLE gone that way takes the root in turn, so a top cut from a
     * three-tall plant brings the whole plant down, and its harvest falls once, from the root.
     */
    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor world,
                                     BlockPos pos, BlockPos neighborPos) {
        BlockState shaped = super.updateShape(state, direction, neighbor, world, pos, neighborPos);
        if (direction == Direction.UP && shaped == state
                && TallHemp.lostItsTop(this, world, pos, this.carriesASegment(state))) {
            return Blocks.AIR.defaultBlockState();
        }
        return shaped;
    }

    private boolean carriesASegment(BlockState state) {
        return switch (state.getValue(SEGMENT)) {
            case LOWER -> this.getAge(state) >= TWO_TALL_AGE;
            case MIDDLE -> true;
            case UPPER -> false;
        };
    }

    // ----- growth -----
    // Only the LOWER segment random-ticks; it drives the whole plant, and bone meal on any segment feeds it.
    @Override
    public boolean isRandomlyTicking(BlockState state) {
        // Deliberately *not* gated on `age < maxAge` the way vanilla's crops are. A plant that hit
        // age 7 while something was sitting two blocks above it is mature but a block short, and
        // this tick is what lets it finish once the space is cleared instead of staying stunted
        // forever. The extra ticks cost at most two block-state reads and no writes — see
        // isShapeSettled, which randomTick checks before touching anything.
        return isLower(state);
    }

    /**
     * Every segment answers for the plant, from its root, as on {@link IndicaCropBlock#isValidBonemealTarget}:
     * other mods' harvesters read "refuses bone meal" as "ripe" on any block they reach.
     *
     * <p>Bonemeal is refused — and so not consumed — once the plant has grown as far as its headroom
     * allows. Without the {@link #maxAgeFor} half of this test, bonemeal would push a plant that is
     * boxed in all the way to maturity at whatever stunted height it happens to have:
     * {@code growCrops} writes the LOWER's age whether or not the segments above can be placed,
     * and unlike the random tick it has no light check to incidentally stop it.
     */
    @Override
    public boolean isValidBonemealTarget(BlockGetter view, BlockPos pos, BlockState state, boolean isClient) {
        if (!(view instanceof LevelReader world)) {
            return false; // bone meal always passes a level
        }
        BlockPos rootPos = TallHemp.rootOf(this, world, pos, state);
        return rootPos != null && this.getAge(world.getBlockState(rootPos)) < this.maxAgeFor(world, rootPos);
    }

    /**
     * The highest age this plant may grow to at {@code pos} given what is above it. The plant needs
     * one free block from {@link #TWO_TALL_AGE} and two from {@link #THREE_TALL_AGE}, so it stops
     * one stage short of whichever it cannot reach and waits there. Both ceilings matter: a plant
     * with two blocks of headroom is stopped at 5, not 3.
     *
     * <p>Holding the <em>age</em> back is what keeps the plant honest, rather than letting the age
     * run ahead and reconciling the shape afterwards: age is what the loot table and the models
     * read, so an age-7 lone stalk would look and harvest like a finished three-tall plant.
     */
    int maxAgeFor(LevelReader world, BlockPos pos) {
        if (!this.canOccupy(world, pos.above())) {
            return TWO_TALL_AGE - 1;
        }
        if (!this.canOccupy(world, pos.above(2))) {
            return THREE_TALL_AGE - 1;
        }
        return this.getMaxAge();
    }

    // No getAge override: every segment reports its own age, which setAge keeps level with the LOWER's.
    // Harvesters in other mods (Industrial Foregoing's, Create's) take any CropBlock whose isMaxAge
    // holds, so a MIDDLE or UPPER that claimed to be ripe was cut off a growing plant. Bees, which
    // would otherwise rebuild a segment as a LOWER in mid-air, are kept to the LOWER by
    // BeeGrowCropsGoalMixin instead.

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, Random random) {
        // A tick may be handed a state read before an earlier one grew the plant: Irregular Implements'
        // Fertilized Dirt ticks the block above three times from one read. Aged from that, the plant would be
        // written back a stage, and its top taken with it; it ages from what stands here instead.
        state = world.getBlockState(pos);
        if (!state.is(this)) {
            return;
        }
        if (!isLower(state)) {
            return;
        }
        int age = this.getAge(state);
        int grown = age;
        // Before the step, at the age it stood at: a plant only counts a night it lived through while flowering.
        PlantRecordBlockEntity.recordNight(world, pos, age, this.getMaxAge(), 3);
        if (age < this.getMaxAge() && world.getRawBrightness(pos, 0) >= 9) {
            // The ground answers for itself when it is a bed of ours (a pot or a tray): its own
            // moisture, and no crowding penalty, because the plant has soil or solution to itself.
            BlockState floor = world.getBlockState(pos.below());
            float moisture;
            float bed = 1.0F;
            if (floor.getBlock() instanceof GrowMedium medium) {
                moisture = medium.moisture(floor);
                bed = medium.speed(floor);
            } else {
                moisture = this.fieldMoisture(world, pos);
            }
            boolean rolled = HempGrowth.rolls(random, this.growthResistance(), moisture,
                    bed * state.getValue(GrowLight.PROPERTY).speedAt(age));
            if (Services.PLATFORM.canCropGrow(world, pos, state, rolled)) {
                grown++;
            }
        }
        // Reconcile whether or not the plant just aged: this is the one place that repairs a plant
        // whose height fell behind its age — because it was boxed in earlier and now has the
        // headroom, or because a bee bumped the LOWER's age with a raw setBlockAndUpdate that never
        // went through setAge.
        //
        // Guarded on there being something to write, though. isRandomlyTicking is not gated on
        // maturity, so a finished field — the normal end state of a hemp farm — kept calling setAge
        // for ever: three Level#setBlock calls plus a maxAgeFor probe per tick per plant. The
        // writes themselves did nothing (an identical state early-outs in LevelChunk#setBlockState)
        // but each still paid a chunk lookup. isShapeSettled answers the same question in one or
        // two block reads.
        if (grown != age || !this.isShapeSettled(world, pos, age, state)) {
            this.setAge(world, pos, world.getBlockState(pos), grown, StressCause.NONE, random);
        }
        // Told from the age written, not the roll: a plant held back by its headroom rolls as often as
        // any other while writeAge keeps it where it is, and a listener paid per growth (Ars Nouveau's
        // Agronomic Sourcelink) would be paid for a roofed seedling for ever. The root is read back
        // because a harvesting soil may take the plant inside the write; a new seedling there differs
        // from the old age too, which is the truth: it grew, and was taken.
        BlockState after = world.getBlockState(pos);
        if (after.is(this) && isLower(after) && this.getAge(after) != age) {
            Services.PLATFORM.cropGrew(world, pos, state);
        }
        Mildew.randomTick(world, pos, random);
        PlantStress.randomTick(world, pos, Direction.UP);
    }

    /** The divisor in the growth roll; {@link IndustrialHempCropBlock} grows at vanilla's 25. */
    protected float growthResistance() {
        return GROWTH_RESISTANCE;
    }

    /** Moisture on farmland: vanilla's, halved when the same crop crowds it. */
    public float fieldMoisture(LevelReader world, BlockPos pos) {
        return Services.PLATFORM.cropGrowthSpeed(defaultBlockState(), world, pos);
    }

    /**
     * Whether anything can stress this plant — a lost light or any of {@link PlantStress}'s rolls. A
     * plant that cannot keeps its light record all the same; losing the light only lowers it.
     */
    protected boolean canBeStressed() {
        return true;
    }

    /** Whether shears trim and rub this plant. Industrial Hemp has nothing to trim for. */
    protected boolean canBeWorked() {
        return true;
    }

    /**
     * Whether the plant at {@code pos} already carries the segments its age calls for, so a
     * reconciling {@link #setAge} at the same age would write nothing above the LOWER.
     *
     * <p>Deliberately built from {@link #stateFor} and the same {@link #canOccupy} tests
     * {@link #setAge} branches on, rather than restating the height rule: this has to mean
     * <em>exactly</em> "setAge would be a no-op", and two separately-worded versions of that would
     * drift the first time the height table changed. (The LOWER needs no check — setAge writes it
     * back through {@link Defoliation#carryOver}, which at an unchanged age reproduces the state
     * that is already there.) {@code lower} is the LOWER, whose records every segment above copies.
     */
    private boolean isShapeSettled(LevelReader world, BlockPos pos, int age, BlockState lower) {
        if (age < TWO_TALL_AGE) {
            return true; // a single stalk: nothing above is ever written this young
        }
        BlockState mid = world.getBlockState(pos.above());
        if (!canOccupy(mid)) {
            return true; // boxed in at the second block, so setAge writes nothing above either
        }
        if (age >= THREE_TALL_AGE) {
            BlockState top = world.getBlockState(pos.above(2));
            if (canOccupy(top)) {
                return mid == this.stateFor(age, TriplePlantSegment.MIDDLE, lower)
                        && top == this.stateFor(age, TriplePlantSegment.UPPER, lower);
            }
        }
        // Two tall — either because that is all the age calls for, or because the third block is
        // blocked and setAge falls back to the two-tall branch.
        return mid == this.stateFor(age, TriplePlantSegment.UPPER, lower);
    }

    // Bonemeal path: CropBlock.performBonemeal() calls growCrops() on the targeted block, which may be any
    // segment; both grow the plant from its LOWER. performBonemeal is overridden as well so the step uses
    // the random it is handed, which is also what lets a test decide the roll.
    @Override
    public void growCrops(Level world, BlockPos pos, BlockState state) {
        this.boneMeal(world, pos, state, world.getRandom());
    }

    @Override
    public void performBonemeal(ServerLevel world, Random random, BlockPos pos, BlockState state) {
        this.boneMeal(world, pos, state, random);
    }

    /** One bone meal step, from the root — and, on a flowering plant in a fed bed, a chance of overfeeding it. */
    private void boneMeal(Level world, BlockPos pos, BlockState state, Random random) {
        BlockPos rootPos = TallHemp.rootOf(this, world, pos, state);
        if (rootPos == null) {
            return;
        }
        BlockState root = world.getBlockState(rootPos);
        this.setAge(world, rootPos, root, this.getAge(root) + this.getBonemealAgeIncrease(world),
                PlantStress.ofBoneMeal(world, rootPos, root), random);
    }

    /**
     * Puts right a raw write from another mod, as {@link IndicaCropBlock#onPlace} does, for a plant of three
     * blocks: a root state written onto the MIDDLE or the UPPER goes back to that segment, and so does an age
     * alone written there ({@link TallHemp#isAgeWrittenAboveTheRoot}), then grows the plant from its root when
     * the write raised the age ({@link TallHemp#isRaisedAboveTheRoot}); an age alone set back on the root keeps
     * only the flags it could have earned ({@link TallHemp#isSetBackByAge}), a replanting takes
     * both segments away (top first, so neither is left standing on nothing), and growth is one step of the
     * plant's own.
     */
    @Override
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, world, pos, old, moved);
        if (world.isClientSide) {
            return;
        }
        // A root set back to age 0 in place is a new plant, and its record rolls again.
        if (old.is(this) && isLower(old) && isLower(state)
                && old.getValue(AGE) > 0 && state.getValue(AGE) == 0) {
            PlantRecordBlockEntity.replantAt(world, pos);
        }
        boolean raw = TallHemp.isRawWrite(this, state, old);
        if (raw && !isLower(old) || TallHemp.isAgeWrittenAboveTheRoot(this, state, old)) {
            boolean raised = TallHemp.isRaisedAboveTheRoot(this, state, old);
            TallHemp.ownWrite(() -> world.setBlock(pos, old, BlockFlags.UPDATE_CLIENTS));
            RecordOnTheRoot.dropStrayRecord(world, pos);
            BlockPos rootPos = raised ? TallHemp.rootOf(this, world, pos, old) : null;
            if (rootPos != null) {
                BlockState root = world.getBlockState(rootPos);
                this.setAge(world, rootPos, root, this.getAge(state), StressCause.NONE, world.getRandom());
            }
            return;
        }
        if (!raw) {
            if (TallHemp.isSetBackByAge(this, state, old)) {
                BlockState earned = Defoliation.onlyEarned(state, this.getAge(state));
                if (earned != state) {
                    TallHemp.ownWrite(() -> world.setBlock(pos, earned, BlockFlags.UPDATE_CLIENTS));
                }
            }
            return;
        }
        int age = this.getAge(state);
        if (age == this.getAge(old)) {
            return; // a plant set afresh where it stood, as /setblock does: nothing grew, nothing to keep
        }
        boolean replanted = age < this.getAge(old);
        if (replanted) {
            this.removeSegmentsAbove(world, pos);
        }
        this.setAge(world, pos, replanted ? state : old, age, StressCause.NONE, world.getRandom());
    }

    /**
     * Takes away the segments standing on {@code pos}, top down and without drops: their plant's harvest is the
     * root's, and whoever replaced the root has had it.
     */
    private void removeSegmentsAbove(Level world, BlockPos pos) {
        for (int offset = 2; offset >= 1; offset--) {
            BlockPos segmentPos = pos.above(offset);
            BlockState segment = world.getBlockState(segmentPos);
            if (segment.is(this) && !isLower(segment)) {
                TallHemp.ownWrite(() -> world.setBlock(segmentPos, leftBehind(world, segmentPos),
                        BlockFlags.UPDATE_ALL | BlockFlags.UPDATE_SUPPRESS_DROPS));
            }
        }
    }

    /** A flat one stage per successful bonemeal, for the same reasons as {@link IndicaCropBlock}. */
    @Override
    public int getBonemealAgeIncrease(Level world) {
        return 1;
    }

    /**
     * Whether a bonemeal application actually grows the plant. Bonemeal is consumed either way
     * (see {@code BoneMealItem.useOnFertilizable}), so a false here is a wasted application.
     */
    @Override
    public boolean isBonemealSuccess(Level world, Random random, BlockPos pos, BlockState state) {
        return GrowClimate.of(DataRegistries.of(world)).boneMealTakes(random);
    }

    /**
     * Sets the LOWER segment to {@code newAge} and reconciles the segments above it with the height
     * that age calls for, as far as there is room. Because this runs on every growth step rather
     * than only at the exact age the plant gains a block, a plant that was boxed in catches up by
     * itself once the space is cleared.
     *
     * <p>{@code newAge} is clamped to {@link #maxAgeFor}, so a plant that cannot reach its full
     * height stalls one stage short of needing the blocked space rather than ageing on stunted.
     *
     * <p>The clamp deliberately never lowers an age the plant already has: a finished plant that a
     * player later builds over keeps its age and its harvest instead of silently reverting.
     *
     * <p>{@code current} is the plant the step starts from: the block at {@code pos}, except when
     * {@link #onPlace} replays a raw write, where it is the state that write replaced.
     */
    private void setAge(Level world, BlockPos pos, BlockState current, int newAge, StressCause extraStress,
                        Random random) {
        TallHemp.ownWrite(() -> {
            this.writeAge(world, pos, current, newAge, extraStress, random);
            return true;
        });
    }

    private void writeAge(Level world, BlockPos pos, BlockState current, int newAge, StressCause extraStress,
                          Random random) {
        int currentAge = current.is(this) && isLower(current) ? this.getAge(current) : 0;
        newAge = Math.min(newAge, this.getMaxAge());
        newAge = Math.min(newAge, Math.max(currentAge, this.maxAgeFor(world, pos)));

        // stateFor rebuilds from defaultBlockState(), so the LOWER's trim flags have to be carried
        // across explicitly or every growth step would quietly wipe them — and randomTick calls
        // this on every tick, not only when the plant actually ages.
        BlockState lower = Defoliation.carryOver(current, this.stateFor(newAge, TriplePlantSegment.LOWER));
        if (newAge > currentAge && current.is(this)) {
            lower = lower.setValue(GrowLight.PROPERTY, PlantStress.afterStep(world, pos,
                    current.getValue(GrowLight.PROPERTY), currentAge, newAge, 3, extraStress, random, this.canBeStressed()));
            Climate.afterStep(world, pos, currentAge, newAge);
            lower = lower.setValue(Mildew.PROPERTY, Mildew.afterStep(world, pos, current,
                    current.getValue(Mildew.PROPERTY), random));
            if (newAge == this.getMaxAge()) {
                BlockPos floorPos = pos.below();
                BlockState floor = world.getBlockState(floorPos);
                if (floor.getBlock() instanceof GrowMedium medium) {
                    medium.spend(world, floorPos, floor);
                }
            }
        }
        world.setBlock(pos, lower, BlockFlags.UPDATE_CLIENTS);
        if (world.getBlockState(pos) != lower) {
            // Something answered that write by taking the plant: a soil that harvests what ripens on it
            // (Just Dire Things' goo soil) hears the shape update and replants before this returns. The
            // segments are no longer this plant's to grow; written now, they would stand ripe on a seedling.
            // Nor will the old ones fall by themselves: the update that would break them was raised inside this
            // write's own, so the game queues it, and by the time it runs a new root stands under them again.
            this.removeSegmentsAbove(world, pos);
            return;
        }

        BlockPos midPos = pos.above();
        BlockPos topPos = pos.above(2);
        boolean midFree = this.canOccupy(world, midPos);

        if (newAge >= THREE_TALL_AGE && midFree && this.canOccupy(world, topPos)) {
            // Bottom-up: the new UPPER needs the MIDDLE under it to already be in place, otherwise
            // its canSurvive fails and the neighbour update wipes it straight back out.
            world.setBlock(midPos, this.stateFor(newAge, TriplePlantSegment.MIDDLE, lower), BlockFlags.UPDATE_CLIENTS);
            world.setBlock(topPos, this.stateFor(newAge, TriplePlantSegment.UPPER, lower), BlockFlags.UPDATE_CLIENTS);
        } else if (newAge >= TWO_TALL_AGE && midFree) {
            world.setBlock(midPos, this.stateFor(newAge, TriplePlantSegment.UPPER, lower), BlockFlags.UPDATE_CLIENTS);
        }
    }

    /** Whether the plant may grow into {@code pos} — empty space, or a segment it already owns. */
    private boolean canOccupy(LevelReader world, BlockPos pos) {
        return canOccupy(world.getBlockState(pos));
    }

    /** As above, for a state already in hand — {@link #isShapeSettled} reads each block once. */
    private boolean canOccupy(BlockState state) {
        return this.isRoomToGrow(state) || (state.is(this) && !isLower(state));
    }

    /** Empty space the plant may grow a segment into: air, for a plant of the land. */
    protected boolean isRoomToGrow(BlockState state) {
        return state.isAir();
    }

    /**
     * What a block of the plant leaves when the plant itself takes it away: the fluid it held, which is air for a
     * plant of the land, as vanilla's own removal leaves ({@code Level#removeBlock}).
     */
    protected static BlockState leftBehind(LevelReader world, BlockPos pos) {
        return world.getFluidState(pos).createLegacyBlock();
    }

    // ----- defoliation -----

    /** 1.16.5's one {@code use}, played out as the two halves the newer game asks for. */
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.dispatch(useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit), hand,
                () -> InteractionResult.PASS);
    }

    /**
     * Shearing a growing plant takes a fan leaf and shifts its eventual harvest towards buds, the
     * same as on {@link IndicaCropBlock}; the logic lives in {@link Defoliation}. Any of the three
     * segments can be clicked — {@link #findLowerPos} resolves to the LOWER, which is where the age
     * and the trim flags are kept.
     */
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos lowerPos = this.findLowerPos(world, pos, state);
        BlockState lower = world.getBlockState(lowerPos);
        if (lower.is(this) && isLower(lower)) {
            // A bottle on the plant waters its pot: that is where a player aims.
            ItemInteractionResult watered = GrowPotBlock.tryWater(stack, world, lowerPos.below(), player, hand);
            if (watered != null) {
                return watered;
            }
        }
        if (this.canBeWorked() && lower.is(this) && isLower(lower)) {
            ItemInteractionResult result = Defoliation.tryCut(world, lowerPos, lower, lower.getValue(AGE),
                    stack, player, hand);
            if (result != null) {
                return result;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** A dispenser's shears work on a plant of this class that shears work on at all, from its LOWER. */
    @Override
    public @Nullable BlockPos trimRoot(Level world, BlockPos pos, BlockState state) {
        BlockPos lowerPos = this.findLowerPos(world, pos, state);
        BlockState lower = world.getBlockState(lowerPos);
        return this.canBeWorked() && lower.is(this) && isLower(lower) ? lowerPos : null;
    }

    // ----- the smell of a ripe plant -----

    /**
     * A ripe plant lets off a wisp now and then from its top; see {@link RipeAroma}. Any segment
     * can be sampled, and the helper keeps only the one with open air above it.
     *
     * <p>Every segment's {@link #AGE} mirrors the LOWER's, so any segment answers truthfully here.
     */
    @Override
    public void animateTick(BlockState state, Level world, BlockPos pos, Random random) {
        if (state.getValue(AGE) >= this.getMaxAge()) {
            RipeAroma.randomDisplayTick(world, pos, random);
        }
        Mildew.animateTick(state, world, pos, random);
    }

    // ----- harvesting -----
    // Breaking any segment takes the whole plant and yields it exactly once: the loot table only
    // drops for the LOWER segment, so we drop the LOWER's loot by hand when the player broke one
    // of the others, and clear the rest of the stack top-down with drops suppressed, as the plant's
    // own write, so that a root losing its segments here is not taken for a plant whose top something
    // else took (updateShape).
    @Override
    public void playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        if (!world.isClientSide) {
            TallHemp.ownWrite(() -> {
                this.takeTheRest(world, pos, state, player);
                return true;
            });
        }
        super.playerWillDestroy(world, pos, state, player);
    }

    private void takeTheRest(Level world, BlockPos pos, BlockState state, Player player) {
        BlockPos lowerPos = this.findLowerPos(world, pos, state);
        BlockState lower = world.getBlockState(lowerPos);
        if (lower.is(this) && isLower(lower)) {
            // The trim flags and the canonical age both live on the LOWER, so the harvest
            // criterion is fed from there whichever segment the player actually broke.
            if (this.isMaxAge(lower)) {
                HarvestHempCriterion.trigger(player, (ServerLevel) world, lowerPos, lower);
            }
            for (int offset = 2; offset >= 1; offset--) {
                BlockPos segmentPos = lowerPos.above(offset);
                BlockState segment = world.getBlockState(segmentPos);
                if (!segmentPos.equals(pos) && segment.is(this) && !isLower(segment)) {
                    world.setBlock(segmentPos, leftBehind(world, segmentPos),
                            BlockFlags.UPDATE_ALL | BlockFlags.UPDATE_SUPPRESS_DROPS);
                }
            }
            if (!lowerPos.equals(pos)) {
                if (!player.isCreative()) {
                    // With the root's record: the buds take the plant's band from it.
                    dropResources(lower, world, lowerPos, world.getBlockEntity(lowerPos), player,
                            player.getMainHandItem());
                }
                world.setBlock(lowerPos, leftBehind(world, lowerPos),
                        BlockFlags.UPDATE_ALL | BlockFlags.UPDATE_SUPPRESS_DROPS);
            }
        }
    }

    /**
     * Where the LOWER segment of the plant {@code pos} belongs to sits. An UPPER is one block up
     * while the plant is two tall and two blocks up once it is three tall, so that case is
     * resolved by looking at what is underneath it.
     */
    private BlockPos findLowerPos(LevelReader world, BlockPos pos, BlockState state) {
        return switch (state.getValue(SEGMENT)) {
            case LOWER -> pos;
            case MIDDLE -> pos.below();
            case UPPER -> {
                BlockState below = world.getBlockState(pos.below());
                yield below.is(this) && below.getValue(SEGMENT) == TriplePlantSegment.MIDDLE
                        ? pos.below(2)
                        : pos.below();
            }
        };
    }

    @Override
    public IntegerProperty getAgeProperty() {
        return AGE;
    }

    // ----- the plant's record -----

    /**
     * The plant's record ({@link PlantRecordBlockEntity}) sits on its root only: every other block of
     * the plant answers none.
     */
    @Override
    public @Nullable BlockEntity newBlockEntity(BlockGetter world) {
        return new PlantRecordBlockEntity();
    }

    /**
     * Forge's question on 1.16.5, whose vanilla asks the block and not its state: only the root holds a record,
     * so only the root has a block entity.
     */
    public boolean hasTileEntity(BlockState state) {
        return this.holdsRecord(state);
    }

    @Override
    public boolean holdsRecord(BlockState state) {
        return this.keepsRecord() && isLower(state);
    }

    /** Whether this crop keeps a record of its own rolls: every crop that grows buds. */
    protected boolean keepsRecord() {
        return true;
    }

    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, SEGMENT, Defoliation.TRIMMED_EARLY, Defoliation.TRIMMED_LATE, Defoliation.RUBBED,
                GrowLight.PROPERTY, Mildew.PROPERTY);
    }
}
