package com.warlonmhite.hempdustry.datagen;

import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.Chemotype;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.recipe.ContainerCarriedRecipe;
import com.warlonmhite.hempdustry.recipe.DecarboxylatingRecipe;
import com.warlonmhite.hempdustry.recipe.InfusingRecipe;
import com.warlonmhite.hempdustry.recipe.InfusedShapedRecipe;
import com.warlonmhite.hempdustry.recipe.InfusedShapelessRecipe;
import com.warlonmhite.hempdustry.recipe.StampedShapedRecipe;
import com.warlonmhite.hempdustry.recipe.StampedShapelessRecipe;
import com.warlonmhite.hempdustry.recipe.StampedSmeltingRecipe;
import com.warlonmhite.hempdustry.recipe.PackingRecipe;
import com.warlonmhite.hempdustry.recipe.StashJarUpgradeRecipe;
import com.warlonmhite.hempdustry.recipe.BreakingRecipe;
import com.warlonmhite.hempdustry.recipe.MixingRecipe;
import com.warlonmhite.hempdustry.recipe.PressingRecipe;
import com.warlonmhite.hempdustry.recipe.SiftingRecipe;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends FabricRecipeProvider {
    /**
     * Fibre from one <b>retted</b> stalk, against a dry one's 4. The gap is the whole point: doing it
     * the real way — soak, then break and scutch — pays about 50% better, and the price is the extra
     * step rather than a scarce resource, because the real cost of retting is hand work and time, not
     * water. Tunable; see the note at the recipe.
     */
    public static final int FIBER_PER_RETTED_STEM = 6;
    /** Fibre from one stalk on the Hemp Brake, dry and retted, each with one piece of hurds. */
    public static final int BROKEN_FIBER = 6;
    public static final int BROKEN_RETTED_FIBER = 10;

    /**
     * The registries this run resolved, captured on the way past.
     *
     * <p>Needed because the spliff recipes bake a {@code smoke_contents} component into their result,
     * and a strain reference is a {@link Holder} that only a lookup can produce —
     * {@link Strain#ENTRY_CODEC} refuses inline entries. {@code generate} is not handed the lookup,
     * so it is taken from {@code run}, which is called immediately before it.
     */
    private HolderLookup.Provider registries;

    public ModRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer, HolderLookup.Provider lookup) {
        this.registries = lookup;
        return super.run(writer, lookup);
    }

    @Override
    public void buildRecipes(RecipeOutput exporter) {
        // ---------------------------------------------------------------------
        // Building-block variants (already datagen'd) — stairs/slab/wall/etc.
        // These auto-emit their own ingredient-triggered unlock advancements.
        // ---------------------------------------------------------------------
        stairBuilder(ModBlocks.HEMP_BRICKS_STAIRS, Ingredient.of(ModBlocks.HEMP_BRICKS_BLOCK)).unlockedBy(getHasName(ModBlocks.HEMP_BRICKS_BLOCK), has(ModBlocks.HEMP_BRICKS_BLOCK)).save(exporter);
        slab(exporter, RecipeCategory.BUILDING_BLOCKS, ModBlocks.HEMP_BRICKS_SLAB, ModBlocks.HEMP_BRICKS_BLOCK);
        wall(exporter, RecipeCategory.BUILDING_BLOCKS, ModBlocks.HEMP_BRICKS_WALL, ModBlocks.HEMP_BRICKS_BLOCK);

        stairBuilder(ModBlocks.HEMP_PLANKS_STAIRS, Ingredient.of(ModBlocks.HEMP_PLANKS)).unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS)).save(exporter);
        slab(exporter, RecipeCategory.BUILDING_BLOCKS, ModBlocks.HEMP_PLANKS_SLAB, ModBlocks.HEMP_PLANKS);
        doorBuilder(ModBlocks.HEMP_PLANKS_DOOR, Ingredient.of(ModBlocks.HEMP_PLANKS)).unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS)).save(exporter);
        trapdoorBuilder(ModBlocks.HEMP_PLANKS_TRAPDOOR, Ingredient.of(ModBlocks.HEMP_PLANKS)).unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS)).save(exporter);
        fenceBuilder(ModBlocks.HEMP_PLANKS_FENCE, Ingredient.of(ModBlocks.HEMP_PLANKS)).unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS)).save(exporter);
        fenceGateBuilder(ModBlocks.HEMP_PLANKS_FENCE_GATE, Ingredient.of(ModBlocks.HEMP_PLANKS)).unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS)).save(exporter);
        pressurePlate(exporter, ModBlocks.HEMP_PLANKS_PRESSURE_PLATE, ModBlocks.HEMP_PLANKS);

        // Parquet is vanilla's mosaic recipe — two slabs stacked — and its stairs and slab are cut
        // from it the way bamboo mosaic's are.
        mosaicBuilder(exporter, RecipeCategory.DECORATIONS, ModBlocks.HEMP_PARQUET, ModBlocks.HEMP_PLANKS_SLAB);
        stairBuilder(ModBlocks.HEMP_PARQUET_STAIRS, Ingredient.of(ModBlocks.HEMP_PARQUET)).unlockedBy(getHasName(ModBlocks.HEMP_PARQUET), has(ModBlocks.HEMP_PARQUET)).save(exporter);
        slab(exporter, RecipeCategory.BUILDING_BLOCKS, ModBlocks.HEMP_PARQUET_SLAB, ModBlocks.HEMP_PARQUET);

        // ---------------------------------------------------------------------
        // Core hemp processing chain (migrated from hand-written JSON).
        // Every recipe carries an inventory-changed criterion on its main
        // ingredient, so the recipe book unlocks it the moment the player
        // obtains that ingredient — vanilla "get a log, discover planks" style.
        // ---------------------------------------------------------------------

        // Stem -> fiber, hempcrete, bale
        //
        // Two routes to fibre, and they are a sidegrade rather than a ladder. Shredding a DRY stalk
        // and keeping what comes loose gives 4 — real, and exactly as wasteful as it sounds. Retting
        // the stalk first (a cauldron, see ModCauldronBehaviors) and then breaking and scutching it
        // gives 6. The extra step is what the extra 50% is paid with; before the retted stalk existed
        // the cauldron handed back finished fibre and was strictly better for the price of one click.
        // Vanilla's stonecutter is the same shape: better ratios, in exchange for needing a block.
        //
        // If the dry route ever looks pointless, lower FIBER_PER_RETTED_STEM rather than raising the
        // water cost — water is free either way, so the water is not what is being balanced.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.HEMP_FIBER, 4)
                .requires(ModItems.HEMP_STEM)
                .unlockedBy(getHasName(ModItems.HEMP_STEM), has(ModItems.HEMP_STEM))
                .save(exporter, id("hemp_fiber"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.HEMP_FIBER, FIBER_PER_RETTED_STEM)
                .requires(ModItems.RETTED_HEMP_STEM)
                .unlockedBy(getHasName(ModItems.RETTED_HEMP_STEM), has(ModItems.RETTED_HEMP_STEM))
                .save(exporter, id("hemp_fiber_from_retted_hemp_stem"));

        // Fibre -> canvas, woven the same 2x2 way vanilla weaves string into wool, and costing the
        // same, because they are both just cloth. What canvas buys over wool is standing in for
        // leather.
        //
        // Every cloth recipe here reads c:fiber_hemp rather than our fibre alone, so Immersive
        // Engineering's industrial hemp fibre weaves into canvas, the outfit and paper too: it is the
        // same bast fibre. String stays ours only, one to one, since IE spins its own three to one.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HEMP_CANVAS)
                .pattern("##")
                .pattern("##")
                .define('#', ModTags.Conventional.FIBER_HEMP)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("hemp_canvas"));

        // Canvas -> hemp wool. The block is the *bale*, not a lighter fabric: four sheets of cloth
        // stacked into a cubic metre of it, which is vanilla's 4-items-into-a-block grammar (clay
        // balls, snowballs, quartz, prismarine shards). Two out rather than vanilla's strict one,
        // matching this mod's own hempcrete recipe, so a building block lands at 8 fibre = 2 stems
        // instead of 16 fibre = 4 — a cloth block nobody can afford to build with isn't a block.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.HEMP_WOOL, 2)
                .pattern("##")
                .pattern("##")
                .define('#', ModItems.HEMP_CANVAS)
                .unlockedBy(getHasName(ModItems.HEMP_CANVAS), has(ModItems.HEMP_CANVAS))
                .save(exporter, id("hemp_wool"));

        // Vanilla's carpet recipe with our wool in it — two wide, three out, exactly the ratio every
        // vanilla carpet uses. Keyed on the hemp_wool item rather than a tag, so sheep wool can't
        // produce hemp carpet.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.HEMP_CARPET, 3)
                .pattern("##")
                .define('#', ModBlocks.HEMP_WOOL)
                .unlockedBy(getHasName(ModBlocks.HEMP_WOOL), has(ModBlocks.HEMP_WOOL))
                .save(exporter, id("hemp_carpet"));

        // The two reversals, each going back exactly one step to the thing it was made from —
        // vanilla's only un-craft recipe, 1 wool -> 4 string, works the same way, and nothing in
        // vanilla un-crafts *through* an intermediate. A wool -> 8 fibre shortcut was considered
        // and rejected: it would make canvas harder to reach from wool than fibre is, which is
        // backwards for the item sitting between them.
        //
        // Both are lossless. Un-weaving isn't a real process, but the recycling is: before wood
        // pulp took over in the 1800s, European paper was made from recycled linen and hemp rags,
        // and the rag trade existed precisely to feed worn cloth back into fibre stock.
        //
        // NOTE these are the only shapeless single-ingredient recipes hemp wool and canvas may ever
        // have. A second one on either item collides with these and silently never fires.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.HEMP_CANVAS, 2)
                .requires(ModBlocks.HEMP_WOOL)
                .unlockedBy(getHasName(ModBlocks.HEMP_WOOL), has(ModBlocks.HEMP_WOOL))
                .save(exporter, id("hemp_canvas_from_hemp_wool"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.HEMP_FIBER, 4)
                .requires(ModItems.HEMP_CANVAS)
                .unlockedBy(getHasName(ModItems.HEMP_CANVAS), has(ModItems.HEMP_CANVAS))
                .save(exporter, id("hemp_fiber_from_hemp_canvas"));

        // Vanilla's painting is 8 sticks around #minecraft:wool, so hemp wool is what belongs in
        // the middle — not canvas, which took vanilla's *leather* slot in the item frame below.
        // Those two vanilla recipes are the same 3x3 ring and differ only by the centre item, so
        // one hemp cloth item per slot is what keeps them from colliding.
        //
        // An explicit recipe rather than a tag join, since hemp wool deliberately stays out of
        // #minecraft:wool — and note that putting it in that tag would make this recipe and
        // vanilla's own painting recipe collide.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.PAINTING)
                .pattern("###")
                .pattern("#X#")
                .pattern("###")
                .define('#', Items.STICK)
                .define('X', ModBlocks.HEMP_WOOL)
                .unlockedBy(getHasName(ModBlocks.HEMP_WOOL), has(ModBlocks.HEMP_WOOL))
                .save(exporter, id("painting"));

        // Vanilla's item frame, with the leather swapped for canvas — same eight sticks, same
        // pattern. A second route rather than a replacement: the cow one still works.
        //
        // Canvas takes the leather slot and only the leather slot. Vanilla's painting is the same
        // 3x3 ring with wool in the middle instead, so canvas standing in for both would produce
        // two identical recipes and only one of them could ever fire (it did, and it did). The
        // painting is hemp wool's, since wool is what vanilla puts there.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.ITEM_FRAME)
                .pattern("###")
                .pattern("#X#")
                .pattern("###")
                .define('#', Items.STICK)
                .define('X', ModItems.HEMP_CANVAS)
                .unlockedBy(getHasName(ModItems.HEMP_CANVAS), has(ModItems.HEMP_CANVAS))
                .save(exporter, id("item_frame"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HEMPCRETE, 2)
                .pattern("##")
                .pattern("##")
                .define('#', ModItems.HEMP_STEM)
                .unlockedBy(getHasName(ModItems.HEMP_STEM), has(ModItems.HEMP_STEM))
                .save(exporter, id("hempcrete"));

        // Hurds are the stalk with its fibre already sold, so they make half the hempcrete a whole one does.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HEMPCRETE)
                .pattern("##")
                .pattern("##")
                .define('#', ModItems.HEMP_HURDS)
                .unlockedBy(getHasName(ModItems.HEMP_HURDS), has(ModItems.HEMP_HURDS))
                .save(exporter, id("hempcrete_from_hemp_hurds"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HEMP_BALE)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', ModItems.HEMP_STEM)
                .unlockedBy(getHasName(ModItems.HEMP_STEM), has(ModItems.HEMP_STEM))
                .save(exporter, id("hemp_bale"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.HEMP_STEM, 9)
                .requires(ModBlocks.HEMP_BALE)
                .unlockedBy(getHasName(ModBlocks.HEMP_BALE), has(ModBlocks.HEMP_BALE))
                .save(exporter, id("hemp_stem_from_bale"));

        // Stamped both ways: nine leaves of one chemotype make a block of it, and the block gives
        // the nine back as they went in (Stamping).
        offerStampedPack(exporter, RecipeCategory.BUILDING_BLOCKS, ModItems.HEMP_LEAF, ModBlocks.HEMP_LEAVES, '#', "hemp_leaves");
        offerStampedUnpack(exporter, ModBlocks.HEMP_LEAVES, ModItems.HEMP_LEAF, "hemp_leaf_from_leaves");

        // Hempcrete -> planks, brick, powder block
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HEMP_PLANKS)
                .pattern("###")
                .pattern("###")
                .define('#', ModItems.HEMPCRETE)
                .unlockedBy(getHasName(ModItems.HEMPCRETE), has(ModItems.HEMPCRETE))
                .save(exporter, id("hemp_planks"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HEMP_BRICK)
                .pattern("##")
                .pattern("##")
                .define('#', ModItems.HEMPCRETE)
                .unlockedBy(getHasName(ModItems.HEMPCRETE), has(ModItems.HEMPCRETE))
                .save(exporter, id("hemp_brick"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.HEMPCRETE_POWDER_BLOCK, 4)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', ModItems.HEMPCRETE)
                .unlockedBy(getHasName(ModItems.HEMPCRETE), has(ModItems.HEMPCRETE))
                .save(exporter, id("hempcrete_powder_block"));

        // Brick -> block of hemp bricks
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.HEMP_BRICKS_BLOCK)
                .pattern("###")
                .pattern("###")
                .pattern("###")
                .define('#', ModItems.HEMP_BRICK)
                .unlockedBy(getHasName(ModItems.HEMP_BRICK), has(ModItems.HEMP_BRICK))
                .save(exporter, id("hemp_bricks_block"));

        // Blocks of hemp bricks + a copper ingot -> Decarboxylator.
        //
        // Deliberately the *block*, not the hemp_brick item: seven of them is 63 bricks, 252
        // hempcrete, 504 hemp stem — hundreds of mature plants. That is the whole point. Edibles
        // are meant to be a late goal, not something a player reaches off their first crop the way
        // a spliff is, and the cost has to be paid in the crop itself rather than in some unrelated
        // ore.
        //
        // The copper ingot sits top-centre, the same grid position as the copper flue on the
        // finished block's model. Keeping a hempdustry-exclusive ingredient in the pattern is also
        // what stops this ever ambiguously matching another mod's machine recipe in a
        // kitchen-sink pack — no other mod can reference hemp bricks.
        //
        // The unlock criterion is the hemp bricks block alone, NOT the copper: copper is early-game
        // and unlocking on it would show the recipe in the book long before the player could
        // plausibly build it, which would undercut the gating this recipe exists to create.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.DECARBOXYLATOR)
                .pattern("BCB")
                .pattern("B B")
                .pattern("BBB")
                .define('B', ModBlocks.HEMP_BRICKS_BLOCK)
                .define('C', Items.COPPER_INGOT)
                .unlockedBy(getHasName(ModBlocks.HEMP_BRICKS_BLOCK), has(ModBlocks.HEMP_BRICKS_BLOCK))
                .save(exporter, id("decarboxylator"));

        // Hempcrete + a cauldron -> Infuser. Same grammar as the Decarboxylator (a vanilla utility
        // block wrapped in a ring of hempdustry material) but built on a Cauldron instead of hemp
        // bricks, which gives the second machine its own visual family and echoes the cauldron rim
        // on its model.
        //
        // Deliberately much cheaper than the Decarboxylator — 36 hemp stem against 504. The gate for
        // this whole pipeline is paid at the Decarboxylator; charging heavily twice for one chain
        // would be punitive, and vanilla doesn't escalate every step either (a blast furnace costs
        // far less than the gear you already had by the time you build one).
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.INFUSER)
                .pattern("HHH")
                .pattern("HCH")
                .pattern("HHH")
                .define('H', ModBlocks.HEMPCRETE_BLOCK)
                .define('C', Items.CAULDRON)
                .unlockedBy(getHasName(ModBlocks.HEMPCRETE_BLOCK), has(ModBlocks.HEMPCRETE_BLOCK))
                .save(exporter, id("infuser"));

        // Planks -> button (redstone)
        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, ModBlocks.HEMP_PLANKS_BUTTON)
                .requires(ModBlocks.HEMP_PLANKS)
                .unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS))
                .save(exporter, id("hemp_planks_button"));

        // ---------------------------------------------------------------------
        // Wood set: boats & signs
        // ---------------------------------------------------------------------
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, ModItems.HEMP_BOAT)
                .group("boat")
                .pattern("# #")
                .pattern("###")
                .define('#', ModBlocks.HEMP_PLANKS)
                .unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS))
                .save(exporter, id("hemp_boat"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.TRANSPORTATION, ModItems.HEMP_CHEST_BOAT)
                .group("chest_boat")
                .requires(Items.CHEST)
                .requires(ModItems.HEMP_BOAT)
                .unlockedBy(getHasName(ModItems.HEMP_BOAT), has(ModItems.HEMP_BOAT))
                .save(exporter, id("hemp_chest_boat"));

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.HEMP_PLANKS_SIGN, 3)
                .group("wooden_sign")
                .pattern("###")
                .pattern("###")
                .pattern(" X ")
                .define('#', ModBlocks.HEMP_PLANKS)
                .define('X', Items.STICK)
                .unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS))
                .save(exporter, id("hemp_planks_sign"));

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.HEMP_PLANKS_HANGING_SIGN, 6)
                .group("hanging_sign")
                .pattern("X X")
                .pattern("###")
                .pattern("###")
                .define('#', ModBlocks.HEMP_PLANKS)
                .define('X', Items.CHAIN)
                .unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS))
                .save(exporter, id("hemp_planks_hanging_sign"));

        // ---------------------------------------------------------------------
        // Wholesome hemp-seed food. No THC in any of this — hemp seed is a food
        // crop in its own right and the mod had nothing to say about it.
        // ---------------------------------------------------------------------

        // Cook the raw thing: vanilla's most-used food verb, and hemp seed had no cooked form.
        // Keyed on the tag so every strain's seed works and a future one needs no new recipe --
        // the unlock has to be tag-based too, or a Lemon Haze-only player never discovers this.
        offerFoodCooking(exporter, "toasted_hemp_seeds", Ingredient.of(ModTags.Items.HEMP_SEEDS),
                ModItems.TOASTED_HEMP_SEEDS, ModTags.Items.HEMP_SEEDS, 0.1F);

        // Seeds bound with honey. The bottle comes back on its own.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.HEMP_FLAPJACK, 2)
                .requires(ModItems.TOASTED_HEMP_SEEDS)
                .requires(ModItems.TOASTED_HEMP_SEEDS)
                .requires(Items.HONEY_BOTTLE)
                .unlockedBy(getHasName(ModItems.TOASTED_HEMP_SEEDS), has(ModItems.TOASTED_HEMP_SEEDS))
                .save(exporter, id("hemp_flapjack"));

        // Hemp seed milk: boil the seed until the husks crack, press the white pulp through a sieve,
        // throw the husks away. The boiling and straining are abstracted into the craft the way
        // vanilla abstracts baking into a grid.
        //
        // ContainerCarried, not shapeless: WATER_BUCKET carries craftRemainder(BUCKET), so a plain
        // recipe would hand an empty bucket back *and* leave one inside the hemp milk. Same
        // duplication bhang had. The bucket carries through instead.
        offerContainerCarried(exporter, id("hemp_milk_bucket"), new ItemStack(ModItems.HEMP_MILK_BUCKET),
                ModTags.Items.HEMP_SEEDS,
                List.of(Ingredient.of(ModTags.Items.HEMP_SEEDS),
                        Ingredient.of(ModTags.Items.HEMP_SEEDS),
                        Ingredient.of(ModTags.Items.HEMP_SEEDS),
                        Ingredient.of(Items.WATER_BUCKET)));

        // Siemieniotka — the Silesian hemp-seed soup eaten at Wigilia, also called konopionka or
        // siemieniec. Hemp milk thickened with flour and sweetened; it is a *sweet* soup, and the
        // sweetener really is sugar (Polish Wikipedia and every Polish recipe source say cukier;
        // English Wikipedia's "honey" is not corroborated anywhere else, so honey went to the
        // flapjack instead). Groats are the traditional accompaniment rather than an ingredient,
        // which is why there is no wheat in here.
        //
        // Simplified in two places, both deliberate: the real thing adds dairy milk on top of the
        // hemp milk, and finishes with a butter roux. Two milk buckets in one recipe is fussy and
        // would put a cow back in the way of a plant-based dish, and the mod's only butter is
        // cannabutter, which would make a wholesome soup psychoactive.
        //
        // One bowl per craft, because every vanilla stew is maxCount 1 and a recipe cannot emit a
        // stack bigger than its item allows. That makes it bowl + ingredients -> one stew, which is
        // exactly vanilla's stew grammar anyway.
        //
        // A whole bucket of hemp milk per bowl looks extravagant until you notice the bucket comes
        // straight back — HEMP_MILK_BUCKET carries craftRemainder(BUCKET) — so the real cost is the
        // three hemp seeds that went into it. Safe alongside the bucket it returns when drunk,
        // because only one of those two things can ever happen to a given bucket.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.SIEMIENIOTKA)
                .requires(Items.BOWL)
                .requires(ModItems.HEMP_MILK_BUCKET)
                .requires(ModItems.HEMP_FLOUR)
                .requires(Items.SUGAR)
                .unlockedBy(getHasName(ModItems.HEMP_MILK_BUCKET), has(ModItems.HEMP_MILK_BUCKET))
                .save(exporter, id("siemieniotka"));

        // ---------------------------------------------------------------------
        // Edibles — cannabutter's first real use.
        //
        // Every one of these is a *fat* recipe: cannabinoids are fat-soluble, which is the whole
        // reason cannabutter exists as a step rather than stirring buds into a bowl. The ladder is
        // dilution — one butter spread across eight cookies, four brownies, seven cake slices, or
        // concentrated into a single dawamesk.
        // ---------------------------------------------------------------------

        // Butter on bread. The cheapest and fastest edible there is -- no hemp flour, no cocoa, no
        // sugar -- and the only one that isn't baked, which is why it keeps a descriptive name
        // rather than joining the Space family.
        //
        // Three to a loaf is not free food: a loaf is 5 nutrition and 6.0 saturation, three slices
        // are 6 and 3.6. Nutrition up, saturation down, and what you actually bought was three
        // doses out of one butter instead of one.
        offerInfusedShapeless(exporter, id("cannabutter_toast"), ModItems.CANNABUTTER_TOAST, 3,
                List.of(Ingredient.of(Items.BREAD), Ingredient.of(ModItems.CANNABUTTER)));

        // Vanilla's cookie is wheat-cocoa-wheat for 8. Same row with hemp flour, plus the butter
        // underneath: the cheapest way into edibles and the most dilute.
        offerInfusedShaped(exporter, id("space_cookie"), ModItems.SPACE_COOKIE, 8,
                Map.of('F', Ingredient.of(ModItems.HEMP_FLOUR),
                       'C', Ingredient.of(Items.COCOA_BEANS),
                       'B', Ingredient.of(ModItems.CANNABUTTER)),
                "FCF", " B ");

        // A brownie is flour, cocoa, sugar and fat — cocoa-forward where the cookie is flour-
        // forward, which is what the pattern says. Four to a batch, so twice a cookie's dose.
        offerInfusedShaped(exporter, id("space_brownie"), ModItems.SPACE_BROWNIE, 4,
                Map.of('C', Ingredient.of(Items.COCOA_BEANS),
                       'F', Ingredient.of(ModItems.HEMP_FLOUR),
                       'S', Ingredient.of(Items.SUGAR),
                       'B', Ingredient.of(ModItems.CANNABUTTER)),
                "CFC", "SBS");

        // Vanilla's cake layout, with the butter taking the middle of the *milk* row:
        //
        //     M B M        vanilla:  A A A     A milk   B sugar
        //     S E S                  B E B     C wheat  E egg
        //     F F F                  C C C
        //
        // The egg stays where vanilla put it. An earlier version spent the egg on the butter, which
        // made this the only cake in the game with no egg in it — and it was the wrong slot to take:
        // egg is the *binder*, milk and butter are both the dairy-fat slot, so swapping butter for a
        // measure of the milk is substituting like for like. It is also the truer recipe. A real
        // cannabutter cake is an ordinary cake batter with the butter swapped, not one with the egg
        // pulled out.
        //
        // Net cost change: one milk out, one egg in. A chicken instead of a third cow-trip, which is
        // what vanilla's cake asks for anyway. Milk is the tag, so hemp milk works here as it does
        // in bhang.
        offerInfusedShaped(exporter, id("space_cake"), ModBlocks.SPACE_CAKE, 1,
                Map.of('M', Ingredient.of(ModTags.Items.MILK_BUCKETS),
                       'S', Ingredient.of(Items.SUGAR),
                       'E', Ingredient.of(Items.EGG),
                       'B', Ingredient.of(ModItems.CANNABUTTER),
                       'F', Ingredient.of(ModItems.HEMP_FLOUR)),
                "MBM", "SES", "FFF");

        // Bhang. The drink, and the only edible that skips cannabutter -- the plant goes straight
        // into the milk and the milk's own fat does the extraction, which is how bhang is actually
        // made. Thousands of years of continuous use in India, drunk at Holi and Maha Shivaratri,
        // still sold in licensed government bhang shops; the least slangy thing in this list.
        //
        // Unwashed hemp on purpose: washing exists for the Infuser's Quality axis and this recipe
        // has no quality axis to spend it on, so each intermediate keeps a distinct destination.
        // TWO hemp for one bucket, and the doubling is the accurate part rather than a tax: milk is
        // ~3.5% fat against butter's ~80%, and you compensate for a weak solvent by putting more
        // plant in, not by accepting less out. It also stops bhang undercutting the butter chain on
        // raw hemp per serving.
        //
        // NOT a plain shapeless recipe: MILK_BUCKET carries craftRemainder(BUCKET), so an ordinary
        // recipe hands the empty bucket straight back -- and since the bhang is itself in a bucket
        // that gives you back on drinking, that is one bucket in and two out. Free iron, repeatable.
        // ContainerCarriedRecipe suppresses the remainder so the bucket carries through: the one you
        // poured the milk from is the one the bhang is in, and it returns exactly once, when drunk.
        // Fixed at the floor of both axes rather than inherited: bhang never touches cannabutter, so
        // there is nothing to transfer. Tier I, Rough -- the crudest preparation in the set.
        offerContainerCarried(exporter, id("bhang_bucket"), dosed(ModItems.BHANG_BUCKET, 1, Quality.ROUGH),
                ModItems.DECARBOXYLATED_HEMP,
                List.of(Ingredient.of(ModItems.DECARBOXYLATED_HEMP),
                        Ingredient.of(ModItems.DECARBOXYLATED_HEMP),
                        Ingredient.of(ModTags.Items.MILK_BUCKETS),
                        Ingredient.of(Items.SUGAR)));

        // Dawamesk. The one edible here with a documented history rather than a folk name: the
        // Algerian confection the Club des Hashischins ate at the Hotel de Lauzun in the 1840s,
        // served to Gautier, Baudelaire, Dumas and Nerval by Moreau de Tours, who was studying it.
        // The real thing is a paste of sugar, orange, cinnamon, cloves, nutmeg, pistachio and
        // almond around the fat -- none of which vanilla has, so sweet berries stand in for the
        // fruit and honey for the spiced syrup. Shapeless, because it is stirred, not baked.
        offerInfusedShapeless(exporter, id("dawamesk"), ModItems.DAWAMESK, 1,
                List.of(Ingredient.of(ModItems.CANNABUTTER), Ingredient.of(Items.SUGAR),
                        Ingredient.of(Items.HONEY_BOTTLE), Ingredient.of(Items.SWEET_BERRIES)));

        // ---------------------------------------------------------------------
        // The two machines' own conversions
        // ---------------------------------------------------------------------
        HolderLookup.RegistryLookup<Strain> strains = Strain.registry(this.registries);
        // These are recipes rather than Java because that is what lets a third-party strain reach
        // the oven, a pack rebalance the chain with KubeJS, and a recipe viewer show either machine
        // at all. Neither goes in the recipe book — it only knows the crafting types — so neither
        // carries an unlock advancement: there would be nothing for it to unlock.
        //
        // Buds come from the built-in strains rather than being named, exactly as the spliff recipes
        // do, so strain #3 is decarboxylatable the moment it exists.
        //
        // Plant strains only: a hash entry's "buds" are resin, and the oven takes plant matter,
        // never resin -- hash is a smoking material and nothing else. And only the plants the oven
        // takes: it turns away a chemotype with neither THC nor CBD (Dud Weed), so a recipe for one
        // would be a page in a viewer that the machine refuses.
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            Strain strain = strains.getOrThrow(key).value();
            if (strain.wildFlower().isEmpty() || !Chemotypes.infusable(strain.traits().chemotype())) {
                continue;
            }
            // A mid bud's worth is the strain's potency base (4 for every strain the mod ships,
            // Ruderalis included), read off the strain at the oven so the bowl and the oven share one
            // number; the count written here is what a viewer or another mod reading the file sees. A
            // bud's band moves it at the oven, on top.
            exporter.accept(id("decarboxylating/" + BuiltInRegistries.ITEM.getKey(strain.buds()).getPath()),
                    new DecarboxylatingRecipe(Ingredient.of(strain.buds()),
                            new ItemStack(ModItems.DECARBOXYLATED_HEMP, strain.traits().potency().base()), true),
                    null);
        }
        // Fan leaf: bulk trim, worth a quarter of a bud, and strain-agnostic like everything else
        // downstream of the oven.
        offerDecarboxylating(exporter, Ingredient.of(ModItems.HEMP_LEAF),
                new ItemStack(ModItems.DECARBOXYLATED_HEMP, DecarboxylatorBlockEntity.LEAF_OUTPUT),
                "hemp_leaf");
        // Schwag: a bud, at half a bud. The oven is the careful heat, so it never makes scorched
        // hemp out of anything -- that is the furnace's product, and schwag burns to it there like
        // any other bud.
        offerDecarboxylating(exporter, Ingredient.of(ModItems.SCHWAG),
                new ItemStack(ModItems.DECARBOXYLATED_HEMP, DecarboxylatorBlockEntity.SCHWAG_OUTPUT),
                "schwag");

        // The furnace's answer to the same heat: ANY PLANT PART, ONE SCORCHED HEMP, ALWAYS ONE.
        //
        // A furnace is not an oven. Cooking hemp that hard drives the THC off and oxidises what is
        // left, so what comes out is worth a quarter of the Decarboxylator's product in the Infuser
        // and drags the grade down (InfuserBlockEntity.SCORCHED_PER_STRENGTH, Quality). That is the
        // point of it: low-grade butter before the 504-stem oven, without the oven ever losing its
        // reason to exist. A bud gives four decarboxylated hemp in there and one scorched hemp here,
        // so the always-one is what keeps the gate honest -- and a bud is still worth more in a pipe
        // than in this furnace, which is the joke a player learns once.
        //
        // Plant matter only, from the same flower filter as the oven's recipes above: hash never
        // smelts, because the family never reaches butter. Furnace only, no smoker or campfire --
        // vanilla keeps those two for food, and the mod's own toasted seeds follow that rule.
        // Vanilla's numbers for the sea pickle and the chorus fruit: 200 ticks, 0.1 experience.
        //
        // The leaf and schwag carry their chemotype per stack, so they get one recipe per chemotype,
        // each taking only its own and writing it into its result: a machine of another mod that
        // copies a furnace recipe's written result (Mekanism's smelter, Create's fan, an oven mod's)
        // makes CBD scorched hemp of a CBD leaf. THC-dominant keeps 2.1's id and writes nothing, so
        // its scorched hemp stacks with 2.1's. The unlock is either of them: a recipe's unlock
        // advancement ORs its criteria.
        for (Chemotype chemotype : Chemotype.values()) {
            // Built by hand, since vanilla's SimpleCookingRecipeBuilder refuses a serializer that is not
            // one of its own four.
            offerScorching(exporter, List.of(ModItems.HEMP_LEAF, ModItems.SCHWAG), chemotype);
        }
        // A bud is its strain's chemotype, so each bud gets a recipe of its own whose result already
        // carries it: a machine of another mod that copies a smelting recipe's result instead of
        // assembling it (Mekanism's smelter on 1.21.x does) still makes CBD scorched hemp of a CBD bud.
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            Strain strain = strains.getOrThrow(key).value();
            if (strain.wildFlower().isPresent()) {
                offerScorching(exporter, strain.buds(), strain.traits().chemotype());
            }
        }

        // NOTHING IN THE HASH FAMILY DECARBOXYLATES, and that is the rule rather than an omission:
        // the oven takes plant matter, the bowl takes resin. Hash is a smoking material and only a
        // smoking material -- it never becomes cannabutter, an edible or anything you swallow.
        //
        // It also settles a question the old hashish -> 32 recipe kept asking badly. A concentrate
        // must not conjure potency, so the oven number had to be exactly what went in; but no
        // multiple of nine hits the bar's whole-batch figure, so the loose piece was always going to
        // be worth a rounded-down pinch and the player was always going to wonder why their
        // concentrate baked to less than its parts. Removing the route removes the question.
        //
        // The fan leaf keeps both of its sinks and they are now a genuine choice rather than a
        // ladder: ~47 leaves is either 47 decarboxylated hemp for the edible chain, or nine
        // smokeable pieces. Different currencies, neither strictly better.

        // Packing nine pieces back into a bar -- vanilla's storage-block grammar, and the reason the
        // fifth cut yields one piece rather than two. A storage block you can only ever destroy is
        // the one storage-block shape vanilla never uses.
        //
        // THERE IS DELIBERATELY NO SHAPELESS UNPACK. Every vanilla storage block has one; this one
        // unpacks by being cut, because the cut is the mechanic. A crafting-grid unpack would make
        // the block, the blade and the durability cost all optional at once.
        offerStampedPack(exporter, RecipeCategory.MISC, ModItems.HASHISH, ModBlocks.HASHISH_BAR, 'H', "hashish_bar");

        // Nine charas rolled into a ball. UNLIKE THE TWO BARS THIS UNPACKS IN THE GRID TOO, and the
        // asymmetry is the point: a bar is cut with a blade because pressing is what a bar is, and
        // charas is never pressed -- you roll it between your palms and you pull it apart the same
        // way. It is also the one member rare enough that a blade toll on top would sting.
        offerStampedPack(exporter, RecipeCategory.MISC, ModItems.CHARAS, ModBlocks.CHARAS_BALL, 'C', "charas_ball");
        offerStampedUnpack(exporter, ModBlocks.CHARAS_BALL, ModItems.CHARAS, "charas_from_charas_ball");

        // The blonde bar packs the same way. Two 3x3 squares of a single material would collide if
        // they were the same material -- they are not, and that is the whole rule (materials.md).
        offerStampedPack(exporter, RecipeCategory.MISC, ModItems.FILTERED_HASHISH, ModBlocks.FILTERED_HASHISH_BAR, 'H', "filtered_hashish_bar");

        // The Sifting Box: vanilla's composter with its two holes filled in. The composter is seven
        // wooden slabs in a U; a sift box is that same slatted box with a screen in it, so filling
        // the U's empty cells with the screen is a deliberate echo rather than a near miss -- and it
        // only lands because these are slabs, not planks.
        //
        // The stack is physically right too. The iron bars sit ABOVE the canvas: a coarse grate you
        // beat the material against, and the fine woven screen underneath that the trichome heads
        // fall through. That is the actual arrangement in a sift box, and it is legible from the
        // recipe alone.
        //
        // One iron bars is a real but small gate, and it is earned -- this is the block that turns
        // waste into a smokeable. The cloth chain (stems -> retting -> fibre -> canvas) was already
        // the main cost; the iron is a nudge, not a wall.
        //
        // The multiset is unique: vanilla's composter is 7 slabs in a different shape with two empty
        // cells, so nothing collides. Note recipe_collisions.py cannot see tags-as-atoms and the
        // composter takes #minecraft:wooden_slabs, which hemp_planks_slab belongs to -- so the
        // scanner reads those two as distinct where a player would not. The extra ingredients are
        // what actually keeps them apart.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.SIFTING_BOX)
                .pattern("PBP")
                .pattern("PCP")
                .pattern("PPP")
                .define('P', ModBlocks.HEMP_PLANKS_SLAB)
                .define('B', Items.IRON_BARS)
                .define('C', ModItems.HEMP_CANVAS)
                .unlockedBy(getHasName(ModItems.HEMP_CANVAS), has(ModItems.HEMP_CANVAS))
                .save(exporter, id("sifting_box"));

        // Any wood, a jaw of slabs over a frame of planks, and the iron of its comb and its hinge. Unlocked by the
        // stem: this is the first work block a hemp farmer has a use for.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.HEMP_BRAKE)
                .pattern("SSS")
                .pattern("PIP")
                .pattern("P P")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(ModItems.HEMP_STEM), has(ModItems.HEMP_STEM))
                .save(exporter, id("hemp_brake"));

        // The grid draws the block: a tub of set hempcrete on two hemp-brick feet, the hoe's handle in it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.MORTAR_TROUGH)
                .pattern("HSH")
                .pattern("HHH")
                .pattern("B B")
                .define('H', ModBlocks.HEMPCRETE_BLOCK)
                .define('S', Items.STICK)
                .define('B', ModItems.HEMP_BRICK)
                .unlockedBy(getHasName(ModBlocks.HEMPCRETE_BLOCK), has(ModBlocks.HEMPCRETE_BLOCK))
                .save(exporter, id("mortar_trough"));

        // One recipe describing the whole tub. Strength and Quality stay in the block entity — they
        // are measurements of the simmer, not of a recipe — but which items play each part is data.
        exporter.accept(id("infusing"), new InfusingRecipe(
                Ingredient.of(ModTags.Items.MILK_BUCKETS),
                Ingredient.of(ModItems.DECARBOXYLATED_HEMP),
                Ingredient.of(ModItems.WASHED_DECARBOXYLATED_HEMP),
                java.util.Optional.of(Ingredient.of(ModItems.SCORCHED_HEMP)),
                new ItemStack(ModItems.CANNABUTTER)), null);

        // The Hemp Press. THE MOD'S OWN MACHINE GRAMMAR IS "a vanilla utility block wrapped in a
        // ring of hempdustry material" -- the Decarboxylator is 8 hemp bricks round a copper ingot,
        // the Infuser 8 hempcrete round a cauldron -- and this follows it: 8 hemp bricks round a
        // PISTON, which is the vanilla block whose whole job is to press something. A player reading
        // the grid knows what this does before it has a tooltip.
        //
        // Hemp bricks rather than hempcrete puts it in the Decarboxylator's visual family, which is
        // right: those two are the mod's heated blocks. The multiset differs from the
        // Decarboxylator's by the piston, so the two cannot collide.
        //
        // Unlocked by hemp bricks, like the Decarboxylator. The press is now on the path to ANY
        // hashish at all, so gating its discovery behind an endgame item would hide the block a
        // player needs in order to reach the endgame.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.HEMP_PRESS)
                .pattern("BBB")
                .pattern("BPB")
                .pattern("BBB")
                .define('B', ModBlocks.HEMP_BRICKS_BLOCK)
                .define('P', Items.PISTON)
                .unlockedBy(getHasName(ModBlocks.HEMP_BRICKS_BLOCK), has(ModBlocks.HEMP_BRICKS_BLOCK))
                .save(exporter, id("hemp_press"));

        // A pot of hemp brick with soil in it, in the shape a flower pot is drawn. Any dirt: rooted,
        // coarse, mud, moss, or a modded soil in the tag. Unlocks on the brick, like the press.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.GROW_POT)
                .pattern("B B")
                .pattern("BDB")
                .pattern(" B ")
                .define('B', ModItems.HEMP_BRICK)
                .define('D', ItemTags.DIRT)
                .unlockedBy(getHasName(ModItems.HEMP_BRICK), has(ModItems.HEMP_BRICK))
                .save(exporter, id("grow_pot"));

        // A redstone lamp in a copper housing (vanilla's copper bulb is the precedent) behind an
        // amethyst lens — purple, the colour every LED grow light is. The lamp needs glowstone, so
        // the Nether gates the best light, which is what lets it pay +2 buds.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.GROW_LAMP)
                .pattern("CAC")
                .pattern("ALA")
                .pattern("CAC")
                .define('C', Items.COPPER_INGOT)
                .define('A', Items.AMETHYST_SHARD)
                .define('L', Items.REDSTONE_LAMP)
                .unlockedBy(getHasName(Items.REDSTONE_LAMP), has(Items.REDSTONE_LAMP))
                .save(exporter, id("grow_lamp"));

        // A box fan: a copper housing round an iron motor, wired with redstone. No Nether part, on purpose:
        // the fan is the first answer to a grow room's still air, and comes before the Grow Lamp's glowstone.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.GROW_FAN)
                .pattern("CRC")
                .pattern("CIC")
                .pattern(" R ")
                .define('C', Items.COPPER_INGOT)
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .save(exporter, id("grow_fan"));

        // A copper coil in an iron cabinet, and a sponge for the desiccant: the ocean monument's, of which one
        // monument gives dozens, so the dry room is a step a player takes after the sea.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.DEHUMIDIFIER)
                .pattern("ICI")
                .pattern("CSC")
                .pattern("IRI")
                .define('I', Items.IRON_INGOT)
                .define('C', Items.COPPER_INGOT)
                .define('S', Items.SPONGE)
                .define('R', Items.REDSTONE)
                .unlockedBy(getHasName(Items.SPONGE), has(Items.SPONGE))
                .save(exporter, id("dehumidifier"));

        // A hair hygrometer, with a hemp fibre for the hair: it swells in damp air and moves the needle. A copper
        // case, a glass face, and redstone for the comparator.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.HYGROMETER)
                .pattern(" G ")
                .pattern("CFC")
                .pattern(" R ")
                .define('G', Items.GLASS_PANE)
                .define('C', Items.COPPER_INGOT)
                .define('F', ModItems.HEMP_FIBER)
                .define('R', Items.REDSTONE)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("hygrometer"));

        // A germicidal tube is fused quartz (glass stops UV-C), in the Grow Lamp's copper housing and grid, with a
        // redstone dust for its ballast. Nether quartz gates it behind the Nether as the Grow Lamp's glowstone gates
        // that one; no glowstone, because the lamp gives no light.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.UVC_LAMP)
                .pattern("CQC")
                .pattern("QRQ")
                .pattern("CQC")
                .define('C', Items.COPPER_INGOT)
                .define('Q', Items.QUARTZ)
                .define('R', Items.REDSTONE)
                .unlockedBy(getHasName(Items.QUARTZ), has(Items.QUARTZ))
                .save(exporter, id("uvc_lamp"));

        // A Grow Pot plumbed into a copper reservoir with a pump in it. Copper is the mod's
        // electrical metal (the lamp's housing, and vanilla's own copper bulb); the redstone is the
        // pump, which is also what the block needs a signal for once it is placed.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.HYDRO_TRAY)
                .pattern("CRC")
                .pattern("CPC")
                .define('C', Items.COPPER_INGOT)
                .define('R', Items.REDSTONE)
                .define('P', ModBlocks.GROW_POT)
                .unlockedBy(getHasName(ModBlocks.GROW_POT), has(ModBlocks.GROW_POT))
                .save(exporter, id("hydro_tray"));

        // ---------------------------------------------------------------------
        // The Hemp Press's conversions
        // ---------------------------------------------------------------------
        // ALL FOUR ARE 1:1, WHICH IS THE FURNACE'S GRAMMAR AND NOT AN ACCIDENT. Every vanilla
        // machine is one item in, one item out, per cycle; N-into-1 is what the crafting GRID is
        // for. So the press never makes a bar -- nine pressed pieces make a bar in the grid, exactly
        // as nine ingots make a block.
        //
        // KIEF -> HASHISH is the step the mod was missing entirely. In the trade the powder under
        // the screen is kief, and it is *pressed with heat* to become hashish -- two steps and two
        // tools. The Sifting Box used to do both, which was only ever defensible while there was no
        // press. Now there is one, and the vessel makes powder.
        offerPressing(exporter, Ingredient.of(ModItems.KIEF),
                new ItemStack(ModItems.HASHISH), "hashish");

        // The washed powder presses to the blonde slab. Same step, cleaner input -- and the
        // cleanliness is the whole payoff for the ice room, cashed out here as filtered hashish's
        // halved green-out rather than as a bigger number.
        offerPressing(exporter, Ingredient.of(ModItems.BUBBLE_HASH),
                new ItemStack(ModItems.FILTERED_HASHISH), "filtered_hashish");

        // The dry road's blonde, pressed. It lands on the SAME item the washed powder does, because
        // the two buy the same thing -- smoothness, which is the only purity axis the mod has -- and
        // pressing is pressing. What separates the roads is price, not product: see
        // SiftingBoxBlock.KIEF_CHANCE, which is where the dry one is made to hurt.
        offerPressing(exporter, Ingredient.of(ModItems.FILTERED_KIEF),
                new ItemStack(ModItems.FILTERED_HASHISH), "filtered_hashish_from_filtered_kief");

        // Rosin, 1:1. Pressing hash is the highest-yield step in the whole chain -- 60-90% in life,
        // against 10-30% off flower -- so near enough one for one is the honest number, and it is
        // what makes the tree worth building: one filtered hashish becomes one rosin, and one rosin
        // fills a bong on its own where three filtered hashish would have been needed.
        //
        // FILTERED HASHISH ONLY. Pressing plain hashish, charas, kief or flower is deliberately not
        // a recipe -- not "it yields less", it simply is not offered. That makes the ice room the
        // hard gate on the whole concentrate tier, which is what justifies building one; and it
        // keeps the press to one thing to learn per input, with no second route that exists only to
        // be worse than the first.
        offerPressing(exporter, Ingredient.of(ModItems.FILTERED_HASHISH),
                new ItemStack(ModItems.ROSIN, HempPressBlockEntity.ROSIN_OUTPUT),
                "rosin");

        // Breaking, scutching and combing: the stalk comes apart into its fibre and its woody core. Half again
        // what the grid gives a dry stalk and better still on a retted one, for a block and four strokes; the
        // grid keeps its own recipes, so there is fibre before there is a brake.
        offerBreaking(exporter, ModItems.HEMP_STEM, BROKEN_FIBER, "hemp_stem");
        offerBreaking(exporter, ModItems.RETTED_HEMP_STEM, BROKEN_RETTED_FIBER, "retted_hemp_stem");

        // Eight in the grid make four hempcrete from stems and two from hurds. The trough makes half as much
        // again for its water, and twice as much with lime.
        offerMixing(exporter, ModItems.HEMP_STEM, 6, 8, "hemp_stem");
        offerMixing(exporter, ModItems.HEMP_HURDS, 3, 4, "hemp_hurds");

        // Lime is burnt limestone, and calcite and dripstone are what vanilla has of that. Dripstone grows back,
        // so lime never runs out.
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(Items.CALCITE, Items.DRIPSTONE_BLOCK), RecipeCategory.MISC,
                        ModItems.QUICKLIME, 0.1F, 200)
                .unlockedBy(getHasName(Items.CALCITE), has(Items.CALCITE))
                .unlockedBy(getHasName(Items.DRIPSTONE_BLOCK), has(Items.DRIPSTONE_BLOCK))
                .save(exporter, id("quicklime"));

        // ---------------------------------------------------------------------
        // The Sifting Box's screens
        // ---------------------------------------------------------------------
        // One recipe per tag, at the rates the box has always run: buds fill a batch in seven, Beldia's
        // resinous buds in four, fan leaf in about 47, and kief re-sifts at about three to one. Buds read
        // their resin step at one level a bud, times the step's sieve factor in the genetics; leaves and
        // kief carry none. What a batch becomes is the box's, not the recipe's: see SiftingRecipe.
        offerSifting(exporter, ofTag(ModTags.Items.SIFTABLE_FLOWER), SiftingBoxBlock.Content.PLANT,
                SiftingBoxBlock.FLOWER_CHANCE, Optional.of(SiftingBoxBlock.FLOWER_CHANCE), "flower");
        offerSifting(exporter, ofTag(ModTags.Items.SIFTABLE_RESINOUS), SiftingBoxBlock.Content.PLANT,
                SiftingBoxBlock.RESINOUS_CHANCE, Optional.of(SiftingBoxBlock.FLOWER_CHANCE), "resinous");
        offerSifting(exporter, ofTag(ModTags.Items.SIFTABLE_TRIM), SiftingBoxBlock.Content.PLANT,
                SiftingBoxBlock.TRIM_CHANCE, Optional.empty(), "trim");
        offerSifting(exporter, ofTag(ModTags.Items.SIFTABLE_KIEF), SiftingBoxBlock.Content.KIEF,
                SiftingBoxBlock.KIEF_CHANCE, Optional.empty(), "kief");

        // ---------------------------------------------------------------------
        // Moon rocks
        // ---------------------------------------------------------------------
        // A bud, dipped in rosin, rolled in resin. Three tiers of the mod's own chain in one item,
        // and it needs no invention at all -- it is what a moon rock is.
        //
        // ONE ROSIN COATS THREE. Three buds, one rosin and three pinches of coat make three moon
        // rocks: a little oil goes over several nugs. Each rock carries what one always has (the
        // plant at MOON_ROCK_DOSE, the coat at 1); only the rosin is shared. Seven items fit the grid.
        //
        // THE COAT IS A CHOICE, AND IT IS THE ONLY ONE. Whatever you roll it in rides along in the
        // load as a second entry, so the coat decides the moon rock's signature while the plant
        // decides everything else. That is three recipes per strain and zero lines of code --
        // SmokeContents already carries a two-entry load and already names the hash half.
        //
        // A COAT MAY BE GIVEN LOOSE OR PRESSED, and it is the same coat either way. Pressing changes
        // a powder's shape and not its chemistry, so kief stands in for hashish, and bubble hash and
        // filtered kief both stand in for filtered hashish -- one Ingredient each rather than a
        // recipe each. That is vanilla's coal-or-charcoal grammar, not a shortcut needing a
        // counterweight: a loose coat saves exactly one press cycle and no material at all, which is
        // why none of them carries a penalty. There is nothing to penalise.
        //
        // Shapeless, because you are coating a nug rather than laying anything out, as vanilla's
        // waxing with honeycomb is shapeless; the stamped recipe carries the result's components.
        // Every multiset differs by the bud or by the coat, so none of them can collide.
        //
        // Unlocked by the rosin: by the time a player has any, they have had the buds and the resin
        // for a long while, and the rosin is the piece that was missing.
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            Holder.Reference<Strain> strain = strains.getOrThrow(key);
            if (strain.value().wildFlower().isEmpty()) {
                continue;
            }
            offerMoonRock(exporter, strain, strains.getOrThrow(ModStrains.HASHISH), "hashish",
                    Ingredient.of(ModItems.HASHISH, ModItems.KIEF));
            offerMoonRock(exporter, strain, strains.getOrThrow(ModStrains.FILTERED_HASHISH), "filtered_hashish",
                    Ingredient.of(ModItems.FILTERED_HASHISH, ModItems.BUBBLE_HASH,
                            ModItems.FILTERED_KIEF));
            offerMoonRock(exporter, strain, strains.getOrThrow(ModStrains.CHARAS), "charas",
                    Ingredient.of(ModItems.CHARAS));
        }

        // ---------------------------------------------------------------------
        // Smoking gear
        // ---------------------------------------------------------------------
        // Rolling a spliff: N buds over N paper gives a level-N joint, one recipe per strain per
        // dose. Unlike packing a device, these can be plain shaped recipes — a spliff has no
        // durability or enchantments to carry across — so they stay recipe-book and JEI visible.
        //
        // They cannot collide with each other because the ingredient *counts* differ, which is the
        // same disambiguation vanilla relies on and the rule that caught green wool vs. canvas.
        // Paper scaling with dose is deliberate: it is the second resource that stops a level-III
        // spliff undercutting a bong, which gets four hits out of the same three buds.
        // Built-in strains only, the same boundary the art takes: a datapack can define a strain
        // but it cannot ship a recipe file for it either.
        //
        // Plants only. A hash-family strain has no flower, and a joint of pure hash would have
        // nothing to burn -- this mod has no tobacco. Hash rolls into a spliff alongside two buds
        // instead, which is the six hand-built recipes further down.
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            Holder.Reference<Strain> strain = strains.getOrThrow(key);
            if (strain.value().wildFlower().isEmpty()) {
                continue;
            }
            for (int dose = 1; dose <= ModItems.SPLIFF_MAX_DOSE; dose++) {
                offerSpliff(exporter, strain, dose);
            }
            // ...and the hash spliffs. Two doses, one pinch of hash in each:
            //
            //   BH / PP   dose 2 -- one bud, one pinch
            //   BHB / PPP dose 3 -- two buds with the pinch between them
            //
            // The hash always sits in the MIDDLE of the bud row, which is what a rolled joint looks
            // like: you lay the hash along the middle of the tobacco (here, the flower) rather than
            // at one end, or it burns unevenly and falls out. At dose 2 there is no middle, so it
            // simply sits beside its bud.
            //
            // Paper scales with dose exactly as the plain spliff's does -- that second resource is
            // what stops a level-III spliff undercutting a bong -- so these can never collide with
            // the plain recipes, whose rows are all buds.
            //
            // Deliberately NOT a full dose ladder: there is no 1 bud + 2 hash. Hash's sweet spot is
            // one piece, since Resistance is the only buff in the family that scales (Hunger does
            // too, but it is a cost), so a second pinch would buy almost nothing and double the recipe count again.
            //
            // A CONCENTRATE IS NOT A PINCH, so rosin is excluded and anything like it will be too.
            // dosePerItem > 1 is the mod-wide spelling of "one of these is a whole bowl": a paper
            // has no hot surface to vaporise it off, and rolling one in as a dose-1 additive would
            // quietly undercut the bong exclusive that is the entire reason the Press exists.
            for (ResourceKey<Strain> hashKey : ModStrains.BUILT_IN) {
                Holder.Reference<Strain> hash = strains.getOrThrow(hashKey);
                if (hash.value().wildFlower().isPresent() || hash.value().dosePerItem() > 1) {
                    continue;
                }
                offerHashSpliff(exporter, strain, hash, 1);
                offerHashSpliff(exporter, strain, hash, 2);
            }
        }

        // Schwag rolls on its own like any bud -- the schwag joint is the archetype -- but it is not
        // a plant strain, so the loop above never sees it, and nothing rolls it in with hash: coating
        // or cutting junk with resin is a waste of the resin.
        Holder.Reference<Strain> schwag = strains.getOrThrow(ModStrains.SCHWAG);
        for (int dose = 1; dose <= ModItems.SPLIFF_MAX_DOSE; dose++) {
            offerSpliff(exporter, schwag, dose);
        }

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.WOODEN_PIPE)
                .pattern("P  ")
                .pattern("SSS")
                .define('P', ItemTags.PLANKS)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.STICK), has(Items.STICK))
                .save(exporter, id("wooden_pipe"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.BONG)
                .pattern(" PI")
                .pattern("GWG")
                .pattern(" G ")
                .define('P', Blocks.GLASS_PANE)
                .define('I', Items.IRON_NUGGET)
                .define('G', Blocks.GLASS)
                .define('W', Items.WATER_BUCKET)
                .unlockedBy(getHasName(Blocks.GLASS), has(Blocks.GLASS))
                .group("bong")
                .save(exporter, id("bong"));

        // The same shape in every other glass, one recipe per colour the way vanilla's dyed
        // bundles are -- and grouped, so the recipe book gives all eighteen one button, as it does
        // beds and banners. The pane is the matching stained pane; vanilla makes no tinted pane, so
        // the tinted bong takes a plain one. No two share an ingredient multiset: the glass differs.
        for (Item bong : ModItems.COLORED_BONGS) {
            String name = BuiltInRegistries.ITEM.getKey(bong).getPath();
            String color = name.substring(0, name.length() - "_bong".length());
            boolean tinted = color.equals("tinted");
            Item glass = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(tinted ? "tinted_glass" : color + "_stained_glass"));
            Item pane = tinted ? Items.GLASS_PANE : BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color + "_stained_glass_pane"));
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, bong)
                    .pattern(" PI")
                    .pattern("GWG")
                    .pattern(" G ")
                    .define('P', pane)
                    .define('I', Items.IRON_NUGGET)
                    .define('G', glass)
                    .define('W', Items.WATER_BUCKET)
                    .unlockedBy(getHasName(glass), has(glass))
                    .group("bong")
                    .save(exporter, id(name));
        }

        // Iron chamber, a redstone heating element, and a hemp-plank body. Redstone is in the CRAFT
        // and not in the bowl, which is what the name promises: no vanilla "Redstone X" burns
        // redstone as fuel — the Torch, Lamp, Repeater and Comparator are every one of them crafted
        // with it and none of them consume it. Packing a vaporizer is therefore bud + device,
        // exactly as it is for the pipe and bong, and PackingRecipe needed no change at all.
        //
        // The hemp planks are the anti-collision guard, the same rule the Decarboxylator's recipe
        // above records: no other mod can reference hempdustry:hemp_planks, so this pattern cannot
        // ambiguously match somebody else's in a kitchen-sink pack. They also earn the slot on their
        // own — wooden-bodied dry-herb vaporizers are the iconic form of the thing.
        //
        // Unlock on the hemp planks rather than the iron: iron is early and unlocking on it would
        // put this in the recipe book long before a player could plausibly build it.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.VAPORIZER)
                .pattern(" I ")
                .pattern("IRI")
                .pattern(" P ")
                .define('I', Items.IRON_INGOT)
                .define('R', Items.REDSTONE)
                .define('P', ModBlocks.HEMP_PLANKS)
                .unlockedBy(getHasName(ModBlocks.HEMP_PLANKS), has(ModBlocks.HEMP_PLANKS))
                .save(exporter, id("vaporizer"));

        // Pack an empty device with a strain's buds in the crafting grid. Special recipe so the
        // device's durability + enchantments carry over onto the packed result (see PackingRecipe).
        SpecialRecipeBuilder.special(PackingRecipe::new).save(exporter, id("packing"));

        // The Stash Jar: a glass bottle's shape with a hemp planks slab for a lid. The slab is named by
        // id, so no other mod's jar (glass under its own slab) can share the grid. Its cost sits beside
        // a vanilla bundle's: three glass and a slab.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.STASH_JAR)
                .pattern(" S ")
                .pattern("G G")
                .pattern(" G ")
                .define('S', ModBlocks.HEMP_PLANKS_SLAB)
                .define('G', TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "glass_blocks/colorless")))
                .unlockedBy(getHasName(ModBlocks.HEMP_PLANKS_SLAB), has(ModBlocks.HEMP_PLANKS_SLAB))
                .save(exporter, id("stash_jar"));
        // One size up with its stash kept: a ring of eight gold ingots, then of diamonds around the
        // Gilded jar. Special, because the result carries the jar's contents (StashJarUpgradeRecipe).
        SpecialRecipeBuilder.special(StashJarUpgradeRecipe::new).save(exporter, id("stash_jar_upgrade"));
        // Then netherite, the way diamond gear goes: vanilla's own smithing recipe, which hands the Diamond
        // jar's components (its stash, a name) to the result, so the recipe book shows it like any other.
        // The addition is the netherite ingot, as in this version's own netherite upgrades.
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                        Ingredient.of(ModBlocks.DIAMOND_STASH_JAR), Ingredient.of(Items.NETHERITE_INGOT),
                        RecipeCategory.DECORATIONS, ModBlocks.NETHERITE_STASH_JAR.asItem())
                .unlocks("has_netherite_ingot", has(Items.NETHERITE_INGOT))
                .save(exporter, id("netherite_stash_jar_smithing"));

        // ---------------------------------------------------------------------
        // Hemp fiber armor set
        // ---------------------------------------------------------------------
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.HEMP_BEANIE)
                .pattern("###")
                .pattern("# #")
                .define('#', ModTags.Conventional.FIBER_HEMP)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("hemp_beanie"));

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.HEMP_SHIRT)
                .pattern("# #")
                .pattern("###")
                .pattern("###")
                .define('#', ModTags.Conventional.FIBER_HEMP)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("hemp_shirt"));

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.HEMP_HAREM_PANTS)
                .pattern("###")
                .pattern("# #")
                .pattern("# #")
                .define('#', ModTags.Conventional.FIBER_HEMP)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("hemp_harem_pants"));

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.FLIP_FLOPS)
                .pattern("# #")
                .pattern("# #")
                .define('#', ModTags.Conventional.FIBER_HEMP)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("flip_flops"));

        // ---------------------------------------------------------------------
        // Edibles & fiber by-products (hemp as an ingredient for vanilla items)
        // ---------------------------------------------------------------------
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, ModItems.HEMP_FLOUR)
                .requires(ModTags.Items.HEMP_SEEDS)
                .unlockedBy("has_hemp_seeds", has(ModTags.Items.HEMP_SEEDS))
                .save(exporter, id("hemp_flour"));

        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.BREAD)
                .pattern(" W ")
                .pattern("###")
                .define('W', Items.WATER_BUCKET)
                .define('#', ModItems.HEMP_FLOUR)
                .unlockedBy(getHasName(ModItems.HEMP_FLOUR), has(ModItems.HEMP_FLOUR))
                .save(exporter, id("bread"));

        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.COOKIE, 4)
                .pattern("#C#")
                .define('#', ModItems.HEMP_FLOUR)
                .define('C', Items.COCOA_BEANS)
                .unlockedBy(getHasName(ModItems.HEMP_FLOUR), has(ModItems.HEMP_FLOUR))
                .save(exporter, id("cookie"));

        // Vanilla's cake, poured from hemp milk. Cake is the *only* vanilla recipe that uses a milk
        // bucket at all, so this one recipe is what makes "hemp milk works wherever milk works" a
        // true statement rather than a mod-internal courtesy. Same standing rule the cloth chain
        // follows: hemp milk substitutes where vanilla uses milk. It still wants an egg, so this is
        // not a cow-and-chicken-free cake — it is a cow-free one.
        //
        // The milk slot is hemp milk BY ITEM, never #hempdustry:milk_buckets, and that is not a
        // style choice. The tag contains minecraft:milk_bucket, so a tagged version of this recipe
        // would match a grid of three cow milk — exactly what vanilla's own cake recipe matches —
        // and two recipes that can match the same grid means one of them silently never fires. It
        // is also the one collision scripts/recipe_collisions.py cannot see, since it compares tags
        // as opaque atoms. Mixing cow and hemp milk in one cake is the price, and it is the right
        // price to pay.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("###")
                .define('M', ModItems.HEMP_MILK_BUCKET)
                .define('S', Items.SUGAR)
                .define('E', Items.EGG)
                .define('#', Items.WHEAT)
                .unlockedBy(getHasName(ModItems.HEMP_MILK_BUCKET), has(ModItems.HEMP_MILK_BUCKET))
                .save(exporter, id("cake"));

        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.HEMP_STEM), RecipeCategory.MISC, Items.GREEN_DYE, 1.0F, 200)
                .group("dye")
                .unlockedBy(getHasName(ModItems.HEMP_STEM), has(ModItems.HEMP_STEM))
                .save(exporter, id("green_dye"));

        // No 4 fibre -> green wool recipe. It collided byte for byte with the canvas recipe above,
        // and only one of two identical crafting recipes can ever fire. The 2x2 square of a fibre
        // is canvas's, matching vanilla's 4 string -> wool; green wool is still reachable the way
        // vanilla builds every dyed wool — fibre -> string -> white wool, dyed with the green dye
        // this mod already smelts out of hemp stem.

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STRING)
                .requires(ModItems.HEMP_FIBER)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("string"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.PAPER, 2)
                .pattern("###")
                .define('#', ModTags.Conventional.FIBER_HEMP)
                .unlockedBy(getHasName(ModItems.HEMP_FIBER), has(ModItems.HEMP_FIBER))
                .save(exporter, id("paper"));

        // The bed hemp wool makes: vanilla's own bed recipe, with hemp wool where each vanilla bed
        // has its wool. It takes the grid over from the hemp-wool white bed this used to make —
        // two recipes on one grid collide, and only one of them could ever be crafted.
        bedFromPlanksAndWool(exporter, ModBlocks.HEMP_BED, ModBlocks.HEMP_WOOL);

        // Any vanilla bed dyes into any other colour, but vanilla's sixteen dyeing recipes name the
        // fifteen other beds one by one rather than a tag, so none of them will ever take a hemp
        // bed. These are the same recipes with the hemp bed as the ingredient they are missing, and
        // white dye is now how hemp wool becomes a white bed.
        for (DyeColor color : ModBlocks.DYE_ORDER) {
            Item bed = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getSerializedName() + "_bed"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, bed)
                    .requires(DyeItem.byColor(color))
                    .requires(ModBlocks.HEMP_BED)
                    .group("bed_dye")
                    .unlockedBy(getHasName(ModBlocks.HEMP_BED), has(ModBlocks.HEMP_BED))
                    .save(exporter, id(color.getSerializedName() + "_bed_from_hemp_bed"));
        }


        // Shapeless, matching vanilla's own book recipe. The leather in a book is the *cover*, and
        // cloth-bound hardbacks are entirely ordinary — so canvas reads right there. Combined with
        // the hemp paper above it makes the book hemp all the way through, which is a better joke
        // than it is a stretch: the Gutenberg Bible was printed on hemp paper in 1456, hemp supplied
        // over 70% of paper before 1883, and it is still what bible paper and cigarette paper are.
        //
        // This is the canvas recipe with real reach, and it was a deliberate call rather than a
        // freebie. Books gate enchanting through bookshelves, so this takes cows off
        // the critical path for an enchanting setup and cascades to lecterns and chiseled bookshelves.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BOOK)
                .requires(Items.PAPER)
                .requires(Items.PAPER)
                .requires(Items.PAPER)
                .requires(ModItems.HEMP_CANVAS)
                .unlockedBy(getHasName(ModItems.HEMP_CANVAS), has(ModItems.HEMP_CANVAS))
                .save(exporter, id("book"));

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.FLOWER_POT)
                .pattern("# #")
                .pattern(" # ")
                .define('#', ModItems.HEMP_BRICK)
                .unlockedBy(getHasName(ModItems.HEMP_BRICK), has(ModItems.HEMP_BRICK))
                .save(exporter, id("flower_pot"));

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.STICK)
                .pattern("#")
                .pattern("#")
                .define('#', ModItems.HEMP_STEM)
                .unlockedBy(getHasName(ModItems.HEMP_STEM), has(ModItems.HEMP_STEM))
                .save(exporter, id("stick_from_stem"));
        // No stick recipe of our own for hemp planks: they are #minecraft:planks, so vanilla's makes
        // four from them like any planks. A "2 hemp planks -> 6" recipe used to sit here on the same
        // grid as vanilla's, and which one crafted depended on the recipe book or the hand.

        // ---------------------------------------------------------------------
        // Hempcrete-dyed concrete powders (8 hempcrete + 1 dye -> 4 powder).
        // Blue/brown dye assignments are corrected here (the hand-written JSONs
        // had them swapped).
        // ---------------------------------------------------------------------
        offerConcretePowder(exporter, Items.WHITE_DYE, Items.WHITE_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.ORANGE_DYE, Items.ORANGE_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.MAGENTA_DYE, Items.MAGENTA_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.LIGHT_BLUE_DYE, Items.LIGHT_BLUE_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.YELLOW_DYE, Items.YELLOW_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.LIME_DYE, Items.LIME_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.PINK_DYE, Items.PINK_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.GRAY_DYE, Items.GRAY_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.LIGHT_GRAY_DYE, Items.LIGHT_GRAY_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.CYAN_DYE, Items.CYAN_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.PURPLE_DYE, Items.PURPLE_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.BLUE_DYE, Items.BLUE_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.BROWN_DYE, Items.BROWN_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.GREEN_DYE, Items.GREEN_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.RED_DYE, Items.RED_CONCRETE_POWDER);
        offerConcretePowder(exporter, Items.BLACK_DYE, Items.BLACK_CONCRETE_POWDER);
    }

    private void offerConcretePowder(RecipeOutput exporter, ItemLike dye, ItemLike result) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, result, 4)
                .requires(ModItems.HEMPCRETE, 8)
                .requires(dye)
                .group("hempdustry_concrete_powder")
                .unlockedBy(getHasName(ModItems.HEMPCRETE), has(ModItems.HEMPCRETE))
                .save(exporter, id(BuiltInRegistries.ITEM.getKey(result.asItem()).getPath()));
    }

    /**
     * The furnace recipe of the leaf and schwag of one chemotype: {@code scorched_hemp} for THC-dominant
     * (2.1's id, which advancements and recipe books may name), {@code scorched_hemp_<chemotype>} for the
     * others. Its ingredient takes only that chemotype, and its result is written with it.
     */
    private static void offerScorching(RecipeOutput exporter, List<ItemLike> inputs, Chemotype chemotype) {
        ResourceLocation recipeId = id(chemotype == Chemotype.THC_DOMINANT
                ? "scorched_hemp" : "scorched_hemp_" + chemotype.getSerializedName());
        StampedSmeltingRecipe recipe = new StampedSmeltingRecipe("", CookingBookCategory.MISC,
                Ingredient.of(inputs.toArray(ItemLike[]::new)), scorchedHemp(chemotype), 0.1F, 200, Optional.of(chemotype));
        Advancement.Builder unlock = exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId));
        for (ItemLike input : inputs) {
            unlock.addCriterion(getHasName(input), has(input));
        }
        exporter.accept(recipeId, recipe, unlock
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/misc/")));
    }

    /** One scorched hemp of {@code chemotype}: no component for THC-dominant, the absent default. */
    private static ItemStack scorchedHemp(Chemotype chemotype) {
        DataComponentPatch.Builder stamp = DataComponentPatch.builder();
        if (chemotype != Chemotype.THC_DOMINANT) {
            stamp.set(ModComponents.CHEMOTYPE, chemotype);
        }
        ItemStack result = new ItemStack(ModItems.SCORCHED_HEMP);
        result.applyComponents(stamp.build());
        return result;
    }

    /**
     * One bud's furnace recipe, {@code scorched_hemp_from_<bud>}: one scorched hemp carrying the bud's
     * strain's chemotype in its result, so the recipe's own result is right even read without its
     * assemble. Still stamped: a datapack moving a strain's chemotype moves what the furnace makes.
     * Built by hand, as the moon rocks are: the cooking builder's result carries no components.
     */
    private static void offerScorching(RecipeOutput exporter, Item bud, Chemotype chemotype) {
        ResourceLocation recipeId = id("scorched_hemp_from_" + BuiltInRegistries.ITEM.getKey(bud).getPath());
        StampedSmeltingRecipe recipe = new StampedSmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(bud),
                scorchedHemp(chemotype), 0.1F, 200);
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(getHasName(bud), has(bud))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/misc/")));
    }

    /**
     * One tray-load in the Decarboxylator. Named {@code decarboxylating/<input>} so the folder reads
     * as the machine's whole recipe list, and so a datapack overriding one of ours knows where to
     * put the file.
     *
     * <p>No unlock advancement: machine recipes are not in the recipe book, so there is nothing an
     * advancement could reveal. See {@code DecarboxylatingRecipe}.
     */
    private static void offerDecarboxylating(RecipeOutput exporter, Ingredient input,
                                             ItemStack result, String name) {
        exporter.accept(id("decarboxylating/" + name), new DecarboxylatingRecipe(input, result), null);
    }

    /** One batch in the Mortar Trough, named {@code mixing/<the hemp>}. See {@link MixingRecipe}. */
    private static void offerMixing(RecipeOutput exporter, ItemLike hemp, int hempcrete, int limed, String name) {
        exporter.accept(id("mixing/" + name), new MixingRecipe(Ingredient.of(hemp),
                new ItemStack(ModItems.HEMPCRETE, hempcrete), new ItemStack(ModItems.HEMPCRETE, limed)), null);
    }

    /** One stalk on the Hemp Brake, named {@code breaking/<the stalk>}. See {@link BreakingRecipe}. */
    private static void offerBreaking(RecipeOutput exporter, ItemLike stalk, int fiber, String name) {
        exporter.accept(id("breaking/" + name), new BreakingRecipe(Ingredient.of(stalk),
                List.of(new ItemStack(ModItems.HEMP_FIBER, fiber), new ItemStack(ModItems.HEMP_HURDS))), null);
    }

    /**
     * One input of the Sifting Box. Named {@code sifting/<what it takes>}, so a datapack moving one rate
     * overrides that file alone. See {@link SiftingRecipe}.
     */
    private static void offerSifting(RecipeOutput exporter, Ingredient input, SiftingBoxBlock.Content screen, float levels,
                              Optional<Float> resinLevels, String name) {
        exporter.accept(id("sifting/" + name), new SiftingRecipe(input, screen, levels, resinLevels), null);
    }

    /**
     * One squeeze in the Hemp Press. Named {@code pressing/<output>} so the folder reads as the
     * machine's whole recipe list, and so a datapack overriding one of ours knows where to put it.
     *
     * <p>No unlock advancement: machine recipes are not in the recipe book, so there is nothing an
     * advancement could reveal. See {@link PressingRecipe}.
     */
    private static void offerPressing(RecipeOutput exporter, Ingredient input, ItemStack result, String name) {
        exporter.accept(id("pressing/" + name), new PressingRecipe(input, result), null);
    }

    /** {@link ModItems#MOON_ROCK_BATCH} buds of {@code strain}, one rosin and as many {@code coat}. */
    private static NonNullList<Ingredient> moonRockIngredients(Holder.Reference<Strain> strain, Ingredient coat) {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (int i = 0; i < ModItems.MOON_ROCK_BATCH; i++) {
            ingredients.add(Ingredient.of(strain.value().buds()));
        }
        ingredients.add(Ingredient.of(ModItems.ROSIN));
        for (int i = 0; i < ModItems.MOON_ROCK_BATCH; i++) {
            ingredients.add(coat);
        }
        return ingredients;
    }

    /**
     * One strain's moon rocks in one coat: {@link ModItems#MOON_ROCK_BATCH} of its buds, one rosin and
     * as many pinches of {@code coat}, shapeless, producing as many coated nugs, each with its
     * {@code smoke_contents} already built — the plant at {@code ModItems.MOON_ROCK_DOSE} with the coat
     * riding along at 1. The rosin is the only thing shared.
     *
     * <p>{@code coatIngredient} is separate from {@code coat} because the two are different
     * questions: what may be <em>put in</em> the grid, and which strain entry the result <em>carries</em>.
     * The hashish coat accepts kief as well, since kief is hashish that has not been pressed yet.
     *
     * <p>Built by hand rather than through {@link ShapelessRecipeBuilder} because that builder's
     * result is a bare {@code new ItemStack(item, count)} with no way to attach components — the
     * same reason {@link #offerSpliff} is built by hand. The stack comes from
     * {@link ModItems#moonRock} so the creative tab and the recipe cannot disagree about what one is.
     */
    private static void offerMoonRock(RecipeOutput exporter, Holder.Reference<Strain> strain,
                                      Holder.Reference<Strain> coat, String coatName,
                                      Ingredient coatIngredient) {
        ItemStack result = ModItems.moonRock(strain, coat).copyWithCount(ModItems.MOON_ROCK_BATCH);
        ResourceLocation recipeId = id("moon_rock_" + ModStrains.id(strain.key())
                + "_" + coatName);
        ShapelessRecipe recipe = new StampedShapelessRecipe("moon_rock", CraftingBookCategory.MISC, result,
                moonRockIngredients(strain, coatIngredient));
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(getHasName(ModItems.ROSIN), has(ModItems.ROSIN))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/misc/")));
    }

    /** An ingredient over a tag; 1.21.1 carries the {@code TagKey} itself through to load time. */
    private static Ingredient ofTag(TagKey<Item> tag) {
        return Ingredient.of(tag);
    }

    /**
     * Nine pieces of stamped matter packed into their block, the block keeping their chemotype:
     * a {@link StampedShapedRecipe}, so nine of two kinds make nothing. Built by hand as
     * {@link #offerSpliff} is, since {@link ShapedRecipeBuilder} only makes vanilla's own recipe.
     */
    private static void offerStampedPack(RecipeOutput exporter, RecipeCategory category, ItemLike piece, ItemLike block,
                                         char symbol, String name) {
        String row = String.valueOf(symbol).repeat(3);
        offerStamped(exporter, category, name, piece, new StampedShapedRecipe("", RecipeBuilder.determineBookCategory(category),
                ShapedRecipePattern.of(Map.of(symbol, Ingredient.of(piece)), row, row, row), new ItemStack(block)));
    }

    /** A block of stamped matter unpacked into its nine pieces, each carrying the block's chemotype. */
    private static void offerStampedUnpack(RecipeOutput exporter, ItemLike block, ItemLike piece, String name) {
        offerStamped(exporter, RecipeCategory.MISC, name, block, new StampedShapelessRecipe("",
                RecipeBuilder.determineBookCategory(RecipeCategory.MISC), new ItemStack(piece, 9),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(block))));
    }

    /** A hand-built recipe with the unlock advancement vanilla's builders give theirs. */
    private static void offerStamped(RecipeOutput exporter, RecipeCategory category, String name, ItemLike unlock,
                                     Recipe<?> recipe) {
        ResourceLocation recipeId = id(name);
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(getHasName(unlock), has(unlock))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/" + category.getFolderName() + "/")));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, path);
    }

    /**
     * One spliff recipe: {@code dose} buds stacked over {@code dose} paper, producing a spliff whose
     * {@code smoke_contents} component carries the strain and the dose.
     *
     * <p>Built by hand rather than through {@link ShapedRecipeBuilder} because that builder's
     * result is a bare {@code new ItemStack(item, count)} with no way to attach components. Handing
     * a fully-built {@link ShapedRecipe} to the exporter is the supported route, and it still emits
     * the usual unlock advancement so the recipe book discovers it on picking up the buds.
     */
    private static void offerSpliff(RecipeOutput exporter, Holder.Reference<Strain> strain, int dose) {
        ItemStack result = new ItemStack(ModItems.SPLIFF);
        result.set(ModComponents.SMOKE_CONTENTS, SmokeContents.of(strain, dose));

        Item budItem = strain.value().buds();
        String buds = String.valueOf('B').repeat(dose);
        String paper = String.valueOf('P').repeat(dose);
        ShapedRecipePattern raw = ShapedRecipePattern.of(
                Map.of('B', Ingredient.of(budItem), 'P', Ingredient.of(Items.PAPER)),
                buds, paper);

        ResourceLocation recipeId = id("spliff_" + ModStrains.id(strain.key()) + "_" + dose);
        ShapedRecipe recipe = new StampedShapedRecipe("spliff", CraftingBookCategory.MISC, raw, result);
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(getHasName(budItem), has(budItem))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/misc/")));
    }

    /**
     * A hash spliff: {@code buds} of a plant strain with one pinch of hash in the middle of the row,
     * over as many paper.
     *
     * <p>The load is two entries, so it is the first thing in the mod to exercise the multi-entry
     * shape {@link SmokeContents} has always had. The plant is the primary entry — by count at
     * {@code buds = 2}, and by {@code SmokeContents.primaryEntry}'s explicit plant-wins-a-tie rule
     * at {@code buds = 1} — which is what names and tints the item; the hash rides along in the
     * tooltip.
     *
     * <p>Unlocked by <b>the hash</b> rather than by the buds — by the time a player has hash they
     * have long since had the buds, and the hash is the new thing.
     */
    private static void offerHashSpliff(RecipeOutput exporter, Holder.Reference<Strain> strain,
                                        Holder.Reference<Strain> hash, int buds) {
        ItemStack result = new ItemStack(ModItems.SPLIFF);
        result.set(ModComponents.SMOKE_CONTENTS, SmokeContents.of(strain, buds, hash, 1));

        Item hashItem = hash.value().buds();
        // The pinch in the middle: "BH" at one bud, "BHB" at two. A joint is rolled with the hash
        // down the centre line, not at an end.
        String top = buds == 1 ? "BH" : "BHB";
        String paper = String.valueOf('P').repeat(buds + 1);
        ShapedRecipePattern raw = ShapedRecipePattern.of(
                Map.of('B', Ingredient.of(strain.value().buds()),
                        'H', Ingredient.of(hashItem),
                        'P', Ingredient.of(Items.PAPER)),
                top, paper);

        ResourceLocation recipeId = id("spliff_" + ModStrains.id(strain.key())
                + "_with_" + ModStrains.id(hash.key()) + "_" + (buds + 1));
        ShapedRecipe recipe = new StampedShapedRecipe("spliff", CraftingBookCategory.MISC, raw, result);
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(getHasName(hashItem), has(hashItem))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/misc/")));
    }


    /**
     * A shapeless recipe whose ingredients' containers stay in the result — see
     * {@link ContainerCarriedRecipe}. Built by hand because {@link ShapelessRecipeBuilder} can
     * only emit vanilla's serializer, and still emits the usual unlock advancement so the recipe
     * book discovers it normally.
     */
    /** A result stack with a fixed dose baked in, for edibles that inherit nothing. */
    private static ItemStack dosed(ItemLike item, int potency, Quality quality) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.POTENCY, potency);
        stack.set(ModComponents.QUALITY, quality);
        return stack;
    }

    private static void offerContainerCarried(RecipeOutput exporter, ResourceLocation recipeId,
                                              ItemStack output, ItemLike unlockedBy,
                                              List<Ingredient> inputs) {
        ContainerCarriedRecipe recipe = new ContainerCarriedRecipe("", CraftingBookCategory.MISC,
                output, inputs);
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(getHasName(unlockedBy), has(unlockedBy))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/food/")));
    }

    /**
     * Same as above, but unlocked by a tag rather than a single item -- for a recipe whose input
     * is itself tag-based, so every strain's item discovers it rather than only whichever one got
     * hardcoded as the unlock.
     */
    private static void offerContainerCarried(RecipeOutput exporter, ResourceLocation recipeId,
                                              ItemStack output, TagKey<Item> unlockedByTag,
                                              List<Ingredient> inputs) {
        ContainerCarriedRecipe recipe = new ContainerCarriedRecipe("", CraftingBookCategory.MISC,
                output, inputs);
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion("has_hemp_seeds", has(unlockedByTag))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/food/")));
    }


    /**
     * Furnace, smoker and campfire, the way every vanilla food is cookable in all three. Written out
     * rather than using {@code simpleCookingRecipe} because that helper only takes a single item
     * as input and this one is keyed on the hemp-seed tag, so every strain works and a future strain
     * needs no new recipe.
     */
    private static void offerFoodCooking(RecipeOutput exporter, String name, Ingredient input,
                                         ItemLike output, TagKey<Item> unlockedByTag, float experience) {
        SimpleCookingRecipeBuilder.smelting(input, RecipeCategory.FOOD, output, experience, 200)
                .unlockedBy("has_hemp_seeds", has(unlockedByTag))
                .save(exporter, id(name));
        SimpleCookingRecipeBuilder.smoking(input, RecipeCategory.FOOD, output, experience, 100)
                .unlockedBy("has_hemp_seeds", has(unlockedByTag))
                .save(exporter, id(name + "_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(input, RecipeCategory.FOOD, output, experience, 600)
                .unlockedBy("has_hemp_seeds", has(unlockedByTag))
                .save(exporter, id(name + "_from_campfire_cooking"));
    }


    /**
     * Recipes that carry cannabutter's potency and quality onto the edible — see
     * {@link com.warlonmhite.hempdustry.recipe.Infusion}. The edible's step on the potency ladder
     * (+1 concentrates, 0 is neutral, -1 spreads the butter thin) is <b>read from
     * {@link ModItems#INFUSED_EDIBLES}</b> rather than passed in, so the creative tab and the recipe
     * cannot disagree about which tiers an edible can reach.
     *
     * <p>Built by hand because the vanilla builders can only emit vanilla's serializers. The unlock
     * advancement is assembled the same way {@code offerSpliff} does it, so the recipe book still
     * discovers these on obtaining cannabutter.
     */
    private static void offerInfusedShaped(RecipeOutput exporter, ResourceLocation recipeId,
                                           ItemLike output, int count,
                                           Map<Character, Ingredient> key, String... pattern) {
        offerInfused(exporter, recipeId, new InfusedShapedRecipe("", CraftingBookCategory.MISC,
                ShapedRecipePattern.of(key, pattern), new ItemStack(output, count),
                ModItems.potencyOffsetOf(output)));
    }

    private static void offerInfusedShapeless(RecipeOutput exporter, ResourceLocation recipeId,
                                              ItemLike output, int count,
                                              List<Ingredient> inputs) {
        offerInfused(exporter, recipeId, new InfusedShapelessRecipe("", CraftingBookCategory.MISC,
                new ItemStack(output, count), inputs, ModItems.potencyOffsetOf(output)));
    }

    private static void offerInfused(RecipeOutput exporter, ResourceLocation recipeId, net.minecraft.world.item.crafting.Recipe<?> recipe) {
        exporter.accept(recipeId, recipe, exporter.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
                .addCriterion(getHasName(ModItems.CANNABUTTER), has(ModItems.CANNABUTTER))
                .rewards(AdvancementRewards.Builder.recipe(recipeId))
                .requirements(AdvancementRequirements.Strategy.OR)
                .build(recipeId.withPrefix("recipes/food/")));
    }

}
