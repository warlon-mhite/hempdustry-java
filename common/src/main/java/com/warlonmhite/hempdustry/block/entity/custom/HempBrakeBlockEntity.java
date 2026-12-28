package com.warlonmhite.hempdustry.block.entity.custom;

import com.warlonmhite.hempdustry.block.custom.HempBrakeBlock;
import com.warlonmhite.hempdustry.block.custom.HempBrakeBlock.Stage;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.BreakingRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.state.BlockState;

/** The stalks laid across a Hemp Brake's blades, and the fibre and hurds they come apart into. */
public class HempBrakeBlockEntity extends HandWorkedBlockEntity {

    private static final int STALKS = 0;
    /** A batch of retted stalks is 80 fibre and 8 hurds: eleven slots of 8, and one to spare. */
    private static final int RESULT_SLOTS = 12;

    public HempBrakeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEMP_BRAKE, pos, state, 1, RESULT_SLOTS);
    }

    @Override
    public int getMaxStackSize() {
        return BATCH;
    }

    @Override
    public ItemStack batch() {
        return getItem(STALKS).copy();
    }

    @Override
    protected void clearBatch() {
        getItems().set(STALKS, ItemStack.EMPTY);
    }

    // The count is asked for here as well: a hopper adds to a stack up to the item's own limit.
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        ItemStack stalks = getItem(STALKS);
        return slot == STALKS && level != null && open() && stalks.getCount() < BATCH
                && (stalks.isEmpty() || ItemStack.isSameItemSameComponents(stalks, stack))
                && BreakingRecipe.of(level, stack).isPresent();
    }

    @Override
    public int load(ItemStack stack) {
        if (!canPlaceItem(STALKS, stack)) {
            return 0;
        }
        int there = getItem(STALKS).getCount();
        int laid = Math.min(BATCH - there, stack.getCount());
        getItems().set(STALKS, stack.copyWithCount(there + laid));
        setChanged();
        return laid;
    }

    /** By hand any number breaks, each stalk for itself. */
    @Override
    protected boolean ready() {
        return !getItem(STALKS).isEmpty();
    }

    @Override
    protected List<ItemStack> finish(ServerLevel world, ItemStack batch) {
        return BreakingRecipe.of(world, batch).map(recipe -> recipe.results().stream()
                .map(ItemStackTemplate::create)
                .map(each -> each.copyWithCount(each.getCount() * batch.getCount()))
                .toList()).orElse(List.of());
    }

    @Override
    protected BlockState show(BlockState state) {
        return state.setValue(HempBrakeBlock.STAGE, stage());
    }

    private Stage stage() {
        ItemStack stalks = getItem(STALKS);
        if (finished()) {
            return Stage.DONE;
        }
        if (stalks.isEmpty()) {
            return Stage.EMPTY;
        }
        if (strokes() >= STROKES / 2) {
            return Stage.BROKEN;
        }
        return stalks.is(ModItems.HEMP_STEM) ? Stage.RAW : Stage.RETTED;
    }

    @Override
    protected Component getContainerName() {
        return Component.translatable("block.hempdustry.hemp_brake");
    }
}
