package com.warlonmhite.hempdustry.screen.custom;

import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.screen.ModScreenHandlers;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Menu for the {@link InfuserBlockEntity}: the two hemp slots, the batch preview on the right, and
 * two indicators no slot could show — milk in the tub, and heat underneath.
 *
 * <p><b>Milk has no slot.</b> It is poured into the tub in the world, the way water goes into a
 * cauldron, so this screen only reports whether it is there. See {@link InfuserBlockEntity#fill}.
 *
 * <p>The output slot is the unusual one. It shows a <em>preview</em> of the batch rather than a
 * finished item, so taking it is what commits the batch — {@link PreviewSlot#onTake} tells the
 * block entity to spend the ingredients and restart the timer. That is the whole early-pull
 * mechanic, expressed with no extra input verb and therefore no clash with the right-click that
 * opens this screen.
 */
public class InfuserScreenHandler extends AbstractContainerMenu {
    private final Container inventory;
    private final ContainerData propertyDelegate;
    /**
     * What the tub accepts is a recipe lookup now, not an item comparison, and a lookup needs a
     * world. Recipes are synced, so shift-click routing agrees on both sides without a round trip.
     */
    private final Level world;

    /** Layout, shared with the screen and the GUI-texture generator. */
    public static final int HEMP_X = 62, HEMP_Y = 17;
    public static final int WASHED_X = 62, WASHED_Y = 53;
    /** 2.2's two hemp slots, the grid's left column, block-entity slots 5 and 6. */
    public static final int LEFT_X = 44;
    /**
     * The batch preview, drawn as a furnace's oversized result well — vanilla marks "this is what
     * comes out" by making the slot bigger, and this one is doubly worth marking because taking
     * from it is what commits the batch. Nudged right of its old x=134 so the well keeps a
     * furnace-sized gap from the end of the bar rather than touching it.
     */
    public static final int OUTPUT_X = 138, OUTPUT_Y = 35;

    public InfuserScreenHandler(int syncId, Inventory playerInventory, BlockPos pos) {
        this(syncId, playerInventory, resolveInventory(playerInventory, pos),
                new SimpleContainerData(InfuserBlockEntity.PROPERTY_COUNT));
    }

    public InfuserScreenHandler(int syncId, Inventory playerInventory,
                                Container inventory, ContainerData propertyDelegate) {
        super(ModScreenHandlers.INFUSER, syncId);
        checkContainerSize(inventory, InfuserBlockEntity.SLOT_COUNT);
        this.inventory = inventory;
        this.propertyDelegate = propertyDelegate;
        this.world = playerInventory.player.level;
        inventory.startOpen(playerInventory.player);

        // Every hemp slot takes every type; they exist so a batch can mix washed and unwashed, and
        // THC and CBD hemp, not so each kind has a home. The block entity's two retired slots get
        // no Slot at all. 2.1's pair first, so the menu's first two slots are still what they were.
        this.addSlot(new InputSlot(inventory, InfuserBlockEntity.FIRST_HEMP_SLOT, HEMP_X, HEMP_Y));
        this.addSlot(new InputSlot(inventory, InfuserBlockEntity.FIRST_HEMP_SLOT + 1, WASHED_X, WASHED_Y));
        this.addSlot(new InputSlot(inventory, 5, LEFT_X, HEMP_Y));
        this.addSlot(new InputSlot(inventory, 6, LEFT_X, WASHED_Y));
        this.addSlot(new PreviewSlot(inventory, InfuserBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y));

        addPlayerSlots(playerInventory);
        this.addDataSlots(propertyDelegate);
    }

    private static Container resolveInventory(Inventory playerInventory, BlockPos pos) {
        BlockEntity blockEntity = playerInventory.player.level.getBlockEntity(pos);
        return blockEntity instanceof Container found
                ? found
                : new SimpleContainer(InfuserBlockEntity.SLOT_COUNT);
    }

    private void addPlayerSlots(Inventory playerInventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    /** An input slot that defers to the block entity for what it will accept. */
    private static class InputSlot extends Slot {
        /** The container's own index; 1.16.5's slot keeps its copy private. */
        private final int containerSlot;

        InputSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
            this.containerSlot = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.container.canPlaceItem(this.containerSlot, stack);
        }
    }

    /**
     * Take-only, and taking it is what closes the batch out.
     *
     * <p>The real guard lives on {@link InfuserBlockEntity#removeItemNoUpdate}, which catches every route
     * out of the slot including hoppers; this hook stays because it also covers the shift-click path,
     * where {@code quickMoveStack} empties the slot with {@code setItem} rather than {@code removeItem}.
     * Closing a batch out twice is harmless — it just clears already-cleared bookkeeping.
     */
    private static class PreviewSlot extends Slot {
        PreviewSlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public ItemStack onTake(Player player, ItemStack stack) {
            if (this.container instanceof InfuserBlockEntity infuser) {
                infuser.onPreviewTaken();
            }
            return super.onTake(player, stack);
        }
    }

    // ----- synced state, for the screen -----

    /**
     * The tick at which <em>this</em> batch is finished — when it reaches the best grade its washed
     * ratio allows, which is what the spout waits for. Everything drawn on the bar is scaled against
     * this rather than against {@link InfuserBlockEntity#FULL_TIME}.
     *
     * <p><b>The bar measures the job, not the clock.</b> Only an all-washed batch actually runs the
     * full timer, because Perfect is the one grade gated on it; a half-washed batch is done at 67% of
     * it. Scaling to the clock meant the bar simply never filled for most batches, which threw away
     * the most learnable thing a progress bar has to offer — <b>full means done</b>.
     *
     * <p>Falls back to the full clock when there is no batch yet to measure.
     */
    private int finishProgress() {
        int purity = this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_PURITY);
        // Compared against the sentinel, never "< 0": a batch with scorched hemp in it has a
        // genuinely negative purity, and reading that as "no batch" would draw its bar against the
        // full clock -- a finished all-scorched batch would show a third of a bar, for ever.
        if (purity == InfuserBlockEntity.NO_BATCH) {
            return fullTime();
        }
        int needed = Quality.timeNeededFor(Quality.of(100, purity), purity);
        if (needed < 0) {
            return fullTime();
        }
        int span = fullTime() - minTime();
        return minTime() + needed * span / 100;
    }

    /** How far through this batch's job the simmer is, 0..1. Reaches 1 exactly when it is done. */
    public float getProgress() {
        int progress = this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_PROGRESS);
        return Mth.clamp(progress / (float) finishProgress(), 0.0F, 1.0F);
    }

    /**
     * Where along the bar the "you may pull it now" mark sits.
     *
     * <p><b>It moves</b>, because the bar is scaled to the job: the minimum is a third of an
     * all-washed batch's run but half of a half-washed one's. That is fine — the player never needs
     * to memorise where it sits, only to see whether the fill has passed it, which is a comparison
     * and not a memory. And its position now says something real: how much of this particular job is
     * the mandatory part.
     */
    public float getMinimumMark() {
        return Mth.clamp(minTime() / (float) finishProgress(), 0.0F, 1.0F);
    }

    /**
     * Where along the bar this batch would earn its <b>next grade up</b>, as a fraction of a full
     * simmer, or {@code -1} if there is no batch or no further grade within reach.
     *
     * <p>This mark has to exist. Under the old all-or-nothing grading the answer to "when does it get
     * better?" was always "the full timer", so there was nothing to show; with score-based grading it
     * moves with the washed ratio — a spotless batch earns Clean at 73% of the cook while a
     * three-quarters-washed one waits until 87% — and a player has no way to work that out from the
     * inside. The purity dial is synced for exactly this.
     */
    public float getNextGradeMark() {
        int purity = this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_PURITY);
        if (purity == InfuserBlockEntity.NO_BATCH) {
            return -1.0F;
        }
        Quality next = Quality.of(timePercent(), purity).next();
        while (next != null) {
            int needed = Quality.timeNeededFor(next, purity);
            if (needed >= 0) {
                int span = fullTime() - minTime();
                // Scaled against the job, like everything else on the bar — so the *last* upgrade's
                // mark lands exactly on the bar's end, and the fill arriving there is the batch
                // finishing. Intermediate upgrades still fall part-way along.
                return Mth.clamp(
                        (minTime() + needed / 100.0F * span) / finishProgress(),
                        0.0F, 1.0F);
            }
            next = next.next();
        }
        return -1.0F;
    }

    /** The simmer's clocks as this block is running them — synced, not read from the client's config. */
    private int minTime() {
        return this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_MIN_TIME);
    }

    private int fullTime() {
        return Math.max(minTime() + 1, this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_FULL_TIME));
    }

    private int timePercent() {
        int progress = this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_PROGRESS);
        int span = fullTime() - minTime();
        return Mth.clamp((progress - minTime()) * 100 / span, 0, 100);
    }

    public boolean isHeated() {
        return this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_HEATED) != 0;
    }

    public boolean isFilled() {
        return this.propertyDelegate.get(InfuserBlockEntity.PROPERTY_FILLED) != 0;
    }

    // ----- shift-click -----

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return moved;
        }

        ItemStack inSlot = slot.getItem();
        moved = inSlot.copy();

        // Indices into this menu's slot list, not the block entity's inventory: the menu holds the
        // four hemp slots and the preview, in that order, and then the player's.
        int blockSlots = InfuserBlockEntity.HEMP_SLOT_COUNT + 1;
        int playerStart = blockSlots;
        int playerEnd = this.slots.size();

        if (slotIndex < blockSlots) {
            if (!this.moveItemStackTo(inSlot, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (InfuserBlockEntity.isHemp(this.world, inSlot)) {
            // Either type into either hemp slot — insertItem walks the range and takes the first
            // that will have it, which is what makes shift-clicking a mixed batch in work at all.
            if (!this.moveItemStackTo(inSlot, 0, InfuserBlockEntity.HEMP_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            int hotbarStart = playerEnd - 9;
            if (slotIndex < hotbarStart) {
                if (!this.moveItemStackTo(inSlot, hotbarStart, playerEnd, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(inSlot, playerStart, hotbarStart, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (inSlot.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (inSlot.getCount() == moved.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, inSlot);
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.inventory.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.inventory.stopOpen(player);
    }
}
