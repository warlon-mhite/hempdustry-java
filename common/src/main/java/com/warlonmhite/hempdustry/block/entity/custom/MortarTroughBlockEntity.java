package com.warlonmhite.hempdustry.block.entity.custom;

import com.warlonmhite.hempdustry.block.custom.HydroTrayBlock;
import com.warlonmhite.hempdustry.block.custom.MortarTroughBlock;
import com.warlonmhite.hempdustry.block.custom.MortarTroughBlock.Stage;
import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.custom.WaterUnits;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.recipe.MixingRecipe;
import com.warlonmhite.hempdustry.util.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What is in a Mortar Trough: water and lime for four batches, and the hemp of the one being mixed.
 *
 * <p>The water and the lime of a batch go at its first stroke, which settles what it will come to: lime thrown in
 * later waits for the next one.
 */
public class MortarTroughBlockEntity extends HandWorkedBlockEntity implements PipeFill.Held {

    /** The batches a full trough has water and lime for. One bucket fills it. */
    public static final int STORE = 4;

    /** Two slots of four make the batch, so that {@link #STORE} can be every slot's limit. */
    private static final int[] HEMP = {0, 1};
    private static final int LIME = 2;
    private static final int RESULT_SLOTS = 4;

    private final PipedPart part = new PipedPart();
    private int water;
    private boolean limed;

    public MortarTroughBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MORTAR_TROUGH, pos, state, 3, RESULT_SLOTS);
    }

    @Override
    public int getMaxStackSize() {
        return STORE;
    }

    // ----- water -----

    public int water() {
        return water;
    }

    /** How many more batches' worth of water would go in: none where water boils away. */
    public int waterRoom() {
        return level == null || HydroTrayBlock.boilsAway(level, worldPosition) ? 0 : STORE - water;
    }

    /** Raises the water by up to {@code batches}; returns by how many. */
    public int fill(int batches) {
        int poured = Math.min(batches, waterRoom());
        if (poured > 0) {
            water += poured;
            setChanged();
        }
        return poured;
    }

    /** Whether there is both water and lime in it, which is when the lime slakes. */
    public boolean slaking() {
        return water > 0 && !getItem(LIME).isEmpty();
    }

    /** Whether the batch being mixed, or the next one, has lime in it. */
    public boolean limed() {
        return strokes() > 0 ? limed : !getItem(LIME).isEmpty();
    }

    @Override
    public long held(WaterUnits units) {
        return part.in(units);
    }

    @Override
    public void hold(long amount, WaterUnits units) {
        if (part.set(amount, units)) {
            setChanged();
        }
    }

    // ----- the batch -----

    @Override
    public ItemStack batch() {
        ItemStack first = getItem(HEMP[0]);
        ItemStack second = getItem(HEMP[1]);
        return (first.isEmpty() ? second : first).copyWithCount(first.getCount() + second.getCount());
    }

    @Override
    protected void clearBatch() {
        for (int slot : HEMP) {
            getItems().set(slot, ItemStack.EMPTY);
        }
    }

    // The count is asked for here as well: a hopper adds to a stack up to the item's own limit.
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (level == null || slot > LIME || getItem(slot).getCount() >= STORE) {
            return false;
        }
        if (slot == LIME) {
            return stack.is(ModTags.Items.LIME_SOURCES)
                    && (getItem(LIME).isEmpty() || ItemStack.isSameItemSameComponents(getItem(LIME), stack));
        }
        ItemStack batch = batch();
        return open() && (batch.isEmpty() || ItemStack.isSameItemSameComponents(batch, stack))
                && MixingRecipe.of(level, stack).isPresent();
    }

    @Override
    public int load(ItemStack stack) {
        int put = 0;
        for (int slot = 0; slot <= LIME; slot++) {
            int more = Math.min(STORE - getItem(slot).getCount(), stack.getCount() - put);
            if (more > 0 && canPlaceItem(slot, stack)) {
                getItems().set(slot, stack.copyWithCount(getItem(slot).getCount() + more));
                put += more;
            }
        }
        if (put > 0) {
            setChanged();
        }
        return put;
    }

    @Override
    protected boolean ready() {
        return batch().getCount() >= BATCH && (water > 0 || strokes() > 0);
    }

    @Override
    @Nullable
    public Component refusal() {
        if (batch().getCount() < BATCH) {
            return Component.translatable("hempdustry.mortar_trough.needs_batch", BATCH);
        }
        return water == 0 && strokes() == 0 ? Component.translatable("hempdustry.mortar_trough.needs_water") : null;
    }

    @Override
    protected void begin() {
        water--;
        limed = !getItem(LIME).isEmpty();
        getItem(LIME).shrink(1);
    }

    @Override
    protected List<ItemStack> finish(ServerLevel world, ItemStack batch) {
        return MixingRecipe.of(world, batch)
                .map(recipe -> List.of((limed ? recipe.limedResult() : recipe.result()).copy())).orElse(List.of());
    }

    @Override
    protected BlockState show(BlockState state) {
        return state.setValue(MortarTroughBlock.STAGE, stage())
                .setValue(MortarTroughBlock.WATER, water)
                .setValue(MortarTroughBlock.LIMED, limed());
    }

    private Stage stage() {
        if (finished()) {
            return Stage.DONE;
        }
        ItemStack batch = batch();
        if (batch.isEmpty()) {
            return Stage.EMPTY;
        }
        if (strokes() >= STROKES / 2) {
            return Stage.MIXED;
        }
        return batch.is(ModItems.HEMP_STEM) ? Stage.STEMS : Stage.HURDS;
    }

    @Override
    protected Component getContainerName() {
        return Component.translatable("block.hempdustry.mortar_trough");
    }

    // ----- persistence -----

    @Override
    protected void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        part.save(nbt);
        nbt.putInt("Water", water);
        nbt.putBoolean("Limed", limed);
    }

    @Override
    protected void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        part.load(nbt);
        water = Math.clamp(nbt.getInt("Water"), 0, STORE);
        limed = nbt.getBoolean("Limed");
    }
}
