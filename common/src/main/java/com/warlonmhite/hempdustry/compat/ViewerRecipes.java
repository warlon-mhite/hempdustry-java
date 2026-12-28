package com.warlonmhite.hempdustry.compat;

import java.util.Locale;
import com.warlonmhite.hempdustry.config.ShownConfig;
import com.warlonmhite.hempdustry.recipe.StashJarUpgradeRecipe;
import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.item.custom.StampedItem;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.balance.DeviceStats;
import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.strain.ResinStep;
import com.warlonmhite.hempdustry.strain.ResinTexture;
import com.warlonmhite.hempdustry.strain.internal.Resins;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.ModCauldronBehaviors;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.HashishBarBlock;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.DeviceType;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.recipe.DecarboxylatingRecipe;
import com.warlonmhite.hempdustry.recipe.InfusingRecipe;
import com.warlonmhite.hempdustry.block.entity.custom.HandWorkedBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.MortarTroughBlockEntity;
import com.warlonmhite.hempdustry.recipe.BreakingRecipe;
import com.warlonmhite.hempdustry.recipe.MixingRecipe;
import com.warlonmhite.hempdustry.recipe.PressingRecipe;
import com.warlonmhite.hempdustry.recipe.SiftingRecipe;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.recipe.PackingRecipe;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import com.warlonmhite.hempdustry.util.ModTags;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * What a recipe viewer should be shown, worked out once and read by both plugins.
 *
 * <h2>Why this class exists</h2>
 *
 * EMI and JEI have entirely separate APIs, but they are being asked the same question — <em>what
 * does this machine turn into what, and what does the player have to know that the slots do not
 * say</em>. Answering it twice is how the two viewers drift apart, and a mod whose EMI page and JEI
 * page disagree is worse than one with neither. So the answer lives here, in plain Minecraft types,
 * and each plugin is a thin adapter over it.
 *
 * <p><b>Nothing in this package may be referenced from common code.</b> It is only ever loaded by a
 * viewer that is present; see {@code compat/emi} and {@code compat/jei}.
 *
 * <h2>What each category is for</h2>
 *
 * <ul>
 *   <li><b>Decarboxylating</b> and <b>Infusing</b> read the real {@code RecipeType}s, so a pack that
 *       rebalances them with KubeJS gets a truthful page for free.</li>
 *   <li><b>Cauldron</b> has no recipe to read: retting and washing are {@code CauldronInteraction}
 *       entries, which no viewer can see and no datapack can express. They are built here from the
 *       same constants the behaviours use, so the page cannot drift from the code.</li>
 *   <li><b>In the World</b> is the same for everything done to a block or an item in the world —
 *       see {@link #world}.</li>
 *   <li><b>Packing</b> is not a category at all — see {@link #packing}.</li>
 * </ul>
 */
public final class ViewerRecipes {

    private ViewerRecipes() {
    }

    public static final ResourceLocation DECARBOXYLATING = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "decarboxylating");
    public static final ResourceLocation INFUSING = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "infusing");
    public static final ResourceLocation CAULDRON = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "cauldron");
    public static final ResourceLocation PRESSING = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "pressing");
    public static final ResourceLocation BREAKING = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "breaking");
    public static final ResourceLocation MIXING = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "mixing");
    public static final ResourceLocation SIFTING = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "sifting");
    public static final ResourceLocation ICE_O_LATOR = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "ice_o_lator");
    public static final ResourceLocation WORLD = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "world");

    /**
     * How many lines of notes a page of each category has room for. Both viewers ask a category for its height
     * once and use it for every page, so the room is fixed per category, and a note past it is drawn over the
     * next page: every entry's notes must fit (held by a game test over every category's rows, and for the sieve
     * pages over a world's genetics too). A sieve row is a rate line and up to two resin lines (a range, and a
     * second where a step sifts nothing, which a pack's genetics may set), and a wash row one jacket line more.
     */
    private static final Map<ResourceLocation, Integer> NOTE_LINES = Map.of(
            DECARBOXYLATING, 1, INFUSING, 4, CAULDRON, 1, PRESSING, 2, BREAKING, 1, MIXING, 2, SIFTING, 3, ICE_O_LATOR, 4, WORLD, 3);

    /** The lines of notes a page of {@code category} has room for. */
    public static int noteLines(ResourceLocation category) {
        return NOTE_LINES.getOrDefault(category, 1);
    }

    /**
     * One row in a viewer: what goes in, what comes out, and the lines of text that carry whatever
     * the slots cannot say.
     *
     * <p>{@code notes} is the part that matters most here. Both machines have a precondition no
     * arrangement of slots can express — the Decarboxylator burns fuel, the Infuser needs something
     * hot <em>underneath</em> it — and a player reading a viewer page is exactly the player who has
     * not found that out yet.
     *
     * @param id        unique per row; a viewer uses it for lookups and for its own bookkeeping
     * @param inputs    in display order
     * @param output    the result, already carrying any components it should show
     * @param notes     lines drawn under the slots, already translated
     * @param synthetic whether this row has no matching recipe in the recipe manager. EMI checks,
     *                  and wants a synthetic id's path prefixed with {@code /} so it can tell the
     *                  difference between "made up for display" and "a real recipe that has gone
     *                  missing" — the second being a bug worth reporting and the first not.
     * @param alsoGives what comes with the output
     * @param batch     how many of the first input the row takes at once
     */
    public record Entry(ResourceLocation id, List<Ingredient> inputs, ItemStack output, List<Component> notes,
                        boolean synthetic, List<ItemStack> alsoGives, int batch) {

        public Entry(ResourceLocation id, List<Ingredient> inputs, ItemStack output, List<Component> notes, boolean synthetic) {
            this(id, inputs, output, notes, synthetic, List.of(), 1);
        }

        /** The first input as the stacks a slot shows, {@link #batch} of each. */
        public List<ItemStack> batchStacks() {
            return Stream.of(inputs.getFirst().getItems()).map(stack -> stack.copyWithCount(batch)).toList();
        }

        /** Everything the row gives: its output, then what comes with it. */
        public List<ItemStack> outputs() {
            return Stream.concat(Stream.of(output), alsoGives.stream()).toList();
        }
    }

    /**
     * Every tray-load the oven will accept, read from {@code hempdustry:decarboxylating}, and paid as
     * {@code registries}' strains pay a mid bud.
     */
    public static List<Entry> decarboxylating(RecipeManager recipes, HolderLookup.Provider registries) {
        List<Entry> out = new ArrayList<>();
        for (RecipeHolder<DecarboxylatingRecipe> entry : recipes.getAllRecipesFor(ModRecipes.DECARBOXYLATING_TYPE)) {
            DecarboxylatingRecipe recipe = entry.value();
            // A bud's page shows its strain's base, which is what the oven pays a mid one.
            ItemStack output = recipe.result().copy();
            ItemStack[] items = recipe.ingredient().getItems();
            if (items.length > 0) {
                output.setCount(recipe.midCount(new ItemStack(items[0].getItem()), registries));
            }
            out.add(new Entry(entry.id(), List.of(recipe.ingredient()), output,
                    List.of(Component.translatable("hempdustry.category.decarboxylating.info",
                            seconds(DecarboxylatorBlockEntity.cookTime(ShownConfig.machineSpeedMultiplier())))),
                    false));
        }
        return out;
    }

    /**
     * The tub's conversion, read from {@code hempdustry:infusing}.
     *
     * <p>Shown as <b>milk + unwashed + washed</b> even though a batch never needs all three: washed
     * and unwashed are interchangeable in the slots and mixing them is the only way to reach the
     * better grades, so listing both is the honest picture of what the machine takes. The output
     * carries no strength or quality component because those are measured per batch, not per recipe
     * — the note says so rather than the page implying a fixed result.
     *
     * <p><b>The milk sits in the row the way the water bucket does on the cauldron page</b>, and the
     * first note says it is poured in rather than placed: the tub has no milk slot, so a player who
     * opens the screen looking for one needs to have read it here.
     */
    public static List<Entry> infusing(RecipeManager recipes) {
        List<Entry> out = new ArrayList<>();
        for (RecipeHolder<InfusingRecipe> entry : recipes.getAllRecipesFor(ModRecipes.INFUSING_TYPE)) {
            InfusingRecipe recipe = entry.value();
            List<Ingredient> inputs = new ArrayList<>(List.of(recipe.container(), recipe.hemp(), recipe.washedHemp()));
            List<Component> notes = new ArrayList<>(List.of(Component.translatable("hempdustry.category.infusing.pour"),
                    Component.translatable("hempdustry.category.infusing.heat"),
                    Component.translatable("hempdustry.category.infusing.batch",
                            InfuserBlockEntity.BATCH_CAP,
                            minutes(ShownConfig.infuser().minTimeTicks()),
                            minutes(ShownConfig.infuser().fullTimeTicks()))));
            // Scorched hemp's whole price is invisible from its slot: it counts a quarter and holds
            // the grade down. A player comparing it with the oven's hemp on this page is exactly the
            // one who needs telling -- and a pack that dropped it gets neither the slot nor the note.
            recipe.scorchedHemp().ifPresent(scorched -> {
                inputs.add(scorched);
                notes.add(Component.translatable("hempdustry.category.infusing.scorched",
                        InfuserBlockEntity.SCORCHED_PER_STRENGTH));
            });
            out.add(new Entry(entry.id(), inputs, recipe.result(), notes, false));
        }
        return out;
    }

    /** Every stalk the brake breaks, read from {@code hempdustry:breaking}: what one of them comes apart into. */
    public static List<Entry> breaking(RecipeManager recipes) {
        List<Entry> out = new ArrayList<>();
        for (RecipeHolder<BreakingRecipe> entry : recipes.getAllRecipesFor(ModRecipes.BREAKING_TYPE)) {
            List<ItemStack> results = entry.value().results();
            out.add(new Entry(entry.id(), List.of(entry.value().ingredient()), results.getFirst(),
                    List.of(Component.translatable("hempdustry.category.breaking.info",
                            HandWorkedBlockEntity.STROKES, HandWorkedBlockEntity.BATCH)),
                    false, results.subList(1, results.size()), 1));
        }
        return out;
    }

    /**
     * Every batch the trough mixes, read from {@code hempdustry:mixing}: one row in water alone, and one with lime,
     * since lime is what a player weighs.
     */
    public static List<Entry> mixing(RecipeManager recipes) {
        List<Entry> out = new ArrayList<>();
        Ingredient water = Ingredient.of(Items.WATER_BUCKET);
        Ingredient lime = ofTag(ModTags.Items.LIME_SOURCES);
        for (RecipeHolder<MixingRecipe> entry : recipes.getAllRecipesFor(ModRecipes.MIXING_TYPE)) {
            MixingRecipe recipe = entry.value();
            ResourceLocation id = entry.id();
            List<Component> notes = List.of(
                    Component.translatable("hempdustry.category.mixing.info", HandWorkedBlockEntity.BATCH, HandWorkedBlockEntity.STROKES),
                    Component.translatable("hempdustry.category.mixing.water", MortarTroughBlockEntity.STORE));
            out.add(new Entry(id, List.of(recipe.ingredient(), water), recipe.result(), notes, false,
                    List.of(), HandWorkedBlockEntity.BATCH));
            out.add(new Entry(id.withSuffix("/limed"), List.of(recipe.ingredient(), water, lime),
                    recipe.limedResult(), notes, true, List.of(), HandWorkedBlockEntity.BATCH));
        }
        return out;
    }

    /** Every squeeze the press will take, read from {@code hempdustry:pressing}. */
    public static List<Entry> pressing(RecipeManager recipes) {
        List<Entry> out = new ArrayList<>();
        for (RecipeHolder<PressingRecipe> entry : recipes.getAllRecipesFor(ModRecipes.PRESSING_TYPE)) {
            PressingRecipe recipe = entry.value();
            out.add(new Entry(entry.id(), List.of(recipe.ingredient()), recipe.result(),
                    List.of(Component.translatable("hempdustry.category.pressing.heat"),
                            Component.translatable("hempdustry.category.pressing.info",
                                    seconds(HempPressBlockEntity.pressTime(ShownConfig.machineSpeedMultiplier())))),
                    false));
        }
        return out;
    }

    /**
     * The Sifting Box's dry screens, one row per {@code hempdustry:sifting} recipe: what it takes, what the
     * screen makes of it and about how many fill a batch. Read from the recipes the server sent, so a datapack's
     * rate or input is on the page; plant screens first, then by id. A recipe that moves a screen neither at its
     * {@code levels} nor at a bud's step sifts nothing and has no row.
     *
     * <p>Two categories rather than one, because <b>the water changes what comes out</b> and a
     * single page could not say that without lying about one of the two.
     */
    public static List<Entry> sifting(RecipeManager recipes, HolderLookup.Provider registries) {
        List<Entry> out = new ArrayList<>();
        Genetics genetics = Genetics.of(registries);
        for (RecipeHolder<SiftingRecipe> holder : siftingRecipes(recipes)) {
            SiftingRecipe recipe = holder.value();
            List<Component> notes = new ArrayList<>();
            notes.addAll(rates(recipe, genetics, 1.0F));
            out.add(new Entry(holder.id(), List.of(recipe.ingredient()),
                    new ItemStack(SiftingBoxBlock.yieldOf(recipe.screen(), false), SiftingBoxBlock.YIELD), notes, true));
        }
        return out;
    }

    /** The three jackets a wash page shows, best first, at the rates the box runs them. */
    private static final List<Item> JACKETS = List.of(Items.BLUE_ICE, Items.PACKED_ICE, Items.ICE);

    /**
     * The ice-water wash — the same block with a bucket of water in it and ice on all four sides.
     *
     * <p><b>Three rows per plant recipe, one per jacket</b>, because the jacket is the entire mechanic and a
     * page that showed only "plant in, powder out" would be hiding the one thing a player has to know. The
     * count is the same arithmetic the block runs: {@code FULL_LEVEL} over the recipe's levels times the
     * jacket's rate. A kief recipe has no wash rows: a wash takes plant matter and nothing else.
     */
    public static List<Entry> iceOLator(RecipeManager recipes, HolderLookup.Provider registries) {
        List<Entry> out = new ArrayList<>();
        Genetics genetics = Genetics.of(registries);
        for (RecipeHolder<SiftingRecipe> holder : siftingRecipes(recipes)) {
            SiftingRecipe recipe = holder.value();
            if (recipe.screen() != SiftingBoxBlock.Content.PLANT) {
                continue;
            }
            ResourceLocation id = holder.id();
            String name = id.getPath().startsWith("sifting/") ? id.getPath().substring("sifting/".length()) : id.getPath();
            for (Item jacket : JACKETS) {
                float rate = SiftingBoxBlock.iceRate(Block.byItem(jacket).defaultBlockState());
                List<Component> notes = new ArrayList<>();
                notes.add(Component.translatable("hempdustry.category.ice_o_lator.jacket").withStyle(ChatFormatting.DARK_GRAY));
                notes.addAll(rates(recipe, genetics, rate));
                out.add(new Entry(ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
                                "ice_o_lator/" + name + "/" + BuiltInRegistries.ITEM.getKey(jacket).getPath()),
                        List.of(recipe.ingredient(), Ingredient.of(Items.WATER_BUCKET), Ingredient.of(jacket)),
                        new ItemStack(SiftingBoxBlock.yieldOf(recipe.screen(), true), SiftingBoxBlock.YIELD), notes, true));
            }
        }
        return out;
    }

    /**
     * A row's rates at {@code rate} (a jacket's, or 1 dry): about how many pieces with no resin step fill a batch, and
     * for a recipe that reads a bud's step, about how many stepped buds do ({@link #sieveResin}).
     */
    private static List<Component> rates(SiftingRecipe recipe, Genetics genetics, float rate) {
        List<Component> notes = new ArrayList<>();
        if (recipe.levels() > 0.0F) {
            notes.add(Component.translatable("hempdustry.category.sifting.info", perBatch(recipe.levels() * rate)));
        }
        // Buds sieve by their plant's resin, so their rows say so; leaves and kief carry none.
        recipe.resinLevels().ifPresent(resin -> notes.addAll(sieveResin(genetics, resin * rate)));
        return notes;
    }

    /**
     * Every sifting recipe that moves a screen at all, at its {@code levels} or at a bud's resin step: plant screens
     * first, then by id.
     */
    private static List<RecipeHolder<SiftingRecipe>> siftingRecipes(RecipeManager recipes) {
        return recipes.getAllRecipesFor(ModRecipes.SIFTING_TYPE).stream()
                .filter(holder -> holder.value().levels() > 0.0F || holder.value().resinLevels().orElse(0.0F) > 0.0F)
                .sorted(Comparator.<RecipeHolder<SiftingRecipe>, Boolean>comparing(
                                holder -> holder.value().screen() != SiftingBoxBlock.Content.PLANT)
                        .thenComparing(holder -> holder.id()))
                .toList();
    }

    /** About how many pieces fill a screen at {@code levels} a piece: one at the least, as one piece always does. */
    private static int perBatch(float levels) {
        return Math.max(1, Math.round(SiftingBoxBlock.FULL_LEVEL / levels));
    }

    /**
     * The sieve pages' resin lines for a recipe whose stepped buds move {@code resinLevels} times their step's factor:
     * about how many of the richest and of the poorest fill a batch, by the lowest and the highest factor any step and
     * texture has in {@code genetics}, the world's (4 to 14 at one level built in), so a datapack that moves the steps
     * or the recipe moves the page with them. Where the poorest sift nothing at all, a second line says so; where none
     * sifts, that line alone. Both viewers build their pages from here.
     */
    public static List<Component> sieveResin(Genetics genetics, float resinLevels) {
        float lowest = Float.MAX_VALUE;
        float highest = 0.0F;
        boolean nothing = false;
        for (ResinStep step : ResinStep.values()) {
            for (ResinTexture texture : ResinTexture.values()) {
                float levels = resinLevels * Resins.sieveFactor(genetics, step, texture);
                if (levels <= 0.0F) {
                    nothing = true;
                } else {
                    lowest = Math.min(lowest, levels);
                    highest = Math.max(highest, levels);
                }
            }
        }
        List<Component> lines = new ArrayList<>();
        if (highest > 0.0F) {
            lines.add(Component.translatable("hempdustry.category.sifting.resin", perBatch(highest), perBatch(lowest)));
        }
        if (nothing) {
            lines.add(Component.translatable("hempdustry.category.sifting.resin.none"));
        }
        return lines;
    }

    /** The rubbing page's resin line: the worst and the best odds of a charas in {@code genetics} (1 in 8 to 1 in 2). */
    public static Component rubResin(Genetics genetics) {
        float[] range = Resins.rubRange(genetics);
        return Component.translatable("hempdustry.category.world.rubbing.resin",
                Math.round(1.0F / range[0]), Math.round(1.0F / range[1]));
    }

    /**
     * {@code value} to two places as the reader's language writes a decimal ({@code hempdustry.number.decimal}: 0.5 in
     * English, 0,5 in French), a whole number as it is.
     */
    static Object decimal(float value) {
        int hundredths = Math.round(value * 100.0F);
        if (hundredths % 100 == 0) {
            return hundredths / 100;
        }
        String fraction = String.format(Locale.ROOT, "%02d", hundredths % 100).replaceAll("0+$", "");
        return Component.translatable("hempdustry.number.decimal", hundredths / 100, fraction);
    }

    /**
     * An {@code Ingredient} over a tag. {@code Ingredient.fromTag} reads the tag's members when the
     * viewer asks for them, not when this runs — which is what makes these pages show a third-party
     * strain's buds the moment a datapack adds them. A tag nobody filled is simply empty: a missing
     * tag is a datapack problem, not a reason for a recipe viewer to fail to open.
     */
    private static Ingredient ofTag(TagKey<Item> tag) {
        return Ingredient.of(tag);
    }

    /**
     * The two water-cauldron behaviours, which are the only step in the whole chain a player cannot
     * discover from anywhere else: they are not recipes, so the recipe book cannot show them, and
     * they are code rather than data, so a datapack cannot even list them.
     *
     * <p>Built from {@link ModCauldronBehaviors}' own constants so the numbers on the page are the
     * numbers the block uses.
     */
    public static List<Entry> cauldron() {
        return List.of(
                soak("retting", ModItems.HEMP_STEM, ModItems.RETTED_HEMP_STEM,
                        ModCauldronBehaviors.RET_PER_LEVEL),
                soak("washing", ModItems.DECARBOXYLATED_HEMP, ModItems.WASHED_DECARBOXYLATED_HEMP,
                        ModCauldronBehaviors.WASH_PER_LEVEL));
    }

    private static Entry soak(String name, Item input, Item output, int perLevel) {
        return new Entry(ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "cauldron/" + name),
                List.of(Ingredient.of(input), Ingredient.of(Items.WATER_BUCKET)),
                new ItemStack(output),
                List.of(Component.translatable("hempdustry.category.cauldron.info", perLevel)),
                true);
    }

    /**
     * Everything a player gets by doing something to a block or an item rather than putting it in
     * a grid or a machine: charas, the trimmed leaf, the pieces cut off a bar, the vaporizer's
     * scorched hemp and schwag. None of them has a recipe, so without this page each is an item a
     * viewer can say nothing about -- charas least of all, whose only source is a right-click.
     *
     * <p>A plant is drawn as its seeds, because a crop block's item is its seeds. The numbers come
     * from the same constants the blocks and the device read.
     */
    public static List<Entry> world(HolderLookup.Provider registries) {
        List<Holder.Reference<Strain>> strains = Strain.all(registries);
        List<Item> seeds = strains.stream().filter(strain -> strain.value().wildFlower().isPresent())
                .flatMap(strain -> strain.value().seedItem().stream()).toList();
        List<Item> spendable = strains.stream().filter(ModStrains::isPlantMatter)
                .map(strain -> strain.value().buds()).toList();
        Ingredient shears = ofTag(ModTags.Conventional.SHEAR_TOOLS);

        List<Entry> out = new ArrayList<>();
        // A datapack can take every plant away, and a row with an empty slot shows nothing, so the
        // plant rows go too.
        if (!seeds.isEmpty()) {
            Ingredient plant = Ingredient.of(seeds.toArray(Item[]::new));
            out.add(inWorld("trimming", List.of(plant, shears), new ItemStack(ModItems.HEMP_LEAF),
                    Component.translatable("hempdustry.category.world.trimming"),
                    Component.translatable("hempdustry.category.world.trimming.pays")));
            out.add(inWorld("rubbing", List.of(plant, shears), new ItemStack(ModItems.CHARAS),
                    Component.translatable("hempdustry.category.world.rubbing", Defoliation.CHARAS_CHANCE_ONE_IN),
                    Component.translatable("hempdustry.category.world.rubbing.lamps",
                            Defoliation.CHARAS_CHANCE_ONE_IN_UNDER_LIGHTS),
                    rubResin(Genetics.of(registries))));
            out.add(inWorld("schwag", List.of(plant), new ItemStack(ModItems.SCHWAG),
                    Component.translatable("hempdustry.category.world.schwag"),
                    Component.translatable("hempdustry.category.world.schwag.fortune")));
        }
        Ingredient blades = ofTag(ModTags.Items.HASH_CUTTERS);
        out.add(cut(ModBlocks.HASHISH_BAR, ModItems.HASHISH, blades));
        out.add(cut(ModBlocks.FILTERED_HASHISH_BAR, ModItems.FILTERED_HASHISH, blades));
        if (!spendable.isEmpty()) {
            out.add(inWorld("vaporizer",
                    List.of(Ingredient.of(ModItems.VAPORIZER), Ingredient.of(spendable.toArray(Item[]::new))),
                    new ItemStack(ModItems.SCORCHED_HEMP,
                            DeviceStats.bowl(registries, DeviceType.VAPORIZER).spentYield()),
                    Component.translatable("hempdustry.category.world.vaporizer"),
                    Component.translatable("hempdustry.category.world.vaporizer.plant")));
        }
        return out;
    }

    /** A bar is placed and cut, never unpacked in a grid -- five cuts, the whole bar in pieces. */
    private static Entry cut(net.minecraft.world.level.block.Block bar, Item piece, Ingredient blades) {
        return inWorld("cutting/" + BuiltInRegistries.BLOCK.getKey(bar).getPath(),
                List.of(Ingredient.of(bar), blades),
                new ItemStack(piece, HashishBarBlock.remaining(0)),
                Component.translatable("hempdustry.category.world.cutting"));
    }

    private static Entry inWorld(String name, List<Ingredient> inputs, ItemStack output, Component... notes) {
        return new Entry(ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "world/" + name), inputs, output,
                List.of(notes), true);
    }

    /**
     * What a viewer can only say in a paragraph, handed to each viewer's own information page. A
     * packed bong sets down only while sneaking, because a plain right-click is how it is smoked,
     * and no crafting row can say so. The indoor-growing blocks can only be shown being crafted:
     * what each one does is a paragraph, not a row of slots.
     * And Dud Weed has no wild plant and no recipe: its seeds say where they come from. Echo OG's say how
     * it grows, since nothing it eats (experience, a catalyst's charge) is an item a row could show.
     * The Stash Jar says what no row can: that it keeps the smell of buds in until a hand takes some out, and that
     * taking buds out of any storage lets it out, which nothing in the world shows (no puff, no sound).
     *
     * <p>The Grow Fan's and the Dehumidifier's reach come from the world's grow climate, a synced datapack
     * registry, so a pack that moves them moves the text: whole blocks only, and a width as the blocks it covers
     * ({@code 2 × side + 1}). The Dehumidifier's page names one height for up and down, the greater of the two.
     */
    public static Map<Item, Component> info(HolderLookup.Provider registries) {
        return info(GrowClimate.of(registries));
    }

    /** {@link #info(HolderLookup.Provider)} at {@code climate}. */
    public static Map<Item, Component> info(GrowClimate climate) {
        GrowClimate.Fan fan = climate.fan();
        GrowClimate.Drier drier = climate.dehumidifier();
        Map<Item, Component> out = new LinkedHashMap<>();
        for (Item bong : ModItems.bongs()) {
            out.put(bong, Component.translatable("hempdustry.info.bong"));
        }
        out.put(ModBlocks.GROW_POT.asItem(), Component.translatable("hempdustry.info.grow_pot"));
        out.put(ModBlocks.HYDRO_TRAY.asItem(), Component.translatable("hempdustry.info.hydro_tray"));
        out.put(ModBlocks.GROW_LAMP.asItem(), Component.translatable("hempdustry.info.grow_lamp"));
        out.put(ModBlocks.GROW_FAN.asItem(), Component.translatable("hempdustry.info.grow_fan",
                fan.ahead(), 2 * fan.side() + 1, fan.below()));
        out.put(ModBlocks.DEHUMIDIFIER.asItem(), Component.translatable("hempdustry.info.dehumidifier",
                2 * drier.reach() + 1, Math.max(drier.above(), drier.below())));
        out.put(ModBlocks.HYGROMETER.asItem(), Component.translatable("hempdustry.info.hygrometer"));
        out.put(ModBlocks.UVC_LAMP.asItem(), Component.translatable("hempdustry.info.uvc_lamp",
                2 * climate.uvcLamp().reach() + 1));
        for (Block jar : List.of(ModBlocks.STASH_JAR, ModBlocks.GILDED_STASH_JAR, ModBlocks.DIAMOND_STASH_JAR,
                ModBlocks.NETHERITE_STASH_JAR)) {
            out.put(jar.asItem(), Component.translatable("hempdustry.info.stash_jar"));
        }
        out.put(ModItems.DUD_WEED_SEEDS, Component.translatable("hempdustry.info.dud_weed_seeds"));
        out.put(ModItems.ECHO_OG_SEEDS, Component.translatable("hempdustry.info.echo_og_seeds"));
        out.put(ModItems.MAUI_WOWIE_SEEDS, Component.translatable("hempdustry.info.maui_wowie_seeds"));
        return out;
    }

    /**
     * Every way a device can be packed: an empty pipe or bong plus 1..{@code maxDose} buds of one
     * strain, yielding that device loaded to that dose.
     *
     * <h2>These are handed to the viewers as ordinary crafting recipes, on purpose</h2>
     *
     * Packing is a {@code CustomRecipe} — it has to be, because durability and enchantments
     * must survive it and the result varies with the bud count — and a special recipe is invisible
     * to the recipe book and to every viewer. The obvious fix is a bespoke "packing" category. The
     * better one is to hand each permutation over as a plain shapeless crafting recipe, because that
     * is <em>what the player actually does</em>: put a device and some buds in the grid. It costs no
     * custom category, it lands in the crafting tab where a player already looks, and both viewers'
     * built-in "move ingredients into the grid" support works on it for free — which is the single
     * feature a player most expects to behave identically across every mod.
     *
     * <p>The permutations are real, not illustrative: the same components the real recipe sets, so
     * the entry's output is byte-for-byte the item crafting one produces.
     *
     * <p>Each input slot is a list of stacks rather than an {@code Ingredient}, because two of them
     * need what an ingredient cannot say: the moon rock carries its load in a component, and the
     * bong's slot takes all eighteen glasses.
     */
    public static List<Packing> packing(RecipeManager recipes, HolderLookup.Provider registries) {
        return packing(registries, recipes.getAllRecipesFor(RecipeType.CRAFTING));
    }

    /**
     * The packing rows, given the crafting recipes a world holds: none when a pack has removed {@code
     * hempdustry:packing}, which crafts every one of them.
     */
    public static List<Packing> packing(HolderLookup.Provider registries, Collection<? extends RecipeHolder<?>> crafting) {
        if (!holds(crafting, PackingRecipe.class)) {
            return List.of();
        }
        List<Packing> out = new ArrayList<>();
        HolderLookup.RegistryLookup<Strain> registry = Strain.registry(registries);
        // The three coats, in the order their recipes are written. A coat a datapack removed is
        // simply not offered.
        List<Holder.Reference<Strain>> coats = java.util.stream.Stream.of(
                        ModStrains.HASHISH, ModStrains.FILTERED_HASHISH, ModStrains.CHARAS)
                .flatMap(key -> registry.get(key).stream()).toList();
        // The strains with art of their own first, in the creative tab's order; schwag and scorched
        // hemp have none (model_index 0) and would otherwise open every device's list.
        List<Holder.Reference<Strain>> strains = new ArrayList<>(Strain.all(registries));
        strains.sort(java.util.Comparator.comparing(strain -> strain.value().modelIndex() == 0));
        for (Holder.Reference<Strain> strain : strains) {
            // Every device, from the one place that knows them all: a device added later gets its
            // packing rows in both viewers without this file being touched.
            for (Map.Entry<DeviceType, Item> entry : ModItems.devices().entrySet()) {
                DeviceType type = entry.getKey();
                Item device = entry.getValue();
                DeviceStats.Bowl bowl = DeviceStats.bowl(registries, type);
                // Rows climb one ITEM at a time, not one dose point at a time, and a row that the
                // real recipe would refuse is never drawn. Identical for every strain but rosin,
                // whose one piece is worth three -- so it gets a bong row and no others, which is
                // the whole of "concentrates are bong-only" showing up in a viewer for free.
                int step = Math.max(1, strain.value().dosePerItem());
                for (int dose = step; dose <= bowl.maxDose(); dose += step) {
                    out.add(packed(strain, device, type, dose, bowl.hits()));
                }
                // The moon rock: one item, one bowl, and the only row here whose load is two
                // entries -- one row per coat, since the coat is half of what it carries. Skipped
                // where a device's maxDose refuses it, which is a pipe and a vaporizer, and skipped
                // for strains that never grew on a plant.
                if (strain.value().wildFlower().isPresent() && ModItems.MOON_ROCK_DOSE <= bowl.maxDose()) {
                    for (Holder.Reference<Strain> coat : coats) {
                        out.add(packedMoonRock(strain, coat, device, type, bowl.hits()));
                    }
                }
            }
        }
        return out;
    }

    private static Packing packed(Holder.Reference<Strain> strain, Item device,
                                  DeviceType type, int dose, int hits) {
        ItemStack result = new ItemStack(device);
        result.set(ModComponents.SMOKE_CONTENTS, SmokeContents.of(strain, dose));
        result.set(ModComponents.CHARGES, hits);

        List<List<ItemStack>> inputs = new ArrayList<>();
        inputs.add(anyOf(type, device));
        // How many of the item, not how many dose points -- see the step above.
        int items = dose / Math.max(1, strain.value().dosePerItem());
        for (int i = 0; i < items; i++) {
            inputs.add(List.of(new ItemStack(strain.value().buds())));
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID,
                "packing/" + strain.key().location().getPath() + "/"
                        + type.name().toLowerCase(java.util.Locale.ROOT) + "_" + dose);
        return new Packing(id, inputs, result);
    }

    /**
     * A moon rock row. The input is the loaded moon rock itself -- {@link ModItems#moonRock}, the
     * stack its own recipe bakes -- so the page draws "Purple Kush Moon Rock" in its tint rather
     * than a bare nug, and a viewer's "move ingredients into the grid" looks for that one.
     */
    private static Packing packedMoonRock(Holder.Reference<Strain> strain,
                                          Holder.Reference<Strain> coat, Item device, DeviceType type,
                                          int hits) {
        ItemStack moonRock = ModItems.moonRock(strain, coat);
        ItemStack result = new ItemStack(device);
        result.set(ModComponents.SMOKE_CONTENTS,
                moonRock.getOrDefault(ModComponents.SMOKE_CONTENTS, SmokeContents.EMPTY));
        result.set(ModComponents.CHARGES, hits);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID,
                "packing/" + strain.key().location().getPath() + "/"
                        + type.name().toLowerCase(java.util.Locale.ROOT) + "_moon_rock_"
                        + coat.key().location().getPath());
        return new Packing(id, List.of(anyOf(type, device), List.of(moonRock)), result);
    }

    /**
     * Every item that is this device. A bong packs the same in any of its eighteen glasses, so its
     * slot offers them all -- which is what puts the packing rows under a stained-glass bong's uses
     * without drawing each row eighteen times. The result stays the clear one.
     */
    private static List<ItemStack> anyOf(DeviceType type, Item device) {
        List<Item> items = type == DeviceType.BONG ? ModItems.bongs() : List.of(device);
        return items.stream().map(ItemStack::new).toList();
    }

    /** One packing permutation, shaped for whatever a viewer calls a shapeless crafting recipe. */
    public record Packing(ResourceLocation id, List<List<ItemStack>> inputs, ItemStack output) {
    }

    /**
     * The Stash Jar's two upgrades as plain 3 × 3 grids, for each viewer's crafting page: the jar in the
     * middle, the ring around it. The recipe is special ({@code hempdustry:stash_jar_upgrade}), so the
     * recipe book cannot show it, and these rows are the only place a player finds it.
     *
     * <p>The jar in the middle carries a small stash, and so does the result, the same one: hovering
     * either shows it, which is how the page says the contents come along. The rows are real, the
     * result is what crafting that grid gives.
     */
    public static List<Upgrade> stashJarUpgrades(RecipeManager recipes, HolderLookup.Provider registries) {
        return stashJarUpgrades(registries, recipes.getAllRecipesFor(RecipeType.CRAFTING));
    }

    /**
     * The upgrade rows, given the crafting recipes a world holds: none when a pack has removed {@code
     * hempdustry:stash_jar_upgrade}, which crafts both steps.
     */
    public static List<Upgrade> stashJarUpgrades(HolderLookup.Provider registries, Collection<? extends RecipeHolder<?>> crafting) {
        if (!holds(crafting, StashJarUpgradeRecipe.class)) {
            return List.of();
        }
        StashContents.Mutable sample = StashContents.EMPTY.mutable();
        sample.insert(new ItemStack(ModItems.INDICA_BUDS, 32), Integer.MAX_VALUE);
        sample.insert(new ItemStack(ModItems.SATIVA_BUDS, 16), Integer.MAX_VALUE);
        StashContents stash = sample.toImmutable();
        List<Upgrade> out = new ArrayList<>();
        for (StashJarUpgradeRecipe.Step step : StashJarUpgradeRecipe.steps()) {
            List<ItemStack> ring = registries.lookupOrThrow(Registries.ITEM).get(step.ring())
                    .map(set -> set.stream().map(holder -> new ItemStack(holder.value())).toList())
                    .orElse(List.of());
            if (ring.isEmpty()) {
                continue; // a pack emptied the tag: nothing can make this step
            }
            ItemStack jar = new ItemStack(step.from());
            jar.set(ModComponents.STASH_CONTENTS, stash);
            ItemStack result = new ItemStack(step.to());
            result.set(ModComponents.STASH_CONTENTS, stash);
            List<List<ItemStack>> grid = new ArrayList<>();
            for (int slot = 0; slot < 9; slot++) {
                grid.add(slot == 4 ? List.of(jar) : ring);
            }
            out.add(new Upgrade(ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID,
                    "/stash_jar_upgrade/" + BuiltInRegistries.ITEM.getKey(step.to()).getPath()), grid, result));
        }
        return out;
    }

    /** One Stash Jar upgrade, shaped for whatever a viewer calls a shaped 3 × 3 crafting recipe. */
    public record Upgrade(ResourceLocation id, List<List<ItemStack>> inputs, ItemStack output) {
    }

    /**
     * Whether {@code crafting} holds a recipe of {@code kind}. A special recipe lists no ingredients, so a
     * viewer draws its rows from here, and a datapack can remove the one recipe that crafts them all.
     */
    private static boolean holds(Collection<? extends RecipeHolder<?>> crafting, Class<?> kind) {
        return crafting.stream().anyMatch(holder -> kind.isInstance(holder.value()));
    }

    /**
     * An id marked as made-up, EMI's way: a leading {@code /} on the path.
     *
     * <p>EMI checks every recipe id against the recipe manager and logs an error for each one it
     * cannot find, because a real recipe that has vanished is a bug worth shouting about. The
     * prefix is how a plugin says "this row was never a recipe" — the cauldron behaviours and the
     * packing permutations both are. Legal in an {@code ResourceLocation}, which allows {@code /} in a
     * path.
     */
    public static ResourceLocation synthetic(ResourceLocation id) {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "/" + id.getPath());
    }

    /**
     * What makes two stacks of the same smokeable <b>different items</b> to a recipe viewer.
     *
     * <h2>Why this is needed at all</h2>
     *
     * A viewer indexes by item, and everything a packed pipe carries lives in components — so
     * without being told otherwise, an empty bong, a Purple Kush bong and a Lemon Haze bong are one
     * entry. JEI says so out loud on startup ("5 duplicate items were found in 'Hempdustry' creative
     * tab"); EMI says nothing and simply collapses them. <b>It also breaks this mod's own plugin</b>:
     * the packing entries differ only by their output's components, so ten recipes would fold into
     * one or two.
     *
     * <p>Keyed on {@code smoke_contents} and <b>nothing else</b>. Charges and damage are deliberately
     * excluded: a half-smoked bowl and a chipped bong are the same <em>kind</em> of thing, and
     * including them would split the item list into a separate entry per durability point.
     *
     * <p>An empty device answers the empty string, which is what both viewers read as "no subtype".
     */
    public static String smokeKey(ItemStack stack) {
        SmokeContents contents = stack.getOrDefault(ModComponents.SMOKE_CONTENTS, SmokeContents.EMPTY);
        if (contents.isEmpty()) {
            return "";
        }
        StringBuilder key = new StringBuilder();
        for (SmokeContents.Entry entry : contents.entries()) {
            if (!key.isEmpty()) {
                key.append(',');
            }
            key.append(entry.strain().unwrapKey().map(k -> k.location().toString()).orElse("?"))
                    .append('x').append(entry.count());
        }
        return key.toString();
    }

    /**
     * The items {@link #smokeKey} applies to — everything that can be packed.
     *
     * <p>Built from {@link ModItems#devices()} rather than listed by hand: this is what tells a
     * viewer that a packed vaporizer and an empty one are different entries, and a device left out
     * of it silently folds every load of that device into the empty one in the item list.
     */
    /**
     * What sets one piece of stamped matter apart from another of the same item in a viewer's list:
     * its chemotype, and a leaf's high mark. Empty for a plain THC-dominant, unmarked piece, so every
     * stack 2.1 made keeps the one entry it always had.
     */
    public static String stampKey(ItemStack stack) {
        Chemotype chemotype = Chemotype.of(stack);
        PotencyBand band = PotencyBand.of(stack);
        String key = chemotype == Chemotype.THC_DOMINANT ? "" : chemotype.getSerializedName();
        return band == PotencyBand.MID ? key : key + "/" + band.getSerializedName();
    }

    /** The items {@link #stampKey} applies to: every piece of stamped hemp matter. */
    public static List<Item> stamped() {
        List<Item> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof StampedItem) {
                out.add(item);
            }
        }
        return out;
    }

    public static List<Item> smokeables() {
        List<Item> out = new ArrayList<>();
        out.add(ModItems.SPLIFF);
        // A moon rock's strain lives in the same component a spliff's does, so without this every
        // strain's moon rock folds into one entry in the item list -- and the moon rock crafting
        // rows, which differ only by that component, collapse with them.
        out.add(ModItems.MOON_ROCK);
        out.addAll(ModItems.devices().values());
        // Not in devices(), but packed just the same once a player has one.
        out.addAll(ModItems.COLORED_BONGS);
        return out;
    }

    /** Ticks as whole seconds, for a note. */
    private static String seconds(int ticks) {
        return String.valueOf(Math.max(1, ticks / 20));
    }

    /** Ticks as whole minutes of real time, which is what a player waiting at the tub experiences. */
    private static String minutes(int ticks) {
        return String.valueOf(Math.max(1, ticks / (20 * 60)));
    }
}
