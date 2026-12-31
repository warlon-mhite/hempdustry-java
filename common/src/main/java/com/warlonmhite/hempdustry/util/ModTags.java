package com.warlonmhite.hempdustry.util;

import net.minecraft.tags.FluidTags;
import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.Tag;
import com.google.common.collect.ImmutableSet;
import com.warlonmhite.hempdustry.platform.Registration;
import java.util.Set;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.material.Fluid;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.Registry;

public class ModTags {

    /**
     * Where the wild plants grow. Minecraft 1.16.5 has no biome tags, so each tier names vanilla's
     * 1.16 biomes by id -- the same biomes the newer lines' tags hold, under their 1.16 names -- and
     * takes a modded biome by the category it declares, which is what the newer lines reach through the
     * {@code #c:is_*} tags. The tiers stay disjoint, so no biome is decorated twice. There is no cave
     * tier: 1.16.5 has no lush caves.
     */
    public static class Biomes {

        public static final Registration.BiomeSelector INDICA_FLOWER_GEN = select(
                ImmutableSet.of("plains", "jungle", "jungle_hills", "jungle_edge", "modified_jungle",
                        "modified_jungle_edge", "bamboo_jungle", "bamboo_jungle_hills", "swamp", "swamp_hills"),
                Biome.BiomeCategory.JUNGLE, Biome.BiomeCategory.SWAMP);
        // Three disjoint tiers — see ModConfiguredFeatures.
        public static final Registration.BiomeSelector SATIVA_FLOWER_GEN = select(
                ImmutableSet.of("savanna", "savanna_plateau", "shattered_savanna", "shattered_savanna_plateau",
                        "sunflower_plains"),
                Biome.BiomeCategory.SAVANNA);
        public static final Registration.BiomeSelector SATIVA_FLOWER_GEN_SPARSE = select(
                ImmutableSet.of("wooded_badlands_plateau", "modified_wooded_badlands_plateau"),
                Biome.BiomeCategory.MESA);
        // 1.18 folded the two plain plateaus into badlands, so they sit in badlands' tier here.
        public static final Registration.BiomeSelector SATIVA_FLOWER_GEN_RARE = select(
                ImmutableSet.of("badlands", "eroded_badlands", "badlands_plateau", "modified_badlands_plateau"));
        public static final Registration.BiomeSelector BELDIA_GEN = select(
                ImmutableSet.of("desert", "desert_hills", "desert_lakes"),
                Biome.BiomeCategory.DESERT);
        /** Temperate lowland: the plains and their rivers. */
        public static final Registration.BiomeSelector DITCHWEED_GEN = select(
                ImmutableSet.of("plains", "sunflower_plains", "river"),
                Biome.BiomeCategory.PLAINS, Biome.BiomeCategory.RIVER);
        /**
         * Where Ruderalis grows wild at its plain rate: the taiga, its hills and its mountains, which 1.18 folded into
         * one. Never the giant tree taigas.
         */
        public static final Registration.BiomeSelector RUDERALIS_GEN = select(
                ImmutableSet.of("taiga", "taiga_hills", "taiga_mountains"),
                Biome.BiomeCategory.TAIGA);
        /** Where Ruderalis grows wild at its snowy rate, about twice the taiga's: the snowy taiga. */
        public static final Registration.BiomeSelector RUDERALIS_SNOWY_GEN = select(
                ImmutableSet.of("snowy_taiga", "snowy_taiga_hills", "snowy_taiga_mountains"));
        public static final Registration.BiomeSelector WARPED_KUSH_GEN = select(ImmutableSet.of("warped_forest"));
        /** Where Crimson Weed grows wild: the crimson forest, and never the warped one. */
        public static final Registration.BiomeSelector CRIMSON_GEN = select(ImmutableSet.of("crimson_forest"));
        /** The outer End islands, which leaves out the dragon's island and the void gaps between. */
        public static final Registration.BiomeSelector ENDER_HAZE_GEN = select(
                ImmutableSet.of("end_highlands", "end_midlands", "end_barrens"));
        /** Where Cherry Wine grows wild: the flower forest. The newer lines' cherry grove came with 1.20. */
        public static final Registration.BiomeSelector CHERRY_WINE_GEN = select(ImmutableSet.of("flower_forest"));
        /**
         * Where Maui Wowie grows wild, and where ocean ruin chests hold its seeds: the warm and lukewarm oceans,
         * vanilla's warm ruins' own. The ocean category would take the cold seas too, so a modded sea is no home.
         */
        public static final Registration.BiomeSelector MAUI_WOWIE_GEN = select(
                ImmutableSet.of("warm_ocean", "deep_warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean"));

        /** Vanilla's biomes by path, and any other namespace's by category. */
        private static Registration.BiomeSelector select(Set<String> vanilla, Biome.BiomeCategory... modded) {
            Set<Biome.BiomeCategory> categories = ImmutableSet.copyOf(modded);
            return (biome, category) -> "minecraft".equals(biome.getNamespace())
                    ? vanilla.contains(biome.getPath())
                    : categories.contains(category);
        }
    }


    public static class Items {

        public static final Tag.Named<Item> HEMP_SEEDS = createTag("hemp_seeds");
        /**
         * Seeds of strains that only grow where the world puts them, never in another mod's pot machine (a
         * Botany Pot, a cloche, a planter): White Widow, whose light leak and timer are the strain, and Maui
         * Wowie, which lives under the sea. A compat recipe that grows a seed skips every seed in here.
         */
        public static final Tag.Named<Item> FIELD_ONLY_SEEDS = createTag("field_only_seeds");
        /**
         * What the Infuser accepts in its milk slot. A tag rather than a hard {@code milk_bucket}
         * check so another mod's milk works, and so a datapack can widen it without touching code.
         */
        public static final Tag.Named<Item> MILK_BUCKETS = createTag("milk_buckets");
        /**
         * Everything dosed with cannabutter (or, for bhang, with decarboxylated hemp directly).
         * Exists so "eat your first edible" is one advancement rather than one per food, and so a
         * future edible joins it instead of needing the criterion edited.
         *
         * <p><b>Space Cake is deliberately not in here.</b> Eating a slice is a block interaction,
         * not item consumption, so {@code minecraft:consume_item} never fires for it — listing it
         * would be a lie the tag couldn't keep.
         */
        public static final Tag.Named<Item> EDIBLES = createTag("edibles");
        /**
         * The wholesome half: the foods made from hemp seed, which carry no THC at all. Exists for
         * the "Hemp Hearts" advancement, so a new seed food joins the tag instead of the criterion.
         *
         * <p>Hemp milk is left out on purpose. It is drunk rather than eaten, and it is an Infuser
         * ingredient first — exactly as a cow's milk bucket is not a food.
         */
        public static final Tag.Named<Item> HEMP_SEED_FOODS = createTag("hemp_seed_foods");
        /**
         * Flower the Sifting Box separates resin from — every strain's buds, built off the strain
         * registry so a third one joins by existing. Sifted at {@code FLOWER_CHANCE}.
         */
        public static final Tag.Named<Item> SIFTABLE_FLOWER = createTag("siftable/flower");
        /**
         * Buds grown for the sieve, which move the screen {@code RESINOUS_CHANCE} levels each instead
         * of one — Beldía's. Kept <b>out of</b> {@link #SIFTABLE_FLOWER} rather than overlapping it,
         * so each tag's recipe-viewer page counts only what it says.
         */
        public static final Tag.Named<Item> SIFTABLE_RESINOUS = createTag("siftable/resinous");
        /**
         * Leaf and trim the Sifting Box separates resin from. Sifted at the slower
         * {@code TRIM_CHANCE}: bulkier, and much less of it is resin.
         *
         * <p>Two tags rather than one with a rate baked in, because the rate <em>is</em> the
         * balance — see {@link com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock}.
         */
        public static final Tag.Named<Item> SIFTABLE_TRIM = createTag("siftable/trim");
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
        public static final Tag.Named<Item> SIFTABLE_KIEF = createTag("siftable/kief");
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
         * with it and leaving the bar uncuttable with nothing but a server-log line to say why. Every
         * entry is therefore {@code "required": false}. On 1.20.1 the file also names the knives' tags
         * of that version, {@code #c:tools/knives} and {@code #forge:tools/knives}. This is exactly how {@code #c:is_lush}
         * stopped wild indica generating in caves.
         *
         * <p>Hand-written rather than datagen'd because there is no {@code KNIFE_TOOLS} constant on
         * Fabric — checked against {@code fabric-convention-tags-v2} 2.8.0, which has
         * {@code SHEAR_TOOLS} and {@code MELEE_WEAPON_TOOLS} and no knife at all. {@code c:tools/knife}
         * is the id Farmer's Delight and its kin actually use.
         */
        public static final Tag.Named<Item> HASH_CUTTERS = createTag("hash_cutters");

        /**
         * Shears, every mod's: what trims a plant. On the newer lines this is {@code #c:tools/shear},
         * which both loaders fill; on 1.20.1 no one convention tag holds them all, so the mod's own tag
         * takes vanilla's shears and each convention's, optionally.
         */
        public static final Tag.Named<Item> SHEARS = createTag("shears");
        /** Bone meal and every mod's fertiliser, the same way: what feeds a Grow Pot. */
        public static final Tag.Named<Item> FERTILIZERS = createTag("fertilizers");

        /**
         * Every strain's buds: what grew on a plant of a strain, and so not schwag, which is a bud gone
         * wrong. Strain Gauge is any of them; the Stash Jar takes them. A datapack strain or a pack adds its
         * own buds here.
         */
        public static final Tag.Named<Item> BUDS = createTag("buds");

        /**
         * What a Stash Jar takes: {@link #BUDS} and schwag. The jar's only filter, on every way in (a click,
         * a hopper, a pipe).
         */
        public static final Tag.Named<Item> STASH_JAR_STORABLE = createTag("stash_jar_storable");
        /**
         * Carried bags that let the smell of the buds inside them out: vanilla's bundles and other mods'
         * backpacks, listed by id. Every other carried item that holds items holds the smell in, as a Stash Jar
         * does until a hand opens it: a chest, a shulker box, a crate no one listed. Packs add their own bags.
         */
        public static final Tag.Named<Item> LEAKS_THE_SMELL = createTag("leaks_the_smell");
        private static Tag.Named<Item> createTag(String name) {
            return ItemTags.bind(new ResourceLocation(Hempdustry.MOD_ID, name).toString());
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

        /** Hemp's entry in {@code #c:crops}. The harvest, not the plant — buds and leaf. */
        public static final Tag.Named<Item> HEMP_CROPS = itemTag("crops/hemp");
        /** Hemp's entry in {@code #c:bricks}, alongside {@code c:bricks/normal} and {@code /nether}. */
        public static final Tag.Named<Item> HEMP_BRICKS = itemTag("bricks/hemp");
        /** The bale's entry in {@code #c:storage_blocks}, where hay sits as {@code /wheat}. */
        public static final Tag.Named<Item> HEMP_STORAGE_BLOCKS = itemTag("storage_blocks/hemp");
        /** Block-side counterpart of {@link #HEMP_STORAGE_BLOCKS}. */
        public static final Tag.Named<Block> HEMP_STORAGE_BLOCKS_BLOCK = blockTag("storage_blocks/hemp");

        /** Every mod's seeds: the oil presses, bio-fuel crushers and automated farmers of other mods read it. */
        public static final Tag.Named<Item> SEEDS = itemTag("seeds");
        /** Immersive Engineering's own, flat name for hemp fibre, which its fabric, string and wire recipes read. */
        public static final Tag.Named<Item> FIBER_HEMP = itemTag("fiber_hemp");
        /** Plant fibres by crop (cotton, flax, jute… in Pam's HarvestCraft), each a {@code c:fiber/<crop>}. */
        public static final Tag.Named<Item> FIBERS = itemTag("fiber");
        /** Hemp's entry in {@link #FIBERS}. */
        public static final Tag.Named<Item> HEMP_FIBERS = itemTag("fiber/hemp");
        /** Flour by crop, as Pam's HarvestCraft files it ({@code c:flour/flour} is its wheat flour). */
        public static final Tag.Named<Item> FLOURS = itemTag("flour");
        /** Hemp's entry in {@link #FLOURS}. */
        public static final Tag.Named<Item> HEMP_FLOUR = itemTag("flour/hempflour");
        /** Milk by kind, as Pam's HarvestCraft files it: a bucket of milk, fresh milk, soy milk. */
        public static final Tag.Named<Item> MILKS = itemTag("milk");
        /** Hemp milk's entry in {@link #MILKS}, beside soy milk. */
        public static final Tag.Named<Item> HEMP_MILK = itemTag("milk/hempmilk");
        /** Nuts by kind, as Pam's HarvestCraft files them; sunflower seeds are among them. */
        public static final Tag.Named<Item> NUTS = itemTag("nuts");
        /** Toasted hemp seeds' entry in {@link #NUTS}, beside sunflower seeds. */
        public static final Tag.Named<Item> HEMP_SEED_NUTS = itemTag("nuts/hempseeds");

        /** Milk as a fluid, for the Infuser's tub: whatever Forge's own milk tag holds. */
        public static final Tag.Named<Fluid> MILK_FLUID = FluidTags.bind(new ResourceLocation("forge", "milk").toString());

        private static Tag.Named<Item> itemTag(String path) {
            return ItemTags.bind(new ResourceLocation("c", path).toString());
        }

        private static Tag.Named<Block> blockTag(String path) {
            return BlockTags.bind(new ResourceLocation("c", path).toString());
        }
    }

    public static class Blocks {

        /**
         * What counts as a heat source under an Infuser. Anything in here with a {@code LIT}
         * property must also be lit; anything without one (magma) is always hot — see
         * {@code InfuserBlockEntity#isHeatedFrom}.
         */
        public static final Tag.Named<Block> HEAT_SOURCES = createTag("heat_sources");
        /**
         * Every hemp crop, strain-agnostic — the block-side counterpart of
         * {@link Items#HEMP_SEEDS}. Used by the "Trim Season" advancement to recognise a shearing
         * as a defoliation without naming either strain, so a third one joins the tag and is
         * covered for free.
         *
         * <p>Deliberately ours rather than {@code #minecraft:crops}: that tag holds wheat and
         * friends too, and this needs to mean "a plant that can be trimmed".
         */
        public static final Tag.Named<Block> HEMP_CROPS = createTag("hemp_crops");
        /** Counts as a Grow Lamp over a hemp plant, whatever its light level — see {@code GrowLight}. */
        public static final Tag.Named<Block> GROW_LAMPS = createTag("grow_lamps");
        /** Bright, but not a light over a plant: never counted, whatever its light level. */
        public static final Tag.Named<Block> NOT_GROW_LIGHTS = createTag("not_grow_lights");
        /**
         * The ground Beldía grows on, and generates on, outside a bed of ours. A tag of our own
         * rather than {@code #c:sands}, which not every Fabric API has, or {@code #minecraft:sand},
         * which holds suspicious sand. It takes {@code #c:sands} in optionally, so another mod's sand
         * joins wherever that tag exists, and a datapack can widen or narrow it here.
         */
        public static final Tag.Named<Block> BELDIA_SOIL = createTag("beldia_soil");
        /**
         * The ground Ruderalis grows on, and generates on: every block a sniffer digs ({@code
         * #minecraft:sniffer_diggable_block}, which is dirt, grass, podzol, coarse and rooted dirt, moss and mud,
         * never mycelium or farmland), and the twins of those that other mods' taigas are made of, named
         * optionally. A tag of our own, so a pack can add its own ground without teaching the sniffer to dig it.
         */
        public static final Tag.Named<Block> RUDERALIS_SOIL = createTag("ruderalis_soil");
        /**
         * Hemp crops that never catch powdery mildew — see {@code Mildew}. Empty in the mod: real
         * cultivars do differ (seven of twelve resisted it in one trial), but which named strain
         * does is folklore, so none of ours claims it. It is here for a datapack or an addon crop.
         */
        public static final Tag.Named<Block> MILDEW_RESISTANT = createTag("mildew_resistant");

        /**
         * The ceiling Crimson Weed hangs from, and generates under: the nether wart block, the crimson
         * forest's canopy. Deliberately not {@code #minecraft:wart_blocks}, which holds the warped wart
         * block too and would hang it in Warped Kush's forest. Other mods' crimson caps join by id,
         * optionally ({@code dynamictrees:crimson_wart}, the cap of Dynamic Trees' crimson fungi), and
         * never their warped ones. A tag of our own, so a pack or a Nether mod can add its own canopy.
         */
        public static final Tag.Named<Block> CRIMSON_CANOPY = createTag("crimson_canopy");
        /**
         * What Ender Haze grows on: end stone by name, and {@code #c:end_stones} optionally, so a
         * modded End's own end stones join wherever that tag exists. Never farmland.
         */
        public static final Tag.Named<Block> ENDER_HAZE_SOIL = createTag("ender_haze_soil");

        /**
         * What Maui Wowie grows on, under the sea: sand, red sand, gravel, clay and mud by name. Never
         * {@code #minecraft:sand}, which holds suspicious sand, and never farmland, a pot or a tray.
         */
        public static final Tag.Named<Block> MAUI_WOWIE_SOIL = createTag("maui_wowie_soil");

        /**
         * The seagrass meadow that is Maui Wowie's farmland: seagrass, tall seagrass and kelp. A plant of these
         * beside its root counts as watered farmland counts for a land crop.
         */
        public static final Tag.Named<Block> MAUI_WOWIE_MEADOW = createTag("maui_wowie_meadow");

        /**
         * What a sponge takes with its drops as it soaks up the water, beside vanilla's own list (kelp and
         * seagrass): the blocks of ours that hold their own water.
         */
        public static final Tag.Named<Block> SPONGE_CLEARS = createTag("sponge_clears");

        /**
         * What a Grow Fan's wind blows through whatever its shape ({@code FanWind}): open work the air goes through
         * though a player cannot — bars, fences, fence gates, mangrove roots. Anything else stops the
         * wind when its collision shape covers three quarters of its face. A pack adds its own grilles and meshes.
         */
        public static final Tag.Named<Block> FAN_PASSES_THROUGH = createTag("fan_passes_through");

        private static Tag.Named<Block> createTag(String name) {
            return BlockTags.bind(new ResourceLocation(Hempdustry.MOD_ID, name).toString());
        }
    }

    public static class EntityTypes {

        /**
         * The mobs that now and then wander into a grown, open-sky hemp field and lurk in it ({@code SeekHempCropGoal}):
         * vanilla's creeper. A mob joins by being listed; a pack takes one out by writing the tag with
         * {@code "replace": true}. Only a mob that walks by paths can take the walk; any other listed is passed over.
         * The endermen's Ender Haze and the drowned's Maui Wowie are walks of their own, not in it.
         */
        public static final Tag.Named<EntityType<?>> DRAWN_TO_HEMP = createTag("drawn_to_hemp");

        /**
         * The mobs a stash draws ({@code StashSmell}): an opened Stash Jar brings them to it, and loose buds let them
         * notice a player from further away and keep after them as far. Vanilla's creeper, as the tag above.
         */
        public static final Tag.Named<EntityType<?>> DRAWN_TO_STASH = createTag("drawn_to_stash");

        private static Tag.Named<EntityType<?>> createTag(String name) {
            return EntityTypeTags.bind(new ResourceLocation(Hempdustry.MOD_ID, name).toString());
        }
    }
}
