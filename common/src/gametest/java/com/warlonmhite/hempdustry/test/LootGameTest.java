package com.warlonmhite.hempdustry.test;

import net.minecraft.core.registries.Registries;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.loot.LootTableOrigin;
import com.warlonmhite.hempdustry.loot.ModLootTableModifiers;
import com.warlonmhite.hempdustry.platform.Events;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.Vec3;

/**
 * What hemp's blocks give back when broken, and where hemp turns up in vanilla's loot.
 *
 * <p>Every placement is an event hook into somebody else's table, so a typo in a table key or a pool
 * that never lands is invisible: the chest simply fills as vanilla fills it. Each is rolled a thousand
 * times from a seeded {@link Random} — never from a counter, whose consecutive seeds correlate the
 * first draw — and counted against the rate it was pitched at, with a band wide enough that only a
 * real change fails it. The snowy house is the negative: it must hold no hemp at all.
 */
public final class LootGameTest {
    private static final long SEED_SOURCE = 20260929L;
    private static final int ROLLS = 1000;
    private static final BlockPos AT = new BlockPos(1, 1, 1);

    /** Every strain found anywhere in the overworld: the fibre crop too, which a village would grow. */
    private static final Predicate<ItemStack> PLAIN_SEEDS =
            s -> s.is(ModItems.INDICA_SEEDS) || s.is(ModItems.SATIVA_SEEDS) || s.is(ModItems.INDUSTRIAL_HEMP_SEEDS)
                    || s.is(ModItems.CHERRY_WINE_SEEDS);
    /** Seeds found only where they belong, which no village house may hold. */
    private static final Predicate<ItemStack> REGION_BOUND_SEEDS =
            s -> s.is(ModItems.WARPED_KUSH_SEEDS) || s.is(ModItems.RUDERALIS_SEEDS) || s.is(ModItems.CRIMSON_SEEDS);

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void hempTurnsUpWhereItWasKept(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        // Plains and taiga houses: a rare find, a roll at 10%.
        expect(context, BuiltInLootTables.VILLAGE_PLAINS_HOUSE, PLAIN_SEEDS, 60, 140, "a plains village house held hemp seeds");
        expect(context, BuiltInLootTables.VILLAGE_TAIGA_HOUSE, PLAIN_SEEDS, 60, 140, "a taiga village house held hemp seeds");
        expect(context, BuiltInLootTables.VILLAGE_PLAINS_HOUSE, REGION_BOUND_SEEDS, 0, 0,
                "a plains village house held a region-bound strain's seeds");
        expect(context, BuiltInLootTables.VILLAGE_TAIGA_HOUSE, REGION_BOUND_SEEDS, 0, 0,
                "a taiga village house held a region-bound strain's seeds");
        // The desert house: Beldía's alone, as rare.
        expect(context, BuiltInLootTables.VILLAGE_DESERT_HOUSE, s -> s.is(ModItems.BELDIA_SEEDS), 60, 140,
                "a desert village house held Beldía seeds");
        expect(context, BuiltInLootTables.VILLAGE_DESERT_HOUSE, PLAIN_SEEDS, 0, 0,
                "a desert village house held a non-desert strain's seeds");
        // The fisher: weight 2 of 13 over 1-5 rolls comes to about 38% of chests.
        expect(context, BuiltInLootTables.VILLAGE_FISHER, s -> s.is(ModItems.TOASTED_HEMP_SEEDS), 300, 455,
                "a village fisher's chest held toasted hemp seeds");
        // The wreck: canvas is one in four of a 45% roll, about 11% of chests; fibre about 34%.
        expect(context, BuiltInLootTables.SHIPWRECK_SUPPLY, s -> s.is(ModItems.HEMP_CANVAS), 70, 160,
                "a shipwreck supply chest held hemp canvas");
        expect(context, BuiltInLootTables.SHIPWRECK_SUPPLY, s -> s.is(ModItems.HEMP_FIBER), 270, 410,
                "a shipwreck supply chest held hemp fibre");
        // The negative: a snowy house is not a hemp house.
        expect(context, BuiltInLootTables.VILLAGE_SNOWY_HOUSE, PLAIN_SEEDS, 0, 0, "a snowy village house held hemp seeds");

        // Fishing junk: weight 5 beside string's 5, about 4.5% of junk catches outside a jungle.
        LootTable junk = world.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_JUNK);
        LootParams fishing = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(context.absolutePos(AT)))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        int fibre = count(junk, fishing, s -> s.is(ModItems.HEMP_FIBER), 2 * ROLLS);
        context.assertTrue(fibre >= 50 && fibre <= 140,
                fibre + " of " + 2 * ROLLS + " junk catches were hemp fibre, expected about 90");
        context.succeed();
    }

    /**
     * Mojang's experiment packs are the game's own, so their chests take hemp as vanilla's do. Villager
     * Trade Rebalance replaces five chests, three of them ones the mod adds to. On this line vanilla's
     * game-test server enables the experiment's pack but leaves vanilla's own stacked above it (1.21.11
     * puts vanilla first, as a world does), so the chests the test world loads are vanilla's: the rule is
     * asked here of the experiment's copies, stacked over vanilla as a world with the experiment on has
     * them.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void theExperimentsChestsCountAsTheGames(GameTestHelper context) {
        MinecraftServer server = context.getLevel().getServer();
        Pack pack = server.getPackRepository().getPack("trade_rebalance");
        context.assertTrue(pack != null, "this version has no Trade Rebalance experiment pack");
        try (PackResources experiment = pack.open()) {
            List<PackResources> packs = new ArrayList<>(server.getResourceManager().listPacks().toList());
            packs.add(experiment);
            ResourceManager withExperiment = new MultiPackResourceManager(PackType.SERVER_DATA, packs);
            for (ResourceKey<LootTable> key : List.of(BuiltInLootTables.DESERT_PYRAMID,
                    BuiltInLootTables.ABANDONED_MINESHAFT, BuiltInLootTables.PILLAGER_OUTPOST)) {
                String from = withExperiment.getResource(file(key.location())).map(found -> found.source().packId()).orElse("no pack");
                context.assertTrue(from.equals("trade_rebalance"), key.location() + " came from " + from
                        + " with the experiment on top, not from the experiment's pack");
                context.assertTrue(LootTableOrigin.fromTheGameOrAMod(withExperiment, key.location()), "the experiment's "
                        + key.location() + " does not count as the game's: a world with it on would get none of the mod's loot there");
            }
        }
        context.succeed();
    }

    /**
     * The rule the mod adds loot by, asked of the packs a real world loads. Vanilla's main pack and
     * the mod's own are the game's or a mod's (the experiment's, the test above). A datapack laid over them -- built as
     * the game builds one from a world's folder, a pack with no name the game knows -- replaced the
     * temple chest on purpose, and the mod leaves it as its author wrote it; the chests it did not
     * replace are still vanilla's.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aDatapacksChestIsLeftAlone(GameTestHelper context) {
        ResourceManager world = context.getLevel().getServer().getResourceManager();
        ResourceLocation dungeon = BuiltInLootTables.SIMPLE_DUNGEON.location();
        ResourceLocation temple = BuiltInLootTables.DESERT_PYRAMID.location();
        ResourceLocation ours = ModBlocks.DECARBOXYLATOR.getLootTable().location();
        context.assertTrue(LootTableOrigin.fromTheGameOrAMod(world, dungeon), "vanilla's dungeon chest does not count as the game's");
        context.assertTrue(LootTableOrigin.fromTheGameOrAMod(world, temple), "vanilla's temple chest does not count as the game's");
        context.assertTrue(LootTableOrigin.fromTheGameOrAMod(world, ours), "the mod's own " + ours + " does not count as a mod's");

        Path folder = context.getLevel().getServer().getServerDirectory().resolve("hempdustry-test-datapack");
        try {
            Path chest = folder.resolve("data/minecraft/loot_table/chests/desert_pyramid.json");
            Files.createDirectories(chest.getParent());
            Files.writeString(chest, "{\"pools\": []}");
            // As FolderRepositorySource names a pack it finds in a world's folder: no known pack.
            PackResources datapack = new PathPackResources(new PackLocationInfo(
                    "file/hempdustry-test-datapack", Component.literal("hempdustry-test-datapack"), PackSource.WORLD, Optional.empty()), folder);
            List<PackResources> packs = new ArrayList<>(world.listPacks().toList());
            packs.add(datapack);
            ResourceManager withDatapack = new MultiPackResourceManager(PackType.SERVER_DATA, packs);
            context.assertFalse(LootTableOrigin.fromTheGameOrAMod(withDatapack, temple),
                    "a datapack's own temple chest counts as the game's: the mod would add to a chest its author replaced");
            context.assertTrue(LootTableOrigin.fromTheGameOrAMod(withDatapack, dungeon),
                    "a datapack that replaced the temple chest made vanilla's dungeon chest count as the datapack's");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            try (Stream<Path> files = Files.walk(folder)) {
                files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            } catch (IOException ignored) {
                // Nothing was written, or it is gone already.
            }
        }
        context.succeed();
    }

    /**
     * A Sifting Box broken with a batch ready gives the batch back, as a full composter gives its bone
     * meal — which batch following the box's state exactly as a click would — and a box still filling
     * gives only itself.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aReadyBoxGivesItsBatch(GameTestHelper context) {
        BlockState ready = ModBlocks.SIFTING_BOX.defaultBlockState().setValue(SiftingBoxBlock.LEVEL, SiftingBoxBlock.READY_LEVEL);
        assertDrops(context, ready.setValue(SiftingBoxBlock.CONTENT, SiftingBoxBlock.Content.PLANT).setValue(SiftingBoxBlock.FILLED, false),
                ModItems.KIEF, "a ready dry sift");
        assertDrops(context, ready.setValue(SiftingBoxBlock.CONTENT, SiftingBoxBlock.Content.PLANT).setValue(SiftingBoxBlock.FILLED, true),
                ModItems.BUBBLE_HASH, "a ready wash");
        assertDrops(context, ready.setValue(SiftingBoxBlock.CONTENT, SiftingBoxBlock.Content.KIEF),
                ModItems.FILTERED_KIEF, "a ready re-sift");
        List<ItemStack> filling = Block.getDrops(
                ready.setValue(SiftingBoxBlock.LEVEL, SiftingBoxBlock.FULL_LEVEL), context.getLevel(), context.absolutePos(AT), null);
        context.assertTrue(filling.size() == 1 && filling.getFirst().is(ModBlocks.SIFTING_BOX.asItem()),
                "a box still filling dropped " + filling + " instead of only itself");
        context.succeed();
    }

    /**
     * A Decarboxylator placed from an item an anvil renamed keeps the name: on its screen, through a
     * save and a load, and back onto the item when broken — vanilla's furnace, in all three.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aNamedMachineKeepsItsName(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(AT);
        context.setBlock(AT, ModBlocks.DECARBOXYLATOR);
        ItemStack named = new ItemStack(ModBlocks.DECARBOXYLATOR);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("The Oven"));
        DecarboxylatorBlockEntity machine = context.<DecarboxylatorBlockEntity>getBlockEntity(AT);
        machine.applyComponentsFromItemStack(named);

        context.assertTrue(machine.getDisplayName().getString().equals("The Oven"),
                "a renamed Decarboxylator's screen is titled " + machine.getDisplayName().getString());
        BlockEntity reloaded = BlockEntity.loadStatic(pos, machine.getBlockState(),
                machine.saveWithFullMetadata(world.registryAccess()), world.registryAccess());
        context.assertTrue(reloaded instanceof DecarboxylatorBlockEntity loaded
                        && loaded.getDisplayName().getString().equals("The Oven"),
                "the Decarboxylator's name did not survive a save and a load");
        List<ItemStack> drops = Block.getDrops(machine.getBlockState(), world, pos, machine);
        context.assertTrue(drops.size() == 1 && Component.literal("The Oven").equals(drops.getFirst().get(DataComponents.CUSTOM_NAME)),
                "a broken renamed Decarboxylator dropped " + drops + " without its name");
        context.succeed();
    }

    /** One place a switch under {@code loot} puts something, and what it puts there. */
    private record Probe(String key, ResourceKey<LootTable> table, Predicate<ItemStack> what, String description) {
    }

    /**
     * Each switch under {@code loot} takes away its own additions and nobody else's, and {@code enabled=false} takes
     * them all. The additions are built as the tables load, so each config is run through the injection itself, onto a
     * table of nothing but what it adds, rolled 200 times from a seeded {@link Random} with every chance raised to a
     * sure thing (tall grass at one in ten): with its switch on a probe's item turns up, with it off never.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void eachLootSwitchTakesOnlyItsOwn(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Predicate<ItemStack> buds = s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("_buds");
        List<Probe> probes = List.of(
                new Probe("grassSeeds", Blocks.TALL_GRASS.getLootTable(),
                        s -> s.is(ModItems.INDICA_SEEDS) || s.is(ModItems.SATIVA_SEEDS), "tall grass's hemp seeds"),
                new Probe("chestSeeds", BuiltInLootTables.SIMPLE_DUNGEON, PLAIN_SEEDS, "a dungeon chest's seed stash"),
                new Probe("chestSeeds", BuiltInLootTables.SHIPWRECK_SUPPLY, s -> s.is(ModItems.INDUSTRIAL_HEMP_SEEDS),
                        "a shipwreck's Industrial Hemp seeds"),
                new Probe("chestSeeds", BuiltInLootTables.BASTION_HOGLIN_STABLE, s -> s.is(ModItems.CRIMSON_SEEDS),
                        "a hoglin stable's Crimson Weed seeds"),
                new Probe("chestSeeds", ResourceKey.create(Registries.LOOT_TABLE,
                        ResourceLocation.fromNamespaceAndPath("birdnest", "gameplay/birds_nest_loot")),
                        s -> s.is(ModItems.INDICA_SEEDS) || s.is(ModItems.SATIVA_SEEDS), "a Bird Nests nest's hemp seed"),
                new Probe("chestBuds", BuiltInLootTables.BASTION_TREASURE, buds, "a bastion treasure's buds"),
                new Probe("chestBuds", BuiltInLootTables.SHIPWRECK_SUPPLY, s -> s.is(ModItems.SCHWAG), "a shipwreck's schwag"),
                new Probe("archaeologySeeds", BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_COMMON,
                        s -> s.is(ModItems.RUDERALIS_SEEDS), "a brushed trail ruin's Ruderalis seeds"),
                new Probe("archaeologySeeds", BuiltInLootTables.SNIFFER_DIGGING, s -> s.is(ModItems.RUDERALIS_SEEDS),
                        "a sniffer's Ruderalis seeds"),
                new Probe("barterSeeds", BuiltInLootTables.PIGLIN_BARTERING,
                        s -> s.is(ModItems.WARPED_KUSH_SEEDS) || s.is(ModItems.CRIMSON_SEEDS), "a piglin's Nether seeds"),
                new Probe("shipwreckFiber", BuiltInLootTables.SHIPWRECK_SUPPLY,
                        s -> s.is(ModItems.HEMP_FIBER) || s.is(ModItems.HEMP_CANVAS), "a shipwreck's fibre and canvas"),
                new Probe("fisherBait", BuiltInLootTables.VILLAGE_FISHER, s -> s.is(ModItems.TOASTED_HEMP_SEEDS),
                        "a fisher's toasted hemp seeds"),
                new Probe("fishingJunk", BuiltInLootTables.FISHING_JUNK, s -> s.is(ModItems.HEMP_FIBER), "fishing junk's fibre"),
                new Probe("chestSeeds", other("ctov:chests/village/village_farm"), PLAIN_SEEDS,
                        "a Choices of Towns and Villages farm's seed stash"),
                new Probe("shipwreckFiber", other("medieval_buildings:chests/ship_chests"),
                        s -> s.is(ModItems.HEMP_FIBER) || s.is(ModItems.HEMP_CANVAS), "a Medieval Buildings ship's fibre and canvas"),
                new Probe("discs", BuiltInLootTables.SIMPLE_DUNGEON, s -> ModItems.MUSIC_DISCS.contains(s.getItem()),
                        "a dungeon chest's music discs"));
        // Tall grass checks that it is the half broken with the other half standing, as vanilla's own pools do.
        BlockPos grass = context.absolutePos(AT);
        world.setBlock(grass.below(), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        DoublePlantBlock.placeAt(world, Blocks.TALL_GRASS.defaultBlockState(), grass, Block.UPDATE_CLIENTS);
        LootParams broken = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(grass))
                .withParameter(LootContextParams.BLOCK_STATE, world.getBlockState(grass))
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .create(LootContextParamSets.BLOCK);
        LootParams chest = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(grass))
                .create(LootContextParamSets.CHEST);

        List<String> offs = new ArrayList<>();
        offs.add(null);
        probes.stream().map(Probe::key).distinct().forEach(offs::add);
        offs.add("enabled");
        context.assertTrue(offs.size() == 11, "the probes reach " + (offs.size() - 2) + " switches, not all nine");
        // Each pool the mod adds is named by its kind, so a switch taking one out leaves every other's name as it was
        // (NeoForge names them hempdustry:<kind>, and a pack script finds a pool by its name); no table gets one name twice.
        Map<ResourceKey<LootTable>, List<String>> allOn = new java.util.HashMap<>();
        for (Probe probe : probes) {
            allOn.computeIfAbsent(probe.table(), key -> poolNames(world, key));
        }
        for (String off : offs) {
            String json = "{ \"loot\": { \"chanceMultiplier\": 10.0" + (off == null ? "" : ", \"" + off + "\": false") + " } }";
            ConfigGameTest.withConfig(json, () -> {
                for (Map.Entry<ResourceKey<LootTable>, List<String>> table : allOn.entrySet()) {
                    List<String> names = poolNames(world, table.getKey());
                    context.assertTrue(table.getValue().containsAll(names) && names.size() == new java.util.HashSet<>(names).size()
                                    && table.getValue().size() == new java.util.HashSet<>(table.getValue()).size(),
                            table.getKey().location() + "'s added pools are " + names + " with " + (off == null
                                    ? "every switch on" : "loot." + off + " off") + ", where every switch on names them "
                                    + table.getValue());
                }
                for (Probe probe : probes) {
                    LootTable added = injected(world, probe.table());
                    int found = count(added, probe.table().equals(Blocks.TALL_GRASS.getLootTable()) ? broken : chest,
                            probe.what(), 200);
                    boolean on = off == null || !off.equals("enabled") && !off.equals(probe.key());
                    context.assertTrue(on == (found > 0), probe.description() + " turned up " + found + " times in 200 with "
                            + (off == null ? "every switch on" : "loot." + off + " off") + (on ? ", expected some" : ", expected none"));
                }
            });
        }
        context.succeed();
    }

    /** What one of another mod's chest tables may hold of ours, and whether it holds anything at all. */
    private record OtherChest(String table, Predicate<ItemStack> allowed, String what) {
    }

    private static ResourceKey<LootTable> other(String id) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(id));
    }

    /**
     * Other mods' villages, ships, caravans, castles and mansion keep what their place calls for, and only that: a
     * house of no region the strains found everywhere, a desert house the desert's, a region's house its own strain, a
     * Nether house or a Dungeons and Taverns fortress room the Nether's, the End's castle Ender Haze; a ship, a caravan
     * or a beekeeper's barrel its cordage. A mushroom, ocean or beach house, a library and a tavern hold nothing of ours; nor do Repurposed Structures' oak, birch, dark forest and giant
     * taiga houses, which copy a vanilla house's seeds themselves. Run through the injection itself, as the tables
     * load with their mod, every chance raised tenfold, 200 rolls from a seeded {@link Random}.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void otherModsChestsKeepTheirPlacesSeeds(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Predicate<ItemStack> kush = s -> s.is(ModItems.INDICA_SEEDS);
        Predicate<ItemStack> haze = s -> s.is(ModItems.SATIVA_SEEDS);
        Predicate<ItemStack> nether = s -> s.is(ModItems.WARPED_KUSH_SEEDS) || s.is(ModItems.CRIMSON_SEEDS);
        Predicate<ItemStack> cordage = s -> s.is(ModItems.HEMP_FIBER) || s.is(ModItems.HEMP_CANVAS);
        List<OtherChest> chests = List.of(
                new OtherChest("ctov:chests/village/village_farm", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("biomeswevegone:chests/village/skyris/house", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("biomeswevegone:chests/village/salem/house", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("takesapillage:chests/bastille/farm", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("revampedvillages:plains_common", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("medieval_buildings:chests/town_outside_chests", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("nova_structures:chests/village/village_birch_house", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("nova_structures:chests/witch_villa/gardening", PLAIN_SEEDS, "the shared seeds"),
                new OtherChest("revampedvillages:desert_common", s -> s.is(ModItems.BELDIA_SEEDS), "Beldía"),
                new OtherChest("natures_spirit:chests/village/village_adobe_house", s -> s.is(ModItems.BELDIA_SEEDS), "Beldía"),
                new OtherChest("ctov:chests/village/village_jungle_house", kush, "Purple Kush"),
                new OtherChest("kaisyn:village/village_swamp_house", kush, "Purple Kush"),
                new OtherChest("minecraft:chests/village/village_jungle_house", kush, "Purple Kush"),
                new OtherChest("minecraft:chests/village/village_swamp_house", kush, "Purple Kush"),
                new OtherChest("repurposed_structures:chests/villages/badlands_house", haze, "Lemon Haze"),
                new OtherChest("revampedvillages:savanna_common", haze, "Lemon Haze"),
                new OtherChest("repurposed_structures:chests/villages/cherry_house", s -> s.is(ModItems.CHERRY_WINE_SEEDS), "Cherry Wine"),
                new OtherChest("ctov:chests/village/village_mountain_house", s -> s.is(ModItems.RUDERALIS_SEEDS), "Ruderalis"),
                new OtherChest("revampedvillages:snowy_common", s -> s.is(ModItems.RUDERALIS_SEEDS), "Ruderalis"),
                new OtherChest("repurposed_structures:chests/villages/warped_house", nether, "the Nether's seeds"),
                new OtherChest("medieval_nether:barrier_house", nether, "the Nether's seeds"),
                new OtherChest("minecraft:chests/nether_fortress/fort_inside_generic", nether, "the Nether's seeds"),
                new OtherChest("medievalend:end_castle", s -> s.is(ModItems.ENDER_HAZE_SEEDS), "Ender Haze"),
                new OtherChest("minecraft:chests/illager_mansion/generic",
                        PLAIN_SEEDS.or(s -> s.is(ModItems.WHITE_WIDOW_SEEDS)), "the mansion's stash"),
                new OtherChest("medieval_buildings:chests/ship_barrel", cordage, "fibre and canvas"),
                new OtherChest("classic_caravans:cargo/swamp_harvest",
                        s -> s.is(ModItems.HEMP_FIBER) || s.is(ModBlocks.HEMP_BALE.asItem()), "fibre and bales"),
                new OtherChest("friendsandfoes:barrels/beekeeper_hut", s -> s.is(ModItems.HEMP_FIBER), "fibre"),
                new OtherChest("nova_structures:chests/food_supply", s -> false, "nothing"),
                new OtherChest("minecraft:chests/nether_fortress/fort_inside", s -> false, "nothing"),
                new OtherChest("ctov:chests/village/village_mushroom_house", s -> false, "nothing"),
                new OtherChest("repurposed_structures:chests/villages/ocean_house", s -> false, "nothing"),
                new OtherChest("repurposed_structures:chests/villages/oak_house", s -> false, "nothing"),
                new OtherChest("repurposed_structures:chests/villages/birch_house", s -> false, "nothing"),
                new OtherChest("repurposed_structures:chests/villages/dark_forest_house", s -> false, "nothing"),
                new OtherChest("repurposed_structures:chests/villages/giant_taiga_house", s -> false, "nothing"),
                new OtherChest("ctov:chests/village/village_beach_house", s -> false, "nothing"),
                new OtherChest("ctov:chests/village/village_library", s -> false, "nothing"));
        LootParams chest = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(context.absolutePos(AT)))
                .create(LootContextParamSets.CHEST);
        Predicate<ItemStack> ours = s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("hempdustry");
        ConfigGameTest.withConfig("{ \"loot\": { \"chanceMultiplier\": 10.0 } }", () -> {
            for (OtherChest probe : chests) {
                LootTable added = injected(world, other(probe.table()));
                int found = count(added, chest, ours, 200);
                int stray = count(added, chest, ours.and(probe.allowed().negate()), 200);
                boolean empty = probe.what().equals("nothing");
                context.assertTrue(stray == 0 && (empty ? found == 0 : found > 0), probe.table() + " held something of ours "
                        + found + " times in 200, " + stray + " of them not " + probe.what() + ", expected "
                        + (empty ? "nothing" : probe.what() + " alone"));
            }
        });
        context.succeed();
    }

    /** The names of the pools the mod adds to {@code key} under the running config, in the order it adds them. */
    private static List<String> poolNames(ServerLevel world, ResourceKey<LootTable> key) {
        List<String> names = new java.util.ArrayList<>();
        ModLootTableModifiers.modify(key, true, world.registryAccess(), new Events.LootTableEditor() {
            @Override
            public void addPool(String name, LootPool.Builder pool) {
                names.add(name);
            }

            @Override
            public void addToEveryPool(LootPoolEntryContainer.Builder<?> entry) {
            }
        });
        return names;
    }

    /** A table of only what the mod adds to {@code key} under the running config: its own pools, and one more for entries. */
    private static LootTable injected(ServerLevel world, ResourceKey<LootTable> key) {
        LootTable.Builder table = LootTable.lootTable();
        LootPool.Builder entries = LootPool.lootPool().setRolls(ConstantValue.exactly(1));
        boolean[] anyEntry = {false};
        ModLootTableModifiers.modify(key, true, world.registryAccess(), new Events.LootTableEditor() {
            @Override
            public void addPool(String name, LootPool.Builder pool) {
                table.withPool(pool);
            }

            @Override
            public void addToEveryPool(LootPoolEntryContainer.Builder<?> entry) {
                entries.add(entry);
                anyEntry[0] = true;
            }
        });
        if (anyEntry[0]) {
            table.withPool(entries);
        }
        return table.build();
    }

    // ----- helpers -----

    private static void expect(GameTestHelper context, ResourceKey<LootTable> key, Predicate<ItemStack> what,
                               int low, int high, String description) {
        ServerLevel world = context.getLevel();
        LootTable table = world.getServer().reloadableRegistries().getLootTable(key);
        LootParams chest = new LootParams.Builder(world)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(context.absolutePos(AT)))
                .create(LootContextParamSets.CHEST);
        int found = count(table, chest, what, ROLLS);
        context.assertTrue(found >= low && found <= high,
                description + " " + found + " times in " + ROLLS + ", expected " + low + "-" + high);
    }

    private static ResourceLocation file(ResourceLocation table) {
        return ResourceLocation.fromNamespaceAndPath(table.getNamespace(), "loot_table/" + table.getPath() + ".json");
    }

    private static int count(LootTable table, LootParams params, Predicate<ItemStack> what, int rolls) {
        Random seeds = new Random(SEED_SOURCE);
        int found = 0;
        for (int i = 0; i < rolls; i++) {
            if (table.getRandomItems(params, seeds.nextLong()).stream().anyMatch(what)) {
                found++;
            }
        }
        return found;
    }

    private static void assertDrops(GameTestHelper context, BlockState state, Item batch, String description) {
        List<ItemStack> drops = Block.getDrops(state, context.getLevel(), context.absolutePos(AT), null);
        boolean box = drops.stream().anyMatch(s -> s.is(ModBlocks.SIFTING_BOX.asItem()));
        int pieces = drops.stream().filter(s -> s.is(batch)).mapToInt(ItemStack::getCount).sum();
        context.assertTrue(box && pieces == SiftingBoxBlock.YIELD && drops.size() == 2,
                description + " broken dropped " + drops + ", expected the box and " + SiftingBoxBlock.YIELD + " " + batch);
    }
}
