package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.warlonmhite.hempdustry.strain.BudTier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The tier a block of tiered hash holds ({@link BudTier}): a hash bar of nine pieces of one tier, and
 * the Sifting Box's batch while it fills. Kept as block state, like the chemotype
 * ({@link ChemotypeBlocks}), so a bar placed, cut or broken hands its tier back, and a saved block with
 * no such property loads as Dank, which every bar 2.1 made is.
 */
public final class TierBlocks {
    private TierBlocks() {
    }

    public static final EnumProperty<BudTier> TIER = EnumProperty.create("tier", BudTier.class);

    /** The tier a placed block holds, Dank on a block without the property. */
    public static BudTier of(BlockState state) {
        return state.hasProperty(TIER) ? state.getValue(TIER) : BudTier.DANK;
    }

    /** Marks a block item with the tier its block will be placed with; Dank clears it. Its name's colour follows ({@code StampedBlockItem#getRarity}). */
    public static ItemStack stampBlockItem(ItemStack stack, BudTier tier) {
        if (tier == BudTier.DANK) {
            CompoundTag properties = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
            if (properties != null) {
                properties.remove(TIER.getName());
                if (properties.isEmpty()) {
                    // Clears the stack's whole tag with it when nothing else is in there.
                    stack.removeTagKey(BlockItem.BLOCK_STATE_TAG);
                }
            }
        } else {
            stack.getOrCreateTagElement(BlockItem.BLOCK_STATE_TAG).putString(TIER.getName(), tier.getSerializedName());
        }
        return stack;
    }

    /** The tier a block item will place with, Dank when it names none. */
    public static BudTier ofBlockItem(ItemStack stack) {
        CompoundTag properties = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
        if (properties == null || !properties.contains(TIER.getName(), Tag.TAG_STRING)) {
            return BudTier.DANK;
        }
        return TIER.getValue(properties.getString(TIER.getName())).orElse(BudTier.DANK);
    }

    /** Whether {@code stack} is the item of a block that holds a tier. */
    public static boolean holdsTier(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.BlockItem block
                && block.getBlock().defaultBlockState().hasProperty(TIER);
    }
}
