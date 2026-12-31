package com.warlonmhite.hempdustry.compat.jei;

import net.minecraft.world.item.crafting.ShapedRecipe;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.compat.ViewerRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaRecipeCategoryUid;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayList;
import java.util.List;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * The JEI half of the recipe-viewer support.
 *
 * <p>Forge finds it by {@link JeiPlugin}, and only when JEI is installed, so a player without JEI
 * never touches this class. It lives in the Forge project because JEI for 1.16.5 is a Forge jar
 * only, with no build against plain Minecraft for common code to compile with.
 *
 * <p>What is shown, and why each thing is shown that way, is in {@link ViewerRecipes}. This is the
 * adapter.
 */
@JeiPlugin
public class HempdustryJeiPlugin implements IModPlugin {

    private EntryJeiCategory decarboxylating;
    private EntryJeiCategory infusing;
    private EntryJeiCategory cauldron;
    private EntryJeiCategory pressing;
    private EntryJeiCategory sifting;
    private EntryJeiCategory iceOLator;
    private EntryJeiCategory world;

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Hempdustry.MOD_ID, "jei");
    }

    /**
     * Tells JEI that what is loaded makes a smokeable a different item.
     *
     * <p>JEI reports the need for this itself on startup — <i>"5 duplicate items were found in
     * 'Hempdustry' creative tab's: displayItems … may indicate that these types of item need a
     * subtype interpreter"</i> — and without it every packed pipe, bong and spliff collapses into
     * one entry in the item list. It would also break the packing recipes below, which differ only
     * by their output's components.
     */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        for (net.minecraft.world.item.Item smokeable : ViewerRecipes.smokeables()) {
            registration.registerSubtypeInterpreter(smokeable,
                    (IIngredientSubtypeInterpreter<ItemStack>) (stack, context) -> ViewerRecipes.smokeKey(stack));
        }
        // A CBD leaf, a balanced hash, a high-potency leaf: each its own entry in the item list, so a
        // stamped recipe output (a Beldía bud's scorched hemp is balanced) shows what it really makes.
        // Not when JEI matches a recipe: every recipe takes the item whatever its stamp, and a CBD
        // leaf must still find the recipes a plain one does.
        for (net.minecraft.world.item.Item stamped : ViewerRecipes.stamped()) {
            registration.registerSubtypeInterpreter(stamped,
                    (ItemStack stack, UidContext context) -> context == UidContext.Recipe ? "" : ViewerRecipes.stampKey(stack));
        }
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        // The note-line counts are fixed per category rather than measured, because JEI asks for a
        // category's height once and uses it for every page in it.
        decarboxylating = new EntryJeiCategory(gui, ViewerRecipes.DECARBOXYLATING,
                new ItemStack(ModBlocks.DECARBOXYLATOR), ViewerRecipes.noteLines(ViewerRecipes.DECARBOXYLATING));
        infusing = new EntryJeiCategory(gui, ViewerRecipes.INFUSING,
                new ItemStack(ModBlocks.INFUSER), ViewerRecipes.noteLines(ViewerRecipes.INFUSING));
        cauldron = new EntryJeiCategory(gui, ViewerRecipes.CAULDRON,
                new ItemStack(Blocks.CAULDRON), ViewerRecipes.noteLines(ViewerRecipes.CAULDRON));
        pressing = new EntryJeiCategory(gui, ViewerRecipes.PRESSING,
                new ItemStack(ModBlocks.HEMP_PRESS), ViewerRecipes.noteLines(ViewerRecipes.PRESSING));
        // Both of the Sifting Box's modes, catalysed by the same block. Two categories rather than
        // one because the water changes what comes out, and one page could not say that.
        sifting = new EntryJeiCategory(gui, ViewerRecipes.SIFTING,
                new ItemStack(ModBlocks.SIFTING_BOX), ViewerRecipes.noteLines(ViewerRecipes.SIFTING));
        iceOLator = new EntryJeiCategory(gui, ViewerRecipes.ICE_O_LATOR,
                new ItemStack(ModBlocks.SIFTING_BOX), ViewerRecipes.noteLines(ViewerRecipes.ICE_O_LATOR));
        world = new EntryJeiCategory(gui, ViewerRecipes.WORLD, new ItemStack(Items.SHEARS),
                ViewerRecipes.noteLines(ViewerRecipes.WORLD));
        registration.addRecipeCategories(decarboxylating, infusing, cauldron, pressing, sifting, iceOLator, world);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            // JEI is building its index before a world is joined. Both machine categories read the
            // recipe manager and packing reads the strain registry, and neither exists yet; JEI
            // rebuilds on world join, which is when this becomes answerable.
            return;
        }
        net.minecraft.world.item.crafting.RecipeManager recipes = client.level.getRecipeManager();

        registration.addRecipes(decarboxylating.fitted(ViewerRecipes.decarboxylating(recipes, DataRegistries.of(client.level))), decarboxylating.getUid());
        registration.addRecipes(infusing.fitted(ViewerRecipes.infusing(recipes)), infusing.getUid());
        registration.addRecipes(cauldron.fitted(ViewerRecipes.cauldron()), cauldron.getUid());
        registration.addRecipes(pressing.fitted(ViewerRecipes.pressing(recipes)), pressing.getUid());
        registration.addRecipes(sifting.fitted(ViewerRecipes.sifting(recipes, DataRegistries.of(client.level))), sifting.getUid());
        registration.addRecipes(iceOLator.fitted(ViewerRecipes.iceOLator(recipes, DataRegistries.of(client.level))), iceOLator.getUid());
        registration.addRecipes(world.fitted(ViewerRecipes.world(DataRegistries.of(client.level))), world.getUid());
        ViewerRecipes.info(DataRegistries.of(client.level)).forEach((item, text) ->
                registration.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM, text));

        // Packing goes into JEI's own crafting category rather than one of ours, which is what makes
        // JEI's built-in "move ingredients into the grid" work on it without a transfer handler of
        // our own. See ViewerRecipes#packing.
        registration.addRecipes(packingAsCrafting(recipes, DataRegistries.of(client.level)), VanillaRecipeCategoryUid.CRAFTING);
        // The Stash Jar's upgrades the same way, as shaped 3 x 3 rows. See ViewerRecipes#stashJarUpgrades.
        registration.addRecipes(upgradesAsCrafting(recipes, DataRegistries.of(client.level)), VanillaRecipeCategoryUid.CRAFTING);
    }

    /**
     * Each packing permutation as a plain shapeless recipe.
     *
     * <p>These are display-only objects and are deliberately <b>not</b> registered with the game:
     * the real {@code hempdustry:packing} special recipe is what actually crafts, and it already
     * matches exactly these ingredients. Building a {@link ShapelessRecipe} here is a way of
     * describing that match in the one shape JEI's crafting category and its transfer handler both
     * understand.
     */
    private static List<CraftingRecipe> packingAsCrafting(RecipeManager recipes, HolderLookup.Provider registries) {
        List<CraftingRecipe> out = new ArrayList<>();
        for (ViewerRecipes.Packing packing : ViewerRecipes.packing(recipes, registries)) {
            // Each slot is an Ingredient over the slot's own stacks. On 1.16.5 an Ingredient keeps
            // the stacks it was built from and draws them as they are, components and all, while
            // matching on the item alone -- so the moon rock slot shows the loaded rock and the bong
            // slot cycles every glass, and the recipe still takes whatever rock or glass is put in.
            NonNullList<Ingredient> ingredients = NonNullList.withSize(packing.inputs().size(), Ingredient.EMPTY);
            for (int i = 0; i < packing.inputs().size(); i++) {
                ingredients.set(i, Ingredient.of(packing.inputs().get(i).stream()));
            }
            out.add(new ShapelessRecipe(packing.id(), "", packing.output(), ingredients));
        }
        return out;
    }

    /**
     * Each Stash Jar upgrade as a plain shaped recipe, display-only like the packing rows: the real
     * {@code hempdustry:stash_jar_upgrade} special recipe is what crafts. The display carries the
     * stacks, so the jar in the middle and the result both show the stash that comes along.
     */
    private static List<CraftingRecipe> upgradesAsCrafting(RecipeManager recipes, HolderLookup.Provider registries) {
        List<CraftingRecipe> out = new ArrayList<>();
        for (ViewerRecipes.Upgrade upgrade : ViewerRecipes.stashJarUpgrades(recipes, registries)) {
            // As the packing rows: an Ingredient over the slot's own stacks shows them as they are.
            NonNullList<Ingredient> ingredients = NonNullList.withSize(upgrade.inputs().size(), Ingredient.EMPTY);
            for (int i = 0; i < upgrade.inputs().size(); i++) {
                ingredients.set(i, Ingredient.of(upgrade.inputs().get(i).stream()));
            }
            out.add(new ShapedRecipe(upgrade.id(), "", 3, 3, ingredients, upgrade.output()));
        }
        return out;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        // The block you stand in front of. JEI shows these beside the category and lets a player
        // click one to get to its recipes from the item itself.
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.DECARBOXYLATOR), decarboxylating.getUid());
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.INFUSER), infusing.getUid());
        registration.addRecipeCatalyst(new ItemStack(Blocks.CAULDRON), cauldron.getUid());
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.HEMP_PRESS), pressing.getUid());
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SIFTING_BOX), sifting.getUid());
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.SIFTING_BOX), iceOLator.getUid());
    }
}
