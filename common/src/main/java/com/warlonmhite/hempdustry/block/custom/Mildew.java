package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.strain.StressPhenomenon;
import com.warlonmhite.hempdustry.strain.internal.Hardiness;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.config.ModGameRules;
import com.warlonmhite.hempdustry.strain.Resistance;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.Random;
import com.warlonmhite.hempdustry.util.BlockFlags;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * Powdery mildew: the price of still, damp air, and now and then of a field. A <b>record the plant
 * keeps</b>, like {@link GrowLight}: canonical on the LOWER and copied up every segment, so the
 * blockstate can draw the powder on each of them.
 *
 * <ul>
 *   <li><b>It starts</b> on a growth step at the climate's onset (1 in 1,500 in a field) times the
 *       plant's {@link Climate}: its air (open, under glass, sealed) and its humidity (the biome, a wet
 *       room). A plant in water never catches it.</li>
 *   <li><b>A plant's mildew resistance</b>, rolled at planting, scales its onset and the spread to it:
 *       very weak ×2 to very resistant ×¼ ({@link Hardiness#factor}). A plant with no record is neutral.</li>
 *   <li><b>It spreads</b> one plant at a time: each random tick, a mildewed plant tries one of its
 *       eight neighbours, at the climate's spread (1 in 100 in a field) times that neighbour's own
 *       climate. A one-block gap stops it, which is what spacing does in a real grow room. It never
 *       kills a plant.</li>
 *   <li><b>Shears clear it</b> in a trim window: the cut is that window's trim, and the diseased
 *       leaf is thrown away ({@link Defoliation#tryCut}).</li>
 *   <li><b>A lit UV-C Lamp</b> over a plant in the dark takes half off the odds of catching it and of its being
 *       reached, and clears a mildewed one at one in sixteen of its random ticks, at any age ({@link UvcLampBlock}).</li>
 *   <li><b>Vanilla's sulfur gas clears and prevents it</b> on the Minecraft versions that have it
 *       (26.2 on). This one has no potent sulfur, so {@link #gassed} never answers yes and no plant
 *       is ever {@link #SULFURED}; the record keeps the value so a world moved to a newer Minecraft
 *       reads the same states.</li>
 * </ul>
 *
 * <p>Mildew is <b>not stress</b>: it costs buds to schwag at harvest and nothing else — no bud short
 * and no seeds, since mildew does not make a plant hermaphrodite. The constants are in order of harm,
 * and a plant that is both stressed and mildewed takes the worse of the two, never the sum.
 *
 * <p>A ripe plant is past it, as it is past stress: nothing here costs a finished plant its harvest.
 * {@code #hempdustry:mildew_resistant} names the crops that never catch it, and
 * {@code world.mildew} in the config turns the whole thing off.
 */
public enum Mildew implements StringRepresentable {
    CLEAN("clean"),
    /** Reached by the sulfur gas while flowering. Each bud is a little likelier to be schwag. */
    SULFURED("sulfured"),
    /** White powder on the leaves and buds. Each bud is much likelier to be schwag. */
    MILDEWED("mildewed");

    public static final EnumProperty<Mildew> PROPERTY = EnumProperty.create("mildew", Mildew.class);

    /** How rarely a damp plant under a roof drips its condensation: one animate tick in this many. */
    private static final int DRIP_ONE_IN = 24;
    /** How far up a client looks for a roof over a plant, keeping no heightmap of roofs. */
    private static final int ROOF_WALK = 24;

    private final String name;

    Mildew(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    /**
     * What a plant's random tick does about mildew, after any growth, under a roof or in the open: the
     * gas clears or sulfurs it, and a mildewed plant out of the gas reaches for a neighbour. With the
     * config switch off, a plant that still has it is cleaned instead.
     */
    public static void randomTick(Level world, BlockPos lower, Random random) {
        BlockState plant = world.getBlockState(lower);
        if (!plant.hasProperty(PROPERTY)) {
            return;
        }
        Mildew now = plant.getValue(PROPERTY);
        if (!ModGameRules.Switch.MILDEW.on(world)) {
            if (now != CLEAN) {
                write(world, lower, CLEAN);
            }
            return;
        }
        // The gas changes only a mildewed plant and a clean one in flower, of a strain that catches mildew at
        // all: one that never does is never sulfured either, a schwag chance its blockstates could not show.
        // (There is no gas on this Minecraft: gassed() answers no, and the rules read as on the newer ones.)
        boolean gasActs = takesMildew(plant) && (now == MILDEWED || now == CLEAN && flowering(plant) && !ripe(plant));
        if (gasActs && gassed(world, lower)) {
            Mildew next = now;
            if (now == MILDEWED) {
                next = flowering(plant) ? SULFURED : CLEAN;
            } else if (now == CLEAN && flowering(plant) && !ripe(plant)) {
                next = SULFURED;
            }
            if (next != now) {
                write(world, lower, next);
            }
            return;
        }
        if (now == MILDEWED) {
            // A lit UV-C Lamp over a plant in the dark clears it, ripe or not, to clean: residue (SULFURED) it leaves.
            if (UvcLampBlock.cures(world, lower, plant, random)) {
                write(world, lower, CLEAN);
                return;
            }
            spread(world, lower, random);
        }
    }

    /**
     * The record after a growth step of the plant at {@code lower}, standing as {@code plant} before the step:
     * {@code current} kept, or mildew caught at {@link #onsetFor its odds}. Draws from {@code random} only for a
     * plant that can catch it at all.
     */
    public static Mildew afterStep(Level world, BlockPos lower, BlockState plant, Mildew current,
                                   Random random) {
        if (current == MILDEWED || !canCatch(world, lower, plant)) {
            return current;
        }
        return random.nextFloat() < onsetFor(world, lower, plant) && !gassed(world, lower) ? MILDEWED : current;
    }

    /**
     * A mildewed plant's reach: one of its eight neighbours, at the climate's spread times that neighbour's own
     * climate and resistance, never above certain. The plant that catches it decides, as a block catching fire
     * does: a greenhouse's mildew reaches a plant outside it rarely, and a field's reaches into a sealed room
     * easily. A neighbour in water is never reached.
     */
    private static void spread(Level world, BlockPos lower, Random random) {
        int pick = random.nextInt(8);
        BlockPos target = lower.offset(NEIGHBOURS[pick][0], 0, NEIGHBOURS[pick][1]);
        BlockState plant = world.getBlockState(target);
        if (!plant.hasProperty(PROPERTY) || plant.getValue(PROPERTY) == MILDEWED
                || world.getBlockState(target.below()).is(plant.getBlock())
                || random.nextFloat() >= spreadTo(world, target, plant)
                || !canCatch(world, target, plant) || gassed(world, target)) {
            return;
        }
        write(world, target, MILDEWED);
    }

    /**
     * The odds one growth step of the plant at {@code lower}, standing as {@code plant}, brings mildew: the
     * climate's onset times the plant's {@link Climate#factor climate}, scaled by its resistance.
     */
    public static float onsetFor(Level world, BlockPos lower, BlockState plant) {
        return onsetFor(world, lower, plant, mildewStep(world, lower));
    }

    /** {@link #onsetFor(Level, BlockPos, BlockState)} for a plant of mildew resistance {@code step}, read elsewhere. */
    public static float onsetFor(Level world, BlockPos lower, BlockState plant, Resistance step) {
        float odds = GrowClimate.of(DataRegistries.of(world)).onset() * Climate.factor(world, lower, plant);
        return Hardiness.apply(Genetics.of(DataRegistries.of(world)), step, Math.min(1.0F, odds));
    }

    /** The odds a mildewed neighbour's random tick reaches the plant at {@code lower}, standing as {@code plant}. */
    public static float spreadTo(Level world, BlockPos lower, BlockState plant) {
        float odds = GrowClimate.of(DataRegistries.of(world)).spread() * Climate.factor(world, lower, plant);
        return Hardiness.apply(Genetics.of(DataRegistries.of(world)), mildewStep(world, lower), Math.min(1.0F, odds));
    }

    /**
     * The mildew resistance of the plant whose root is at {@code lower}, rolled at planting: very weak doubles
     * both the onset and the spread to it, very resistant quarters them. A plant with no record is neutral.
     */
    private static Resistance mildewStep(Level world, BlockPos lower) {
        return PlantRecordBlockEntity.resistancesAt(world, lower).get(StressPhenomenon.MILDEW);
    }

    private static final int[][] NEIGHBOURS = {
            {-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}};

    /**
     * A crop that carries the {@link #PROPERTY} record. Every one takes mildew unless it says
     * otherwise: a plant with no bud has nothing for mildew to spoil, and the Nether is too hot and
     * dry for it — and its ceiling would count as a roof over every plant there.
     */
    public interface Host {
        default boolean catchesMildew() {
            return true;
        }
    }

    /** Mildew may take hold of this plant at all: switched on, a crop that takes it and does not resist it, unripe. */
    private static boolean canCatch(Level world, BlockPos lower, BlockState plant) {
        return ModGameRules.Switch.MILDEW.on(world) && takesMildew(plant) && !ripe(plant);
    }

    /** A crop that takes mildew, and so the gas: one of its hosts, not of {@code #hempdustry:mildew_resistant}. */
    private static boolean takesMildew(BlockState plant) {
        return plant.hasProperty(PROPERTY) && plant.getBlock() instanceof Host host && host.catchesMildew()
                && !plant.is(ModTags.Blocks.MILDEW_RESISTANT);
    }

    /**
     * Something above the plant that stops movement: a roof of any block, glass included, so a
     * greenhouse is roofed too. Leaves are not a roof — a field under a tree is still a field.
     * The plant itself stops nothing, so the heightmap stands at its floor when the sky is open.
     *
     * <p>A Grow Lamp is no roof: a light hung over a plant, not a ceiling. The heightmap counts it, since it stops
     * movement, so when the highest block over the plant is one the column is walked instead, and only another
     * block roofs the plant.
     *
     * <p>The heightmap counts any fluid too, so for a plant that holds water the sea above it is walked
     * instead, and only a block that stops movement roofs it.
     */
    public static boolean roofed(Level world, BlockPos lower) {
        return roofed(world, lower, world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, lower.getX(), lower.getZ()));
    }

    /**
     * As {@link #roofed(Level, BlockPos)}, with {@code top} the column's {@code MOTION_BLOCKING_NO_LEAVES} height read
     * some other way: a client is not sent that heightmap on this version, so it walks the column for it.
     */
    public static boolean roofed(Level world, BlockPos lower, int top) {
        if (top <= lower.getY()) {
            return false;
        }
        BlockPos.MutableBlockPos at = lower.mutable();
        if (world.getFluidState(lower).isEmpty() && !hungOverPlants(world.getBlockState(at.set(at.getX(), top - 1, at.getZ())))) {
            return true;
        }
        // A plant that holds water (Maui Wowie): the heightmap counts every fluid as well, so the sea over it
        // would roof it. Or a Grow Lamp or a UV-C Lamp is the highest block over it. Only a block the heightmap
        // counts for itself -- one that stops movement and is not leaves -- between the plant and that height is
        // a roof, and no lamp.
        for (int y = lower.getY() + 1; y < top; y++) {
            if (isRoof(world.getBlockState(at.set(at.getX(), y, at.getZ())))) {
                return true;
            }
        }
        return false;
    }

    /**
     * A block that roofs a plant under it: one the heightmap counts for itself -- it stops movement and is not
     * leaves -- and no lamp hung over a plant, which is not a ceiling.
     */
    public static boolean isRoof(BlockState state) {
        return state.getMaterial().blocksMotion() && !(state.getBlock() instanceof LeavesBlock) && !hungOverPlants(state);
    }

    /**
     * A Grow Lamp or a UV-C Lamp: hung over a plant, not a ceiling. This line's heightmap counts every block that
     * stops movement, so the lamps are left out here by name.
     */
    private static boolean hungOverPlants(BlockState state) {
        return state.is(ModTags.Blocks.GROW_LAMPS) || state.getBlock() instanceof UvcLampBlock;
    }

    /**
     * Whether vanilla's sulfur gas reaches the plant at {@code lower}. Never on this Minecraft: the potent
     * sulfur block that gives it off came with 26.2. Kept so the rules that ask it read as they do there.
     */
    public static boolean gassed(Level world, BlockPos lower) {
        return false;
    }

    /** Writes {@code value} on the plant at {@code lower} and every segment above it at once, so it shows straight away. */
    public static void write(Level world, BlockPos lower, Mildew value) {
        Block block = world.getBlockState(lower).getBlock();
        for (BlockPos pos = lower; world.getBlockState(pos).is(block); pos = pos.above()) {
            world.setBlock(pos, world.getBlockState(pos).setValue(PROPERTY, value), BlockFlags.UPDATE_CLIENTS);
        }
    }

    /**
     * Now and then a drift of white ash off a mildewed segment: the spores, so the powder is seen moving. And,
     * rarely, a drop of condensation off the leaves of a plant growing in damp air under a roof, so a room that
     * breeds mildew shows it before any plant has caught it.
     */
    public static void animateTick(BlockState state, Level world, BlockPos pos, Random random) {
        if (!state.hasProperty(PROPERTY)) {
            return;
        }
        if (state.getValue(PROPERTY) == MILDEWED && random.nextInt(4) == 0) {
            world.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + random.nextDouble(),
                    pos.getY() + 0.3 + random.nextDouble() * 0.6, pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
        }
        if (random.nextInt(DRIP_ONE_IN) == 0 && takesMildew(state) && dripsCondensation(world, pos, state)) {
            world.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.2 + random.nextDouble() * 0.6,
                    pos.getY() + 0.2 + random.nextDouble() * 0.5, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                    0.0, 0.0, 0.0);
        }
    }

    /**
     * Whether the plant one of whose segments is at {@code pos} grows in damp or soaked air under a roof: read
     * from its root, as the server reads it, but with the roof walked, since a client keeps no heightmap of roofs.
     */
    private static boolean dripsCondensation(Level world, BlockPos pos, BlockState state) {
        BlockPos root = pos;
        while (world.getBlockState(root.below()).is(state.getBlock())) {
            root = root.below();
        }
        if (Climate.inWater(world, root)) {
            return false;
        }
        BlockPos top = root;
        while (world.getBlockState(top.above()).is(state.getBlock())) {
            top = top.above();
        }
        boolean roofed = Climate.roofedByWalk(world, top, ROOF_WALK);
        return roofed && Climate.humidity(world, root, true, Climate.onTray(world, root)).compareTo(Climate.Humidity.DAMP) >= 0;
    }

    private static boolean flowering(BlockState plant) {
        return plant.hasProperty(BlockStateProperties.AGE_7)
                && plant.getValue(BlockStateProperties.AGE_7) >= GrowLight.FLOWERING_AGE;
    }

    private static boolean ripe(BlockState plant) {
        return plant.getBlock() instanceof CropBlock crop && plant.hasProperty(BlockStateProperties.AGE_7)
                && plant.getValue(BlockStateProperties.AGE_7) >= crop.getMaxAge();
    }
}
