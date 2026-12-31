package com.warlonmhite.hempdustry.recipe;

import net.minecraft.tags.Tag;
import com.warlonmhite.hempdustry.block.ModBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import net.minecraft.tags.ItemTags;
import com.google.common.collect.ImmutableList;
import com.github.bsideup.jabel.Desugar;

/**
 * A Stash Jar one size up, with everything inside it: a jar in the middle of the grid and a ring of
 * eight around it, eight gold ingots for a Gilded jar, eight diamonds around a Gilded jar for a Diamond
 * one. A chain, so a plain jar with diamonds makes nothing.
 *
 * <p>Special, because a shaped recipe's result is a fixed stack and the jar must keep its contents: the
 * result takes the jar's whole tag, so a name from the anvil comes along too. The recipe book cannot show a
 * special recipe; JEI and REI each list the two steps in their crafting pages ({@code ViewerRecipes}).
 */
public class StashJarUpgradeRecipe extends CustomRecipe {
    public static final Tag.Named<Item> GOLD_INGOTS = ItemTags.bind(new ResourceLocation("c", "ingots/gold").toString());
    public static final Tag.Named<Item> DIAMONDS = ItemTags.bind(new ResourceLocation("c", "gems/diamond").toString());

    /** One step up: {@code from} in the middle, eight of {@code ring} around it, {@code to} out. */
    @Desugar
    public record Step(Item from, Tag.Named<Item> ring, Item to) {
    }

    /** The two steps, smallest jar first. */
    public static List<Step> steps() {
        return ImmutableList.of(
                new Step(ModBlocks.STASH_JAR.asItem(), GOLD_INGOTS, ModBlocks.GILDED_STASH_JAR.asItem()),
                new Step(ModBlocks.GILDED_STASH_JAR.asItem(), DIAMONDS, ModBlocks.DIAMOND_STASH_JAR.asItem()));
    }

    private static final int MIDDLE = 4;

    public StashJarUpgradeRecipe(ResourceLocation id) {
        super(id);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer input) {
        Step step = find(input);
        if (step == null) {
            return ItemStack.EMPTY;
        }
        ItemStack jar = input.getItem(MIDDLE);
        ItemStack result = new ItemStack(step.to());
        result.setTag(jar.getTag() == null ? null : jar.getTag().copy());
        return result;
    }

    private static @Nullable Step find(CraftingContainer input) {
        // The whole of a 3 × 3 grid, so a crafting table's and never the inventory's 2 × 2.
        if (input.getWidth() != 3 || input.getHeight() != 3) {
            return null;
        }
        ItemStack jar = input.getItem(MIDDLE);
        for (Step step : steps()) {
            if (jar.getItem() != step.from()) {
                continue;
            }
            for (int i = 0; i < 9; i++) {
                if (i != MIDDLE && !input.getItem(i).getItem().is(step.ring())) {
                    return null;
                }
            }
            return step;
        }
        return null;
    }

    /** A ring of eight around the jar: the whole 3 × 3 grid. */
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.STASH_JAR_UPGRADE;
    }
}
