package com.warlonmhite.hempdustry.datagen;

import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import java.util.concurrent.CompletableFuture;

public class ModBlockTagProvider extends FabricTagsProvider.BlockTagsProvider {
    /** BetterEnd's furnaces, one of each of its stones, and its smelter: hot, and at light 15, while they burn. */
    private static final String[] BETTER_END_FURNACES = {"azure_jadestone_furnace", "end_stone_furnace", "flavolite_furnace",
            "sandy_jadestone_furnace", "sulphuric_rock_furnace", "umbralith_furnace", "violecite_furnace",
            "virid_jadestone_furnace", "end_stone_smelter"};

    public ModBlockTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    /** {@code tag}'s builder, taking blocks rather than their keys (see {@link ValueTagAppender}). */
    private ValueTagAppender<Block> valueLookupBuilder(TagKey<Block> tag) {
        return new ValueTagAppender<>(builder(tag), BuiltInRegistries.BLOCK);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        // Without this, farmland that dries out (no water within 4 blocks, no rain) reverts to dirt
        // *even though a crop is standing on it* — FarmBlock's "is there still a crop here?"
        // check is this tag, not "is this a CropBlock" — and the unsupported plant then pops off.
        // Vanilla lists every one of its crops here; ours have to opt in the same way.
        valueLookupBuilder(BlockTags.MAINTAINS_FARMLAND)
                .addAll(ModCrops.ALL.stream().filter(ModCrops.Crop::farmland).map(ModCrops.Crop::crop));

        // Nothing in 1.21.1's *code* reads #minecraft:crops (the only class referencing it is the
        // vanilla tag provider that builds it) — its one effect is that #minecraft:bee_growables
        // includes it, which is exactly what we're after: a bee carrying pollen that flies over a
        // hemp plant fertilises it, same as it would wheat.
        //
        // Requires the crops' isMaxAge() override to be in place, or bees decapitate tall plants —
        // see IndicaCropBlock#isMature for why.
        // Beldía joins for the bees and nothing else: it never stands on farmland, so it stays out of
        // #minecraft:maintains_farmland above. Ruderalis stays out of both: a bee is an accelerant,
        // and nothing hurries that plant.
        valueLookupBuilder(BlockTags.CROPS)
                .addAll(ModCrops.ALL.stream().filter(ModCrops.Crop::bees).map(ModCrops.Crop::crop));

        // "A hemp plant you can defoliate", strain-agnostic. The "Trim Season" advancement matches
        // shears-used-on-a-block-in-this-tag, which is exactly where Defoliation#tryCut succeeds
        // and nowhere else — see ModAdvancementProvider.
        // Industrial Hemp is in it too, and cannot be defoliated: the tag is "a hemp plant" (creepers
        // lurk in it; the trim advancement filters on the trim ages, which shears on it never accept).
        valueLookupBuilder(ModTags.Blocks.HEMP_CROPS)
                .addAll(ModCrops.ALL.stream().map(ModCrops.Crop::crop));

        // Hoglins keep about eight blocks from anything in here (HoglinSpecificSensor), and vanilla's
        // only plant in it is warped fungus. Warped Kush grows beside it and joins it: a field of it
        // is the one farm in a crimson forest hoglins leave alone. Deliberately NOT #minecraft:crops
        // or #minecraft:maintains_farmland -- no bees in the Nether, and no farmland under it.
        valueLookupBuilder(BlockTags.HOGLIN_REPELLENTS)
                .add(ModBlocks.WARPED_KUSH_CROP);

        // What Crimson Weed hangs from: the crimson forest's canopy. The nether wart block by name,
        // never #minecraft:wart_blocks, which holds the warped wart block too.
        valueLookupBuilder(ModTags.Blocks.CRIMSON_CANOPY)
                .add(Blocks.NETHER_WART_BLOCK);

        // Beldía's ground, read by the crop and by its worldgen feature alike. Sand and red sand by
        // name, because #c:sands is not on every Fabric API and #minecraft:sand carries suspicious
        // sand, which Beldía must never take; #c:sands optionally, so another mod's sand joins
        // wherever that tag exists and nothing breaks where it does not.
        valueLookupBuilder(ModTags.Blocks.BELDIA_SOIL)
                .add(Blocks.SAND)
                .add(Blocks.RED_SAND)
                .addOptionalTag(ConventionalBlockTags.SANDS);

        // Ruderalis' ground: every block a sniffer digs. A tag of its own, so another mod's taiga ground joins
        // without teaching the sniffer to dig it.
        valueLookupBuilder(ModTags.Blocks.RUDERALIS_SOIL)
                .forceAddTag(BlockTags.SNIFFER_DIGGABLE_BLOCK);

        // Ender Haze's ground: end stone by name, so the plant grows on any loader, and #c:end_stones
        // optionally, which is how a modded End's own end stones join. Never farmland.
        // BetterEnd keeps its ground out of #c:end_stones, so in its biomes where Ender Haze grows wild the ground
        // is named: the Chorus Forest's chorus nylium, the end stone dust of the Dust Wastelands, the Megalake
        // and the Neon Oasis, and the end moss that covers the Glowing Grasslands, the Megalake and the Neon Oasis --
        // the End's own ground under a coat, as a grass block is dirt. Biomes O' Plenty's algal end stone, the floor of
        // its End Wilds, is not in #c:end_stones either, nor are Enderscape's celestial overgrowth and veiled end stone,
        // the ground of its Celestial Grove and its Veiled Woodlands.
        valueLookupBuilder(ModTags.Blocks.ENDER_HAZE_SOIL)
                .add(Blocks.END_STONE)
                .addOptionalTag(ConventionalBlockTags.END_STONES)
                .addOptional(Identifier.fromNamespaceAndPath("betterend", "chorus_nylium"))
                .addOptional(Identifier.fromNamespaceAndPath("betterend", "endstone_dust"))
                .addOptional(Identifier.fromNamespaceAndPath("betterend", "end_moss"))
                .addOptional(Identifier.fromNamespaceAndPath("biomesoplenty", "algal_end_stone"))
                .addOptional(Identifier.fromNamespaceAndPath("enderscape", "celestial_overgrowth"))
                .addOptional(Identifier.fromNamespaceAndPath("enderscape", "veiled_end_stone"));

        // Echo OG's ground: sculk by name, and nothing else -- not the sensors, shriekers, catalysts or veins
        // that grow on it, which are no floor. Deliberately NOT #minecraft:crops: bone meal is refused and no
        // bee hurries this plant, which grows on experience.
        valueLookupBuilder(ModTags.Blocks.ECHO_OG_SOIL)
                .add(Blocks.SCULK);

        // Maui Wowie's ground, the sea floor by name: sand, red sand, gravel, clay and mud. Never #minecraft:sand,
        // which carries suspicious sand. Deliberately NOT #minecraft:crops: no bee flies under water.
        valueLookupBuilder(ModTags.Blocks.MAUI_WOWIE_SOIL)
                .add(Blocks.SAND)
                .add(Blocks.RED_SAND)
                .add(Blocks.GRAVEL)
                .add(Blocks.CLAY)
                .add(Blocks.MUD);

        // The seagrass meadow that is its farmland: seagrass, tall seagrass and kelp, both kelp blocks.
        valueLookupBuilder(ModTags.Blocks.MAUI_WOWIE_MEADOW)
                .add(Blocks.SEAGRASS)
                .add(Blocks.TALL_SEAGRASS)
                .add(Blocks.KELP)
                .add(Blocks.KELP_PLANT);

        // What a sponge takes with its drops, beside vanilla's kelp and seagrass: our blocks that hold their
        // own water. Never a block that merely stands waterlogged -- a sponge drains that and leaves the block.
        valueLookupBuilder(ModTags.Blocks.SPONGE_CLEARS)
                .add(ModBlocks.MAUI_WOWIE_CROP)
                .add(ModBlocks.MAUI_WOWIE_FLOWER);

        // Open work a Grow Fan's wind blows through, though the shape covers the face: joined bars, a joined fence
        // and a closed gate (their collision is 24 pixels tall and spans the block), the copper grates (full cubes
        // with holes, in no vanilla tag) and mangrove roots (a full collision cube, an open tangle). Our fences and
        // gates come in through #minecraft:wooden_fences and #minecraft:fence_gates; other mods' through the
        // optional #c: tags.
        ValueTagAppender<Block> passes = valueLookupBuilder(ModTags.Blocks.FAN_PASSES_THROUGH)
                .forceAddTag(BlockTags.BARS)
                .forceAddTag(BlockTags.FENCES)
                .forceAddTag(BlockTags.FENCE_GATES);
        Blocks.COPPER_GRATE.forEach(passes::add);
        passes.add(Blocks.MANGROVE_ROOTS)
                .addOptionalTag(ConventionalBlockTags.FENCES)
                .addOptionalTag(ConventionalBlockTags.FENCE_GATES);

        // The wild flowers were in no tag at all, so a sword took as long over one as a fist did and
        // an enderman walked past them. Both of these are joined DIRECTLY rather than by way of
        // #minecraft:small_flowers, and that is the whole point of the entry:
        //
        //   #minecraft:small_flowers is included by #minecraft:flowers, and #minecraft:flowers is
        //   what Bee reads to decide what counts as a flower (verified in the 1.21.1 jar --
        //   findFlower and the pollination check both test it). Joining the umbrella would hand bees
        //   the wild flower, and bees are meant to work on the CROP, which is already in
        //   #minecraft:crops and therefore #minecraft:bee_growables. The wild flower is worldgen
        //   dressing and a seed source, not an apiary feature.
        //
        // What the two tags below actually do, and nothing else:
        //   #minecraft:sword_efficient    -- read only by SwordItem. A sword one-shots the flower,
        //                                    as it does every other flower in the game.
        //   #minecraft:enderman_holdable  -- an enderman may pick one up and set it down elsewhere.
        //                                    Not quite inert, but it is vanilla enderman behaviour
        //                                    applied to a vanilla-shaped small flower.
        //
        // Deliberately NOT joined: #minecraft:flowers, #minecraft:small_flowers (bees, above), and
        // the *item* tag #minecraft:small_flowers (suspicious stew -- see ModBlocks).
        valueLookupBuilder(BlockTags.SWORD_EFFICIENT)
                .addAll(ModCrops.wilds().map(ModCrops.Wild::flower));
        // SATIVA_FLOWER is deliberately absent: it is two blocks tall, and an enderman lifts ONE
        // block. Taking either half orphans the other, which pops off and rolls the loot table --
        // so the mob destroys the plant instead of relocating it, and the block it carries can only
        // ever be put back down as a lone half that immediately breaks again. Vanilla has no double
        // plant in this tag for the same reason. MAUI_WOWIE_FLOWER is absent too: it holds its own water, and
        // set down on land it would be a block of sea there. Vanilla's seagrass is not holdable either.
        valueLookupBuilder(BlockTags.ENDERMAN_HOLDABLE)
                .addAll(ModCrops.wilds().filter(ModCrops.Wild::holdable).map(ModCrops.Wild::flower));

        // What will heat an Infuser standing on top of it. Anything here that carries a LIT
        // property must also be lit (see InfuserBlockEntity#isHeatedFrom), which is what makes the
        // campfire the practical choice — it is permanently lit and cheap, where a furnace is only
        // lit while it is itself busy smelting, and a magma block or lava is a Nether trip.
        // Listing several gives the player a genuine early/mid/exotic ladder rather than one right
        // answer.
        //
        // Note this is an explicit list, NOT "anything hot": there is no vanilla or Fabric
        // convention tag for heat sources to inherit from (the nearest, c:player_workstations/
        // furnaces, means "a villager works here", not "this is hot"). So a modded forge or
        // crucible will NOT work unless that mod, or a datapack, adds itself to this tag.
        //
        // #minecraft:campfires rather than the two campfires by name is the one free win available:
        // modded campfires join that vanilla tag on their own, so they work here without either
        // side knowing about the other.
        valueLookupBuilder(ModTags.Blocks.HEAT_SOURCES)
                .forceAddTag(BlockTags.CAMPFIRES)
                .add(Blocks.FURNACE)
                .add(Blocks.SMOKER)
                .add(Blocks.BLAST_FURNACE)
                .add(Blocks.MAGMA_BLOCK)
                // Lava, both ways it comes: the fluid and a lava cauldron. Neither carries LIT, so
                // both are always hot. The cauldron is the tidy one — a full block face, so a hopper
                // still cannot reach the Infuser's bottom, and one bucket serves forever — while
                // standing the tub straight on a lava source is the cheap Nether answer. Note
                // Blocks.LAVA is flowing lava as well, which heats it too: that is the physically
                // obvious reading, and a flow is not a supply anyone can farm from.
                .add(Blocks.LAVA)
                .add(Blocks.LAVA_CAULDRON)
                // Our own oven counts, which lets the two machines be stacked: the Decarboxylator's
                // fire heats the Infuser sitting on it. Same LIT caveat as a furnace — it only
                // radiates while it is actually cooking something.
                .add(ModBlocks.DECARBOXYLATOR);
        // Other mods' burners, braziers, stoves, ovens, furnaces and the machines that burn a fuel, hot while they burn:
        // lit, active, working, or holding a blaze (Heat#heats reads which). Hot fluids need no entry, their
        // temperature says it. Fires stay out, as vanilla's fire does; so do blocks with no state to say when they
        // burn. Only the mods with a build for this Minecraft, their blocks read by hand, each optional.
        // Silent Gear's alloy forge has a lit state and never sets it, so it heats nothing until the mod does.
        for (String id : new String[] {
                "create:blaze_burner", "create:lit_blaze_burner", "createaddition:liquid_blaze_burner",
                "createdieselgenerators:burner", "powergrid:basin_heater", "alloyed:forge",
                "farmersdelight:stove", "mynethersdelight:nether_stove", "mynethersdelight:blazier_block",
                "culturaldelights:oven", "kaleidoscope_cookery:stove", "graveyard:fire_brazier", "graveyard:soul_fire_brazier",
                "betternether:netherrack_furnace", "betternether:basalt_furnace", "betternether:blackstone_furnace",
                "betternether:cincinnasite_forge", "betternether:bricks_fire_bowl", "betternether:bricks_fire_bowl_soul",
                "betternether:cincinnasite_fire_bowl", "betternether:cincinnasite_fire_bowl_soul",
                "betternether:netherite_fire_bowl", "betternether:netherite_fire_bowl_soul",
                "brickfurnace:brick_furnace", "brickfurnace:brick_blast_furnace", "brickfurnace:brick_smoker",
                "heater:heater", "heater:exposed_heater", "heater:weathered_heater", "heater:oxidized_heater",
                "heater:waxed_heater", "heater:waxed_exposed_heater", "heater:waxed_weathered_heater",
                "heater:waxed_oxidized_heater",
                "techreborn:iron_furnace", "techreborn:iron_alloy_furnace", "techreborn:electric_furnace",
                "techreborn:alloy_smelter", "techreborn:industrial_blast_furnace", "techreborn:solid_fuel_generator",
                "techreborn:semi_fluid_generator", "techreborn:diesel_generator", "techreborn:thermal_generator",
                "energizedpower:alloy_furnace", "energizedpower:powered_furnace",
                "energizedpower:advanced_powered_furnace", "energizedpower:elite_powered_furnace",
                "energizedpower:induction_smelter", "energizedpower:thermal_generator",
                "rftoolspower:coalgenerator", "rftoolspower:blazing_generator",
                "powah:magmator_starter", "powah:magmator_basic", "powah:magmator_hardened", "powah:magmator_blazing",
                "powah:magmator_niotic", "powah:magmator_spirited", "powah:magmator_nitro",
                "mekanism:basic_smelting_factory", "mekanism:advanced_smelting_factory",
                "mekanism:elite_smelting_factory", "mekanism:ultimate_smelting_factory", "mekanism:resistive_heater",
                "mekanismgenerators:heat_generator", "mekanismgenerators:gas_burning_generator",
                "mekanism:energized_smelter", "mekanism:fuelwood_heater",
                "agritechevolved:biomass_burner", "silentgear:alloy_forge",
                "securitycraft:keypad_furnace", "securitycraft:keypad_blast_furnace", "securitycraft:keypad_smoker",
                "securitycraft:reinforced_magma_block", "securitycraft:reinforced_lava_cauldron",
                "twilightforest:cinder_furnace", "twilightforest:fiery_block"}) {
            valueLookupBuilder(ModTags.Blocks.HEAT_SOURCES).addOptional(Identifier.parse(id));
        }
        // BetterEnd's furnaces, one of each of its stones, and the smelter; Pride Furnaces', one of each flag.
        for (String stone : BETTER_END_FURNACES) {
            valueLookupBuilder(ModTags.Blocks.HEAT_SOURCES).addOptional(Identifier.fromNamespaceAndPath("betterend", stone));
        }
        for (String flag : new String[] {"ace", "agender", "aro", "bi", "gay", "genderqueer", "lesbian", "nonbinary", "pan", "trans"}) {
            valueLookupBuilder(ModTags.Blocks.HEAT_SOURCES)
                    .addOptional(Identifier.fromNamespaceAndPath("pridefurnaces", flag + "_furnace"));
        }
        // Cooking for Blockheads' ovens, in every colour: hot while they bake.
        for (DyeColor color : DyeColor.values()) {
            valueLookupBuilder(ModTags.Blocks.HEAT_SOURCES).addOptional(
                    Identifier.fromNamespaceAndPath("cookingforblockheads", color.getSerializedName() + "_oven"));
        }
        // A Thief village guards its hay and its crops; a hemp bale is the same store of the harvest.
        valueLookupBuilder(ModTags.OtherMods.THIEF_PROTECTED).add(ModBlocks.HEMP_BALE);

        // The block half of the convention tags granted in ModItemTagProvider. Only the two that
        // exist block-side in convention tags v2 -- there is no c:concrete_powders block tag, and
        // c:crops and c:bricks are item-only, since both describe a harvest or a crafting material
        // rather than something placed.
        valueLookupBuilder(ModTags.Conventional.HEMP_STORAGE_BLOCKS_BLOCK).add(ModBlocks.HEMP_BALE);
        valueLookupBuilder(ConventionalBlockTags.STORAGE_BLOCKS)
                .addOptionalTag(ModTags.Conventional.HEMP_STORAGE_BLOCKS_BLOCK);
        valueLookupBuilder(ConventionalBlockTags.CONCRETES).add(ModBlocks.HEMPCRETE_BLOCK);

        // Since 26.3 vanilla's heightmaps no longer ask a block whether it is solid: they read this tag,
        // which lists vanilla's solid blocks by name (its cake, farmland and furnaces among them). A solid
        // block left out is a hole in a roof -- rain falls through it, and the plant under it stands under
        // open sky. The building pieces are in through #planks, #slabs, #stairs and the rest; these are
        // the blocks no such tag carries. The hempcrete powder is in through #concrete_powders. The Grow
        // Lamp stays out: a light hung over a plant, not a ceiling.
        valueLookupBuilder(BlockTags.BLOCKS_MOTION_NO_LEAVES)
                .add(ModBlocks.HEMPCRETE_BLOCK)
                .add(ModBlocks.HEMP_BRICKS_BLOCK)
                .add(ModBlocks.HEMP_PARQUET)
                .add(ModBlocks.HEMP_BALE)
                .add(ModBlocks.HEMP_WOOL)
                .add(ModBlocks.DECARBOXYLATOR)
                .add(ModBlocks.INFUSER)
                .add(ModBlocks.HEMP_PRESS)
                .add(ModBlocks.SIFTING_BOX)
                .add(ModBlocks.GROW_POT)
                .add(ModBlocks.HYDRO_TRAY)
                .add(ModBlocks.DEHUMIDIFIER)
                .add(ModBlocks.SPACE_CAKE);

        // Since 26.3 a fluid flows into a block that is not full only if the block holds a fluid itself
        // (LiquidBlockContainer) or is in this tag (FlowingFluid#canHoldAnyFluid); vanilla lists its
        // crops, flowers and #flower_pots by name. Left out, a hemp plant stopped water like a wall, and
        // a water-flush harvest did nothing to it. Water now breaks it and drops its harvest
        // (WaterFluid#beforeDestroyingBlock, Block.dropResources with the root's record); lava burns it
        // to nothing, as it does wheat. Maui Wowie stays out: its crop and its wild plant hold their own
        // water. The pots join #flower_pots, which this tag includes, as every vanilla pot does.
        valueLookupBuilder(BlockTags.WASHED_AWAY_BY_FLUIDS)
                .addAll(ModCrops.ALL.stream().map(ModCrops.Crop::crop)
                        .filter(crop -> !(crop instanceof LiquidBlockContainer)))
                .addAll(ModCrops.wilds().map(ModCrops.Wild::flower)
                        .filter(flower -> !(flower instanceof LiquidBlockContainer)));
        valueLookupBuilder(BlockTags.FLOWER_POTS)
                .addAll(ModCrops.wilds().flatMap(wild -> wild.potted().stream()));

        // Carry On lifts any block that keeps a block entity, unless it is listed here; of the rest it refuses
        // only a door's half. Every three- and five-tall plant keeps its record on the root, so the root came away
        // from under its other blocks, genetics and all. A tag in another mod's namespace loads as nothing where
        // that mod is not installed. The Stash Jar stays liftable: carrying a full jar is what Carry On is for.
        valueLookupBuilder(TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("carryon", "block_blacklist")))
                .forceAddTag(ModTags.Blocks.HEMP_CROPS);

        // Serene Seasons: every hemp crop grows in spring, summer and autumn and rests in winter, as the vanilla crops
        // beside it do, unless ModCrops names its reason to grow all year (Ruderalis, which flowers by age; the
        // Nether's and the End's strains, which have no seasons at home). The Nether's two and the Deep Dark's are in no
        // block tag here, only their seeds are: a listed crop is held back in a biome Serene Seasons or a pack calls
        // infertile, in any season, and those three have no other home. Each entry optional, as the seeds' are.
        for (TagKey<Block> season : ModTags.SereneSeasons.GROWING_SEASON) {
            valueLookupBuilder(season).addAllOptional(ModCrops.ALL.stream()
                    .filter(crop -> !crop.seasons().yearRound() && !crop.home().barren()).map(ModCrops.Crop::crop));
        }
        valueLookupBuilder(ModTags.SereneSeasons.YEAR_ROUND).addAllOptional(ModCrops.ALL.stream()
                .filter(crop -> crop.seasons().yearRound() && !crop.home().barren()).map(ModCrops.Crop::crop));
        // Its third setting breaks an out-of-season crop with no drops. Only a hemp plant's root random-ticks, at
        // any age, so it would take every plant whole, a ripe one too, where vanilla's ripe crops (which stop
        // ticking) are spared. Every hemp crop is listed: out of season hemp waits, as in its second setting. The three
        // in no season's tag never reach the setting; their entries hold if a pack puts them in a season itself.
        valueLookupBuilder(ModTags.SereneSeasons.UNBREAKABLE).addAllOptional(ModCrops.ALL.stream()
                .map(ModCrops.Crop::crop));

        // HEMP_LEAVES joins the vanilla leaves tag, which is the only route to shears' 15x mining
        // rule — that rule names this tag rather than a block list (ShearsItem#createToolComponent).
        // It brings #minecraft:mineable/hoe and #minecraft:sword_efficient along, since both include
        // this tag, so one entry buys the whole vanilla leaf-breaking feel. The cost is
        // #replaceable_by_trees, which includes it too: a sapling grown beside a wall of these eats
        // it, exactly as it eats a wall of oak leaves.
        //
        // The matching ITEM tag is deliberately NOT joined. Its one vanilla effect is the leaf_litter
        // smelting recipe, and nine hemp leaves for one leaf litter is a trade nobody asked for.
        valueLookupBuilder(BlockTags.LEAVES).add(ModBlocks.HEMP_LEAVES);

        valueLookupBuilder(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(ModBlocks.HEMPCRETE_BLOCK)
                .add(ModBlocks.DECARBOXYLATOR)
                .add(ModBlocks.INFUSER)
                .add(ModBlocks.HEMP_PRESS)
                .add(ModBlocks.GROW_LAMP)
                .add(ModBlocks.GROW_POT)
                .add(ModBlocks.HYDRO_TRAY)
                .add(ModBlocks.GROW_FAN)
                .add(ModBlocks.DEHUMIDIFIER)
                .add(ModBlocks.HYGROMETER)
                .add(ModBlocks.UVC_LAMP);

        valueLookupBuilder(ModTags.Blocks.GROW_LAMPS).add(ModBlocks.GROW_LAMP);
        // Empty on purpose, so the file exists for a datapack or an addon crop to join: see Mildew.
        valueLookupBuilder(ModTags.Blocks.MILDEW_RESISTANT);
        // Light 15 with no business counting as a light over a plant. The fire tags rather than the
        // blocks by name, so a modded campfire or fire joins by joining vanilla's tag.
        valueLookupBuilder(ModTags.Blocks.NOT_GROW_LIGHTS)
                .forceAddTag(BlockTags.CAMPFIRES)
                .forceAddTag(BlockTags.FIRE)
                .add(Blocks.LAVA)
                .add(Blocks.LAVA_CAULDRON);
        // Other mods' blocks that glow at 15 because they burn, as lava and fire do: their burners, furnaces, fire bowls
        // and fire jets, metal still hot from the furnace, and the lava cauldron no fluid tells of (a hot fluid is left
        // out by its temperature, Heat#hotFluid). Only the mods with a build for this Minecraft, every block of theirs
        // that reaches 15 read by hand; their lamps, lava lamps, torches and lanterns stay lights. Each optional, so a
        // pack without the mod loads it.
        for (String id : new String[] {
                "create:blaze_burner", "createaddition:liquid_blaze_burner", "powergrid:basin_heater",
                "mynethersdelight:blazier_block",
                "mekanism:basic_smelting_factory", "mekanism:advanced_smelting_factory",
                "mekanism:elite_smelting_factory", "mekanism:ultimate_smelting_factory", "mekanism:resistive_heater",
                "mekanismgenerators:heat_generator", "mekanismgenerators:gas_burning_generator",
                "betternether:bricks_fire_bowl", "betternether:bricks_fire_bowl_soul",
                "betternether:cincinnasite_fire_bowl", "betternether:cincinnasite_fire_bowl_soul",
                "betternether:netherite_fire_bowl", "betternether:netherite_fire_bowl_soul",
                "techreborn:hot_tungstensteel_storage_block", "techreborn:hot_tungstensteel_storage_block_stairs",
                "techreborn:hot_tungstensteel_storage_block_slab", "techreborn:hot_tungstensteel_storage_block_wall",
                "twilightforest:cinder_furnace", "twilightforest:fire_jet",
                "twilightforest:encased_fire_jet", "securitycraft:reinforced_lava_cauldron"}) {
            valueLookupBuilder(ModTags.Blocks.NOT_GROW_LIGHTS).addOptional(Identifier.parse(id));
        }
        // BetterEnd's furnaces glow at 15 while they burn, where vanilla's glow at 13 and are no light either.
        for (String stone : BETTER_END_FURNACES) {
            valueLookupBuilder(ModTags.Blocks.NOT_GROW_LIGHTS).addOptional(Identifier.fromNamespaceAndPath("betterend", stone));
        }

        valueLookupBuilder(BlockTags.MINEABLE_WITH_SHOVEL)
                .add(ModBlocks.HEMPCRETE_POWDER_BLOCK);

        // The bale is a copy of hay in every other respect and hay is hoe-mineable. It was in no
        // mineable tag at all, so no tool sped it up.
        //
        // Hoe *only*. Hay is also in #minecraft:horse_food and #minecraft:llama_food; the hemp bale
        // is deliberately not, and that was a decision rather than an oversight — the mod feeds
        // goats hemp leaf and nothing else, and a bale that feeds horses would start it down the
        // "hemp is a worse wheat for every farm animal" road that goat_food was scoped to avoid.
        valueLookupBuilder(BlockTags.MINEABLE_WITH_HOE)
                .add(ModBlocks.HEMP_BALE);

        valueLookupBuilder(BlockTags.MINEABLE_WITH_AXE)
                // The Sifting Box is a wooden crate and vanilla's composter — the block it copies —
                // is axe-mineable, so leaving it out meant no tool sped it up at all.
                .add(ModBlocks.SIFTING_BOX)
                .add(ModBlocks.HEMP_BRICKS_BLOCK)
                .add(ModBlocks.HEMP_BRICKS_SLAB)
                .add(ModBlocks.HEMP_BRICKS_STAIRS)
                .add(ModBlocks.HEMP_BRICKS_WALL)
                .add(ModBlocks.HEMP_PLANKS)
                .add(ModBlocks.HEMP_PLANKS_STAIRS)
                .add(ModBlocks.HEMP_PLANKS_BUTTON)
                .add(ModBlocks.HEMP_PLANKS_PRESSURE_PLATE)
                .add(ModBlocks.HEMP_PLANKS_SLAB)
                .add(ModBlocks.HEMP_PLANKS_FENCE)
                .add(ModBlocks.HEMP_PLANKS_FENCE_GATE)
                .add(ModBlocks.HEMP_PLANKS_DOOR)
                .add(ModBlocks.HEMP_PLANKS_TRAPDOOR)
                .add(ModBlocks.HEMP_PLANKS_SIGN)
                .add(ModBlocks.HEMP_PLANKS_WALL_SIGN)
                .add(ModBlocks.HEMP_PLANKS_HANGING_SIGN)
                .add(ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN)
                // Vanilla lists bamboo mosaic and its stairs and slab by name, since they are in no
                // wooden tag; the shelf comes in through #minecraft:wooden_shelves below.
                .add(ModBlocks.HEMP_PARQUET)
                .add(ModBlocks.HEMP_PARQUET_STAIRS)
                .add(ModBlocks.HEMP_PARQUET_SLAB);

        // What hemp wool gets *instead of* joining #minecraft:wool. That tag is referenced by
        // exactly three things in 1.21.1 — the painting recipe, these two vibration tags, and a
        // 100-tick fuel entry in AbstractFurnaceBlockEntity#createFuelTimeMap. Beds, banners and
        // carpets are all keyed on the specific coloured wool *item*, not the tag, so joining it
        // would buy nothing except handing the painting recipe back to vanilla's wool version and
        // undercutting the explicit hemp_wool one. Grant the two useful halves directly instead.
        //
        // Well grounded independently: hemp fibre insulation and hemp acoustic panels are a real
        // product category, and hempcrete measures ~0.8 absorption with 50-59 dB sound reduction.
        valueLookupBuilder(BlockTags.DAMPENS_VIBRATIONS).add(ModBlocks.HEMP_WOOL);
        valueLookupBuilder(BlockTags.OCCLUDES_VIBRATION_SIGNALS).add(ModBlocks.HEMP_WOOL);

        // The carpet joins #minecraft:wool_carpets instead, and that tag is safe where
        // #minecraft:wool is not: it gates only vibration damping, the step-sound blend and a
        // 67-tick fuel entry — no recipe. Damping and fuel therefore come for free via the tag, which
        // is why the carpet is absent from the two tags above. (It gated llama decoration too on
        // 1.21.1; on 1.21.11 a llama reads the item's equip data instead — see ModBlocks.HEMP_CARPET.)
        //
        // Deliberately NOT in OCCLUDES_VIBRATION_SIGNALS: vanilla's carpets dampen but do not
        // occlude (a carpet is too thin to block a signal outright), and we mirror that exactly.
        valueLookupBuilder(BlockTags.WOOL_CARPETS).add(ModBlocks.HEMP_CARPET);

        valueLookupBuilder(BlockTags.PLANKS).add(ModBlocks.HEMP_PLANKS);
        valueLookupBuilder(BlockTags.WOODEN_SLABS).add(ModBlocks.HEMP_PLANKS_SLAB);

        // The *wooden* tags, not the umbrella ones — the umbrellas include them, so joining at this
        // level gets #minecraft:fences, /doors and /trapdoors free, and the wooden level is the one
        // the game actually reads:
        //
        //   FenceBlock#canConnectToFence requires *matching* WOODEN_FENCES membership on both sides.
        //     The fence used to join #minecraft:fences directly, which made it read as a non-wooden
        //     fence: it refused to connect to oak and connected to nether brick fence instead.
        //   WalkNodeEvaluator gives #minecraft:trapdoors its own PathType, and FallLocation
        //     reads the same tag for the fall death message.
        //   MoveControl suppresses its jump-at-obstacle reflex for #minecraft:doors, so without it
        //     a mob walking into a hemp door bounces off it instead of pathing.
        //
        // None of this costs the fire immunity. The only *other* thing reading these four in 1.21.1
        // is AbstractFurnaceBlockEntity's fuel map, and its addFuel skips anything in
        // #minecraft:non_flammable_wood — which every one of these already is.
        valueLookupBuilder(BlockTags.WOODEN_FENCES).add(ModBlocks.HEMP_PLANKS_FENCE);
        valueLookupBuilder(BlockTags.WOODEN_DOORS).add(ModBlocks.HEMP_PLANKS_DOOR);
        valueLookupBuilder(BlockTags.WOODEN_TRAPDOORS).add(ModBlocks.HEMP_PLANKS_TRAPDOOR);
        valueLookupBuilder(BlockTags.FENCE_GATES).add(ModBlocks.HEMP_PLANKS_FENCE_GATE);
        valueLookupBuilder(BlockTags.WALLS).add(ModBlocks.HEMP_BRICKS_WALL);
        valueLookupBuilder(BlockTags.WOODEN_STAIRS).add(ModBlocks.HEMP_PLANKS_STAIRS);
        valueLookupBuilder(BlockTags.WOODEN_BUTTONS).add(ModBlocks.HEMP_PLANKS_BUTTON);
        valueLookupBuilder(BlockTags.WOODEN_PRESSURE_PLATES).add(ModBlocks.HEMP_PLANKS_PRESSURE_PLATE);
        // Parquet is bamboo mosaic's case: the plain stairs and slab tags, never the wooden ones,
        // which are what the recipes for chests, sticks and the rest ask for.
        valueLookupBuilder(BlockTags.STAIRS).add(ModBlocks.HEMP_PARQUET_STAIRS).add(ModBlocks.HEMP_BRICKS_STAIRS);
        valueLookupBuilder(BlockTags.SLABS).add(ModBlocks.HEMP_PARQUET_SLAB).add(ModBlocks.HEMP_BRICKS_SLAB);
        valueLookupBuilder(BlockTags.WOODEN_SHELVES).add(ModBlocks.HEMP_PLANKS_SHELF);
        // What a villager's sleep and wake-up tasks check a bed against.
        valueLookupBuilder(BlockTags.BEDS).add(ModBlocks.HEMP_BED);

        valueLookupBuilder(BlockTags.STANDING_SIGNS).add(ModBlocks.HEMP_PLANKS_SIGN);
        valueLookupBuilder(BlockTags.WALL_SIGNS).add(ModBlocks.HEMP_PLANKS_WALL_SIGN);
        valueLookupBuilder(BlockTags.SIGNS).add(ModBlocks.HEMP_PLANKS_SIGN, ModBlocks.HEMP_PLANKS_WALL_SIGN);
        valueLookupBuilder(BlockTags.CEILING_HANGING_SIGNS).add(ModBlocks.HEMP_PLANKS_HANGING_SIGN);
        valueLookupBuilder(BlockTags.WALL_HANGING_SIGNS).add(ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN);
        valueLookupBuilder(BlockTags.ALL_HANGING_SIGNS)
                .add(ModBlocks.HEMP_PLANKS_HANGING_SIGN, ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN);
        valueLookupBuilder(BlockTags.ALL_SIGNS)
                .add(ModBlocks.HEMP_PLANKS_SIGN, ModBlocks.HEMP_PLANKS_WALL_SIGN,
                        ModBlocks.HEMP_PLANKS_HANGING_SIGN, ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN);
    }
}
