package com.warlonmhite.hempdustry.block.custom;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import com.github.bsideup.jabel.Desugar;
import net.minecraft.network.chat.TranslatableComponent;

/**
 * What a block-info overlay (Jade, WTHIT) shows under a plant of the mod: the air and the humidity its mildew reads,
 * and its mildew when it has any. Read from the plant's root, whichever block of it is looked at, with the plant's own
 * rules ({@link Climate#air}, {@link Climate#humidity}, {@link Mildew#roofed}), so the overlay says what the next
 * roll reads.
 *
 * <p>Everything those rules read is in the world a client holds: block states, sky light, the biome. All but the roof's
 * heightmap: this version sends a client {@code MOTION_BLOCKING} and {@code WORLD_SURFACE} only, and
 * {@code MOTION_BLOCKING_NO_LEAVES}, which a roof is read from, stays on the server (its {@code Usage} is
 * {@code LIVE_WORLD}). A client asked for it would build it from its own blocks once and keep it without the server's
 * updates, so on a client the column over the root is walked instead, with the heightmap's own test of a block
 * ({@link #columnTop}). So the line needs nothing from the server, and shows on a server that has no overlay mod.
 *
 * <p>Only a plant that keeps a mildew state has a climate worth a line ({@link Mildew#PROPERTY}): the climate is what
 * its mildew reads. The overlay mods' plugins call this and nothing else of the mod; it loads neither of them.
 *
 * <p>The line's strings are placeholders that await their final wording, in English and French only.
 */
public final class GrowClimateLine {
    /** The overlays' id for the line, and so for its switch in their settings. */
    public static final String ID = "grow_climate";

    private static final String KEY = "hempdustry.grow_climate.";
    private static final Predicate<BlockState> ROOF_HEIGHT = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES.isOpaque();

    private GrowClimateLine() {
    }

    /** A plant's climate as the line shows it. */
    @Desugar
    public record Reading(Climate.Air air, Climate.Humidity humidity, Mildew mildew) {
    }

    /** The reading of the plant one of whose blocks is at {@code pos}, or nothing when no such plant stands there. */
    public static Optional<Reading> of(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!state.hasProperty(Mildew.PROPERTY)) {
            return Optional.empty();
        }
        Block block = state.getBlock();
        BlockPos root = TallHemp.rootOf(block, world, pos, state);
        if (root == null) {
            root = pos;
        }
        BlockState plant = world.getBlockState(root);
        if (!plant.hasProperty(Mildew.PROPERTY)) {
            return Optional.empty();
        }
        boolean roofed = roofed(world, root);
        return Optional.of(new Reading(Climate.air(world, root, Climate.heightOf(plant), roofed),
                Climate.humidity(world, root, roofed, Climate.onTray(world, root)),
                plant.getValue(Mildew.PROPERTY)));
    }

    /** Whether the plant whose root is at {@code root} is roofed: the server's heightmap there, the column on a client. */
    public static boolean roofed(Level world, BlockPos root) {
        return world.isClientSide() ? Mildew.roofed(world, root, columnTop(world, root)) : Mildew.roofed(world, root);
    }

    /**
     * The {@code MOTION_BLOCKING_NO_LEAVES} height of the column over {@code root}, walked down from the top of the
     * world: one over the highest block the heightmap counts, or the root's own height when none stands over it (the
     * plant itself counts for nothing).
     */
    public static int columnTop(Level world, BlockPos root) {
        BlockPos.MutableBlockPos at = root.mutable();
        for (int y = world.getMaxBuildHeight() - 1; y > root.getY(); y--) {
            if (ROOF_HEIGHT.test(world.getBlockState(at.set(at.getX(), y, at.getZ())))) {
                return y + 1;
            }
        }
        return root.getY();
    }

    /** The lines {@code reading} is shown as: air and humidity on one, and the mildew under it when there is any. */
    public static List<Component> lines(Reading reading) {
        List<Component> lines = new ArrayList<>(2);
        lines.add(new TranslatableComponent(KEY + "line",
                new TranslatableComponent(KEY + "air." + reading.air().getSerializedName()),
                new TranslatableComponent(KEY + "humidity." + reading.humidity().getSerializedName())));
        if (reading.mildew() != Mildew.CLEAN) {
            lines.add(new TranslatableComponent(KEY + "mildew." + reading.mildew().getSerializedName())
                    .withStyle(reading.mildew() == Mildew.MILDEWED ? ChatFormatting.RED : ChatFormatting.GOLD));
        }
        return lines;
    }
}
