package com.warlonmhite.hempdustry.loot;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.platform.Events;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Strain;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import com.warlonmhite.hempdustry.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.ApplyExplosionDecay;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import java.util.function.Predicate;

/**
 * Runtime tweaks to vanilla loot tables.
 *
 * <p>A strain-agnostic hemp seed, as a low-key on-ramp into the mod:
 * <ul>
 *   <li>Tall grass &amp; large ferns drop one when broken, following the vanilla grass →
 *       wheat-seeds rule (not sheared, small chance, Fortune-boosted, explosion decay).</li>
 *   <li>A few exploration chests (shipwreck / dungeon / mineshaft / mansion / outpost) hold a small
 *       stash — vanilla already seeds crops into most of these, and the rest fit the theme.</li>
 *   <li>Plains and taiga village houses hold a few, as each vanilla village house holds its biome's
 *       crop ({@link #VILLAGE_HOUSE_SEED_CHANCE}); desert houses and the desert temple hold Beldía's.</li>
 * </ul>
 * <b>A tall plant rolls its loot table twice per break</b> — once for the half that was hit, once
 * more as the orphan pops off — so the grass pool carries vanilla's own two-halves guard. See
 * {@link #onlyTheHalfThatWasBroken}; without it the seed drops at double the shipped rate.
 *
 * <p>Hemp fibre and canvas in shipwreck supply chests, as cordage and sailcloth rather than as an
 * on-ramp — see {@link #SHIPWRECK_FIBER_CHANCE} — and a little schwag beside vanilla's poisonous
 * potatoes, see {@link #SHIPWRECK_SCHWAG_CHANCE}. Toasted hemp seed in a village fisher's chest, as
 * bait ({@link #FISHER_BAIT_WEIGHT}), and hemp fibre among fishing junk.
 *
 * <p>And the mod's music discs in the two chests vanilla stocks its common discs in. Their creeper drop is
 * <em>not</em> here — that comes free from joining {@code #minecraft:creeper_drop_music_discs}
 * (see {@code ModItemTagProvider}), which the vanilla creeper table already rolls.
 *
 * <p>Each kind of addition has a switch of its own under {@code loot} in the config, all of them under
 * {@code loot.enabled}: {@code grassSeeds}, {@code chestSeeds} (every seed stash in a chest, the shipwreck's fibre-crop
 * seeds too), {@code chestBuds} (buds in the Ancient City, buried treasure and a bastion's treasure, schwag in a
 * shipwreck), {@code archaeologySeeds} (brushing and a sniffer's dig), {@code barterSeeds}, {@code shipwreckFiber},
 * {@code fisherBait}, {@code fishingJunk} and {@code discs}. See {@link #modify}.
 */
public class ModLootTableModifiers {

    /** Chance per broken plant to drop a hemp seed. Kept very small on purpose. */
    private static final float GRASS_SEED_CHANCE = 0.01f; // 1%

    /** Chance per applicable chest to contain a hemp-seed stash. */
    private static final float CHEST_SEED_CHANCE = 0.30f;

    /**
     * Chance per applicable chest to contain one of our discs. Vanilla's 13/cat sit at weight 15 in
     * those chests' main pool (~20% a given chest holds one); we can't slot into an existing pool
     * from a loot-table event, so this is a separate roll deliberately pitched a little rarer.
     */
    private static final float CHEST_DISC_CHANCE = 0.12f;

    /**
     * Chance a shipwreck's supply chest holds a coil of hemp fibre. Deliberately generous — this is
     * ship's stores, not treasure. Hemp <em>is</em> the historical naval fibre: the Corderie Royale
     * at Rochefort was built in 1666 under Louis XIV purely to make the navy's cordage, its rope-walk
     * turning out 200 m lengths over 20 cm thick, and the word "canvas" comes from "cannabis". A
     * wrecked ship with no rope aboard is the odd thing, not one with some.
     */
    private static final float SHIPWRECK_FIBER_CHANCE = 0.45f;

    /**
     * Chance a shipwreck's supply chest holds a few schwag. It is where vanilla keeps its own
     * poisonous potatoes (weight 7 of 84, two to six at a time), and pressed low-grade weed is what
     * smugglers really moved by boat. Pitched at about what three of those 84 weights would come to
     * over the pool's three to ten rolls, rather than the potato's seven: every schwag is still two
     * decarboxylated hemp in the oven, and a wreck should not be a butter farm.
     */
    private static final float SHIPWRECK_SCHWAG_CHANCE = 0.20f;

    /**
     * Chance a desert temple chest holds 1-3 Beldía seeds. A temple has four chests, so about 59% a
     * temple holds some: more likely than not, and the main way a player meets the plant.
     */
    private static final float DESERT_TEMPLE_SEED_CHANCE = 0.20f;

    /**
     * Weight of Beldía seeds inside the one pool of the desert well's and the desert pyramid's
     * brushing tables. Both total 8, so this is about 11% a brush -- a brick's or an emerald's share
     * -- and each sherd gets a ninth rarer. A weight, not a chance, so {@code loot.chanceMultiplier}
     * leaves it alone.
     *
     * <p><b>Inside the existing pool, never a pool of its own.</b> A brushed block keeps exactly one
     * item: {@code BrushableBlockEntity} logs "Expected max 1 loot from loot table" and drops the rest.
     */
    private static final int DESERT_ARCHAEOLOGY_SEED_WEIGHT = 1;
    /**
     * Chance a plains or taiga village house chest holds 1-3 hemp seeds. Vanilla stocks each village
     * house with its biome's crop — wheat seeds in a savanna house (10 of 46), pumpkin seeds in a taiga
     * one (5 of 54), beetroot seeds in a snowy one — and hemp was grown beside European villages for
     * its fibre, worked by village trades like the hemp comber; Marseille's Canebière is named for a
     * hemp field. <b>But kept rare</b> (Warlon Mhite): seeds are meant to be a find, so this is pitched
     * at a house's rare tier — what weight 1 of its main pool comes to over three to eight rolls, the
     * book's and the emerald's share — not at a common crop's. A roll of its own rather than a weight,
     * so the rate is the same on every Minecraft version: here each chest has one pool, but from
     * 1.21.2 on both keep a second (the bundle) that an edit to every pool would reach.
     */
    private static final float VILLAGE_HOUSE_SEED_CHANCE = 0.10f;
    private static final Set<ResourceKey<LootTable>> VILLAGE_HOUSE_SOURCES = Set.of(
            BuiltInLootTables.VILLAGE_PLAINS_HOUSE,
            BuiltInLootTables.VILLAGE_TAIGA_HOUSE);
    /** Beldía seeds in a desert village house, where the desert's farmers live — as rare as the others. */
    private static final float DESERT_HOUSE_SEED_CHANCE = 0.10f;
    /**
     * Weight of toasted hemp seeds (1-3) in a village fisher's chest, beside vanilla's wheat seeds at 3
     * of 11 — vanilla's own nod to bait. Cooked hemp seed, <i>chènevis</i>, is the classic European
     * coarse-fishing bait, soaked and cooked for roach and bream: the toasted seed is that bait. The
     * chest has one pool, so it goes in as a weight.
     */
    private static final int FISHER_BAIT_WEIGHT = 2;
    /** Weight of hemp fibre in fishing junk, at string's own 5 of 110: an old line, a scrap of net. */
    private static final int FISHING_JUNK_FIBER_WEIGHT = 5;
    /**
     * Hemp canvas against hemp fibre inside the shipwreck's cordage roll, 1 to 3: sailcloth beside the
     * rope, both from the same stores, and still one roll so a wreck holds no more hemp than it did.
     */
    private static final int SHIPWRECK_FIBER_WEIGHT = 3;
    private static final int SHIPWRECK_CANVAS_WEIGHT = 1;

    private static final Set<ResourceKey<LootTable>> DESERT_ARCHAEOLOGY_SOURCES = Set.of(
            BuiltInLootTables.DESERT_WELL_ARCHAEOLOGY,
            BuiltInLootTables.DESERT_PYRAMID_ARCHAEOLOGY);

    /**
     * Chance a shipwreck's supply chest holds Industrial Hemp seed — the crop the rope and the sails
     * came from. Its own roll, beside the strain seed pool rather than in it, so a wreck's odds of a
     * smoking strain do not thin out. Pitched below that pool's 30%: Ditchweed is the main source.
     */
    private static final float SHIPWRECK_INDUSTRIAL_SEED_CHANCE = 0.25f;

    /**
     * Chance a shipwreck's supply chest holds a seed or two of Dud Weed, the sport of the fibre crop
     * beside it in the stores: seed hemp is a ship's food and bird seed, and a plant with nothing to
     * smoke is the one a cargo of it would be. Its own roll, as Industrial Hemp's is, and less than half
     * as likely, so the farm stays the main way to it.
     */
    private static final float SHIPWRECK_DUD_WEED_SEED_CHANCE = 0.10f;

    /**
     * Chance a bastion's treasure chest keeps a few Nether buds beside its gold. The piglins' grave
     * goods: a 2,700-year-old grave in western China held nearly two pounds of female flower beside a
     * warrior's bow, and the oldest braziers of burnt cannabis were in a cemetery. Placement is the
     * whole story -- vanilla never explains piglins.
     */
    private static final float BASTION_TREASURE_BUD_CHANCE = 0.5f;

    /**
     * Weight of Nether seeds in piglin bartering, against vanilla's 469: about 2.1% a gold ingot, an
     * ender pearl's odds. Vanilla already barters soul sand and nylium, so a Nether seed is its kind of
     * trade. A weight is not a chance, so {@code loot.chanceMultiplier} leaves it alone.
     */
    private static final int BARTER_SEED_WEIGHT = 10;

    /**
     * Weight of Ruderalis seeds inside the one pool of the common trail-ruins brushing table, which
     * holds 31 entries totalling 45 -- so 1 of 46, about 2.2% a brush. Vanilla already keeps wheat
     * and beetroot seeds there at weight 1 each, its own grammar for an old farmer's seed stock. Not
     * the rare table: that one is twelve collectibles, and a seed would dilute them.
     *
     * <p>A weight, not a chance, so {@code loot.chanceMultiplier} leaves it alone. And inside the
     * existing pool, never a pool of its own -- a brushed block keeps exactly one item.
     */
    private static final int TRAIL_RUINS_SEED_WEIGHT = 1;

    /**
     * Chance a sniffer's dig also turns up a Ruderalis seed. <b>A pool of its own, on top of
     * vanilla's</b>: that table is one roll between torchflower seeds and pitcher pod, and a third
     * entry would take both to a third -- and slow sniffer breeding with them, since
     * {@code #minecraft:sniffer_food} is torchflower seeds alone. So vanilla's even split is untouched
     * and a sniffer now and then digs up two things at once. With its eight-minute sniff cooldown
     * that is about one seed per sniffer per half hour: a key, never a supply.
     */
    private static final float SNIFFER_SEED_CHANCE = 0.25f;

    /**
     * Chance a bastion's hoglin stable chest holds Crimson Weed seeds -- the piglins' feed for their
     * hoglins, beside the crimson fungus and roots vanilla already keeps there. That pool rolls 3-4
     * times over 14 entries of weight 1, so one more entry would turn up in about 22% of chests; the
     * table has four pools, so this is a roll of its own at that chance rather than a weight.
     */
    private static final float HOGLIN_STABLE_SEED_CHANCE = 0.22f;

    /**
     * Chance an end city chest -- or the end ship's, which draws the same table -- holds Ender Haze
     * seeds, beside the beetroot seeds vanilla already left there. Its main pool rolls 2-6 times over
     * 25 entries weighing 89 in all, beetroot seeds at 5; one more entry of weight 5 would turn up in
     * about 19% of chests. The table has a second pool (the spire trim), so this is a roll of its own
     * at that chance rather than a weight.
     */
    private static final float END_CITY_SEED_CHANCE = 0.19f;

    /**
     * Chance a woodland mansion chest holds White Widow seeds: a roll of its own beside the shared
     * seed stash, at that stash's chance. Vanilla builds mansions in dark forests and pale gardens
     * ({@code #minecraft:has_structure/woodland_mansion}), so the mansion is the pale garden's own
     * house, and the pale garden is small and rare enough that its plant needs a second door.
     */
    private static final float MANSION_SEED_CHANCE = CHEST_SEED_CHANCE;

    /**
     * Chance an Ancient City chest holds a few Echo OG buds: the first chest of a raid gives the smoke that
     * makes the rest of it quieter. Vanilla's main pool there rolls 5-10 times over 84 in weights, so a
     * weight-3 entry (the Bottle o' Enchanting beside it) turns up in about 24% of chests and a weight-2 in
     * about 16%; the table has a second pool (the trims), so this is a roll of its own, at the chance
     * between the two.
     */
    private static final float ANCIENT_CITY_BUD_CHANCE = 0.20f;

    /**
     * Chance the Ancient City's ice box holds Echo OG seeds, the city's cold store: real seed is kept alive
     * dry and cold. One chest in a city, so about half of them, and nowhere else.
     */
    private static final float ICE_BOX_SEED_CHANCE = 0.50f;

    /**
     * Chance an ocean ruin's chest holds 1-3 Maui Wowie seeds, beside vanilla's wheat (weight 10 there): the old
     * island farmers' stock. Warm and cold ruins share these two tables ({@code OceanRuinPiece}), so the roll
     * carries a biome check of its own, {@code #hempdustry:maui_wowie_gen}: only a warm ruin has them.
     */
    private static final float OCEAN_RUIN_SEED_CHANCE = 0.25f;

    /**
     * Weight of Maui Wowie seeds inside the one pool of the warm ocean ruin's brushing table, which holds 15
     * in weights with wheat at 2 among them: 2 in 17, about 12% a brushed block. A weight, so
     * {@code loot.chanceMultiplier} leaves it alone, and inside vanilla's pool, as a brushed block keeps one item.
     */
    private static final int WARM_RUIN_ARCHAEOLOGY_SEED_WEIGHT = 2;

    /**
     * Chance a buried treasure holds 1-3 Maui Wowie buds, beside vanilla's Heart of the Sea and its potions of
     * Water Breathing: the chain runs ruin chest, treasure map, treasure, buds. A roll of its own.
     */
    private static final float BURIED_TREASURE_BUD_CHANCE = 0.25f;

    /**
     * Chance a bird's nest from Bird Nests holds a hemp seed, a roll of its own beside the one thing the nest gives:
     * hemp seed is a bird food of old, and the nest already keeps wheat seeds at one in eight. One seed of a strain
     * found everywhere, the grass's.
     */
    private static final float BIRD_NEST_SEED_CHANCE = 0.10f;

    /** Bird Nests' table: a nest found in leaves and opened. Loaded only with that mod. */
    private static final ResourceKey<LootTable> BIRD_NEST = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath("birdnest", "gameplay/birds_nest_loot"));

    // ----- other mods' villages and chests -----
    //
    // Village mods that build their houses from tables of their own (Choices of Towns and Villages, Repurposed
    // Structures, Oh The Biomes We've Gone, It Takes a Pillage, Towns and Towers, Luki's Grand Capitals, Nature's
    // Spirit, Medieval Buildings) left a player in their villages with no hemp to find. Their houses and farms keep
    // the village roll: VILLAGE_HOUSE_SEED_CHANCE, of the strains found everywhere in a house of no region, of the
    // desert's in a desert house, and in a house of a region of its own of that region's strain, as a desert house
    // keeps the desert's. Nothing in a mushroom, ocean or beach house, a library or a workshop. Each key names a
    // table that exists only with its mod, so nothing here needs to ask which mods are loaded.
    //
    // Repurposed Structures copies every other mod's items from a vanilla village house's table into its own houses,
    // on by default (its StructureModdedLootImporter): its oak, birch and dark forest houses take the plains house's,
    // its giant taiga house the taiga house's. Those four already keep our village roll through that copy, so they are
    // left to it here: a pool of ours beside it would roll the stash twice. Its other houses take what fits them
    // only from us; the copy gives some of them a vanilla house's seeds too, as it would any mod's.

    /**
     * Other mods' village houses and farms of no region: the strains found everywhere. Dungeons and Taverns' witch villa
     * counts its garden room's chest among them, a gardener's seeds beside its pumpkin and beetroot seeds.
     */
    private static final Set<ResourceKey<LootTable>> OTHER_VILLAGE_HOUSES = tables(
            "ctov:chests/village/village_farm",
            "ctov:chests/village/village_dark_forest_house",
            "biomeswevegone:chests/village/forgotten/house",
            "biomeswevegone:chests/village/pumpkin_patch/house",
            "biomeswevegone:chests/village/salem/house",
            "biomeswevegone:chests/village/skyris/house",
            "takesapillage:chests/bastille/farm",
            "revampedvillages:plains_common",
            "revampedvillages:taiga_common",
            "medieval_buildings:chests/town_outside_chests",
            "medieval_buildings:chests/medium_shack_hay_bale",
            "nova_structures:chests/village/village_birch_house",
            "nova_structures:chests/witch_villa/gardening");

    /** Other mods' desert village houses, which keep the desert's strains as vanilla's desert house does. */
    private static final Set<ResourceKey<LootTable>> OTHER_DESERT_HOUSES = tables(
            "revampedvillages:desert_common",
            "natures_spirit:chests/village/village_adobe_house");

    /**
     * Other mods' village houses of a region, each with the seeds of the strain that grows wild there: Purple Kush in
     * the jungle and the swamp, Lemon Haze on the savanna and in the badlands, Cherry Wine in the cherry grove,
     * Ruderalis in the mountains and the snow. Dungeons and Taverns' jungle and swamp villages keep their houses' chests
     * under vanilla's naming, in tables vanilla never had.
     */
    private static final Map<ResourceKey<LootTable>, Item> REGION_HOUSES = Map.ofEntries(
            Map.entry(table("ctov:chests/village/village_jungle_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("ctov:chests/village/village_swamp_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("ctov:chests/village/village_badlands_house"), ModItems.SATIVA_SEEDS),
            Map.entry(table("ctov:chests/village/village_mountain_house"), ModItems.RUDERALIS_SEEDS),
            Map.entry(table("minecraft:chests/village/village_jungle_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("minecraft:chests/village/village_swamp_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("repurposed_structures:chests/villages/jungle_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("repurposed_structures:chests/villages/swamp_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("repurposed_structures:chests/villages/bamboo_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("repurposed_structures:chests/villages/badlands_house"), ModItems.SATIVA_SEEDS),
            Map.entry(table("repurposed_structures:chests/villages/cherry_house"), ModItems.CHERRY_WINE_SEEDS),
            Map.entry(table("repurposed_structures:chests/villages/mountains_house"), ModItems.RUDERALIS_SEEDS),
            Map.entry(table("biomeswevegone:chests/village/swamp/house"), ModItems.INDICA_SEEDS),
            Map.entry(table("biomeswevegone:chests/village/red_rock/house"), ModItems.SATIVA_SEEDS),
            Map.entry(table("kaisyn:village/village_jungle_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("kaisyn:village/village_swamp_house"), ModItems.INDICA_SEEDS),
            Map.entry(table("kaisyn:village/village_badlands_house"), ModItems.SATIVA_SEEDS),
            Map.entry(table("revampedvillages:savanna_common"), ModItems.SATIVA_SEEDS),
            Map.entry(table("revampedvillages:snowy_common"), ModItems.RUDERALIS_SEEDS));

    /**
     * Repurposed Structures' crimson and warped village houses, in the Nether: its seeds, at the village chance. A
     * strain of the Overworld would be out of place there.
     */
    private static final Set<ResourceKey<LootTable>> NETHER_VILLAGE_HOUSES = tables(
            "repurposed_structures:chests/villages/crimson_house",
            "repurposed_structures:chests/villages/warped_house");

    /** Medieval Buildings' Nether barrier house, its fortress: the Nether's seeds at a fortress's chance. */
    private static final ResourceKey<LootTable> MEDIEVAL_NETHER_HOUSE = table("medieval_nether:barrier_house");

    /** Medieval Buildings' End castle and pyramid, its end cities: Ender Haze's seeds at an end city's chance. */
    private static final Set<ResourceKey<LootTable>> MEDIEVAL_END_CHESTS = tables(
            "medievalend:end_castle",
            "medievalend:end_castle_barrer",
            "medievalend:end_pyramid");

    /**
     * Dungeons and Taverns' woodland mansion keeps its rooms' chests in tables of its own, never vanilla's mansion
     * chest, where the mansion's stash is; its generic room chest takes that stash back. It fills about 160 chests
     * where vanilla's mansion has a few, so at a third of the mansion's chance.
     */
    private static final ResourceKey<LootTable> TAVERNS_MANSION = table("minecraft:chests/illager_mansion/generic");
    private static final float TAVERNS_MANSION_SEED_CHANCE = CHEST_SEED_CHANCE / 3;

    /** Medieval Buildings' ship stores: a shipwreck's cordage and sailcloth, at a shipwreck's chance. */
    private static final Set<ResourceKey<LootTable>> SHIP_STORES = tables(
            "medieval_buildings:chests/ship_chests",
            "medieval_buildings:chests/ship_barrel");

    /**
     * Pillager Caravans' harvest cargo from the plains and the swamp, where hemp is grown: a roll of fibre or a bale
     * beside its wheat and potatoes, at a shipwreck's chance for its stores.
     */
    private static final Set<ResourceKey<LootTable>> CARAVAN_HARVEST = tables(
            "classic_caravans:cargo/plains_harvest",
            "classic_caravans:cargo/swamp_harvest");
    private static final int CARGO_FIBER_WEIGHT = 3;

    /**
     * Friends&Foes' beekeeper hut keeps one barrel of stores, string among them: hemp fibre beside it, as much, at a
     * shipwreck's chance for its stores.
     */
    private static final ResourceKey<LootTable> BEEKEEPER_HUT = table("friendsandfoes:barrels/beekeeper_hut");
    private static final int CARGO_BALE_WEIGHT = 1;

    private static ResourceKey<LootTable> table(String id) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(id));
    }

    private static Set<ResourceKey<LootTable>> tables(String... ids) {
        Set<ResourceKey<LootTable>> keys = new LinkedHashSet<>();
        for (String id : ids) {
            keys.add(table(id));
        }
        return Set.copyOf(keys);
    }

    /** The two chest tables of the ocean ruins, warm and cold alike. */
    private static final Set<ResourceKey<LootTable>> OCEAN_RUIN_SOURCES = Set.of(
            BuiltInLootTables.UNDERWATER_RUIN_SMALL,
            BuiltInLootTables.UNDERWATER_RUIN_BIG);

    /**
     * Vanilla's own "player didn't use shears" gate — same one wheat seeds use on grass.
     *
     * <p>A method rather than a constant for the 1.21.11 line's sake, where an item predicate names
     * its items through a lookup that exists only once the registries load; on this line it needs none.
     */
    private static LootItemCondition.Builder withoutShears(HolderLookup.Provider registries) {
        return MatchTool.toolMatches(ItemPredicate.Builder.item()
                .of(Items.SHEARS)).invert();
    }

    /**
     * The two-block plants that carry a hemp seed, mapped to the block itself — the block is needed
     * to build {@link #onlyTheHalfThatWasBroken}, which has to name it.
     */
    private static final Map<ResourceKey<LootTable>, Block> GRASS_SOURCES = Map.of(
            Blocks.TALL_GRASS.getLootTable(), Blocks.TALL_GRASS,
            Blocks.LARGE_FERN.getLootTable(), Blocks.LARGE_FERN);

    private static final Set<ResourceKey<LootTable>> CHEST_SOURCES = Set.of(
            BuiltInLootTables.SHIPWRECK_SUPPLY,
            BuiltInLootTables.SIMPLE_DUNGEON,
            BuiltInLootTables.ABANDONED_MINESHAFT,
            BuiltInLootTables.WOODLAND_MANSION,
            BuiltInLootTables.PILLAGER_OUTPOST);

    /**
     * The Nether's own chests, where its seeds are found instead: a fortress, and a bastion's stores. Dungeons and
     * Taverns' fortress keeps vanilla's chest beside one of its own, its inner rooms', which counts as a fortress's.
     */
    private static final Set<ResourceKey<LootTable>> NETHER_CHEST_SOURCES = Set.of(
            BuiltInLootTables.NETHER_BRIDGE,
            BuiltInLootTables.BASTION_OTHER,
            table("minecraft:chests/nether_fortress/fort_inside_generic"));

    /** The two chests vanilla stocks its common (creeper-droppable) discs in — 13 and cat. */
    private static final Set<ResourceKey<LootTable>> DISC_CHEST_SOURCES = Set.of(
            BuiltInLootTables.SIMPLE_DUNGEON,
            BuiltInLootTables.WOODLAND_MANSION);

    /**
     * Supply chests only — cordage is stores and rigging, not valuables, so it has no business in a
     * shipwreck's treasure chest and nothing to do with the map chest.
     */
    private static final Set<ResourceKey<LootTable>> FIBER_CHEST_SOURCES = Set.of(
            BuiltInLootTables.SHIPWRECK_SUPPLY);

    /**
     * <b>Vanilla's guard against a two-block plant paying out twice, and it is load-bearing.</b>
     *
     * <p>Breaking one half of a tall plant rolls its loot table <em>twice</em>: once from
     * {@code DoublePlantBlock#playerWillDestroy} for the half the player hit, and once more as the orphaned half
     * pops off. Vanilla is immune because both of its pools pair "this is the half that was broken"
     * with "the other half is still standing" — true on the first roll, false on the second, since by
     * then the partner is gone. A pool injected without that pair fires on both, and the drop rate is
     * silently {@code 1-(1-p)²} instead of {@code p}.
     *
     * <p>Measured on a dedicated server, 2026-08-22: with the chance dialled to 10% for signal, an
     * explicit single roll gave 8.5% and a real block break gave 19.75% (n=400 each) — the double.
     * Both halves are covered rather than only the lower, so it makes no difference which end of the
     * plant the player swings at, exactly as vanilla's own two pools arrange.
     */
    private static LootItemCondition.Builder onlyTheHalfThatWasBroken(Block plant) {
        return AnyOfCondition.anyOf(
                AllOfCondition.allOf(half(plant, DoubleBlockHalf.LOWER),
                        partnerAt(plant, DoubleBlockHalf.UPPER, 1)),
                AllOfCondition.allOf(half(plant, DoubleBlockHalf.UPPER),
                        partnerAt(plant, DoubleBlockHalf.LOWER, -1)));
    }

    /** "The block being broken is {@code plant}, on this half." */
    private static LootItemCondition.Builder half(Block plant, DoubleBlockHalf which) {
        return LootItemBlockStatePropertyCondition.hasBlockStateProperties(plant)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(DoublePlantBlock.HALF, which));
    }

    /** "{@code offsetY} away there is still a {@code plant} on the other half." */
    private static LootItemCondition.Builder partnerAt(Block plant, DoubleBlockHalf which, int offsetY) {
        return LocationCheck.checkLocation(
                LocationPredicate.Builder.location().setBlock(BlockPredicate.Builder.block()
                        .of(plant)
                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(DoublePlantBlock.HALF, which))),
                new BlockPos(0, offsetY, 0));
    }

    /**
     * Whether these seeds' crop has its home in {@code home} (see {@link ModCrops.Home}). The lore is
     * placement: a desert plant is found in the desert, a city's in its city.
     *
     * <p><b>Code, not a tag, and it has to be.</b> Item tags are not bound yet while loot tables load:
     * reading one here throws "Trying to access unbound tag" and takes the server down with it. Nothing
     * is lost either, since each of these plants needs a crop block of its own, which is code no
     * datapack can add.
     */
    private static Predicate<Item> from(ModCrops.Home home) {
        return seeds -> ModCrops.home(seeds) == home;
    }

    /** Whether these seeds belong to one place, and so stay out of the tall grass and the shared chests. */
    private static boolean isRegionBound(Item seeds) {
        return ModCrops.home(seeds).regionBound();
    }

    /**
     * One roll at {@code base} for 1-3 seeds of one plant strain: every strain whose seeds are
     * {@code found} there, at equal weight, so the chance stays {@code base} however many strains exist
     * and which you get is a coin flip. A region-bound plant is found only where it belongs -- Beldía
     * in the desert, Warped Kush in the Nether, Ruderalis underground, Crimson Weed in the hoglin
     * stables, Ender Haze in the end cities, White Widow in the pale garden's mansions, Dud
     * Weed in a hemp field and a shipwreck's stores, Echo OG in the Ancient City's ice box, Maui Wowie in the warm
     * ocean ruins -- and every other strain everywhere else. Driven off the loaded strain registry, so a
     * datapack strain appears here without touching this file.
     */
    private static LootPool.Builder seedStash(HolderLookup.Provider registries, float base, Predicate<Item> found) {
        LootPool.Builder pool = LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(chance(base)));
        for (Holder.Reference<Strain> strain : Strain.all(registries)) {
            strain.value().seedItem().filter(found)
                    .ifPresent(seeds -> pool.add(LootItem.lootTableItem(seeds)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))));
        }
        return pool;
    }

    /** A ship's cordage roll: fibre, or now and then canvas, at a shipwreck's chance. */
    private static LootPool.Builder shipStores() {
        return LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(chance(SHIPWRECK_FIBER_CHANCE)))
                .add(LootItem.lootTableItem(ModItems.HEMP_FIBER)
                        .setWeight(SHIPWRECK_FIBER_WEIGHT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4))))
                .add(LootItem.lootTableItem(ModItems.HEMP_CANVAS)
                        .setWeight(SHIPWRECK_CANVAS_WEIGHT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))));
    }

    /** A shipped chance after {@code loot.chanceMultiplier}, kept inside 0..1 whatever is configured. */
    private static float chance(float base) {
        return Mth.clamp((float) (base * HempdustryConfig.get().loot().chanceMultiplier()), 0.0F, 1.0F);
    }

    /** The loot settings the tables last loaded with: at start and at every {@code /reload}, never by a test's call. */
    private static volatile HempdustryConfig.Loot builtWith;

    public static void modifyLootTables() {
        Services.EVENTS.onLootTableLoad((key, builtIn, registries, table) -> {
            builtWith = HempdustryConfig.get().loot();
            modify(key, builtIn, registries, table);
        });
    }

    /**
     * The loot settings the running loot tables were built with, if any table has loaded yet: what
     * {@code /hempdustry reload} compares a new file with, since only {@code /reload} builds the tables again.
     */
    public static Optional<HempdustryConfig.Loot> builtWith() {
        return Optional.ofNullable(builtWith);
    }

    /**
     * What the mod adds to the table {@code key} as it loads, as the loot event hands it over: at start and on every
     * {@code /reload}, never on {@code /hempdustry reload}. Each kind of addition has its own switch under
     * {@code loot}, all of them under {@code loot.enabled}; one switched off adds nothing, and the others add exactly
     * what they add with it on, in the same order.
     *
     * <p>Every pool added is named for its kind ({@code seeds}, {@code buds}, {@code fibre}, {@code discs}...), never
     * for its place in the table: NeoForge names a pool {@code hempdustry:<kind>}, and a pack script that edits one by
     * name finds the same pool whichever switches are off.
     */
    public static void modify(ResourceKey<LootTable> key, boolean builtIn, HolderLookup.Provider registries,
                              Events.LootTableEditor table) {
        if (!builtIn) {
            // Don't touch datapack overrides, only the game's and the mods' tables: a pack
            // curator who replaces a chest table meant to replace it, and an injection they cannot
            // see is not something to hand them. Mojang's experiment packs count as the game's --
            // Villager Trade Rebalance replaces the desert temple, mineshaft and outpost chests,
            // and a player who turns it on keeps the mod's loot in them (LootTableOrigin).
            return;
        }
        // A pack curator can override a loot *table* with a datapack, but not an injection like
        // this one -- which is exactly why the switches exist. Read per event rather than cached:
        // loot tables are rebuilt on /reload, so a change takes effect with everything else then (not on
        // /hempdustry reload, which reads the config file and rebuilds nothing).
        HempdustryConfig.Loot loot = HempdustryConfig.get().loot();
        if (!loot.enabled()) {
            return;
        }
        // One switch per kind of addition. The tables each branch answers for are disjoint, so a branch switched off
        // falls through the rest without a match, and adds nothing.
        if (GRASS_SOURCES.containsKey(key) && loot.grassSeeds()) {
            Holder<Enchantment> fortune =
                    registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
            // One entry per active strain at equal weight inside a single roll: the *chance* of
            // finding a hemp seed stays GRASS_SEED_CHANCE no matter how many strains exist, and
            // which strain you get is a coin flip. (A pool picks exactly one of its entries.)
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(onlyTheHalfThatWasBroken(GRASS_SOURCES.get(key)))
                    .when(withoutShears(registries))
                    .when(LootItemRandomChanceCondition.randomChance(chance(GRASS_SEED_CHANCE)));
            // Driven off the loaded strain registry, so a datapack strain's seeds appear in
            // grass without touching this file.
            // Seedless strains — the hash family — are simply not in the pool: there is no
            // seed to find, and a pool entry per plant strain is what keeps the coin flip fair.
            // Nor is a region's own: Beldía is found where it grows, nothing from warped nylium
            // grows in a meadow's grass, and Ruderalis grows nowhere until it is dug up. Nor is
            // Cherry Wine's, which the chests share but the grass leaves to its grove.
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(seeds -> ModCrops.home(seeds) == ModCrops.Home.SHARED)
                        .ifPresent(seeds -> pool.add(LootItem.lootTableItem(seeds)
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune, 2))
                        .apply(ApplyExplosionDecay.explosionDecay())));
            }
            table.addPool("grass_seeds", pool);
        } else if (CHEST_SOURCES.contains(key) && loot.chestSeeds()) {
            table.addPool("seeds", seedStash(registries, CHEST_SEED_CHANCE, seeds -> !isRegionBound(seeds)));
            if (key.equals(BuiltInLootTables.WOODLAND_MANSION)) {
                table.addPool("pale_seeds", seedStash(registries, MANSION_SEED_CHANCE, from(ModCrops.Home.PALE)));
            }
        } else if (key.equals(TAVERNS_MANSION) && loot.chestSeeds()) {
            table.addPool("seeds", seedStash(registries, TAVERNS_MANSION_SEED_CHANCE, seeds -> !isRegionBound(seeds)));
            table.addPool("pale_seeds", seedStash(registries, TAVERNS_MANSION_SEED_CHANCE, from(ModCrops.Home.PALE)));
        } else if ((VILLAGE_HOUSE_SOURCES.contains(key) || OTHER_VILLAGE_HOUSES.contains(key)) && loot.chestSeeds()) {
            table.addPool("seeds", seedStash(registries, VILLAGE_HOUSE_SEED_CHANCE, seeds -> !isRegionBound(seeds)));
        } else if (REGION_HOUSES.containsKey(key) && loot.chestSeeds()) {
            Item region = REGION_HOUSES.get(key);
            table.addPool("region_seeds", seedStash(registries, VILLAGE_HOUSE_SEED_CHANCE, seeds -> seeds == region));
        } else if (NETHER_VILLAGE_HOUSES.contains(key) && loot.chestSeeds()) {
            table.addPool("nether_seeds", seedStash(registries, VILLAGE_HOUSE_SEED_CHANCE, from(ModCrops.Home.NETHER)));
        } else if (OTHER_DESERT_HOUSES.contains(key) && loot.chestSeeds()) {
            table.addPool("desert_seeds", seedStash(registries, DESERT_HOUSE_SEED_CHANCE, from(ModCrops.Home.DESERT)));
        } else if (key.equals(MEDIEVAL_NETHER_HOUSE) && loot.chestSeeds()) {
            table.addPool("nether_seeds", seedStash(registries, CHEST_SEED_CHANCE, from(ModCrops.Home.NETHER)));
        } else if (MEDIEVAL_END_CHESTS.contains(key) && loot.chestSeeds()) {
            table.addPool("end_seeds", seedStash(registries, END_CITY_SEED_CHANCE, from(ModCrops.Home.END)));
        } else if (key.equals(BuiltInLootTables.DESERT_PYRAMID) && loot.chestSeeds()) {
            table.addPool("desert_seeds", seedStash(registries, DESERT_TEMPLE_SEED_CHANCE, from(ModCrops.Home.DESERT)));
        } else if (key.equals(BuiltInLootTables.VILLAGE_DESERT_HOUSE) && loot.chestSeeds()) {
            table.addPool("desert_seeds", seedStash(registries, DESERT_HOUSE_SEED_CHANCE, from(ModCrops.Home.DESERT)));
        } else if (NETHER_CHEST_SOURCES.contains(key) && loot.chestSeeds()) {
            table.addPool("nether_seeds", seedStash(registries, CHEST_SEED_CHANCE, from(ModCrops.Home.NETHER)));
        } else if (DESERT_ARCHAEOLOGY_SOURCES.contains(key) && loot.archaeologySeeds()) {
            // Into vanilla's one brushing pool, as a weighted entry beside the sherds.
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(from(ModCrops.Home.DESERT))
                        .ifPresent(seeds -> table.addToEveryPool(LootItem.lootTableItem(seeds)
                                .setWeight(DESERT_ARCHAEOLOGY_SEED_WEIGHT)));
            }
        } else if (key.equals(BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_COMMON) && loot.archaeologySeeds()) {
            // Into vanilla's one brushing pool, beside its wheat and beetroot seeds.
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(from(ModCrops.Home.BURIED))
                        .ifPresent(seeds -> table.addToEveryPool(LootItem.lootTableItem(seeds)
                                .setWeight(TRAIL_RUINS_SEED_WEIGHT)));
            }
        } else if (key.equals(BuiltInLootTables.SNIFFER_DIGGING) && loot.archaeologySeeds()) {
            // A second pool, never a third entry in vanilla's -- see SNIFFER_SEED_CHANCE.
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(SNIFFER_SEED_CHANCE)));
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(from(ModCrops.Home.BURIED))
                        .ifPresent(seeds -> pool.add(LootItem.lootTableItem(seeds)));
            }
            table.addPool("sniffer_seeds", pool);
        } else if (key.equals(BuiltInLootTables.BASTION_HOGLIN_STABLE) && loot.chestSeeds()) {
            table.addPool("stable_seeds", seedStash(registries, HOGLIN_STABLE_SEED_CHANCE, from(ModCrops.Home.STABLE)));
        } else if (key.equals(BuiltInLootTables.END_CITY_TREASURE) && loot.chestSeeds()) {
            table.addPool("end_seeds", seedStash(registries, END_CITY_SEED_CHANCE, from(ModCrops.Home.END)));
        } else if (key.equals(BuiltInLootTables.ANCIENT_CITY) && loot.chestBuds()) {
            // Buds, never seeds: a city's chests hold its smoke, its ice box its seed.
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(ANCIENT_CITY_BUD_CHANCE)));
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                Strain value = strain.value();
                if (value.seedItem().filter(from(ModCrops.Home.CITY)).isPresent()) {
                    pool.add(LootItem.lootTableItem(value.buds())
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                            .apply(RollGeneticsFunction.rollGenetics()));
                }
            }
            table.addPool("buds", pool);
        } else if (key.equals(BuiltInLootTables.ANCIENT_CITY_ICE_BOX) && loot.chestSeeds()) {
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(ICE_BOX_SEED_CHANCE)));
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(from(ModCrops.Home.CITY))
                        .ifPresent(seeds -> pool.add(LootItem.lootTableItem(seeds)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4)))));
            }
            table.addPool("city_seeds", pool);
        } else if (OCEAN_RUIN_SOURCES.contains(key) && loot.chestSeeds()) {
            table.addPool("ocean_seeds", seedStash(registries, OCEAN_RUIN_SEED_CHANCE, from(ModCrops.Home.OCEAN))
                    .when(LocationCheck.checkLocation(LocationPredicate.Builder.location().setBiomes(
                            registries.lookupOrThrow(Registries.BIOME).getOrThrow(ModTags.Biomes.MAUI_WOWIE_GEN)))));
        } else if (key.equals(BuiltInLootTables.OCEAN_RUIN_WARM_ARCHAEOLOGY) && loot.archaeologySeeds()) {
            // Into vanilla's one brushing pool, beside its wheat.
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(from(ModCrops.Home.OCEAN))
                        .ifPresent(seeds -> table.addToEveryPool(LootItem.lootTableItem(seeds)
                                .setWeight(WARM_RUIN_ARCHAEOLOGY_SEED_WEIGHT)));
            }
        } else if (key.equals(BIRD_NEST) && loot.chestSeeds()) {
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(BIRD_NEST_SEED_CHANCE)));
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(from(ModCrops.Home.SHARED))
                        .ifPresent(seeds -> pool.add(LootItem.lootTableItem(seeds)));
            }
            table.addPool("nest_seeds", pool);
        } else if (key.equals(BuiltInLootTables.BURIED_TREASURE) && loot.chestBuds()) {
            // Buds, never seeds: the ruins keep the seed, the treasure the smoke.
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(BURIED_TREASURE_BUD_CHANCE)));
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                Strain value = strain.value();
                if (value.seedItem().filter(from(ModCrops.Home.OCEAN)).isPresent()) {
                    pool.add(LootItem.lootTableItem(value.buds())
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                            .apply(RollGeneticsFunction.rollGenetics()));
                }
            }
            table.addPool("buds", pool);
        } else if (key.equals(BuiltInLootTables.BASTION_TREASURE) && loot.chestBuds()) {
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(BASTION_TREASURE_BUD_CHANCE)));
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                Strain value = strain.value();
                if (value.seedItem().filter(from(ModCrops.Home.NETHER)).isPresent()) {
                    pool.add(LootItem.lootTableItem(value.buds())
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                            .apply(RollGeneticsFunction.rollGenetics()));
                }
            }
            table.addPool("buds", pool);
        } else if (key.equals(BuiltInLootTables.PIGLIN_BARTERING) && loot.barterSeeds()) {
            // Into vanilla's one bartering pool, as a weighted entry beside soul sand and the rest,
            // rather than a second pool -- which would hand one over on top of every barter.
            for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                strain.value().seedItem().filter(from(ModCrops.Home.NETHER))
                        .ifPresent(seeds -> table.addToEveryPool(LootItem.lootTableItem(seeds)
                                .setWeight(BARTER_SEED_WEIGHT)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))));
            }
        }

        // Independent of the seed branch above — a shipwreck's supply chest is also a seed chest,
        // and a wreck holding both rope and a few seeds is exactly what a wreck should hold.
        if (FIBER_CHEST_SOURCES.contains(key)) {
            // Three switches over one chest: the stores (shipwreckFiber), the smuggled schwag (chestBuds) and the
            // fibre crop's seeds (chestSeeds). One switched off takes its own pools away and leaves the others in.
            if (loot.shipwreckFiber()) {
                table.addPool("fibre", shipStores());
            }
            if (loot.chestBuds()) {
                table.addPool("schwag", LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .when(LootItemRandomChanceCondition.randomChance(chance(SHIPWRECK_SCHWAG_CHANCE)))
                        .add(LootItem.lootTableItem(ModItems.SCHWAG)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4)))));
            }
            if (loot.chestSeeds()) {
                table.addPool("industrial_hemp_seeds", LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .when(LootItemRandomChanceCondition.randomChance(chance(SHIPWRECK_INDUSTRIAL_SEED_CHANCE)))
                        .add(LootItem.lootTableItem(ModItems.INDUSTRIAL_HEMP_SEEDS)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))));
                // One pool per seed item, not per strain: a pack's strain may reuse another's seeds, and a pool is
                // named by its item (NeoForge refuses a table two pools of one name).
                Set<Item> sports = new LinkedHashSet<>();
                for (Holder.Reference<Strain> strain : Strain.all(registries)) {
                    strain.value().seedItem().filter(from(ModCrops.Home.SPORT)).ifPresent(sports::add);
                }
                for (Item seeds : sports) {
                    table.addPool("sport_seeds/" + BuiltInRegistries.ITEM.getKey(seeds).toString().replace(':', '/'),
                            LootPool.lootPool()
                                    .setRolls(ConstantValue.exactly(1))
                                    .when(LootItemRandomChanceCondition.randomChance(chance(SHIPWRECK_DUD_WEED_SEED_CHANCE)))
                                    .add(LootItem.lootTableItem(seeds)
                                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 2)))));
                }
            }
        }

        // Other mods' ships and caravans: stores, not valuables, so cordage and nothing of the wreck's own story.
        if (SHIP_STORES.contains(key) && loot.shipwreckFiber()) {
            table.addPool("fibre", shipStores());
        }
        if (CARAVAN_HARVEST.contains(key) && loot.shipwreckFiber()) {
            table.addPool("cargo", LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(SHIPWRECK_FIBER_CHANCE)))
                    .add(LootItem.lootTableItem(ModItems.HEMP_FIBER)
                            .setWeight(CARGO_FIBER_WEIGHT)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 4))))
                    .add(LootItem.lootTableItem(ModBlocks.HEMP_BALE)
                            .setWeight(CARGO_BALE_WEIGHT)));
        }

        if (key.equals(BEEKEEPER_HUT) && loot.shipwreckFiber()) {
            table.addPool("fibre", LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(SHIPWRECK_FIBER_CHANCE)))
                    .add(LootItem.lootTableItem(ModItems.HEMP_FIBER)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))));
        }

        // Both of these have exactly one pool, so the hemp goes in beside vanilla's own entries
        // as a weight, the way the desert brushing tables take Beldía.
        if (key.equals(BuiltInLootTables.VILLAGE_FISHER) && loot.fisherBait()) {
            table.addToEveryPool(LootItem.lootTableItem(ModItems.TOASTED_HEMP_SEEDS)
                    .setWeight(FISHER_BAIT_WEIGHT)
                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3))));
        }
        if (key.equals(BuiltInLootTables.FISHING_JUNK) && loot.fishingJunk()) {
            table.addToEveryPool(LootItem.lootTableItem(ModItems.HEMP_FIBER)
                    .setWeight(FISHING_JUNK_FIBER_WEIGHT));
        }
        // Independent of the seed branch above — the two disc chests are also seed chests.
        // One entry per disc at equal weight inside a single roll, the same shape as the seed
        // pool above: the *chance* of finding one of our discs stays CHEST_DISC_CHANCE however
        // many we ship, and which one you get is a coin flip.
        if (DISC_CHEST_SOURCES.contains(key) && loot.discs()) {
            LootPool.Builder pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1))
                    .when(LootItemRandomChanceCondition.randomChance(chance(CHEST_DISC_CHANCE)));
            for (Item disc : ModItems.MUSIC_DISCS) {
                pool.add(LootItem.lootTableItem(disc));
            }
            table.addPool("discs", pool);
        }
    }
}
