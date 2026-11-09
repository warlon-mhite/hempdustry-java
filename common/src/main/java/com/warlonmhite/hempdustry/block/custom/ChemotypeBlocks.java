package com.warlonmhite.hempdustry.block.custom;

import com.warlonmhite.hempdustry.strain.Chemotype;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * The blocks that store nine pieces of stamped hemp matter — the Block of Hemp Leaves, the two hash
 * bars and the charas ball — keep the chemotype of what went in as a block-state property, so a CBD
 * bar placed and broken gives CBD hashish back. No block entity: five values on a block is ten or
 * twenty states, and a state survives every piston, structure and world edit a block does.
 *
 * <h2>Old worlds</h2>
 *
 * A saved block with no {@code chemotype} property loads as the default, THC-dominant, which is
 * what every such block 2.1 placed was.
 *
 * <h2>Item to block and back</h2>
 *
 * The block item carries the placed state in vanilla's {@code BlockStateTag}, which vanilla's
 * {@code BlockItem} already reads on placement (1.20.5 made it the {@code minecraft:block_state}
 * component); THC-dominant writes nothing, so it still stacks with every block item 2.1 made.
 * Breaking stamps the drops through {@code hempdustry:set_chemotype} ({@code "from_block": true}).
 */
public final class ChemotypeBlocks {
    private ChemotypeBlocks() {
    }

    public static final EnumProperty<Chemotype> CHEMOTYPE = EnumProperty.create("chemotype", Chemotype.class);

    /** The chemotype a placed block holds, THC-dominant on a block without the property. */
    public static Chemotype of(BlockState state) {
        return state.hasProperty(CHEMOTYPE) ? state.getValue(CHEMOTYPE) : Chemotype.THC_DOMINANT;
    }

    /** Marks a block item with the chemotype its block will be placed with; THC-dominant clears it. */
    public static ItemStack stampBlockItem(ItemStack stack, Chemotype chemotype) {
        if (chemotype == Chemotype.THC_DOMINANT) {
            CompoundTag properties = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
            if (properties != null) {
                properties.remove(CHEMOTYPE.getName());
                if (properties.isEmpty()) {
                    // Clears the stack's whole tag with it when nothing else is in there.
                    stack.removeTagKey(BlockItem.BLOCK_STATE_TAG);
                }
            }
        } else {
            stack.getOrCreateTagElement(BlockItem.BLOCK_STATE_TAG).putString(CHEMOTYPE.getName(), chemotype.getSerializedName());
        }
        return stack;
    }

    /** The chemotype a block item will place with. */
    public static Chemotype ofBlockItem(ItemStack stack) {
        CompoundTag properties = stack.getTagElement(BlockItem.BLOCK_STATE_TAG);
        if (properties == null || !properties.contains(CHEMOTYPE.getName(), Tag.TAG_STRING)) {
            return Chemotype.THC_DOMINANT;
        }
        return CHEMOTYPE.getValue(properties.getString(CHEMOTYPE.getName())).orElse(Chemotype.THC_DOMINANT);
    }
}
