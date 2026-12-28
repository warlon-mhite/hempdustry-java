package com.warlonmhite.hempdustry.compat.rei;

import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCustomShapedDisplay;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.compat.ViewerRecipes;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import me.shedaniel.rei.api.common.entry.comparison.EntryComparator;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.plugin.client.BuiltinClientPlugin;
import me.shedaniel.rei.plugin.common.displays.crafting.DefaultCustomShapelessDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The REI half of the recipe-viewer support. Loaded by REI through the {@code rei_client}
 * entrypoint in {@code fabric.mod.json} and by nothing else, so a player without REI never touches
 * this class.
 *
 * <p>What is shown, and why each thing is shown that way, is in {@link ViewerRecipes}. This is the
 * adapter.
 */
public class HempdustryReiPlugin implements REIClientPlugin {

    private static final CategoryIdentifier<EntryReiDisplay> DECARBOXYLATING =
            CategoryIdentifier.of(ViewerRecipes.DECARBOXYLATING);
    private static final CategoryIdentifier<EntryReiDisplay> INFUSING =
            CategoryIdentifier.of(ViewerRecipes.INFUSING);
    private static final CategoryIdentifier<EntryReiDisplay> CAULDRON =
            CategoryIdentifier.of(ViewerRecipes.CAULDRON);
    private static final CategoryIdentifier<EntryReiDisplay> PRESSING =
            CategoryIdentifier.of(ViewerRecipes.PRESSING);
    private static final CategoryIdentifier<EntryReiDisplay> BREAKING =
            CategoryIdentifier.of(ViewerRecipes.BREAKING);
    private static final CategoryIdentifier<EntryReiDisplay> MIXING =
            CategoryIdentifier.of(ViewerRecipes.MIXING);
    private static final CategoryIdentifier<EntryReiDisplay> SIFTING =
            CategoryIdentifier.of(ViewerRecipes.SIFTING);
    private static final CategoryIdentifier<EntryReiDisplay> ICE_O_LATOR =
            CategoryIdentifier.of(ViewerRecipes.ICE_O_LATOR);
    private static final CategoryIdentifier<EntryReiDisplay> WORLD =
            CategoryIdentifier.of(ViewerRecipes.WORLD);

    /** Kept so each can be handed its rows and measure its page off all of them. */
    private final Map<CategoryIdentifier<EntryReiDisplay>, EntryReiCategory> categories = new HashMap<>();

    /**
     * Tells REI that what is loaded makes a smokeable a different item.
     *
     * <p>Without this every packed pipe, bong and spliff collapses into one entry in the item list,
     * and so do the packing rows below, which differ only by their output's components. Keyed on
     * the smoke contents alone; see {@link ViewerRecipes#smokeKey} for why damage and charges are
     * deliberately left out — {@code registerComponents} would have been one line, and would have
     * split the item list into an entry per durability point.
     *
     * <p><b>This is a client plugin doing a common plugin's job, and REI allows it here.</b> The
     * comparator registry belongs to REI's <i>common</i> plugin manager, which is fed by
     * {@code REIPlugin.class.isAssignableFrom(provider.getPluginProviderClass())} — true for a
     * client plugin — so a class registered under {@code rei_client} lands in both managers. REI
     * moved this method onto {@code REICommonPlugin} later; on the 1.21.11 branch it is therefore a
     * second class behind a {@code rei_common} entrypoint.
     */
    @Override
    public void registerItemComparators(ItemComparatorRegistry registry) {
        for (Item smokeable : ViewerRecipes.smokeables()) {
            registry.register((context, stack) -> ViewerRecipes.smokeKey(stack).hashCode(), smokeable);
        }
        // A CBD leaf, a balanced hash, a high-potency leaf: each its own entry, as in JEI, so a stamped
        // recipe output (a Beldía bud's scorched hemp is balanced) shows what it really makes. Exact
        // comparisons only: a recipe takes the item whatever its stamp, and REI matches recipes fuzzily,
        // so a CBD leaf still finds the recipes a plain one does. A plain stack hashes as before.
        EntryComparator<ItemStack> stamp = (context, stack) -> ViewerRecipes.stampKey(stack).hashCode();
        for (Item stamped : ViewerRecipes.stamped()) {
            registry.register(stamp.onlyExact(), stamped);
        }
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        // The note-line counts stand in for the measured ones off the render thread, where text cannot be measured.
        add(registry, DECARBOXYLATING, ModBlocks.DECARBOXYLATOR, ViewerRecipes.noteLines(ViewerRecipes.DECARBOXYLATING));
        add(registry, INFUSING, ModBlocks.INFUSER, ViewerRecipes.noteLines(ViewerRecipes.INFUSING));
        add(registry, CAULDRON, Blocks.WATER_CAULDRON, ViewerRecipes.noteLines(ViewerRecipes.CAULDRON));
        add(registry, PRESSING, ModBlocks.HEMP_PRESS, ViewerRecipes.noteLines(ViewerRecipes.PRESSING));
        add(registry, BREAKING, ModBlocks.HEMP_BRAKE, ViewerRecipes.noteLines(ViewerRecipes.BREAKING));
        add(registry, MIXING, ModBlocks.MORTAR_TROUGH, ViewerRecipes.noteLines(ViewerRecipes.MIXING));
        add(registry, SIFTING, ModBlocks.SIFTING_BOX, ViewerRecipes.noteLines(ViewerRecipes.SIFTING));
        add(registry, ICE_O_LATOR, ModBlocks.SIFTING_BOX, ViewerRecipes.noteLines(ViewerRecipes.ICE_O_LATOR));
        add(registry, WORLD, Items.SHEARS, ViewerRecipes.noteLines(ViewerRecipes.WORLD));

        // The block you stand in front of to do the thing. REI draws these beside the category and
        // lets a player click one to get here from the item.
        registry.addWorkstations(DECARBOXYLATING, EntryStacks.of(ModBlocks.DECARBOXYLATOR));
        registry.addWorkstations(INFUSING, EntryStacks.of(ModBlocks.INFUSER));
        registry.addWorkstations(CAULDRON, EntryStacks.of(Blocks.WATER_CAULDRON),
                EntryStacks.of(Blocks.CAULDRON));
        registry.addWorkstations(PRESSING, EntryStacks.of(ModBlocks.HEMP_PRESS));
        registry.addWorkstations(BREAKING, EntryStacks.of(ModBlocks.HEMP_BRAKE));
        registry.addWorkstations(MIXING, EntryStacks.of(ModBlocks.MORTAR_TROUGH));
        registry.addWorkstations(SIFTING, EntryStacks.of(ModBlocks.SIFTING_BOX));
        registry.addWorkstations(ICE_O_LATOR, EntryStacks.of(ModBlocks.SIFTING_BOX));
    }

    private void add(CategoryRegistry registry, CategoryIdentifier<EntryReiDisplay> id,
                     ItemLike icon, int noteLines) {
        EntryReiCategory category = new EntryReiCategory(id.getIdentifier(), icon, noteLines);
        categories.put(id, category);
        registry.add(category);
    }

    /** Hands a category its rows, so it can size every page to the widest, and registers them. */
    private void add(DisplayRegistry registry, CategoryIdentifier<EntryReiDisplay> id,
                     List<ViewerRecipes.Entry> entries) {
        categories.get(id).fitted(entries);
        for (ViewerRecipes.Entry entry : entries) {
            registry.add(new EntryReiDisplay(id, entry));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            // REI is building its index before a world is joined. Both machine categories read the
            // recipe manager and packing reads the strain registry, and neither exists yet; REI
            // rebuilds on world join, which is when this becomes answerable.
            return;
        }

        add(registry, DECARBOXYLATING, ViewerRecipes.decarboxylating(registry.getRecipeManager(), client.level.registryAccess()));
        add(registry, INFUSING, ViewerRecipes.infusing(registry.getRecipeManager()));
        add(registry, CAULDRON, ViewerRecipes.cauldron());
        add(registry, PRESSING, ViewerRecipes.pressing(registry.getRecipeManager()));
        add(registry, BREAKING, ViewerRecipes.breaking(registry.getRecipeManager()));
        add(registry, MIXING, ViewerRecipes.mixing(registry.getRecipeManager()));
        add(registry, SIFTING, ViewerRecipes.sifting(registry.getRecipeManager(), client.level.registryAccess()));
        add(registry, ICE_O_LATOR, ViewerRecipes.iceOLator(registry.getRecipeManager(), client.level.registryAccess()));
        add(registry, WORLD, ViewerRecipes.world(client.level.registryAccess()));
        ViewerRecipes.info(client.level.registryAccess()).forEach((item, text) -> BuiltinClientPlugin.getInstance()
                .registerInformation(EntryStacks.of(item), item.getDescription(), lines -> {
                    lines.add(text);
                    return lines;
                }));

        // Packing goes into REI's own crafting category rather than one of ours, which is what
        // makes REI's built-in "move ingredients into the grid" work on it without a transfer
        // handler of our own. See ViewerRecipes#packing. Each slot is built from stacks, so the
        // moon rock shows its load and the bong slot every glass.
        for (ViewerRecipes.Packing packing : ViewerRecipes.packing(registry.getRecipeManager(), client.level.registryAccess())) {
            registry.add(DefaultCustomShapelessDisplay.simple(
                    packing.inputs().stream().map(EntryIngredients::ofItemStacks).toList(),
                    List.of(EntryIngredients.of(packing.output())),
                    Optional.empty()));
        }
        // The Stash Jar's upgrades into the same category, as shaped 3 x 3 rows (ViewerRecipes#stashJarUpgrades).
        for (ViewerRecipes.Upgrade upgrade : ViewerRecipes.stashJarUpgrades(registry.getRecipeManager(), client.level.registryAccess())) {
            registry.add(DefaultCustomShapedDisplay.simple(
                    upgrade.inputs().stream().map(EntryIngredients::ofItemStacks).toList(),
                    List.of(EntryIngredients.of(upgrade.output())),
                    3, 3, Optional.empty()));
        }
    }
}
