package com.warlonmhite.hempdustry.item.custom;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.Level;
import com.warlonmhite.hempdustry.block.custom.ChemotypeBlocks;
import java.util.List;
import com.warlonmhite.hempdustry.block.custom.HempLeavesBlock;
import com.warlonmhite.hempdustry.block.custom.TierBlocks;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * The item of a block of nine stamped pieces ({@link ChemotypeBlocks}): its chemotype travels as the
 * block state it will be placed with, and its tooltip names it like a {@link StampedItem}'s.
 */
public class StampedBlockItem extends BlockItem {

    public StampedBlockItem(Block block, Properties settings) {
        super(block, settings);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level context, 
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(ChemotypeBlocks.ofBlockItem(stack).tooltipLine());
        if (HempLeavesBlock.markOfBlockItem(stack).marksLeaf()) {
            tooltip.add(PotencyBand.HIGH.tooltipLine());
        }
        if (TierBlocks.holdsTier(stack)) {
            tooltip.add(TierBlocks.ofBlockItem(stack).tooltipLine());
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    /** A bar of tiered hash is named in its tier's colour, as its pieces are ({@link BudTier#rarity}). */
    @Override
    public Rarity getRarity(ItemStack stack) {
        Rarity own = super.getRarity(stack);
        return TierBlocks.holdsTier(stack) ? TierBlocks.ofBlockItem(stack).rarity(own) : own;
    }
}
