package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Something a hemp plant can be planted in that is not farmland: the Grow Pot and the Hydro Tray.
 *
 * <p>A medium answers the questions the growth roll asks of the ground — how wet it is, how fast it
 * drives the plant, and how likely it is to stress one — and takes a charge off itself each time a
 * plant ripens in it. The crops
 * ask through this interface rather than naming the blocks, so a third bed is one class, and a
 * plant in <em>any</em> medium is free of vanilla's crowding penalty: each has soil or solution of
 * its own.
 *
 * <p>It extends {@link BonemealableBlock}, because a medium is exactly a block bone meal fills back up —
 * which also means a dispenser of bone meal feeds one with no code of ours, as it does any
 * fertilizable block. {@link #tryFeed} adds the rest of the ecosystem's fertilisers on top of that
 * vanilla path, through {@code #c:fertilizers}.
 */
public interface GrowMedium extends BonemealableBlock {

    /**
     * The moisture the plant above reads, in place of vanilla's farmland count
     * ({@code CropBlock#getAvailableMoisture}). 10 is a lone plant on fully watered farmland.
     */
    float moisture(BlockState state);

    /** The factor this medium multiplies the growth odds by — 1.0 when it has nothing to give. */
    float speed(BlockState state);

    /** A plant has just ripened on this block: spend one charge, if there is one. */
    void spend(Level world, BlockPos pos, BlockState state);

    /** Whether there is food in this bed already — bone meal on a flowering plant here overfeeds it. */
    boolean fed(BlockState state);

    /**
     * What one growth step in this bed may stress a flowering plant with, and at what odds against a neutral
     * plant at the world's {@code odds}: a dry bed is dry ground, stale water is overwatering. See {@link PlantStress}.
     */
    StressCause stress(BlockState state, GrowClimate.Stress odds);

    /**
     * Feeds a bed from the player's hand with <b>anything in {@code #c:fertilizers}</b> — bone meal
     * today, and whatever a modpack tags tomorrow, with no compile dependency either way.
     *
     * <p>Returns {@code null} when this click is not a feed (not a fertiliser, or the bed is full or
     * refusing), leaving the caller to fall through to {@code super.onUseWithItem} — never a bare
     * {@code SKIP_DEFAULT_BLOCK_INTERACTION}, which would swallow the click: only
     * {@code PASS_TO_DEFAULT_BLOCK_INTERACTION} goes on to {@code useWithoutItem}.
     *
     * <p>The effect is one charge whatever was used: a pack's fancier fertiliser is an alternative,
     * never an upgrade, so pack content cannot power-creep a hemp farm.
     */
    @Nullable
    static ItemInteractionResult tryFeed(ItemStack stack, BlockState state, Level world, BlockPos pos,
                                         Player player) {
        if (!stack.is(ModTags.Items.FERTILIZERS)
                || !(state.getBlock() instanceof GrowMedium medium)
                || !medium.isValidBonemealTarget(world, pos, state, world.isClientSide)) {
            return null;
        }
        if (world instanceof ServerLevel server) {
            medium.performBonemeal(server, server.getRandom(), pos, state);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            // Vanilla's own "that was fertilised" feedback, the event BoneMealItem fires.
            server.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 0);
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }

    /**
     * Breaking a bed under a plant harvests the plant first, while the bed is still under it, and as
     * the player's own break: the loot table sees the bed and the tool in hand, and the plant's
     * {@code playerWillDestroy} feeds the harvest advancements. Otherwise the plant pops off after the bed has
     * gone, its loot no longer sees a bed, and breaking the bed becomes the way round the root-bound
     * stem — and round Sea of Green and Midnight Sun, which never fire.
     */
    static void harvestAbove(Level world, BlockPos pos, Player player) {
        if (player instanceof ServerPlayer serverPlayer
                && world.getBlockState(pos.above()).is(ModTags.Blocks.HEMP_CROPS)) {
            serverPlayer.gameMode.destroyBlock(pos.above());
        }
    }
}
