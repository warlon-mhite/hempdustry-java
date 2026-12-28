package com.warlonmhite.hempdustry.compat.emi;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.compat.ViewerRecipes;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

/**
 * The EMI half of the recipe-viewer support. Loaded by EMI and by nothing else -- through the
 * {@code emi} entrypoint in {@code fabric.mod.json} on Fabric, by {@link EmiEntrypoint} on NeoForge --
 * so a player without EMI never touches this class.
 *
 * <p>What is shown, and why each thing is shown that way, is in {@link ViewerRecipes}. This is the
 * adapter.
 */
@EmiEntrypoint
public class HempdustryEmiPlugin implements EmiPlugin {

    private static final EmiRecipeCategory DECARBOXYLATING =
            category(ViewerRecipes.DECARBOXYLATING, ModBlocks.DECARBOXYLATOR);
    private static final EmiRecipeCategory INFUSING =
            category(ViewerRecipes.INFUSING, ModBlocks.INFUSER);
    private static final EmiRecipeCategory CAULDRON =
            category(ViewerRecipes.CAULDRON, Blocks.WATER_CAULDRON);
    private static final EmiRecipeCategory PRESSING =
            category(ViewerRecipes.PRESSING, ModBlocks.HEMP_PRESS);
    private static final EmiRecipeCategory BREAKING =
            category(ViewerRecipes.BREAKING, ModBlocks.HEMP_BRAKE);
    private static final EmiRecipeCategory MIXING =
            category(ViewerRecipes.MIXING, ModBlocks.MORTAR_TROUGH);
    private static final EmiRecipeCategory SIFTING =
            category(ViewerRecipes.SIFTING, ModBlocks.SIFTING_BOX);
    private static final EmiRecipeCategory ICE_O_LATOR =
            category(ViewerRecipes.ICE_O_LATOR, ModBlocks.SIFTING_BOX);
    private static final EmiRecipeCategory WORLD =
            category(ViewerRecipes.WORLD, Items.SHEARS);

    /**
     * A category whose name comes from <b>this mod's</b> lang key rather than EMI's.
     *
     * <p>{@code EmiRecipeCategory.getName()} defaults to {@code emi.category.<namespace>.<path>},
     * which would mean maintaining a second set of titles in eight locales purely so EMI and JEI
     * could say the same words. Overriding it points both viewers at one key.
     */
    private static EmiRecipeCategory category(ResourceLocation id, ItemLike icon) {
        return new EmiRecipeCategory(id, EmiStack.of(icon)) {
            @Override
            public Component getName() {
                return Component.translatable("hempdustry.category." + id.getPath());
            }
        };
    }

    @Override
    public void register(EmiRegistry registry) {
        // What is loaded makes a device a different entry in the item list, and a different recipe
        // output. Without this every packed pipe folds into the empty one -- and so do the ten
        // packing rows below, which differ only by their output's components. Keyed on the smoke
        // contents alone; see ViewerRecipes#smokeKey for why damage and charges are left out.
        for (net.minecraft.world.item.Item smokeable : ViewerRecipes.smokeables()) {
            registry.setDefaultComparison(EmiStack.of(smokeable),
                    Comparison.compareData(stack -> ViewerRecipes.smokeKey(stack.getItemStack())));
        }

        registry.addCategory(DECARBOXYLATING);
        registry.addCategory(INFUSING);
        registry.addCategory(CAULDRON);
        registry.addCategory(BREAKING);
        registry.addCategory(MIXING);
        registry.addCategory(PRESSING);
        registry.addCategory(SIFTING);
        registry.addCategory(ICE_O_LATOR);
        registry.addCategory(WORLD);

        // The block you stand in front of to do the thing. EMI draws these beside the category and
        // lets a player click one to get here from the item.
        registry.addWorkstation(DECARBOXYLATING, EmiStack.of(ModBlocks.DECARBOXYLATOR));
        registry.addWorkstation(INFUSING, EmiStack.of(ModBlocks.INFUSER));
        registry.addWorkstation(CAULDRON, EmiStack.of(Blocks.WATER_CAULDRON));
        registry.addWorkstation(CAULDRON, EmiStack.of(Blocks.CAULDRON));
        registry.addWorkstation(PRESSING, EmiStack.of(ModBlocks.HEMP_PRESS));
        registry.addWorkstation(BREAKING, EmiStack.of(ModBlocks.HEMP_BRAKE));
        registry.addWorkstation(MIXING, EmiStack.of(ModBlocks.MORTAR_TROUGH));
        registry.addWorkstation(SIFTING, EmiStack.of(ModBlocks.SIFTING_BOX));
        registry.addWorkstation(ICE_O_LATOR, EmiStack.of(ModBlocks.SIFTING_BOX));

        for (ViewerRecipes.Entry entry : ViewerRecipes.infusing(registry.getRecipeManager())) {
            registry.addRecipe(new EntryEmiRecipe(INFUSING, entry));
        }
        for (ViewerRecipes.Entry entry : ViewerRecipes.cauldron()) {
            registry.addRecipe(new EntryEmiRecipe(CAULDRON, entry));
        }
        for (ViewerRecipes.Entry entry : ViewerRecipes.pressing(registry.getRecipeManager())) {
            registry.addRecipe(new EntryEmiRecipe(PRESSING, entry));
        }
        for (ViewerRecipes.Entry entry : ViewerRecipes.breaking(registry.getRecipeManager())) {
            registry.addRecipe(new EntryEmiRecipe(BREAKING, entry));
        }
        for (ViewerRecipes.Entry entry : ViewerRecipes.mixing(registry.getRecipeManager())) {
            registry.addRecipe(new EntryEmiRecipe(MIXING, entry));
        }
        // The oven, In the World, the info pages and packing all read the strain registry, which only a joined world has.
        HolderLookup.Provider registries = registries();
        if (registries != null) {
            // The sieve and the wash say what a bud's resin does, which is the world's genetics.
            for (ViewerRecipes.Entry entry : ViewerRecipes.sifting(registry.getRecipeManager(), registries)) {
                registry.addRecipe(new EntryEmiRecipe(SIFTING, entry));
            }
            for (ViewerRecipes.Entry entry : ViewerRecipes.iceOLator(registry.getRecipeManager(), registries)) {
                registry.addRecipe(new EntryEmiRecipe(ICE_O_LATOR, entry));
            }
            // The info pages too: the grow gear's reach is the climate's, which is read from the registry.
            ViewerRecipes.info(registries).forEach((item, text) -> registry.addRecipe(new EmiInfoRecipe(
                    List.of(EmiStack.of(item)), List.of(text),
                    ViewerRecipes.synthetic(ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "info/" + BuiltInRegistries.ITEM.getKey(item).getPath())))));
            // The oven's pages too: a bud's page shows what its strain pays a mid one.
            for (ViewerRecipes.Entry entry : ViewerRecipes.decarboxylating(registry.getRecipeManager(), registries)) {
                registry.addRecipe(new EntryEmiRecipe(DECARBOXYLATING, entry));
            }
            for (ViewerRecipes.Entry entry : ViewerRecipes.world(registries)) {
                registry.addRecipe(new EntryEmiRecipe(WORLD, entry));
            }
        }

        // Packing goes in EMI's own crafting category rather than one of ours, which is what makes
        // "move ingredients into the grid" work on it without a line of transfer code. See
        // ViewerRecipes#packing. Each slot is built from stacks, so the moon rock shows its load and
        // the bong slot every glass.
        if (registries != null) {
            for (ViewerRecipes.Packing packing : ViewerRecipes.packing(registry.getRecipeManager(), registries)) {
                registry.addRecipe(new EmiCraftingRecipe(
                        packing.inputs().stream().map(HempdustryEmiPlugin::ingredient).toList(),
                        EmiStack.of(packing.output()),
                        ViewerRecipes.synthetic(packing.id()),
                        true));
            }
            // The Stash Jar's upgrades the same way, as shaped 3 x 3 rows. See ViewerRecipes#stashJarUpgrades.
            for (ViewerRecipes.Upgrade upgrade : ViewerRecipes.stashJarUpgrades(registry.getRecipeManager(), registries)) {
                registry.addRecipe(new EmiCraftingRecipe(
                        upgrade.inputs().stream().map(HempdustryEmiPlugin::ingredient).toList(),
                        EmiStack.of(upgrade.output()),
                        ViewerRecipes.synthetic(upgrade.id()),
                        false));
            }
        }
    }

    private static EmiIngredient ingredient(List<ItemStack> stacks) {
        return EmiIngredient.of(stacks.stream().map(EmiStack::of).toList());
    }

    /**
     * The loaded registries, for the strains packing has to enumerate.
     *
     * <p>Taken off the client's world rather than a static, because strains are a <b>datapack</b>
     * registry: what exists depends on the server that was joined, and EMI rebuilds its index on
     * every reload. A null world means EMI is registering before a world is joined, in which case
     * there are no strains to enumerate yet and it will run again once there are.
     */
    private static HolderLookup.Provider registries() {
        Minecraft client = Minecraft.getInstance();
        return client.level == null ? null : client.level.registryAccess();
    }
}
