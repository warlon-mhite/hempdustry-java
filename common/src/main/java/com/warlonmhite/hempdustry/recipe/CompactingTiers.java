package com.warlonmhite.hempdustry.recipe;

import com.warlonmhite.hempdustry.component.StackRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;

/**
 * What a compacting drawer hands back for a block packed from stamped matter.
 *
 * <p>Such a drawer converts between a block and its pieces without crafting: it finds the pieces once, when the
 * block is first put in, by reading the block's recipe, and a recipe names a plain item. Nine Blocks of Hemp Leaves
 * from CBD leaves came back out as 81 plain leaves, which are THC, and a Charas Ball did the same. Here the piece is
 * stamped with what the block carries, as our own unpacking crafts do ({@link Stamping#carry}), so the drawer
 * trades CBD blocks for CBD leaves both ways. The way up needs nothing: a drawer assembles the packing recipe
 * with the very pieces it was given.
 */
public final class CompactingTiers {

    private static final AbstractContainerMenu NO_MENU = new AbstractContainerMenu(null, -1) {
        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    };

    private CompactingTiers() {
    }

    /** {@code piece}, the plain item {@code block} is packed from, carrying what {@code block} carries. */
    public static ItemStack pieceOf(ItemStack block, ItemStack piece) {
        if (piece.isEmpty() || !block.hasTag()) {
            return piece;
        }
        TransientCraftingContainer grid = new TransientCraftingContainer(NO_MENU, 1, 1);
        grid.setItem(0, block.copyWithCount(1));
        return Stamping.carry(grid, piece.copy(), StackRegistries.current());
    }
}
