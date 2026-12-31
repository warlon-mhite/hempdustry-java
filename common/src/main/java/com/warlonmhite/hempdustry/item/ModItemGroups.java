package com.warlonmhite.hempdustry.item;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.component.StackRegistries;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.network.chat.TranslatableComponent;

/**
 * The mod's single creative tab.
 *
 * <h2>How the order is decided</h2>
 *
 * <b>Mojang's rules govern what happens inside a section; the mod decides the section order</b>,
 * because vanilla would scatter this content across seven tabs and we have one. The rules, all read
 * out of {@code CreativeModeTabs} rather than remembered:
 *
 * <ul>
 *   <li><b>Group by kind, not by variant.</b> Vanilla's Natural tab runs every seed together —
 *       wheat, cocoa, pumpkin, melon, beetroot, torchflower, pitcher — rather than grouping each
 *       plant's parts. So the tab lists every strain's seeds, then every strain's buds, then every
 *       strain's flowers.</li>
 *   <li><b>Fixed shape order within a family.</b> Wood is planks, stairs, slab, fence, fence gate,
 *       door, trapdoor, pressure plate, button. Stone-like is block, stairs, slab, wall.</li>
 *   <li><b>Raw before refined</b> — raw ore, nugget, ingot; beef then cooked beef.</li>
 *   <li><b>Finished before its powder.</b> Colored Blocks lists concrete <em>before</em> concrete
 *       powder, which is the opposite of the order you use them in.</li>
 *   <li><b>Drinks last.</b> Food & Drinks ends with the milk bucket and the honey bottle.</li>
 *   <li><b>Colour runs use vanilla's dye order</b> (white, light gray, gray, black, brown, red,
 *       orange, yellow, lime, green, cyan, light blue, blue, purple, magenta, pink) — the shape any
 *       future hempcrete colours or coloured bongs should take.</li>
 * </ul>
 *
 * <p>Section order is the compromise, and it runs <b>by play</b>: the plant, the machines, what they
 * turn it into, then what is made of that, then the building sets last — the same content that would
 * move to a second tab if one is ever needed. Vanilla's own tab order (building blocks first) would
 * open a hemp mod with planks, which is exactly backwards for a mod whose subject is the plant.
 *
 * <h2>Future-proofing</h2>
 *
 * Every section is a <b>container for a kind of thing</b>, not a fixed list, so planned content lands
 * in an obvious place without a reshuffle:
 *
 * <ul>
 *   <li><b>A third strain</b> costs no code here at all — the plant runs and the smokeables are both
 *       driven off the strain registry.</li>
 *   <li><b>New work blocks</b> (press, drying rack, mixer, extractor, grow light) append to the
 *       machine run.</li>
 *   <li><b>New transformed hemp</b> (hashish, oil, rosin) appends to the processed run, which is
 *       deliberately the <em>strain-agnostic</em> section — that is what those items will be.</li>
 *   <li><b>New smoking gear</b> appends to the smoking run, empty form then one per strain.</li>
 *   <li><b>Hempcrete colours</b> extend the hempcrete run as a dye-ordered colour block.</li>
 * </ul>
 *
 * <p><b>Row alignment is deliberately not chased.</b> The grid is nine wide and entries flow
 * continuously — vanilla pads nothing either, and there is no filler slot to pad with. Tuning a
 * section to land on a row boundary would only survive until the next item was added, which is the
 * opposite of the goal.
 */
public class ModItemGroups {
    /**
     * The mod's one tab. On 1.16.5 a tab is a class that fills one list, and the search tab asks every
     * item for its own stacks, so the newer lines' single {@code displayItems} becomes {@link #fill},
     * run once for the tab ({@link TabVisibility#PARENT_TAB_ONLY} entries and both-tab ones) and once
     * for the search ({@link #searchStacks}, which {@code CreativeSearchMixin} hands each of our items).
     */
    public static final CreativeModeTab HEMPDUSTRY_ITEMS_GROUP = Services.REGISTRATION.creativeTab("hempdustry",
            // The leaf, not a strain's buds: it is the plant's iconic silhouette, it is the one
            // strain-agnostic part, and it stays right when a third strain lands.
            new TranslatableComponent("itemgroup.hempdustry"),
            () -> new ItemStack(ModItems.HEMP_LEAF),
            list -> fill(false, list::add));

    /** Which list an entry goes in, as the newer lines' {@code CreativeModeTab.TabVisibility}. */
    public enum TabVisibility {
        PARENT_AND_SEARCH_TABS,
        PARENT_TAB_ONLY,
        SEARCH_TAB_ONLY
    }

    /** One side's entries: the tab's when {@code search} is false, the search's otherwise. */
    private static final class Output {
        private final boolean search;
        private final Consumer<ItemStack> out;

        Output(boolean search, Consumer<ItemStack> out) {
            this.search = search;
            this.out = out;
        }

        void accept(ItemLike item) {
            accept(new ItemStack(item));
        }

        void accept(ItemStack stack) {
            accept(stack, TabVisibility.PARENT_AND_SEARCH_TABS);
        }

        void accept(ItemStack stack, TabVisibility visibility) {
            if (stack.isEmpty()) {
                throw new IllegalStateException("The creative tab refuses an empty stack");
            }
            if (visibility == TabVisibility.PARENT_AND_SEARCH_TABS
                    || (visibility == TabVisibility.SEARCH_TAB_ONLY) == search) {
                out.accept(stack);
            }
        }
    }

    private static final long SEARCH_CACHE_NANOS = 5_000_000_000L;
    private static volatile Map<Item, List<ItemStack>> searchCache = Collections.emptyMap();
    private static volatile long searchCachedAt;

    /**
     * What the search tab lists for one of our items: its search entries, in the tab's order. The
     * search tab asks item by item, all at once, so the whole list is built once and kept a moment.
     */
    public static List<ItemStack> searchStacks(Item item) {
        long now = System.nanoTime();
        Map<Item, List<ItemStack>> cache = searchCache;
        if (now - searchCachedAt > SEARCH_CACHE_NANOS) {
            Map<Item, List<ItemStack>> built = new LinkedHashMap<>();
            fill(true, stack -> built.computeIfAbsent(stack.getItem(), key -> new ArrayList<>()).add(stack));
            searchCache = cache = built;
            searchCachedAt = now;
        }
        return cache.getOrDefault(item, Collections.emptyList());
    }

    /** Forgets the kept search list: the strains it was built with have changed. */
    public static void clearSearchCache() {
        searchCachedAt = System.nanoTime() - SEARCH_CACHE_NANOS - 1;
    }

    /** Every entry of one side, in order. Stacks carry strains of the side's lookup (StackRegistries). */
    private static void fill(boolean search, Consumer<ItemStack> out) {
        Output entries = new Output(search, out);
        HolderLookup.Provider holders = withStrains();
        StackRegistries.with(holders, () -> {
                        // --- The plant -------------------------------------------------
                        // One run per kind, in the strain registry's own stable order, so a strain
                        // added or edited by a datapack slots into all three runs without touching
                        // this file. The tab reads the lookup it is given for that, exactly as
                        // vanilla's Food & Drinks reads the potion registry.
                        List<Holder.Reference<Strain>> strains = Strain.all(holders);
                        // Only a strain that grew on a plant has seeds and a flower — hashish has
                        // neither, and its buds go in the processed run below with the rest of the
                        // strain-agnostic material. See Strain.
                        //
                        // A datapack strain may name another strain's items, and the tab throws on
                        // a second identical stack, so each item goes in once, where it first comes.
                        Set<Item> plant = new HashSet<>();
                        Consumer<ItemLike> addOnce = item -> {
                            if (plant.add(item.asItem())) {
                                entries.accept(item);
                            }
                        };
                        strains.forEach(strain -> strain.value().seedItem().ifPresent(addOnce));
                        // Industrial Hemp is no strain (nothing to smoke), so it is listed by hand.
                        addOnce.accept(ModItems.INDUSTRIAL_HEMP_SEEDS);
                        strains.forEach(strain -> {
                            if (strain.value().wildFlower().isPresent()) {
                                addOnce.accept(strain.value().buds());
                            }
                        });
                        // The bud gone wrong, at the end of the buds it can come from. Not a plant
                        // strain, so the run above never adds it.
                        entries.accept(ModItems.SCHWAG);
                        // Beldía's and Warped Kush's wild flower is each its own crop, and a crop
                        // block's item IS its seeds -- already in the run above, which addOnce
                        // remembers. A flower with no item at all is skipped: the tab refuses an
                        // empty stack.
                        strains.forEach(strain -> strain.value().wildFlower().map(Block::asItem)
                                .filter(item -> item != Items.AIR)
                                .ifPresent(addOnce));
                        // Ditchweed is no strain's flower, for the same reason its crop is no strain:
                        // there is nothing on it to smoke. Listed by hand, like its seeds above.
                        addOnce.accept(ModBlocks.DITCHWEED);
                        entries.accept(ModItems.HEMP_STEM);
                        entries.accept(ModItems.RETTED_HEMP_STEM);
                        entries.accept(ModItems.HEMP_LEAF);
                        // The two storage blocks, where vanilla keeps the hay bale: Natural, with
                        // the plant, not with the building sets.
                        entries.accept(ModBlocks.HEMP_BALE);
                        entries.accept(ModBlocks.HEMP_LEAVES);

                        // --- Work blocks -----------------------------------------------
                        // In unlock order. The press, drying rack, mixer and extractor go here.
                        entries.accept(ModBlocks.DECARBOXYLATOR);
                        entries.accept(ModBlocks.INFUSER);
                        entries.accept(ModBlocks.SIFTING_BOX);
                        entries.accept(ModBlocks.HEMP_PRESS);
                        entries.accept(ModBlocks.GROW_POT);
                        entries.accept(ModBlocks.GROW_LAMP);
                        entries.accept(ModBlocks.HYDRO_TRAY);
                        entries.accept(ModBlocks.GROW_FAN);
                        entries.accept(ModBlocks.DEHUMIDIFIER);
                        entries.accept(ModBlocks.HYGROMETER);
                        entries.accept(ModBlocks.UVC_LAMP);

                        // --- Processed hemp, raw to refined ----------------------------
                        // Strain-agnostic by construction: decarboxylation is where strain
                        // identity ends. Hashish, oil and rosin belong in this run.
                        entries.accept(ModItems.DECARBOXYLATED_HEMP);
                        entries.accept(ModItems.WASHED_DECARBOXYLATED_HEMP);
                        // Beside the oven's two, because it is the Infuser's third input -- the
                        // furnace's cruder answer to the same heat, and what a vaporizer hands back.
                        entries.accept(ModItems.SCORCHED_HEMP);
                        // The two loose intermediates sit before the pressed forms they become,
                        // which is the order the chain runs in.
                        entries.accept(ModItems.KIEF);
                        entries.accept(ModItems.FILTERED_KIEF);
                        entries.accept(ModItems.BUBBLE_HASH);
                        // The bar first, then the piece it cuts into: the order a player meets them.
                        // Charas last of the family -- it is the one you can have before you own the
                        // block, but it is also the rarest, and the run reads bar -> piece -> pinch.
                        entries.accept(ModBlocks.HASHISH_BAR);
                        entries.accept(ModItems.HASHISH);
                        entries.accept(ModBlocks.CHARAS_BALL);
                        entries.accept(ModItems.CHARAS);
                        // Bar then piece again, so the run reads as two matching pairs with the
                        // one unpressed material between them.
                        entries.accept(ModBlocks.FILTERED_HASHISH_BAR);
                        entries.accept(ModItems.FILTERED_HASHISH);
                        entries.accept(ModItems.ROSIN);
                        // One per plant strain, each already loaded the way its recipe loads it --
                        // a moon rock with no smoke_contents is an inert nug and would be a lie in
                        // the tab, so the bare item is deliberately not listed. The grid shows the
                        // hashish coat; search lists every coat, as it does every dose.
                        ModItems.showcaseMoonRocks(holders)
                                .forEach(stack -> entries.accept(stack, TabVisibility.PARENT_TAB_ONLY));
                        ModItems.moonRocks(holders)
                                .forEach(stack -> entries.accept(stack, TabVisibility.SEARCH_TAB_ONLY));
                        entries.accept(ModItems.showcaseCannabutter(), TabVisibility.PARENT_TAB_ONLY);

                        // --- Fibre and building materials ------------------------------
                        entries.accept(ModItems.HEMP_FIBER);
                        entries.accept(ModItems.HEMP_CANVAS);
                        entries.accept(ModItems.HEMPCRETE);
                        entries.accept(ModItems.HEMP_BRICK);

                        // --- Food: the ingredient, then what is made of it --------------
                        // No THC in this run, which is why it sits before the edibles.
                        // Stew before drink, drink last — vanilla's Food & Drinks ordering.
                        entries.accept(ModItems.HEMP_FLOUR);
                        entries.accept(ModItems.TOASTED_HEMP_SEEDS);
                        entries.accept(ModItems.HEMP_FLAPJACK);
                        entries.accept(ModItems.SIEMIENIOTKA);
                        entries.accept(ModItems.HEMP_MILK_BUCKET);

                        // --- Edibles ---------------------------------------------------
                        // Baked run (vanilla's bread, cookie, cake), then the confection,
                        // then the drink. The grid gets the floor of both axes; the whole
                        // potency × quality matrix goes to the search tab, as the enchanted
                        // books do. Cannabutter's own search stacks ride along in allDosed().
                        ModItems.showcaseEdibles()
                                .forEach(stack -> entries.accept(stack, TabVisibility.PARENT_TAB_ONLY));
                        ModItems.allDosed()
                                .forEach(stack -> entries.accept(stack, TabVisibility.SEARCH_TAB_ONLY));

                        // --- Smoking ---------------------------------------------------
                        // Gear-free first, then the devices in progression order; each device
                        // empty, then one per strain. Doses live in the search tab only.
                        ModItems.showcaseSmokeables(holders)
                                .forEach(stack -> entries.accept(stack, TabVisibility.PARENT_TAB_ONLY));
                        ModItems.allSmokeables(holders)
                                .forEach(stack -> entries.accept(stack, TabVisibility.SEARCH_TAB_ONLY));
                        // The glass run, empty only -- the way vanilla follows the bundle with its
                        // sixteen dyed ones. A packed coloured bong differs from a packed clear one
                        // by glass alone, so listing its loads would be the matrix all over again.
                        ModItems.COLORED_BONGS.forEach(entries::accept);
                        // Where the buds go between the harvest and the bowl: the four jars, empty, smallest first.
                        entries.accept(ModBlocks.STASH_JAR);
                        entries.accept(ModBlocks.GILDED_STASH_JAR);
                        entries.accept(ModBlocks.DIAMOND_STASH_JAR);
                        entries.accept(ModBlocks.NETHERITE_STASH_JAR);

                        // --- Armour, head to foot --------------------------------------
                        entries.accept(ModItems.HEMP_BEANIE);
                        entries.accept(ModItems.HEMP_SHIRT);
                        entries.accept(ModItems.HEMP_HAREM_PANTS);
                        entries.accept(ModItems.FLIP_FLOPS);

                        // --- Building: the wood family, in vanilla's order --------------
                        entries.accept(ModBlocks.HEMP_PLANKS);
                        entries.accept(ModBlocks.HEMP_PLANKS_STAIRS);
                        entries.accept(ModBlocks.HEMP_PLANKS_SLAB);
                        entries.accept(ModBlocks.HEMP_PLANKS_FENCE);
                        entries.accept(ModBlocks.HEMP_PLANKS_FENCE_GATE);
                        entries.accept(ModBlocks.HEMP_PLANKS_DOOR);
                        entries.accept(ModBlocks.HEMP_PLANKS_TRAPDOOR);
                        entries.accept(ModBlocks.HEMP_PLANKS_PRESSURE_PLATE);
                        entries.accept(ModBlocks.HEMP_PLANKS_BUTTON);

                        // --- Building: parquet, the planks' decorative cut ------------
                        // After the family rather than woven through it the way vanilla weaves
                        // bamboo mosaic, so the planks keep vanilla's shape order unbroken.
                        entries.accept(ModBlocks.HEMP_PARQUET);
                        entries.accept(ModBlocks.HEMP_PARQUET_STAIRS);
                        entries.accept(ModBlocks.HEMP_PARQUET_SLAB);

                        // --- Building: the brick family, in vanilla's order -------------
                        entries.accept(ModBlocks.HEMP_BRICKS_BLOCK);
                        entries.accept(ModBlocks.HEMP_BRICKS_STAIRS);
                        entries.accept(ModBlocks.HEMP_BRICKS_SLAB);
                        entries.accept(ModBlocks.HEMP_BRICKS_WALL);

                        // --- Building: hempcrete, then cloth and the bed it makes -------
                        // Set block before powder, the way Colored Blocks lists concrete
                        // before concrete powder. Colour variants extend this run.
                        entries.accept(ModBlocks.HEMPCRETE_BLOCK);
                        entries.accept(ModBlocks.HEMPCRETE_POWDER_BLOCK);
                        entries.accept(ModBlocks.HEMP_WOOL);
                        entries.accept(ModBlocks.HEMP_CARPET);
                        entries.accept(ModBlocks.HEMP_BED);

                        // --- What the wood set carries, then the discs ------------------
                        // Vanilla's own tab order: signs are Functional, boats and discs Tools.
                        // No hanging sign or chest boat: 1.16.5 has neither.
                        entries.accept(ModItems.HEMP_PLANKS_SIGN);
                        entries.accept(ModItems.HEMP_BOAT);
                        ModItems.MUSIC_DISCS.forEach(entries::accept);
        });
    }


    /**
     * The lookup to build the tab from: the one it is given, or, when that one has no strains, the
     * world's. Vanilla hands the tab the joined world's registries, which hold the strains; a recipe
     * viewer may build it with a lookup of its own holding only vanilla's (REI 12 does, and the tab
     * threw "Registry hempdustry:strain not found" and was left out of REI's list).
     */
    /**
     * The strains the stacks are built with: this side's, once a world is loaded; before that (the
     * search list is first built at start-up) an empty lookup, which lists the strain-free stacks only.
     */
    private static HolderLookup.Provider withStrains() {
        HolderLookup.Provider world = StackRegistries.current();
        return world != null && world.lookup(Strain.REGISTRY_KEY).isPresent() ? world : DataRegistries.CLIENT;
    }

    public static void registerItemGroups(){
        Hempdustry.LOGGER.info("Registering Item Groups for "+ Hempdustry.MOD_ID);
    }

    /**
     * Puts every item of ours in the tab, once all are registered. A 1.16.5 item carries its tab from
     * its properties, and only an item with a tab is in the search tab or the recipe viewer's list; the
     * tab's own contents are {@link #fill}'s, whatever the items carry.
     */
    public static void assignTab() {
        for (Item item : Registry.ITEM) {
            if (Hempdustry.MOD_ID.equals(Registry.ITEM.getKey(item).getNamespace())) {
                ((ItemCategoryAccess) item).hempdustry$setCategory(HEMPDUSTRY_ITEMS_GROUP);
            }
        }
    }

    /** Implemented on {@code Item} by {@code ItemCategoryMixin}: 1.16.5 keeps the tab final. */
    public interface ItemCategoryAccess {
        void hempdustry$setCategory(CreativeModeTab tab);
    }
}
