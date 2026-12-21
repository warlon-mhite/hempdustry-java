package com.warlonmhite.hempdustry.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class ModPlacementModifiers {

    public static final PlacementModifierType<InBeldiaBiomePlacementModifier> IN_BELDIA_BIOME =
            Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "in_beldia_biome"),
                    () -> InBeldiaBiomePlacementModifier.CODEC);

    public static final PlacementModifierType<InStructurePlacementFilter> IN_STRUCTURE =
            Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "in_structure"),
                    () -> InStructurePlacementFilter.CODEC);

    public static final PlacementModifierType<ToBankPlacement> TO_BANK =
            Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "to_bank"),
                    () -> ToBankPlacement.CODEC);

    public static void registerPlacementModifiers() {
        Hempdustry.LOGGER.info("Registering Placement Modifiers for " + Hempdustry.MOD_ID);
    }

    /**
     * Each wild Beldía, not just its patch, stands in {@code #hempdustry:beldia_gen}.
     *
     * <p>{@code BiomeFilter} only tests the patch's <em>centre</em>, and a patch spreads four
     * blocks, so without this a plant could land across a desert's border — on the beach beside it,
     * which is the one place Beldía is kept off. A desert that runs straight into the sea is a desert,
     * and grows it on the shore (Warlon Mhite's call, 2026-09-17).
     *
     * <p>The biome is read from the exact 4×4×4 cell, <b>not through {@code getBiome}</b>, which applies
     * vanilla's zoom jitter and can answer for a neighbouring cell — a border is exactly where that
     * lies.
     */
    public static final class InBeldiaBiomePlacementModifier extends PlacementFilter {
        public static final InBeldiaBiomePlacementModifier INSTANCE = new InBeldiaBiomePlacementModifier();
        public static final MapCodec<InBeldiaBiomePlacementModifier> CODEC = MapCodec.unit(() -> INSTANCE);

        private InBeldiaBiomePlacementModifier() {
        }

        @Override
        protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
            return context.getLevel().getNoiseBiome(QuartPos.fromBlock(pos.getX()),
                    QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ())).is(ModTags.Biomes.BELDIA_GEN);
        }

        @Override
        public PlacementModifierType<?> type() {
            return IN_BELDIA_BIOME;
        }
    }

    /**
     * Places only inside a piece of a structure in {@code structures}: wild Echo OG grows in Ancient Cities,
     * on their floors, and not on the sculk spreading round them.
     *
     * <p>A structure's pieces are placed in its own decoration step, before the vegetation's, so by the time
     * this runs the city stands. The question goes to vanilla's own {@code StructureManager}, bound to the
     * generating region as the chunk's own decoration does it ({@code forWorldGenRegion}), which reads the
     * structure references of the chunk the point is in: a piece's box, never the whole city's outline.
     *
     * <p><b>And only inside the chunk being decorated.</b> A structure's pieces are placed chunk by chunk, each
     * in its own chunk's decoration: a point in a neighbour not decorated yet is inside a piece that does not
     * stand there yet, and when it does, its blocks (air among them) are written over whatever a feature put
     * there first. A wild plant scattered across the border was overwritten so, and left its block-entity
     * placeholder behind on the air (a warning at the chunk's load).
     */
    public static final class InStructurePlacementFilter extends PlacementFilter {
        public static final MapCodec<InStructurePlacementFilter> CODEC = TagKey.hashedCodec(Registries.STRUCTURE)
                .fieldOf("structures").xmap(InStructurePlacementFilter::new, InStructurePlacementFilter::structures);

        private final TagKey<Structure> structures;

        private InStructurePlacementFilter(TagKey<Structure> structures) {
            this.structures = structures;
        }

        public static InStructurePlacementFilter of(TagKey<Structure> structures) {
            return new InStructurePlacementFilter(structures);
        }

        public TagKey<Structure> structures() {
            return structures;
        }

        @Override
        public boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
            WorldGenLevel level = context.getLevel();
            if (level instanceof WorldGenRegion region && !region.getCenter().equals(new ChunkPos(pos))) {
                return false;
            }
            StructureManager manager = structureManager(level);
            return manager != null && manager.getStructureWithPieceAt(pos, structures).isValid();
        }

        private static StructureManager structureManager(WorldGenLevel level) {
            if (level instanceof WorldGenRegion region) {
                return region.getLevel().structureManager().forWorldGenRegion(region);
            }
            return level instanceof ServerLevel server ? server.structureManager() : null;
        }

        @Override
        public PlacementModifierType<?> type() {
            return IN_STRUCTURE;
        }
    }

    /**
     * Moves a patch that starts on the water to the nearest bank at the water's own height: a column whose top
     * block matches {@code ground}, is no fluid, and has water beside it. A patch that starts on such a bank stays
     * where it is; one that finds none within {@code radius} blocks places nothing.
     *
     * <p>For rivers whose biome covers only the middle of the channel. Climate Rivers widens the rivers it gives a
     * climate of their own, and its river biomes hold the water mid-stream; the water along the banks, and the banks
     * themselves, belong to the land biome beside them, five to thirty blocks out. A patch starting in such a river
     * reaches four blocks at its own height, so it met a bank almost never (measured: none of 664 starts in one cold
     * river). Vanilla's river biome takes in its banks, and its patch is placed without this.
     *
     * <p>The bank is looked for at the start's height, the water's surface, ring by ring outwards, one of the nearest
     * taken at random. The radius stays at twelve so a patch spreading four blocks round the bank writes no further from the chunk
     * being decorated than vanilla lets a feature write.
     */
    public static final class ToBankPlacement extends PlacementModifier {
        public static final MapCodec<ToBankPlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.intRange(1, 12).fieldOf("radius").forGetter(ToBankPlacement::radius),
                BlockPredicate.CODEC.fieldOf("ground").forGetter(ToBankPlacement::ground)
        ).apply(instance, ToBankPlacement::new));

        private final int radius;
        private final BlockPredicate ground;

        private ToBankPlacement(int radius, BlockPredicate ground) {
            this.radius = radius;
            this.ground = ground;
        }

        public static ToBankPlacement of(int radius, BlockPredicate ground) {
            return new ToBankPlacement(radius, ground);
        }

        public int radius() {
            return radius;
        }

        public BlockPredicate ground() {
            return ground;
        }

        @Override
        public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
            WorldGenLevel level = context.getLevel();
            if (isBank(level, origin)) {
                return Stream.of(origin);
            }
            for (int distance = 1; distance <= radius; distance++) {
                List<BlockPos> banks = new ArrayList<>();
                for (int dx = -distance; dx <= distance; dx++) {
                    for (int dz = -distance; dz <= distance; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != distance) {
                            continue;
                        }
                        BlockPos at = origin.offset(dx, 0, dz);
                        if (isBank(level, at)) {
                            banks.add(at);
                        }
                    }
                }
                if (!banks.isEmpty()) {
                    return Stream.of(banks.get(random.nextInt(banks.size())));
                }
            }
            return Stream.empty();
        }

        /**
         * Whether a plant at {@code at} would stand on a bank at the water's height: open air there, ground of the kind
         * asked under it, water beside that ground. Read at the start's own height, never off a heightmap: the patch
         * spreads no higher or lower, and a heightmap would answer with a tree's crown over the bank.
         */
        private boolean isBank(WorldGenLevel level, BlockPos at) {
            BlockPos below = at.below();
            if (!level.isEmptyBlock(at) || !level.getFluidState(below).isEmpty() || !ground.test(level, below)) {
                return false;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (level.getFluidState(below.relative(side)).is(FluidTags.WATER)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public PlacementModifierType<?> type() {
            return TO_BANK;
        }
    }
}
