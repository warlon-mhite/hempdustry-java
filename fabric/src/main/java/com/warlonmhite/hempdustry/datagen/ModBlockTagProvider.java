package com.warlonmhite.hempdustry.datagen;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import java.util.concurrent.CompletableFuture;

public class ModBlockTagProvider extends FabricTagProvider.BlockTagProvider {
    public ModBlockTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        // Without this, farmland that dries out (no water within 4 blocks, no rain) reverts to dirt
        // *even though a crop is standing on it* — FarmBlock's "is there still a crop here?"
        // check is this tag, not "is this a CropBlock" — and the unsupported plant then pops off.
        // Vanilla lists every one of its crops here; ours have to opt in the same way.
        getOrCreateTagBuilder(BlockTags.MAINTAINS_FARMLAND)
                .add(ModCrops.ALL.stream().filter(ModCrops.Crop::farmland).map(ModCrops.Crop::crop).toArray(Block[]::new));

        // Nothing in 1.21.1's *code* reads #minecraft:crops (the only class referencing it is the
        // vanilla tag provider that builds it) — its one effect is that #minecraft:bee_growables
        // includes it, which is exactly what we're after: a bee carrying pollen that flies over a
        // hemp plant fertilises it, same as it would wheat.
        //
        // Requires the crops' isMaxAge() override to be in place, or bees decapitate tall plants —
        // see IndicaCropBlock#isMaxAge for why.
        // Beldía joins for the bees and nothing else: it never stands on farmland, so it stays out of
        // #minecraft:maintains_farmland above. Ruderalis stays out of both: a bee is an accelerant,
        // and nothing hurries that plant.
        getOrCreateTagBuilder(BlockTags.CROPS)
                .add(ModCrops.ALL.stream().filter(ModCrops.Crop::bees).map(ModCrops.Crop::crop).toArray(Block[]::new));

        // "A hemp plant you can defoliate", strain-agnostic. The "Trim Season" advancement matches
        // shears-used-on-a-block-in-this-tag, which is exactly where Defoliation#tryCut succeeds
        // and nowhere else — see ModAdvancementProvider.
        // Industrial Hemp is in it too, and cannot be defoliated: the tag is "a hemp plant" (creepers
        // lurk in it; the trim advancement filters on the trim ages, which shears on it never accept).
        getOrCreateTagBuilder(ModTags.Blocks.HEMP_CROPS)
                .add(ModCrops.ALL.stream().map(ModCrops.Crop::crop).toArray(Block[]::new));

        // Hoglins keep about eight blocks from anything in here (HoglinSpecificSensor), and vanilla's
        // only plant in it is warped fungus. Warped Kush grows beside it and joins it: a field of it
        // is the one farm in a crimson forest hoglins leave alone. Deliberately NOT #minecraft:crops
        // or #minecraft:maintains_farmland -- no bees in the Nether, and no farmland under it.
        getOrCreateTagBuilder(BlockTags.HOGLIN_REPELLENTS)
                .add(ModBlocks.WARPED_KUSH_CROP);

        // What Crimson Weed hangs from: the crimson forest's canopy. The nether wart block by name,
        // never #minecraft:wart_blocks, which holds the warped wart block too. Other mods' crimson
        // caps join by id, optionally: Dynamic Trees grows the crimson forest's fungi with caps of
        // its own, dynamictrees:crimson_wart, so without it no wild plant finds a ceiling there.
        // Never its warped_wart, and never #dynamictrees:wart_blocks, which holds both.
        getOrCreateTagBuilder(ModTags.Blocks.CRIMSON_CANOPY)
                .add(Blocks.NETHER_WART_BLOCK)
                .addOptional(new ResourceLocation("dynamictrees", "crimson_wart"));

        // Beldía's ground, read by the crop and by its worldgen feature alike. Sand and red sand by
        // name, because #c:sands is not on every Fabric API and #minecraft:sand carries suspicious
        // sand, which Beldía must never take; #c:sands optionally, so another mod's sand joins
        // wherever that tag exists and nothing breaks where it does not. This line's Fabric API has
        // neither the tag nor a constant for it, so it is named here.
        // Nature's Spirit keeps its pink sand and its sandy soil out of #c:sands, and they are the ground of its
        // deserts (pink sand in the Drylands, sandy soil in the Stratified Desert and patches of the Scorched Dunes),
        // so they are named.
        getOrCreateTagBuilder(ModTags.Blocks.BELDIA_SOIL)
                .add(Blocks.SAND)
                .add(Blocks.RED_SAND)
                .addOptionalTag(TagKey.create(Registries.BLOCK, new ResourceLocation("c", "sands")))
                .addOptional(new ResourceLocation("natures_spirit", "pink_sand"))
                .addOptional(new ResourceLocation("natures_spirit", "sandy_soil"));

        // Ruderalis' ground: every block a sniffer digs, and the same ground of other mods' taigas. Regions
        // Unexplored makes its boreal and pine taigas of peat and silt -- grass, dirt, coarse dirt, podzol and mud
        // of their own, in #minecraft:dirt but kept out of #minecraft:sniffer_diggable_block -- so they are named,
        // each the twin of a block the sniffer digs. Never their farmland or paths.
        var ruderalis = getOrCreateTagBuilder(ModTags.Blocks.RUDERALIS_SOIL)
                .forceAddTag(BlockTags.SNIFFER_DIGGABLE_BLOCK);
        for (String ground : new String[]{"peat", "silt"}) {
            for (String block : new String[]{"grass_block", "dirt", "coarse_dirt", "podzol", "mud"}) {
                ruderalis.addOptional(new ResourceLocation("regions_unexplored", ground + "_" + block));
            }
        }

        // Ender Haze's ground: end stone by name, so the plant grows on any loader, and #c:end_stones
        // optionally, which is how a modded End's own end stones join. Never farmland. (Fabric API
        // 0.105 names no constant for it, as for #c:sands above.)
        // BetterEnd keeps its ground out of #c:end_stones, so in its biomes where Ender Haze grows wild the ground
        // is named: the Chorus Forest's chorus nylium, the end stone dust of the Dust Wastelands, the Megalake
        // and the Neon Oasis, and the end moss that covers the Glowing Grasslands, the Megalake and the Neon Oasis --
        // the End's own ground under a coat, as a grass block is dirt. Biomes O' Plenty's algal end stone, the floor of
        // its End Wilds, is not in #c:end_stones either.
        getOrCreateTagBuilder(ModTags.Blocks.ENDER_HAZE_SOIL)
                .add(Blocks.END_STONE)
                .addOptionalTag(TagKey.create(Registries.BLOCK, new ResourceLocation("c", "end_stones")))
                .addOptional(new ResourceLocation("betterend", "chorus_nylium"))
                .addOptional(new ResourceLocation("betterend", "endstone_dust"))
                .addOptional(new ResourceLocation("betterend", "end_moss"))
                .addOptional(new ResourceLocation("biomesoplenty", "algal_end_stone"));

        // Echo OG's ground: sculk by name, and nothing else -- not the sensors, shriekers, catalysts or veins
        // that grow on it, which are no floor. Deliberately NOT #minecraft:crops: bone meal is refused and no
        // bee hurries this plant, which grows on experience.
        getOrCreateTagBuilder(ModTags.Blocks.ECHO_OG_SOIL)
                .add(Blocks.SCULK);

        // Maui Wowie's ground, the sea floor by name: sand, red sand, gravel, clay and mud. Never #minecraft:sand,
        // which carries suspicious sand. Deliberately NOT #minecraft:crops: no bee flies under water.
        getOrCreateTagBuilder(ModTags.Blocks.MAUI_WOWIE_SOIL)
                .add(Blocks.SAND)
                .add(Blocks.RED_SAND)
                .add(Blocks.GRAVEL)
                .add(Blocks.CLAY)
                .add(Blocks.MUD);

        // The seagrass meadow that is its farmland: seagrass, tall seagrass and kelp, both kelp blocks.
        getOrCreateTagBuilder(ModTags.Blocks.MAUI_WOWIE_MEADOW)
                .add(Blocks.SEAGRASS)
                .add(Blocks.TALL_SEAGRASS)
                .add(Blocks.KELP)
                .add(Blocks.KELP_PLANT);

        // What a sponge takes with its drops, beside vanilla's kelp and seagrass: our blocks that hold their
        // own water. Never a block that merely stands waterlogged -- a sponge drains that and leaves the block.
        getOrCreateTagBuilder(ModTags.Blocks.SPONGE_CLEARS)
                .add(ModBlocks.MAUI_WOWIE_CROP)
                .add(ModBlocks.MAUI_WOWIE_FLOWER);

        // Open work a Grow Fan's wind blows through, though the shape covers the face: joined iron bars (this version has no bars tag), a joined fence
        // and a closed gate (their collision is 24 pixels tall and spans the block) and mangrove roots (a full
        // collision cube, an open tangle); this version has no copper grates. Our fences and gates come in through
        // #minecraft:wooden_fences and #minecraft:fence_gates; other mods' through the optional #c: tags, and on
        // Forge its own #forge: ones.
        var passes = getOrCreateTagBuilder(ModTags.Blocks.FAN_PASSES_THROUGH)
                .add(Blocks.IRON_BARS)
                .forceAddTag(BlockTags.FENCES)
                .forceAddTag(BlockTags.FENCE_GATES);
        passes.add(Blocks.MANGROVE_ROOTS)
                .addOptionalTag(new ResourceLocation("c", "fences"))
                .addOptionalTag(new ResourceLocation("c", "fence_gates"))
                .addOptionalTag(new ResourceLocation("forge", "fences"))
                .addOptionalTag(new ResourceLocation("forge", "fence_gates"));

        // The wild flowers were in no tag at all, so a sword took as long over one as a fist did and
        // an enderman walked past them. Both of these are joined DIRECTLY rather than by way of
        // #minecraft:small_flowers, and that is the whole point of the entry:
        //
        //   #minecraft:small_flowers is included by #minecraft:flowers, and #minecraft:flowers is
        //   what Bee reads to decide what counts as a flower (verified in the 1.21.1 jar --
        //   findNearestBlock and the pollination check both test it). Joining the umbrella would hand bees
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
        getOrCreateTagBuilder(BlockTags.SWORD_EFFICIENT)
                .add(ModCrops.wilds().map(ModCrops.Wild::flower).toArray(Block[]::new));
        // SATIVA_FLOWER is deliberately absent: it is two blocks tall, and an enderman lifts ONE
        // block. Taking either half orphans the other, which pops off and rolls the loot table --
        // so the mob destroys the plant instead of relocating it, and the block it carries can only
        // ever be put back down as a lone half that immediately breaks again. Vanilla has no double
        // plant in this tag for the same reason. MAUI_WOWIE_FLOWER is absent too: it holds its own water, and
        // set down on land it would be a block of sea there. Vanilla's seagrass is not holdable either.
        getOrCreateTagBuilder(BlockTags.ENDERMAN_HOLDABLE)
                .add(ModCrops.wilds().filter(ModCrops.Wild::holdable).map(ModCrops.Wild::flower).toArray(Block[]::new));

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
        getOrCreateTagBuilder(ModTags.Blocks.HEAT_SOURCES)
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
        // Iron Furnaces' furnaces are furnaces with vanilla's lit state: hot while they burn, as a furnace is.
        // The heater, a block with no state that only feeds them, stays out.
        for (String furnace : new String[] {"copper", "iron", "silver", "gold", "diamond", "emerald", "obsidian",
                "crystal", "netherite", "million", "allthemodium", "vibranium", "unobtainium"}) {
            getOrCreateTagBuilder(ModTags.Blocks.HEAT_SOURCES)
                    .addOptional(new ResourceLocation("ironfurnaces", furnace + "_furnace"));
        }
        // Other mods' burners, braziers, stoves, ovens and heaters, hot while they burn: lit, active, or holding a
        // blaze (Heat#heats reads which). Hot fluids need no entry, their temperature says it, but for soul lava, left
        // at a fluid's default. Fires stay out, as vanilla's fire does; so do blocks with no state to say when they
        // burn (a forge core, a heating coil). Read off ATM10's blocks by hand, each optional.
        for (String id : new String[] {
                "create:blaze_burner", "create:lit_blaze_burner", "createaddition:liquid_blaze_burner",
                "irons_spellbooks:brazier", "irons_spellbooks:brazier_soul", "ars_nouveau:ritual_brazier",
                "ars_nouveau:brazier_relay", "supplementaries:fire_pit", "merrymaking:fireplace_logs",
                "farmersdelight:stove", "refurbished_furniture:light_stove", "refurbished_furniture:dark_stove",
                "twilightforest:cinder_furnace", "twilightforest:fiery_block", "oritech:powered_furnace_block",
                "mekanism:basic_smelting_factory", "mekanism:advanced_smelting_factory",
                "mekanism:elite_smelting_factory", "mekanism:ultimate_smelting_factory", "mekanism:resistive_heater",
                "mekanismgenerators:heat_generator", "mekanismgenerators:gas_burning_generator",
                "mekmm:large_heat_generator", "mekmm:large_gas_burning_generator",
                "xycraft_override:magma_blue", "xycraft_override:magma_green", "xycraft_override:magma_red",
                "xycraft_override:magma_dark", "xycraft_override:magma_light", "allthemodium:soul_lava"}) {
            getOrCreateTagBuilder(ModTags.Blocks.HEAT_SOURCES).addOptional(new ResourceLocation(id));
        }
        // The same, read off the 1.20.1 blocks of All the Mods 9 by hand: furnaces with vanilla's lit state, the stoves
        // of Farmer's Delight's addons and Caupona, and heaters that say when they run. Machines that only shape cold
        // things in a furnace's block (the Aether's freezer) stay out.
        for (String id : new String[] {
                "quark:deepslate_furnace", "quark:blackstone_furnace", "nethersdelight:blackstone_furnace",
                "nethersdelight:blackstone_blast_furnace", "nethersdelight:nether_brick_smoker",
                "nethersdelight:blackstone_stove", "twilightdelight:maze_stove", "ends_delight:end_stove",
                "endersdelight:endstone_stove", "caupona:mud_kitchen_stove", "caupona:brick_kitchen_stove",
                "caupona:stone_brick_kitchen_stove", "caupona:opus_incertum_kitchen_stove",
                "caupona:opus_latericium_kitchen_stove", "cookingforblockheads:oven", "handcrafted:oven",
                "mysticalagriculture:inferium_furnace", "mysticalagriculture:prudentium_furnace",
                "mysticalagriculture:tertium_furnace", "mysticalagriculture:imperium_furnace",
                "mysticalagriculture:supremium_furnace", "mysticalagriculture:awakened_supremium_furnace",
                "securitycraft:keypad_furnace", "securitycraft:keypad_smoker", "securitycraft:keypad_blast_furnace",
                "jumbofurnace:jumbo_furnace", "utilitix:crude_furnace", "ad_astra:etrionic_blast_furnace",
                "blue_skies:horizonite_forge", "thermal:machine_furnace", "mekanism:energized_smelter",
                "mekanism:fuelwood_heater", "immersiveengineering:furnace_heater", "tconstruct:seared_heater",
                "create_new_age:heater", "railcraft:solid_fueled_firebox", "railcraft:fluid_fueled_firebox",
                "theurgy:pyromantic_brazier", "sgjourney:fire_pit"}) {
            getOrCreateTagBuilder(ModTags.Blocks.HEAT_SOURCES).addOptional(new ResourceLocation(id));
        }
        // Cooking for Blockheads' ovens, in every colour it and Dyenamics give them: hot while they bake.
        for (DyeColor color : DyeColor.values()) {
            getOrCreateTagBuilder(ModTags.Blocks.HEAT_SOURCES).addOptional(
                    new ResourceLocation("cookingforblockheads", color.getSerializedName() + "_oven"));
        }
        for (String color : new String[] {"amber", "aquamarine", "bubblegum", "cherenkov", "conifer", "fluorescent",
                "honey", "icy_blue", "lavender", "maroon", "mint", "navy", "peach", "persimmon", "rose", "spring_green",
                "ultramarine", "wine"}) {
            getOrCreateTagBuilder(ModTags.Blocks.HEAT_SOURCES).addOptional(
                    new ResourceLocation("dyenamicsandfriends", "cookingforblockheads_" + color + "_oven"));
        }

        // The block half of the convention tags granted in ModItemTagProvider. Only the two that
        // exist block-side in convention tags v2 -- there is no c:concrete_powders block tag, and
        // c:crops and c:bricks are item-only, since both describe a harvest or a crafting material
        // rather than something placed.
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_STORAGE_BLOCKS_BLOCK).add(ModBlocks.HEMP_BALE);
        // Every living plant of ours is one to Ad Astra, which breaks vanilla's crops and flowers where there is no air
        // (and the temperature is bearable: it checks the cold and the heat first). Seven of the crops were in its tag
        // through #minecraft:crops; the others and the wild plants are in no vanilla flower or crop tag.
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof BushBlock && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Hempdustry.MOD_ID)) {
                getOrCreateTagBuilder(ModTags.OtherMods.DESTROYED_IN_SPACE).add(block);
            }
        }
        // A Thief village guards its hay and its crops; a hemp bale is the same store of the harvest.
        getOrCreateTagBuilder(ModTags.OtherMods.THIEF_PROTECTED).add(ModBlocks.HEMP_BALE);
        getOrCreateTagBuilder(ConventionalBlockTags.STORAGE_BLOCKS)
                .addOptionalTag(ModTags.Conventional.HEMP_STORAGE_BLOCKS_BLOCK);
        getOrCreateTagBuilder(ConventionalBlockTags.CONCRETES).add(ModBlocks.HEMPCRETE_BLOCK);

        // Carry On lifts any block that keeps a block entity, unless it is listed here; of the rest it refuses
        // only a door's half. Every three- and five-tall plant keeps its record on the root, so the root came away
        // from under its other blocks, genetics and all. A tag in another mod's namespace loads as nothing where
        // that mod is not installed. The Stash Jar stays liftable: carrying a full jar is what Carry On is for.
        getOrCreateTagBuilder(TagKey.create(Registries.BLOCK, new ResourceLocation("carryon", "block_blacklist")))
                .forceAddTag(ModTags.Blocks.HEMP_CROPS);

        // Serene Seasons: every hemp crop grows in spring, summer and autumn and rests in winter, as the vanilla crops
        // beside it do, unless ModCrops names its reason to grow all year (Ruderalis, which flowers by age; the
        // Nether's and the End's strains, which have no seasons at home). The Nether's two and the Deep Dark's are in no
        // block tag here, only their seeds are: a listed crop does not grow at all in a biome Serene Seasons or a pack
        // calls infertile, in any season, and those three have no other home. Each entry optional, as the seeds' are.
        for (TagKey<Block> season : ModTags.SereneSeasons.GROWING_SEASON) {
            var growing = getOrCreateTagBuilder(season);
            ModCrops.ALL.stream().filter(crop -> !crop.seasons().yearRound() && !crop.home().barren()).forEach(crop -> growing.addOptional(BuiltInRegistries.BLOCK.getKey(crop.crop())));
        }
        var yearRound = getOrCreateTagBuilder(ModTags.SereneSeasons.YEAR_ROUND);
        ModCrops.ALL.stream().filter(crop -> crop.seasons().yearRound() && !crop.home().barren()).forEach(crop -> yearRound.addOptional(BuiltInRegistries.BLOCK.getKey(crop.crop())));
        // Its third setting breaks an out-of-season crop with no drops. Only a hemp plant's root random-ticks, at
        // any age, so it would take every plant whole, a ripe one too, where vanilla's ripe crops (which stop
        // ticking) are spared. Every hemp crop is listed: out of season hemp waits, as in its second setting. The three
        // in no season's tag never reach the setting; their entries hold if a pack puts them in a season itself.
        var unbreakable = getOrCreateTagBuilder(ModTags.SereneSeasons.UNBREAKABLE);
        ModCrops.ALL.forEach(crop -> unbreakable.addOptional(BuiltInRegistries.BLOCK.getKey(crop.crop())));

        // Dew Drop Farmland takes the random tick from every crop in #minecraft:crops and gives a stage each watered
        // morning instead, on its own farmland alone: hemp in a Grow Pot or a Hydro Tray never grew at all, and in a
        // field its light, its stress and its soil counted for nothing. Every hemp crop keeps its own growth.
        var notDaily = getOrCreateTagBuilder(ModTags.DewDrop.NOT_DAILY);
        ModCrops.ALL.forEach(crop -> notDaily.addOptional(BuiltInRegistries.BLOCK.getKey(crop.crop())));

        // HEMP_LEAVES joins the vanilla leaves tag, which is the only route to shears' 15x mining
        // rule — that rule names this tag rather than a block list (ShearsItem#createToolComponent).
        // #minecraft:sword_efficient includes this tag, so that comes along; the cost that also comes
        // along is #replaceable_by_trees, so a sapling grown beside a wall of these eats it, exactly
        // as it eats a wall of oak leaves.
        //
        // NOTE this is where the 1.21.11 line differs: THERE #minecraft:mineable/hoe includes
        // #minecraft:leaves, so the tag grants hoe-mineability too. On 1.21.1 that tag still lists
        // every leaf block by name, so HOE_MINEABLE below has to name ours as well.
        //
        // The matching ITEM tag is deliberately NOT joined -- it does nothing here but the
        // find-a-tree tutorial hint, and on the 1.21.11 line it would additionally smelt nine hemp
        // leaves into one leaf litter, which is a trade nobody asked for.
        getOrCreateTagBuilder(BlockTags.LEAVES).add(ModBlocks.HEMP_LEAVES);

        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE)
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

        getOrCreateTagBuilder(ModTags.Blocks.GROW_LAMPS).add(ModBlocks.GROW_LAMP);
        // Empty on purpose, so the file exists for a datapack or an addon crop to join: see Mildew.
        getOrCreateTagBuilder(ModTags.Blocks.MILDEW_RESISTANT);
        // Light 15 with no business counting as a light over a plant. The fire tags rather than the
        // blocks by name, so a modded campfire or fire joins by joining vanilla's tag.
        getOrCreateTagBuilder(ModTags.Blocks.NOT_GROW_LIGHTS)
                .forceAddTag(BlockTags.CAMPFIRES)
                .forceAddTag(BlockTags.FIRE)
                .add(Blocks.LAVA)
                .add(Blocks.LAVA_CAULDRON);
        // Other mods' blocks that glow at 15 because they burn, as lava and fire do: their burners, braziers, furnaces
        // and heaters, fires they keep out of #minecraft:fire, and the two hot fluids they left at a fluid's default
        // temperature (every other hot fluid is left out by its temperature, Heat#hotFluid). Read off ATM10's blocks
        // by hand; their lamps, lava lamps and lanterns stay lights. Each optional, so a pack without the mod loads it.
        for (String id : new String[] {
                "create:blaze_burner", "createaddition:liquid_blaze_burner",
                "create_enchantment_industry:blaze_enchanter", "create_enchantment_industry:classic_blaze_enchanter",
                "create_enchantment_industry:blaze_forger", "create_enchantment_industry:blaze_composer",
                "irons_spellbooks:brazier", "irons_spellbooks:brazier_soul", "ars_nouveau:ritual_brazier",
                "ars_nouveau:brazier_relay", "supplementaries:fire_pit", "merrymaking:fireplace_logs",
                "twilightforest:cinder_furnace", "oritech:powered_furnace_block",
                "mekanism:basic_smelting_factory", "mekanism:advanced_smelting_factory",
                "mekanism:elite_smelting_factory", "mekanism:ultimate_smelting_factory", "mekanism:resistive_heater",
                "mekanismgenerators:heat_generator", "mekanismgenerators:gas_burning_generator",
                "mekmm:large_heat_generator", "mekmm:solar_heat_generator", "mekmm:large_gas_burning_generator",
                "dyenamicsandfriends:cookingforblockheads_fluorescent_oven", "iceandfire:dragonforge_fire_core",
                "mahoutsukai:black_fire", "eternal_starlight:amaramber_fire", "irregular_implements:blaze_fire",
                "twilightforest:fire_jet", "twilightforest:encased_fire_jet",
                "allthemodium:soul_lava", "oritech:still_sheol_fire_block", "securitycraft:reinforced_lava_cauldron",
                // On 1.20.1, read off All the Mods 9's.
                "sgjourney:fire_pit", "enderio:cold_fire", "blue_skies:blue_fire", "blue_skies:upsidedown_blue_fire"}) {
            getOrCreateTagBuilder(ModTags.Blocks.NOT_GROW_LIGHTS).addOptional(new ResourceLocation(id));
        }

        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_SHOVEL)
                .add(ModBlocks.HEMPCRETE_POWDER_BLOCK);

        // The bale is a copy of hay in every other respect and hay is hoe-mineable. It was in no
        // mineable tag at all, so no tool sped it up.
        //
        // Hoe *only*. Hay is also in #minecraft:horse_food and #minecraft:llama_food; the hemp bale
        // is deliberately not, and that was a decision rather than an oversight — the mod feeds
        // goats hemp leaf and nothing else, and a bale that feeds horses would start it down the
        // "hemp is a worse wheat for every farm animal" road that goat_food was scoped to avoid.
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_HOE)
                .add(ModBlocks.HEMP_BALE)
                // Named directly, unlike on 1.21.11: see the LEAVES note above.
                .add(ModBlocks.HEMP_LEAVES);

        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE)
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
        getOrCreateTagBuilder(BlockTags.DAMPENS_VIBRATIONS).add(ModBlocks.HEMP_WOOL);
        getOrCreateTagBuilder(BlockTags.OCCLUDES_VIBRATION_SIGNALS).add(ModBlocks.HEMP_WOOL);

        // The carpet joins #minecraft:wool_carpets instead, and that tag is safe where
        // #minecraft:wool is not: it gates only vibration damping, the step-sound blend, llama
        // decoration and a 67-tick fuel entry — no recipe. Damping and fuel therefore come for free
        // via the tag, which is why the carpet is absent from the two tags above.
        //
        // Deliberately NOT in OCCLUDES_VIBRATION_SIGNALS: vanilla's carpets dampen but do not
        // occlude (a carpet is too thin to block a signal outright), and we mirror that exactly.
        getOrCreateTagBuilder(BlockTags.WOOL_CARPETS).add(ModBlocks.HEMP_CARPET);

        getOrCreateTagBuilder(BlockTags.PLANKS).add(ModBlocks.HEMP_PLANKS);
        getOrCreateTagBuilder(BlockTags.WOODEN_SLABS).add(ModBlocks.HEMP_PLANKS_SLAB);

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
        // is AbstractFurnaceBlockEntity's fuel map, and its add skips anything in
        // #minecraft:non_flammable_wood — which every one of these already is.
        getOrCreateTagBuilder(BlockTags.WOODEN_FENCES).add(ModBlocks.HEMP_PLANKS_FENCE);
        getOrCreateTagBuilder(BlockTags.WOODEN_DOORS).add(ModBlocks.HEMP_PLANKS_DOOR);
        getOrCreateTagBuilder(BlockTags.WOODEN_TRAPDOORS).add(ModBlocks.HEMP_PLANKS_TRAPDOOR);
        getOrCreateTagBuilder(BlockTags.FENCE_GATES).add(ModBlocks.HEMP_PLANKS_FENCE_GATE);
        getOrCreateTagBuilder(BlockTags.WALLS).add(ModBlocks.HEMP_BRICKS_WALL);
        getOrCreateTagBuilder(BlockTags.WOODEN_STAIRS).add(ModBlocks.HEMP_PLANKS_STAIRS);
        getOrCreateTagBuilder(BlockTags.WOODEN_BUTTONS).add(ModBlocks.HEMP_PLANKS_BUTTON);
        getOrCreateTagBuilder(BlockTags.WOODEN_PRESSURE_PLATES).add(ModBlocks.HEMP_PLANKS_PRESSURE_PLATE);
        // Parquet is bamboo mosaic's case: the plain stairs and slab tags, never the wooden ones,
        // which are what the recipes for chests, sticks and the rest ask for.
        getOrCreateTagBuilder(BlockTags.STAIRS).add(ModBlocks.HEMP_PARQUET_STAIRS).add(ModBlocks.HEMP_BRICKS_STAIRS);
        getOrCreateTagBuilder(BlockTags.SLABS).add(ModBlocks.HEMP_PARQUET_SLAB).add(ModBlocks.HEMP_BRICKS_SLAB);
        // What a villager's sleep and wake-up tasks check a bed against.
        getOrCreateTagBuilder(BlockTags.BEDS).add(ModBlocks.HEMP_BED);

        getOrCreateTagBuilder(BlockTags.STANDING_SIGNS).add(ModBlocks.HEMP_PLANKS_SIGN);
        getOrCreateTagBuilder(BlockTags.WALL_SIGNS).add(ModBlocks.HEMP_PLANKS_WALL_SIGN);
        getOrCreateTagBuilder(BlockTags.SIGNS).add(ModBlocks.HEMP_PLANKS_SIGN, ModBlocks.HEMP_PLANKS_WALL_SIGN);
        getOrCreateTagBuilder(BlockTags.CEILING_HANGING_SIGNS).add(ModBlocks.HEMP_PLANKS_HANGING_SIGN);
        getOrCreateTagBuilder(BlockTags.WALL_HANGING_SIGNS).add(ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN);
        getOrCreateTagBuilder(BlockTags.ALL_HANGING_SIGNS)
                .add(ModBlocks.HEMP_PLANKS_HANGING_SIGN, ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN);
        getOrCreateTagBuilder(BlockTags.ALL_SIGNS)
                .add(ModBlocks.HEMP_PLANKS_SIGN, ModBlocks.HEMP_PLANKS_WALL_SIGN,
                        ModBlocks.HEMP_PLANKS_HANGING_SIGN, ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN);
    }

    /** An entry's key, which is what a tag entry written as optional is named by. */
    private static <T> ResourceKey<T> keyOf(Registry<T> registry, T value) {
        return ResourceKey.create(registry.key(), registry.getKey(value));
    }
}
