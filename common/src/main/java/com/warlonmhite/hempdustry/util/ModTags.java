package com.warlonmhite.hempdustry.util;

import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.List;

public class ModTags {

    public static class Biomes {

        public static final TagKey<Biome> INDICA_FLOWER_GEN = createTag("indica_flower_gen");
        /**
         * Biomes of {@link #INDICA_FLOWER_GEN} that grow no wild Purple Kush all the same: a biome another mod files
         * under a convention tag we read ({@code #c:is_swamp}) that is no home for it, a frozen marsh.
         */
        public static final TagKey<Biome> NOT_INDICA_FLOWER_GEN = createTag("not_indica_flower_gen");
        public static final TagKey<Biome> INDICA_FLOWER_GEN_CAVE = createTag("indica_flower_gen_cave");
        /**
         * Biomes of {@link #INDICA_FLOWER_GEN_CAVE} that are no cave: surface biomes another mod files under
         * {@code #c:is_lush}. The surface tag decides whether Purple Kush grows there.
         */
        public static final TagKey<Biome> NOT_INDICA_FLOWER_GEN_CAVE = createTag("not_indica_flower_gen_cave");
        // Three disjoint tiers — see the tag JSONs in resources and ModConfiguredFeatures.
        public static final TagKey<Biome> SATIVA_FLOWER_GEN = createTag("sativa_flower_gen");
        public static final TagKey<Biome> SATIVA_FLOWER_GEN_SPARSE = createTag("sativa_flower_gen_sparse");
        public static final TagKey<Biome> SATIVA_FLOWER_GEN_RARE = createTag("sativa_flower_gen_rare");
        public static final TagKey<Biome> BELDIA_GEN = createTag("beldia_gen");
        public static final TagKey<Biome> DITCHWEED_GEN = createTag("ditchweed_gen");
        /**
         * Biomes of {@link #DITCHWEED_GEN} that grow no wild Ditchweed all the same: another mod's dry or alpine
         * grassland filed under {@code #c:is_plains}, where a lowland weed of ditches and riverbanks finds no water.
         */
        public static final TagKey<Biome> NOT_DITCHWEED_GEN = createTag("not_ditchweed_gen");
        /**
         * Rivers whose biome covers only the middle of the channel, their banks belonging to the land beside them
         * (Climate Rivers'): Ditchweed's river and field patches are taken to the nearest bank there.
         */
        public static final TagKey<Biome> DITCHWEED_WIDE_RIVER_GEN = createTag("ditchweed_wide_river_gen");
        public static final TagKey<Biome> WARPED_KUSH_GEN = createTag("warped_kush_gen");
        /** Where Ruderalis grows wild at its plain rate: the taiga. */
        public static final TagKey<Biome> RUDERALIS_GEN = createTag("ruderalis_gen");
        /** Where Ruderalis grows wild at its snowy rate, about twice the taiga's: the snowy taiga. */
        public static final TagKey<Biome> RUDERALIS_SNOWY_GEN = createTag("ruderalis_snowy_gen");
        /**
         * Where Crimson Weed grows wild: the crimson forest, and never the warped one. Not
         * {@code #c:is_nether_forest}, which holds both forests -- a tag cannot take one back out.
         * A modded crimson biome joins by name.
         */
        public static final TagKey<Biome> CRIMSON_GEN = createTag("crimson_gen");
        /**
         * Where Ender Haze grows wild: the outer End islands, through {@code #c:is_outer_end_island},
         * which leaves out the dragon's island and the void gaps between. A modded End biome joins
         * that tag, or this one by name.
         */
        public static final TagKey<Biome> ENDER_HAZE_GEN = createTag("ender_haze_gen");
        /**
         * Where Cherry Wine grows wild: the cherry grove. A modded cherry or sakura biome joins by
         * name.
         */
        public static final TagKey<Biome> CHERRY_WINE_GEN = createTag("cherry_wine_gen");
        /**
         * Where White Widow grows wild: the pale garden. A modded pale biome joins by name.
         */
        public static final TagKey<Biome> WHITE_WIDOW_GEN = createTag("white_widow_gen");
        /**
         * Where wild Echo OG may stand: the deep dark, the only biome vanilla builds an Ancient City in.
         * The plant is placed only inside a structure of {@link Structures#ECHO_OG_STRUCTURES} as well, so a
         * modded deep-dark biome joins by name and still grows it only inside a city.
         */
        public static final TagKey<Biome> ECHO_OG_GEN = createTag("echo_og_gen");
        /**
         * Where Maui Wowie grows wild, and where ocean ruin chests hold its seeds: the warm and lukewarm oceans,
         * vanilla's warm ruins' own. A modded tropical sea joins by name; {@code #c:is_ocean} would take the
         * cold seas too.
         */
        public static final TagKey<Biome> MAUI_WOWIE_GEN = createTag("maui_wowie_gen");
        private static TagKey<Biome> createTag(String name) {
            return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        }
    }


    public static class Items {

        public static final TagKey<Item> HEMP_SEEDS = createTag("hemp_seeds");
        /**
         * Seeds of strains that only grow where the world puts them, never in another mod's pot machine (a
         * Botany Pot, a cloche, a planter): White Widow, whose light leak and timer are the strain, and Maui
         * Wowie, which lives under the sea. A compat recipe that grows a seed skips every seed in here.
         */
        public static final TagKey<Item> FIELD_ONLY_SEEDS = createTag("field_only_seeds");
        /**
         * What feeds a Grow Pot or a Hydro Tray: every {@code c:fertilizers} item, plus the fertilisers of
         * mods that leave theirs out of it (Immersive Engineering's, Farming for Blockheads' three).
         */
        public static final TagKey<Item> FERTILIZERS = createTag("fertilizers");
        /**
         * What the Mortar Trough takes for lime: our quicklime, and every other mod's by {@code #c:dusts/quicklime}
         * or by name.
         */
        public static final TagKey<Item> LIME_SOURCES = createTag("lime_sources");
        /**
         * What the Infuser accepts in its milk slot. A tag rather than a hard {@code milk_bucket}
         * check so another mod's milk works, and so a datapack can widen it without touching code.
         */
        public static final TagKey<Item> MILK_BUCKETS = createTag("milk_buckets");
        /**
         * Everything dosed with cannabutter (or, for bhang, with decarboxylated hemp directly).
         * Exists so "eat your first edible" is one advancement rather than one per food, and so a
         * future edible joins it instead of needing the criterion edited.
         *
         * <p><b>Space Cake is deliberately not in here.</b> Eating a slice is a block interaction,
         * not item consumption, so {@code minecraft:consume_item} never fires for it — listing it
         * would be a lie the tag couldn't keep.
         */
        public static final TagKey<Item> EDIBLES = createTag("edibles");
        /**
         * The wholesome half: the foods made from hemp seed, which carry no THC at all. Exists for
         * the "Hemp Hearts" advancement, so a new seed food joins the tag instead of the criterion.
         *
         * <p>Hemp milk is left out on purpose. It is drunk rather than eaten, and it is an Infuser
         * ingredient first — exactly as a cow's milk bucket is not a food.
         */
        public static final TagKey<Item> HEMP_SEED_FOODS = createTag("hemp_seed_foods");
        /**
         * Flower the Sifting Box separates resin from — every strain's buds, built off the strain
         * registry so a third one joins by existing. Sifted at {@code FLOWER_CHANCE}.
         */
        public static final TagKey<Item> SIFTABLE_FLOWER = createTag("siftable/flower");
        /**
         * Buds grown for the sieve, which move the screen {@code RESINOUS_CHANCE} levels each instead
         * of one — Beldía's. Kept <b>out of</b> {@link #SIFTABLE_FLOWER} rather than overlapping it,
         * so each tag's recipe-viewer page counts only what it says.
         */
        public static final TagKey<Item> SIFTABLE_RESINOUS = createTag("siftable/resinous");
        /**
         * Leaf and trim the Sifting Box separates resin from. Sifted at the slower
         * {@code TRIM_CHANCE}: bulkier, and much less of it is resin.
         *
         * <p>Two tags rather than one with a rate baked in, because the rate <em>is</em> the
         * balance — see {@link com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock}.
         */
        public static final TagKey<Item> SIFTABLE_TRIM = createTag("siftable/trim");
        /**
         * Powder the box re-sifts at a finer mesh, producing {@code filtered_kief} rather than more
         * kief. Its own tag rather than a third rate on the plant side, because
         * {@code SiftingBoxBlock.Content} keeps plant matter and powder off the same screen — one
         * rule to state, not a list of exceptions.
         *
         * <p><b>Bubble hash is deliberately not in here</b>, and neither is filtered kief. Both are
         * already the clean end of their own road, and a further pass on either would be a pure loss
         * at no mechanical gain — which is a trap, and no route through this block may be one.
         */
        public static final TagKey<Item> SIFTABLE_KIEF = createTag("siftable/kief");
        /**
         * What cuts a hashish bar: swords and knives.
         *
         * <p><b>Deliberately not shears.</b> Shears already mean "trim a plant" in this mod, and a
         * verb that currently means exactly one thing should keep meaning exactly one thing. A blade
         * pressed into a slab is the real motion anyway. No tier gate either — hash is soft, and
         * vanilla's tier gates are about stone hardness.
         *
         * <p>The tag <b>file</b> is where the danger is. It names {@code #c:tools/knife}, which no
         * vanilla item joins, so on a client with no cooking mod installed it does not resolve — and
         * <b>one unresolvable required entry drops the whole tag</b>, taking {@code #minecraft:swords}
         * with it and leaving the bar uncuttable with nothing but a server-log line to say why. Both
         * entries are therefore {@code "required": false}. This is exactly how {@code #c:is_lush}
         * stopped wild indica generating in caves.
         *
         * <p>Hand-written rather than datagen'd because there is no {@code KNIFE_TOOLS} constant on
         * Fabric — checked against {@code fabric-convention-tags-v2} 2.8.0, which has
         * {@code SHEAR_TOOLS} and {@code MELEE_WEAPON_TOOLS} and no knife at all. {@code c:tools/knife}
         * is the id Farmer's Delight and its kin actually use.
         */
        public static final TagKey<Item> HASH_CUTTERS = createTag("hash_cutters");

        /**
         * Every strain's buds: what grew on a plant of a strain, and so not schwag, which is a bud gone
         * wrong. Strain Gauge is any of them; the Stash Jar takes them. A datapack strain or a pack adds its
         * own buds here.
         */
        public static final TagKey<Item> BUDS = createTag("buds");

        /**
         * What a Stash Jar takes: {@link #BUDS} and schwag. The jar's only filter, on every way in (a click,
         * a hopper, a pipe).
         */
        public static final TagKey<Item> STASH_JAR_STORABLE = createTag("stash_jar_storable");
        /**
         * Carried bags that let the smell of the buds inside them out: vanilla's bundles and other mods'
         * backpacks, listed by id. Every other carried item that holds items holds the smell in, as a Stash Jar
         * does until a hand opens it: a chest, a shulker box, a crate no one listed. Packs add their own bags.
         */
        public static final TagKey<Item> LEAKS_THE_SMELL = createTag("leaks_the_smell");
        private static TagKey<Item> createTag(String name) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        }
    }

    /**
     * Tags in the <b>{@code c}</b> namespace that Fabric's convention set does not already declare.
     *
     * <h2>Why mint these at all</h2>
     *
     * {@code c:crops}, {@code c:bricks} and {@code c:storage_blocks} hold nothing but subtags —
     * {@code c:crops/wheat}, {@code c:bricks/nether} and so on — so joining the parent directly would
     * break the shape every other mod reads. The convention <em>is</em> that a new material adds its
     * own subtag and folds it into the parent, which is what these do.
     *
     * <p>Minting a {@code c:} path is not a land grab: if another mod declares {@code c:crops/hemp}
     * too, the two definitions merge, which is exactly the outcome wanted. The alternative — a
     * {@code hempdustry:} tag — would be invisible to anyone who had not heard of this mod, and the
     * whole value of a convention tag is that it works between strangers.
     */
    public static class Conventional {

        /** Quicklime as a dust, where GregTech files its own. */
        public static final TagKey<Item> QUICKLIME_DUSTS = itemTag("dusts/quicklime");

        /** Hemp's entry in {@code #c:crops}. The harvest, not the plant — buds and leaf. */
        public static final TagKey<Item> HEMP_CROPS = itemTag("crops/hemp");
        /** Hemp's entry in {@code #c:bricks}, alongside {@code c:bricks/normal} and {@code /nether}. */
        public static final TagKey<Item> HEMP_BRICKS = itemTag("bricks/hemp");
        /** The bale's entry in {@code #c:storage_blocks}, where hay sits as {@code /wheat}. */
        public static final TagKey<Item> HEMP_STORAGE_BLOCKS = itemTag("storage_blocks/hemp");
        /** Block-side counterpart of {@link #HEMP_STORAGE_BLOCKS}. */
        public static final TagKey<Block> HEMP_STORAGE_BLOCKS_BLOCK = blockTag("storage_blocks/hemp");

        /**
         * Shears, every mod's: what trims a plant. The loaders fill it (Fabric and NeoForge both
         * keep {@code c:} tags), so this names it rather than defining it.
         */
        public static final TagKey<Item> SHEAR_TOOLS = itemTag("tools/shear");
        /** Bone meal and every mod's fertiliser, the same way: what feeds a Grow Pot. */
        public static final TagKey<Item> FERTILIZERS = itemTag("fertilizers");

        /** Every mod's seeds: the oil presses, bio-fuel crushers and automated farmers of other mods read it. */
        public static final TagKey<Item> SEEDS = itemTag("seeds");
        /** Immersive Engineering's own, flat name for hemp fibre, which its fabric, string and wire recipes read. */
        public static final TagKey<Item> FIBER_HEMP = itemTag("fiber_hemp");
        /** Plant fibres by crop (cotton, flax, jute… in Pam's HarvestCraft), each a {@code c:fiber/<crop>}. */
        public static final TagKey<Item> FIBERS = itemTag("fiber");
        /** Hemp's entry in {@link #FIBERS}. */
        public static final TagKey<Item> HEMP_FIBERS = itemTag("fiber/hemp");
        /** Flour by crop, as Pam's HarvestCraft files it ({@code c:flour/flour} is its wheat flour). */
        public static final TagKey<Item> FLOURS = itemTag("flour");
        /** Hemp's entry in {@link #FLOURS}. */
        public static final TagKey<Item> HEMP_FLOUR = itemTag("flour/hempflour");
        /**
         * Flour under the plural name the 1.21 conventions gave it, the one the newer mods read (Hearth and Harvest's
         * batter, tortillas, biscuits); the older {@link #FLOURS} keeps hemp too, for the mods that still read it.
         */
        public static final TagKey<Item> FLOURS_PLURAL = itemTag("flours");
        /** Hemp's entry in {@link #FLOURS_PLURAL}. */
        public static final TagKey<Item> HEMP_FLOURS = itemTag("flours/hemp");
        /** Milk by kind, as Pam's HarvestCraft files it: a bucket of milk, fresh milk, soy milk. */
        public static final TagKey<Item> MILKS = itemTag("milk");
        /** Hemp milk's entry in {@link #MILKS}, beside soy milk. */
        public static final TagKey<Item> HEMP_MILK = itemTag("milk/hempmilk");
        /** Nuts by kind, as Pam's HarvestCraft files them; sunflower seeds are among them. */
        public static final TagKey<Item> NUTS = itemTag("nuts");
        /** Toasted hemp seeds' entry in {@link #NUTS}, beside sunflower seeds. */
        public static final TagKey<Item> HEMP_SEED_NUTS = itemTag("nuts/hempseeds");

        /**
         * Milk as a fluid, every mod's: what a pipe may pour into the Infuser. NeoForge fills it with its own milk
         * ({@code minecraft:milk}, there once a mod switches it on); on Fabric each mod that makes milk a fluid adds its own.
         */
        public static final TagKey<Fluid> MILK_FLUIDS = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "milk"));

        private static TagKey<Item> itemTag(String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
        }

        private static TagKey<Block> blockTag(String path) {
            return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", path));
        }
    }

    /**
     * Other mods' own tags that hemp joins, each read only by that mod: a file of ours under their
     * namespace adds to theirs ({@code replace} false) and sits unread in a pack without them.
     */
    public static class OtherMods {

        /** What Supplementaries' daub is made of, with clay: wheat, flax and Farmer's Delight's straw. */
        public static final TagKey<Item> SUPPLEMENTARIES_STRAW = item("supplementaries", "straw");
        /** What Create's mixer beats into pulp for cardboard: bamboo, sugar cane, saplings. */
        public static final TagKey<Item> CREATE_PULPIFIABLE = item("create", "pulpifiable");
        /** Seeds Forbidden Arcanus' magical farmland does not double; it lists vanilla's own. */
        public static final TagKey<Item> MAGICAL_FARMLAND_BLACKLISTED = item("forbidden_arcanus", "magical_farmland_blacklisted");
        /** What Bibliocraft's cookie jar holds. */
        public static final TagKey<Item> COOKIE_JAR_COOKIES = item("bibliocraft", "cookie_jar_cookies");
        /** What no drawer of Functional Storage takes; its compacting drawers convert by item alone. */
        public static final TagKey<Item> DRAWER_STORAGE_DENYLIST = item("functionalstorage", "drawer_storage_denylist");
        /**
         * What the seed-eating birds of other mods eat, are tempted, tamed or bred with: hemp seed is a bird food of
         * old. Mods reading {@code #c:seeds} (Alex's Mobs' crows, blue jays and jerboas, Critters and Companions,
         * Untitled Duck Mod), vanilla's plantable seeds (Hybrid Birds) or chicken food (Jagm's Kiwis) take ours
         * already; these list seeds by name: Naturalist's, Fowl Play's, Alex's Mobs' crows, WilderNature's turkey and
         * cassowary, Spawn's dodo and Environmental's duck, and Deep Aether's quail.
         */
        public static final List<TagKey<Item>> BIRD_FOODS = List.of(
                item("naturalist", "bird_food_items"),
                item("naturalist", "ostrich_food_items"),
                item("naturalist", "turkey_food_items"),
                item("fowlplay", "blue_jay_food"),
                item("fowlplay", "cardinal_food"),
                item("fowlplay", "chickadee_food"),
                item("fowlplay", "crow_food"),
                item("fowlplay", "duck_food"),
                item("fowlplay", "goose_food"),
                item("fowlplay", "gull_food"),
                item("fowlplay", "pigeon_food"),
                item("fowlplay", "raven_food"),
                item("fowlplay", "robin_food"),
                item("fowlplay", "sparrow_food"),
                item("alexsmobs", "crow_tameables"),
                item("alexsmobs", "crow_breedables"),
                item("wildernature", "turkey_food"),
                item("wildernature", "cassowary_food"),
                item("spawn", "dodo_eats"),
                item("environmental", "duck_food"),
                item("deep_aether", "quail_food"));

        /** Starcatcher's baits: what its rod takes on the hook. */
        public static final TagKey<Item> STARCATCHER_BAITS = item("starcatcher", "baits");
        /**
         * Seeds Industrial Foregoing's simulated Hydroponic Bed refuses: it records one harvest of a seed and repeats
         * it with no plant, which is a pot by another name.
         */
        public static final TagKey<Item> HYDROPONIC_SIMULATION_BLACKLIST =
                item("industrialforegoing", "hydroponic_simulation_blacklist");
        /** What a Thief villager guards in its village as it does hay and crops: break one and the village knows. */
        public static final TagKey<Block> THIEF_PROTECTED = TagKey.create(Registries.BLOCK,
                ResourceLocation.fromNamespaceAndPath("thief", "break_protected/light"));

        private static TagKey<Item> item(String namespace, String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace, path));
        }

        private OtherMods() {
        }
    }

    public static class BannerPatterns {

        /**
         * The banner patterns {@code hemp_leaf} unlocks in a loom.
         *
         * <p>The loom does not read the item, it reads the item's
         * {@code minecraft:provides_banner_patterns} component, and that component holds a
         * <em>tag of banner patterns</em> rather than one pattern. So a pattern item is always two
         * halves: this tag, and the component on {@link com.warlonmhite.hempdustry.item.ModItems#HEMP_LEAF}
         * pointing at it. Vanilla mints one such tag per pattern item under
         * {@code pattern_item/}, which is the path this copies.
         *
         * <p>Being a tag is also what makes it extensible: a datapack can add a second pattern here
         * and the same leaf unlocks both, with no code change.
         */
        public static final TagKey<BannerPattern> HEMP_LEAF_PATTERN_ITEM =
                TagKey.create(Registries.BANNER_PATTERN, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "pattern_item/hemp_leaf"));

        private BannerPatterns() {
        }
    }

    public static class Blocks {

        /**
         * What counts as a heat source under an Infuser. Anything in here with a {@code LIT}
         * property must also be lit; anything without one (magma) is always hot — see
         * {@code InfuserBlockEntity#isHeatedFrom}.
         */
        public static final TagKey<Block> HEAT_SOURCES = createTag("heat_sources");
        /**
         * Every hemp crop, strain-agnostic — the block-side counterpart of
         * {@link Items#HEMP_SEEDS}. Used by the "Trim Season" advancement to recognise a shearing
         * as a defoliation without naming either strain, so a third one joins the tag and is
         * covered for free.
         *
         * <p>Deliberately ours rather than {@code #minecraft:crops}: that tag holds wheat and
         * friends too, and this needs to mean "a plant that can be trimmed".
         */
        public static final TagKey<Block> HEMP_CROPS = createTag("hemp_crops");
        /** Counts as a Grow Lamp over a hemp plant, whatever its light level — see {@code GrowLight}. */
        public static final TagKey<Block> GROW_LAMPS = createTag("grow_lamps");
        /** Bright, but not a light over a plant: never counted, whatever its light level. */
        public static final TagKey<Block> NOT_GROW_LIGHTS = createTag("not_grow_lights");
        /**
         * The ground Beldía grows on, and generates on, outside a bed of ours. A tag of our own
         * rather than {@code #c:sands}, which not every Fabric API has, or {@code #minecraft:sand},
         * which holds suspicious sand. It takes {@code #c:sands} in optionally, so another mod's sand
         * joins wherever that tag exists, and a datapack can widen or narrow it here.
         */
        public static final TagKey<Block> BELDIA_SOIL = createTag("beldia_soil");
        /**
         * The ground Ruderalis grows on, and generates on: every block a sniffer digs ({@code
         * #minecraft:sniffer_diggable_block}, which is dirt, grass, podzol, coarse and rooted dirt, moss and mud,
         * never mycelium or farmland), and the twins of those that other mods' taigas are made of, named
         * optionally. A tag of our own, so a pack can add its own ground without teaching the sniffer to dig it.
         */
        public static final TagKey<Block> RUDERALIS_SOIL = createTag("ruderalis_soil");
        /**
         * Hemp crops that never catch powdery mildew — see {@code Mildew}. Empty in the mod: real
         * cultivars do differ (seven of twelve resisted it in one trial), but which named strain
         * does is folklore, so none of ours claims it. It is here for a datapack or an addon crop.
         */
        public static final TagKey<Block> MILDEW_RESISTANT = createTag("mildew_resistant");

        /**
         * The ceiling Crimson Weed hangs from, and generates under: the nether wart block, the crimson
         * forest's canopy. Deliberately not {@code #minecraft:wart_blocks}, which holds the warped wart
         * block too and would hang it in Warped Kush's forest. Other mods' crimson caps join by id,
         * optionally ({@code dynamictrees:crimson_wart}, the cap of Dynamic Trees' crimson fungi), and
         * never their warped ones. A tag of our own, so a pack or a Nether mod can add its own canopy.
         */
        public static final TagKey<Block> CRIMSON_CANOPY = createTag("crimson_canopy");
        /**
         * What Ender Haze grows on: end stone by name, and {@code #c:end_stones} optionally, so a
         * modded End's own end stones join wherever that tag exists. Never farmland.
         */
        public static final TagKey<Block> ENDER_HAZE_SOIL = createTag("ender_haze_soil");

        /** What Echo OG grows on: sculk by name, and nothing else. Never farmland, a pot or a tray. */
        public static final TagKey<Block> ECHO_OG_SOIL = createTag("echo_og_soil");

        /**
         * What Maui Wowie grows on, under the sea: sand, red sand, gravel, clay and mud by name. Never
         * {@code #minecraft:sand}, which holds suspicious sand, and never farmland, a pot or a tray.
         */
        public static final TagKey<Block> MAUI_WOWIE_SOIL = createTag("maui_wowie_soil");

        /**
         * The seagrass meadow that is Maui Wowie's farmland: seagrass, tall seagrass and kelp. A plant of these
         * beside its root counts as watered farmland counts for a land crop.
         */
        public static final TagKey<Block> MAUI_WOWIE_MEADOW = createTag("maui_wowie_meadow");

        /**
         * What a sponge takes with its drops as it soaks up the water, beside vanilla's own list (kelp and
         * seagrass): the blocks of ours that hold their own water.
         */
        public static final TagKey<Block> SPONGE_CLEARS = createTag("sponge_clears");

        /**
         * What a Grow Fan's wind blows through whatever its shape ({@code FanWind}): open work the air goes through
         * though a player cannot — bars, fences, fence gates, copper grates, mangrove roots. Anything else stops the
         * wind when its collision shape covers three quarters of its face. A pack adds its own grilles and meshes.
         */
        public static final TagKey<Block> FAN_PASSES_THROUGH = createTag("fan_passes_through");

        private static TagKey<Block> createTag(String name) {
            return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        }
    }

    public static class Structures {

        /**
         * The structures wild Echo OG grows inside: the Ancient City. A pack adds its own deep-dark ruin
         * here, and its biome to {@link Biomes#ECHO_OG_GEN}.
         */
        public static final TagKey<Structure> ECHO_OG_STRUCTURES = createTag("echo_og_structures");

        private static TagKey<Structure> createTag(String name) {
            return TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        }
    }

    public static class GameEvents {

        /**
         * The vibrations Hush silences: those a body makes by itself — steps, swimming, flapping, landing,
         * splashing, eating, drinking, putting armour on and off, gliding, using an item, a bow's shot.
         * Vanilla's {@code #ignore_vibrations_sneaking} in the same grammar, so a pack can tune it.
         * Whatever a body does to the world (a block broken or placed, a chest opened, a projectile
         * landing, a hit taken) is not in it, and is still heard.
         */
        public static final TagKey<GameEvent> HUSH_SILENCES = createTag("hush_silences");

        private static TagKey<GameEvent> createTag(String name) {
            return TagKey.create(Registries.GAME_EVENT, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        }
    }

    public static class EntityTypes {

        /**
         * The mobs that now and then wander into a grown, open-sky hemp field and lurk in it ({@code SeekHempCropGoal}):
         * vanilla's creeper. A mob joins by being listed; a pack takes one out by writing the tag with
         * {@code "replace": true}. Only a mob that walks by paths can take the walk; any other listed is passed over.
         * The endermen's Ender Haze and the drowned's Maui Wowie are walks of their own, not in it.
         */
        public static final TagKey<EntityType<?>> DRAWN_TO_HEMP = createTag("drawn_to_hemp");

        /**
         * The mobs a stash draws ({@code StashSmell}): an opened Stash Jar brings them to it, and loose buds let them
         * notice a player from further away and keep after them as far. Vanilla's creeper, as the tag above.
         */
        public static final TagKey<EntityType<?>> DRAWN_TO_STASH = createTag("drawn_to_stash");

        private static TagKey<EntityType<?>> createTag(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        }
    }

    /**
     * Serene Seasons' crop tags, which we only add to: a crop listed in a season's tag grows in that season and
     * rests in the others (in its default setting it grows a sixth as often, and its bone meal mostly does
     * nothing); a crop in none of them grows all year as if there were no seasons. The mod puts its
     * {@code year_round_crops} inside every season's tag itself, on the block side and the item side, and the item
     * side is what names a seed's seasons in its tooltip. The strains of the Nether and the Deep Dark are listed on
     * the item side alone, since a listed block is held back in a biome Serene Seasons calls infertile
     * ({@code ModCrops.Home#barren}). Every entry of ours is optional, and a tag in another mod's namespace is read
     * by nothing where that mod is not installed.
     */
    public static class SereneSeasons {
        private static final String NAMESPACE = "sereneseasons";

        /** The three seasons of hemp's growing year, in the order of the year: spring, summer, autumn. */
        public static final List<TagKey<Block>> GROWING_SEASON = List.of(
                blockTag("spring_crops"), blockTag("summer_crops"), blockTag("autumn_crops"));
        /** The same three, for the seeds. */
        public static final List<TagKey<Item>> GROWING_SEASON_SEEDS = List.of(
                itemTag("spring_crops"), itemTag("summer_crops"), itemTag("autumn_crops"));
        /** The crops that grow all year, in every season's tag. */
        public static final TagKey<Block> YEAR_ROUND = blockTag("year_round_crops");
        /** The same, for the seeds: their tooltip reads "Year-Round". */
        public static final TagKey<Item> YEAR_ROUND_SEEDS = itemTag("year_round_crops");
        /**
         * The crops its "break out of season" setting spares: they wait instead, as in its "never grow" setting.
         * It breaks the block it random-ticks, which for hemp is a plant's root at any age, so without this a
         * plant would go whole, harvest and record with it, even when ripe.
         */
        public static final TagKey<Block> UNBREAKABLE = blockTag("unbreakable_infertile_crops");

        private static TagKey<Block> blockTag(String path) {
            return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(NAMESPACE, path));
        }

        private static TagKey<Item> itemTag(String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(NAMESPACE, path));
        }
    }

    public static class MobEffects {

        /**
         * Effects the {@code debuffs} switch takes away although vanilla does not file them as
         * harmful. Glowing is neutral to vanilla because it does nothing to the body, but every
         * vanilla source of it -- a spectral arrow, a raid bell -- puts it on someone to give them
         * away, and as a strain's cost it is one. Bad Omen and the other omens are left out: vanilla
         * has a player take those on by choice. A pack may add to it.
         */
        public static final TagKey<MobEffect> COUNTS_AS_HARMFUL = createTag("counts_as_harmful");

        private static TagKey<MobEffect> createTag(String name) {
            return TagKey.create(Registries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        }
    }
}
