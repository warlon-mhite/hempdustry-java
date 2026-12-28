package com.warlonmhite.hempdustry.item;

import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.balance.DeviceStats;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.item.custom.BhangItem;
import com.warlonmhite.hempdustry.item.custom.CannabutterItem;
import com.warlonmhite.hempdustry.item.custom.EdibleEffects;
import com.warlonmhite.hempdustry.item.custom.EdibleItem;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.item.custom.HempMilkItem;
import com.warlonmhite.hempdustry.item.custom.MoonRockItem;
import com.warlonmhite.hempdustry.item.custom.DeviceType;
import com.warlonmhite.hempdustry.item.custom.HempBoatItem;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.item.custom.SmokingDeviceItem;
import com.warlonmhite.hempdustry.item.custom.SpliffItem;
import com.warlonmhite.hempdustry.item.custom.StampedItem;
import com.warlonmhite.hempdustry.item.custom.StrainPlantItem;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.util.ModTags;
import com.warlonmhite.hempdustry.sound.ModSounds;
import com.warlonmhite.hempdustry.component.ModComponents;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.ItemLike;

public class ModItems {

    public static final Item INDICA_SEEDS = registerItem("indica_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.INDICA_CROP, settings));
    public static final Item INDICA_BUDS = registerItem("indica_buds", StrainPlantItem.Buds::new);
    public static final Item SATIVA_SEEDS = registerItem("sativa_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.SATIVA_CROP, settings));
    public static final Item SATIVA_BUDS = registerItem("sativa_buds", StrainPlantItem.Buds::new);
    public static final Item BELDIA_SEEDS = registerItem("beldia_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.BELDIA_CROP, settings));
    public static final Item BELDIA_BUDS = registerItem("beldia_buds", StrainPlantItem.Buds::new);
    /**
     * Schwag — a bud gone wrong: seedy, stemmy and weak. Vanilla's poisonous potato, moved into the
     * bud system: it is what a ripe plant's bud sometimes becomes rather than an extra drop, rarely
     * on a healthy plant and often on a stressed one (a light-interrupted plant goes hermaphrodite
     * and seeds its own buds, which is exactly what the slang means). See {@code ModLootEntryTypes}.
     *
     * <p><b>One item for every strain</b>, because schwag has lost its pedigree — nobody sells it by
     * cultivar, the same way there is one poisonous potato whichever plant grew it. It is its own
     * strain entry with no seeds and no flower.
     */
    public static final Item SCHWAG = registerItem("schwag", StampedItem::new);
    public static final Item INDUSTRIAL_HEMP_SEEDS = registerItem("industrial_hemp_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.INDUSTRIAL_HEMP_CROP, settings, Optional.of(Chemotype.CBD_DOMINANT)));
    public static final Item WARPED_KUSH_SEEDS = registerItem("warped_kush_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.WARPED_KUSH_CROP, settings));
    public static final Item WARPED_KUSH_BUDS = registerItem("warped_kush_buds", StrainPlantItem.Buds::new);
    public static final Item RUDERALIS_SEEDS = registerItem("ruderalis_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.RUDERALIS_CROP, settings));
    public static final Item RUDERALIS_BUDS = registerItem("ruderalis_buds", StrainPlantItem.Buds::new);
    public static final Item CRIMSON_SEEDS = registerItem("crimson_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.CRIMSON_CROP, settings));
    public static final Item CRIMSON_BUDS = registerItem("crimson_buds", StrainPlantItem.Buds::new);
    public static final Item ENDER_HAZE_SEEDS = registerItem("ender_haze_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.ENDER_HAZE_CROP, settings));
    public static final Item ENDER_HAZE_BUDS = registerItem("ender_haze_buds", StrainPlantItem.Buds::new);
    public static final Item CHERRY_WINE_SEEDS = registerItem("cherry_wine_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.CHERRY_WINE_CROP, settings));
    public static final Item CHERRY_WINE_BUDS = registerItem("cherry_wine_buds", StrainPlantItem.Buds::new);
    public static final Item WHITE_WIDOW_SEEDS = registerItem("white_widow_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.WHITE_WIDOW_CROP, settings));
    public static final Item WHITE_WIDOW_BUDS = registerItem("white_widow_buds", StrainPlantItem.Buds::new);
    public static final Item DUD_WEED_SEEDS = registerItem("dud_weed_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.DUD_WEED_CROP, settings));
    public static final Item DUD_WEED_BUDS = registerItem("dud_weed_buds", StrainPlantItem.Buds::new);
    public static final Item ECHO_OG_SEEDS = registerItem("echo_og_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.ECHO_OG_CROP, settings));
    public static final Item ECHO_OG_BUDS = registerItem("echo_og_buds", StrainPlantItem.Buds::new);
    public static final Item MAUI_WOWIE_SEEDS = registerItem("maui_wowie_seeds", settings -> new StrainPlantItem.Seeds(ModBlocks.MAUI_WOWIE_CROP, settings));
    public static final Item MAUI_WOWIE_BUDS = registerItem("maui_wowie_buds", StrainPlantItem.Buds::new);
    public static final Item HEMP_STEM = registerItem("hemp_stem", settings -> new Item(settings));
    /**
     * A stalk that has been soaked until the pectin gluing its bast fibre to the woody core has
     * rotted away — the first of the four traditional steps ({@code rouissage}, {@code broyage},
     * {@code teillage}, {@code peignage}). It is not fibre yet, and that is the whole point: the
     * cauldron rets, the crafting grid does the breaking and scutching. See {@code materials.md}.
     */
    public static final Item RETTED_HEMP_STEM = registerItem("retted_hemp_stem", settings -> new Item(settings));
    /**
     * The fan leaf — and, since 2026-09-08, the loom's cannabis-leaf banner pattern item.
     *
     * <p>{@code provides_banner_patterns} is what a loom actually reads; there is no separate
     * {@code *_banner_pattern} item, because the leaf itself is the natural stencil and vanilla
     * never consumes a pattern item anyway (the loom takes only the banner and the dye, confirmed
     * in {@code LoomMenu}). So this costs a player one leaf they keep for ever, which is
     * the right price for something purely cosmetic. The tag it names is the other half — see
     * {@link ModTags.BannerPatterns#HEMP_LEAF_PATTERN_ITEM}.
     */
    public static final Item HEMP_LEAF = registerItem("hemp_leaf", settings -> new StampedItem(
            settings.delayedComponent(DataComponents.PROVIDES_BANNER_PATTERNS,
                    context -> context.getOrThrow(ModTags.BannerPatterns.HEMP_LEAF_PATTERN_ITEM))
                    // Unmarked on the prototype, as a bud is mid: an explicit mid stacks with a plain leaf.
                    .component(ModComponents.POTENCY_BAND, PotencyBand.MID)));

    // The cannabutter chain's two intermediates. Both are strain-agnostic: every strain's buds and
    // the leaf all decarboxylate to the same thing, so the pipeline downstream stays a single line
    // of items. Strain identity is carried by the smoking system, not by edibles.
    public static final Item DECARBOXYLATED_HEMP = registerItem("decarboxylated_hemp", StampedItem::new);
    public static final Item WASHED_DECARBOXYLATED_HEMP = registerItem("washed_decarboxylated_hemp", StampedItem::new);
    /**
     * Hemp heated past the point of use — the furnace's version of the oven's work, and what a
     * vaporizer bowl leaves behind (<b>AVB</b>, "already vaped bud").
     *
     * <p>Still heated, so still activated: it goes into the Infuser like the other two, and no raw
     * plant is involved anywhere. But overheating drives THC off and oxidises what is left toward
     * CBN, so it is worth a quarter of a decarboxylated hemp and drags the grade down — see
     * {@code InfuserBlockEntity.SCORCHED_PER_STRENGTH} and {@code Quality}. That is what lets a
     * furnace make butter before the Decarboxylator exists without the furnace competing with it.
     *
     * <p><b>It cannot be washed.</b> No cauldron behaviour is registered for it, deliberately:
     * heat has already broken the chlorophyll down to brown, so there is nothing green left for
     * water to take out.
     */
    public static final Item SCORCHED_HEMP = registerItem("scorched_hemp", StampedItem::new);

    /**
     * What falls through the screen when plant matter is shaken over it dry. <b>Not smokeable</b> —
     * loose powder falls straight through a bowl's screen, which is exactly why the trade presses it.
     * Press it into {@link #HASHISH}, or stick it to a bud as a moon rock's coat.
     */
    public static final Item KIEF = registerItem("kief", StampedItem.Resin::new);
    /**
     * Kief put over the screen a second time at a finer mesh — the trade's <i>3× filtré</i>, at two
     * passes rather than three. <b>The dry road to a blonde product</b>, and the expensive one: each
     * pass keeps less and drops more, which is exactly why the trade stops at three.
     *
     * <p>Presses into {@link #FILTERED_HASHISH}, the same place {@link #BUBBLE_HASH} goes, because
     * <b>the two buy the same thing</b> — smoothness — and pressing is pressing. Where they differ is
     * the price: see {@code SiftingBoxBlock.KIEF_CHANCE}.
     */
    public static final Item FILTERED_KIEF = registerItem("filtered_kief", StampedItem.Resin::new);
    /**
     * The same trichome heads, washed out in ice water instead of screened out dry: cleaner, with
     * almost no leaf in it. Presses into {@link #FILTERED_HASHISH}, which is where the smoothness
     * shows up. Not smokeable, for the same reason kief is not.
     */
    public static final Item BUBBLE_HASH = registerItem("bubble_hash", StampedItem.Resin::new);
    /**
     * Hashish — {@link #KIEF} pressed in the Hemp Press, one for one: resin separated from the
     * plant and squeezed together.
     *
     * <p><b>Strain-agnostic</b>, like everything else this far down the chain. Sifting is a
     * mechanical separation, not a chemical one: it keeps the trichome heads and throws the leaf
     * away, and a trichome head is a trichome head whichever plant grew it. That also means it can
     * never carry a strain the way a spliff does, which is why it is here beside the oven's two
     * intermediates rather than in the smoking run.
     *
     * <p><b>Inert in the hand, like the rest of the raw plant.</b> Sifting concentrates THCA and
     * pressing does not decarboxylate it. Eating a lump of hash does close to nothing, so this has
     * no food component and no effects — and it never goes through the Decarboxylator either: the
     * oven takes plant matter and the bowl takes resin, so hash is a smoking material only, and the
     * flame is its heat.
     */
    public static final Item HASHISH = registerItem("hashish", StampedItem.Resin::new);

    /**
     * Charas — soft black resin rubbed off a <b>living</b> plant, and the only hash you can have
     * before you own a single block.
     *
     * <p>It comes off the shears when a ripe plant is rubbed ({@link com.warlonmhite.hempdustry.block.custom.Defoliation#tryCut},
     * a 1-in-4 roll, once per plant) and <b>the plant survives</b>, which is what makes it a different verb from
     * everything else in the mod: every other material comes from killing a plant or feeding a
     * block, and this one comes from looking after one.
     *
     * <p><b>No bar, ever.</b> Only pressed hash gets a bar, because pressing is what a bar
     * <em>is</em>, and charas never goes through the Press. Nine of it roll into a
     * {@code charas_ball} instead — rolled between the palms, which is how charas is actually sold.
     *
     * <p><b>It really is scissor hash.</b> The resin that gums up a trimmer's blades, scraped off
     * and smoked, is a known trimmer's perk with its own name; charas proper is rubbed from living
     * plants by hand. Both are resin taken from a plant that is still growing, which is why both
     * come out black and soft and keep the monoterpenes that drying destroys.
     *
     * <p><b>Strain-agnostic and inert in the hand</b>, exactly like {@link #HASHISH}: resin carries
     * no memory of which plant it came off, and it never decarboxylates: only heat does that, and
     * resin in the hand is as raw as the plant it came off.
     */
    public static final Item CHARAS = registerItem("charas", StampedItem::new);

    /**
     * Filtered hashish — loose blonde powder, the cleanest thing the screen makes.
     *
     * <p><b>Filtering is real and it is about purity, not power.</b> Successive sieve passes at
     * shrinking mesh — 160 → 90 → 70 µm in the trade — with the plant matter pulled out between
     * each. Trichome heads run 25–200 µm, so every pass drops more leaf and keeps less: the dry
     * re-sift takes about three kief for each {@link #FILTERED_KIEF}, which is the honest cost of a
     * pass. The Hemp Press makes this from that or from {@link #BUBBLE_HASH}, one for one.
     *
     * <p><b>What that buys is smoothness, not strength.</b> Same effects at the same amplifiers, and
     * <em>half</em> the green-out odds via {@code green_out_factor = 2.0}. That is the honest
     * version: less leaf means less chlorophyll and less coughing, which is the entire reason anyone
     * filters. It is a true sidegrade — two thirds of your kief, or an ice wash, for a gentler ride.
     *
     * <p><b>It has a bar, like hashish.</b> Nine in the grid make the blonde
     * {@code filtered_hashish_bar}, the brown bar in another colour, and only a blade gets them back
     * out.
     *
     * <p><b>Deliberately not named for a pass count.</b> It was "Triple-Filtered" until 2026-09-09
     * and that was simply wrong arithmetic: the dry road runs <em>two</em> passes, the sift and
     * the re-sift. But the fix is not "Double-Filtered" — <b>a number in the name promises a ladder</b>,
     * and this mod made purity a single sidegrade rather than a grade ladder on purpose (the family's
     * axis is <em>method</em>, not grade). The registered id never carried a number either.
     *
     * <p><b>It is not siftable again</b>, so the mod's one filtering step stands for the trade's
     * whole 1×–3× range. A third pass would be a second near-identical blonde for no mechanic, and
     * the re-sift's three to one already says what a pass costs.
     */
    public static final Item FILTERED_HASHISH = registerItem("filtered_hashish", StampedItem.Resin::new);
    /**
     * Pressed out of filtered hashish in the Hemp Press. A strain entry with no flower, like the
     * rest of the hash family — but the only one whose {@code dose_per_item} is not 1.
     */
    public static final Item ROSIN = registerItem("rosin", StampedItem.Resin::new);
    /**
     * A bud dipped in rosin and rolled in a hash coat — hashish, charas or filtered hashish. One
     * item for every strain and every coat: the strain rides in
     * the {@code smoke_contents} component, exactly as it does on a spliff. See {@link MoonRockItem}.
     */
    public static final Item MOON_ROCK = registerItem("moon_rock", settings -> new MoonRockItem(settings));

    public static final Item HEMP_PLANKS_SIGN = registerItem("hemp_planks_sign", settings -> new StandingAndWallBlockItem(ModBlocks.HEMP_PLANKS_SIGN, ModBlocks.HEMP_PLANKS_WALL_SIGN, Direction.DOWN, settings.stacksTo(16)));
    public static final Item HEMP_PLANKS_HANGING_SIGN = registerItem("hemp_planks_hanging_sign", settings -> new HangingSignItem(ModBlocks.HEMP_PLANKS_HANGING_SIGN, ModBlocks.HEMP_PLANKS_WALL_HANGING_SIGN, settings.stacksTo(16)));

    public static final Item HEMP_BOAT = registerItem("hemp_boat", settings -> new HempBoatItem(false, settings.stacksTo(1)));
    public static final Item HEMP_CHEST_BOAT = registerItem("hemp_chest_boat", settings -> new HempBoatItem(true, settings.stacksTo(1)));

    /**
     * A happy ghast's harness in undyed hemp cloth — the seventeenth, as the Hemp Bed is the
     * seventeenth bed. Vanilla's {@code Equippable.harness} call for call, except the
     * equipment asset: vanilla looks its sixteen up by {@code DyeColor}, and this one is
     * {@code equipment/hemp_harness.json}. It also sits in {@code #minecraft:harnesses}, which is not
     * decoration: the ghast's ropes are only drawn for a harness in that tag.
     */
    public static final Item HEMP_HARNESS = registerItem("hemp_harness", settings -> new Item(settings
            .stacksTo(1)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.BODY)
                    .setEquipSound(SoundEvents.HARNESS_EQUIP)
                    .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "hemp_harness")))
                    .setAllowedEntities(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.ENTITY_TYPE)
                            .getOrThrow(EntityTypeTags.CAN_EQUIP_HARNESS))
                    .setEquipOnInteract(true)
                    .setCanBeSheared(true)
                    .setShearingSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.HARNESS_UNEQUIP))
                    .build())));

    public static final Item HEMP_FLOUR = registerItem("hemp_flour", settings -> new Item(settings));
    public static final Item HEMP_FIBER = registerItem("hemp_fiber", settings -> new Item(settings));
    /**
     * Woven hemp cloth, and the mod's stand-in for leather. Hemp canvas is the oldest use the plant
     * has — the word "canvas" is itself a corruption of "cannabis" — and sailcloth and rope were
     * what states grew hemp for long before anyone smoked it. It substitutes leather in the item
     * frame, book and bundle recipes; which other leather
     * recipes it should reach is still an open question.
     */
    public static final Item HEMP_CANVAS = registerItem("hemp_canvas", settings -> new Item(settings));
    /** The woody core of the stalk, beaten out of the fibre on a Hemp Brake: what real hempcrete is made of. */
    public static final Item HEMP_HURDS = registerItem("hemp_hurds", settings -> new Item(settings));
    /** Calcite or dripstone burnt in a furnace. Never "lime" alone in a name, which reads as the colour. */
    public static final Item QUICKLIME = registerItem("quicklime", settings -> new Item(settings));
    public static final Item HEMPCRETE = registerItem("hempcrete", settings -> new Item(settings));
    public static final Item HEMP_BRICK = registerItem("hemp_brick", settings -> new Item(settings));
    public static final Item CANNABUTTER = registerItem("cannabutter", settings -> new CannabutterItem(settings));

    // ---------------------------------------------------------------------
    // Wholesome hemp-seed food. No THC anywhere in this block — hemp seed is
    // one of the most nutritionally complete foods there is (9% carbohydrate,
    // 49% fat, 31% protein, all eight essential amino acids) and the mod had
    // nothing to say about it. None of these are alwaysEdible: that flag is
    // for the dosed edibles below, where being unable to eat when full means
    // being unable to dose. Ordinary food should obey ordinary hunger.
    // ---------------------------------------------------------------------

    /**
     * Roasted hemp seed — vanilla's core food verb (cook the raw thing) applied to the one raw thing
     * the mod had no cooked form of. 2 / 0.6: low nutrition, high saturation modifier, which is what
     * a small, very dense seed honestly is. Dried-kelp tier.
     */
    public static final Item TOASTED_HEMP_SEEDS = registerItem("toasted_hemp_seeds", settings -> new Item(settings.food(new FoodProperties.Builder()
                    .nutrition(2).saturationModifier(0.6F).build(),
                    Consumables.defaultFood().consumeSeconds(0.8F).build())));

    /** Seeds bound with honey. Portable and saturation-heavy, the shape a flapjack actually is. */
    public static final Item HEMP_FLAPJACK = registerItem("hemp_flapjack", settings -> new Item(settings.food(new FoodProperties.Builder()
                    .nutrition(4).saturationModifier(0.6F).build())));

    /**
     * Hemp seed milk. Vanilla's milk bucket with a different source — clears effects, not food. See
     * {@link HempMilkItem} for why both halves of that are deliberate. The recipe remainder is what
     * lets it be poured into siemieniotka without losing the bucket.
     */
    public static final Item HEMP_MILK_BUCKET = registerItem("hemp_milk_bucket",
            settings -> new HempMilkItem(settings.stacksTo(1).craftRemainder(Items.BUCKET)
                    // Drinking is a component since 1.21.2, not a pair of Item overrides: this is
                    // what makes it play the drink sound, use the drinking animation and take
                    // vanilla milk's 1.6 seconds. Consumables.DRINK is exactly that and
                    // nothing else; the effect-clearing stays in HempMilkItem#finishUsing.
                    .component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK)));

    /**
     * Siemieniotka — the Silesian hemp-seed Christmas Eve soup. Vanilla stew parity (6 / 0.6) and
     * vanilla's own bowl, returned on eating the way every vanilla stew returns its own.
     */
    public static final Item SIEMIENIOTKA = registerItem("siemieniotka", settings -> new Item(settings.stacksTo(1).usingConvertsTo(Items.BOWL).food(new FoodProperties.Builder()
                    .nutrition(6).saturationModifier(0.6F).build())));

    // ---------------------------------------------------------------------
    // Edibles. Cannabutter's first real use — the payoff for the whole
    // crop -> Decarboxylator -> wash -> Infuser chain.
    //
    // Nutrition/saturation are pitched against the vanilla foods each one is
    // modelled on; none of them do anything beyond feeding you yet, which is
    // the effects pass. They are all alwaysEdible, because
    // an edible you cannot eat when full is an edible you cannot dose with —
    // vanilla marks the golden apple the same way for the same reason.
    // ---------------------------------------------------------------------

    /**
     * The bottom rung, and the only one that isn't baked: butter spread on bread you already have.
     * 2 / 0.3, three to a loaf — so a loaf's 5 nutrition and 6.0 saturation becomes 6 nutrition and
     * 3.6 across three slices. Nutrition up, saturation down, nothing created. What it buys is
     * speed: no hemp flour, no cocoa, no sugar.
     */
    public static final Item CANNABUTTER_TOAST = registerItem("cannabutter_toast", settings -> new EdibleItem(settings.food(new FoodProperties.Builder()
                    .nutrition(2).saturationModifier(0.3F).alwaysEdible().build())));

    /** Vanilla cookie parity (2 / 0.1), eight to a batch. The cheap, low-dose entry point. */
    public static final Item SPACE_COOKIE = registerItem("space_cookie", settings -> new EdibleItem(settings.food(new FoodProperties.Builder()
                    .nutrition(2).saturationModifier(0.1F).alwaysEdible().build())));

    /** Richer than a cookie, pitched at an apple (4 / 0.3). Four to a batch. */
    public static final Item SPACE_BROWNIE = registerItem("space_brownie", settings -> new EdibleItem(settings.food(new FoodProperties.Builder()
                    .nutrition(4).saturationModifier(0.3F).alwaysEdible().build())));

    /**
     * Bhang — the drink, and the only edible that skips cannabutter. Kept and drunk from the bucket
     * exactly as vanilla milk is, so it is {@code maxCount(1)} and hands the bucket back when you
     * finish it. 6 / 0.3: filling, but below dawamesk on saturation, which is the right ordering for
     * the cruder preparation. See {@link BhangItem} for the design.
     */
    public static final Item BHANG_BUCKET = registerItem("bhang_bucket", settings -> new BhangItem(settings.stacksTo(1).usingConvertsTo(Items.BUCKET).food(new FoodProperties.Builder()
                    .nutrition(6).saturationModifier(0.3F).alwaysEdible().build(),
                    // Food, but a DRINK: the single-argument food() attaches
                    // Consumables.FOOD, which is where the eating sound and animation come
                    // from since 1.21.2. Two seconds is honey bottle's, so a drink is never quicker
                    // to down than vanilla's.
                    Consumables.defaultDrink().consumeSeconds(2.0F).build())));

    /**
     * Dawamesk — the top of the ladder, and the only edible here with a real history rather than a
     * folk name. Sugar, honey and fruit around the fat make it calorie-dense, so it lands above
     * bread on saturation (6 / 0.6 = 7.2) while costing a whole cannabutter for a single item.
     */
    public static final Item DAWAMESK = registerItem("dawamesk", settings -> new EdibleItem(settings.stacksTo(16).food(new FoodProperties.Builder()
                    .nutrition(6).saturationModifier(0.6F).alwaysEdible().build())));

    /**
     * An edible that inherits its dose from cannabutter, and its step on the potency ladder: {@code +1}
     * concentrates, {@code 0} is neutral, {@code -1} spreads the butter thin.
     *
     * @see com.warlonmhite.hempdustry.recipe.Infusion
     */
    public record InfusedEdible(ItemLike item, int potencyOffset) {
        /** Lowest tier this edible can ever carry — {@link EdibleEffects#applyOffset} clamps at 1. */
        public int minTier() {
            return EdibleEffects.applyOffset(1, potencyOffset);
        }

        /** Highest tier this edible can ever carry, clamped at {@link EdibleEffects#MAX_TIER}. */
        public int maxTier() {
            return EdibleEffects.applyOffset(EdibleEffects.MAX_TIER, potencyOffset);
        }
    }

    /**
     * Every butter-derived edible with its offset. <b>This is the only place the offsets live</b> —
     * {@code ModRecipeProvider} reads them when it writes the infused recipes, and the creative tab
     * reads them to know which tiers an edible can actually reach. They were duplicated literals in
     * the recipe provider until 2026-08-12; a drift between the two would have advertised tiers no
     * recipe could produce.
     *
     * <p>{@link #BHANG_BUCKET} is deliberately absent: it never touches cannabutter and its recipe
     * fixes it at tier I, Rough, so it has exactly one form.
     */
    public static final List<InfusedEdible> INFUSED_EDIBLES = List.of(
            new InfusedEdible(CANNABUTTER_TOAST, -1),
            new InfusedEdible(SPACE_COOKIE, -1),
            new InfusedEdible(SPACE_BROWNIE, 0),
            new InfusedEdible(ModBlocks.SPACE_CAKE, 0),
            new InfusedEdible(DAWAMESK, +1));

    /** The offset {@code item} was declared with. Throws rather than guessing — datagen reads this. */
    public static int potencyOffsetOf(ItemLike item) {
        for (InfusedEdible edible : INFUSED_EDIBLES) {
            if (edible.item() == item) {
                return edible.potencyOffset();
            }
        }
        throw new IllegalArgumentException("Not an infused edible: " + item);
    }

    // One item each, for every strain and every dose. What is rolled or packed into them lives in
    // the smoke_contents component, the way a potion carries potion_contents — so a new strain adds
    // no items, no models and no per-device lang keys.
    public static final Item SPLIFF = registerItem("spliff", settings -> new SpliffItem(settings.rarity(Rarity.COMMON).stacksTo(16)));

    /**
     * Every device, keyed by its {@link DeviceType}. <b>Declared above the devices themselves on
     * purpose</b> — static initialisers run in source order, so a map declared below them would
     * still be null when {@code registerDevice} tried to fill it.
     *
     * <p>This exists because the three sites that iterate {@code DeviceType.values()} — the creative
     * tab twice over, the model provider and the viewer pages — used to map the enum back to an item
     * with {@code device == PIPE ? WOODEN_PIPE : BONG}, which silently turns <em>every</em> device
     * after the second into a bong. It failed by showing the wrong item, not by throwing. Iterate
     * {@link #devices()} instead of {@code values()} and a device added later cannot be missed.
     *
     * <p>An {@link EnumMap} because it iterates in ordinal order, which is what keeps the creative
     * tab's device run stable between launches.
     */
    private static final Map<DeviceType, Item> DEVICES = new EnumMap<>(DeviceType.class);

    public static final Item WOODEN_PIPE = registerDevice(DeviceType.PIPE);
    public static final Item BONG = registerDevice(DeviceType.BONG);
    public static final Item VAPORIZER = registerDevice(DeviceType.VAPORIZER);

    /**
     * The tinted bong, then the sixteen stained-glass ones in {@link ModBlocks#DYE_ORDER} — clear glass is
     * {@link #BONG}. One item per colour, the way vanilla does bundles, candles and shulker boxes:
     * a glass colour is a material identity, not a payload, so it is an item and not a component
     * (smoking.md, <em>Shape</em>). Tinted leads because vanilla lists tinted glass beside plain.
     *
     * <p>Every one is a {@link DeviceType#BONG}, so packing, smoking, the bong's own sound and the
     * shared cooldown all reach them without a line of their own. They are deliberately <b>not</b>
     * in {@link #devices()}, which stays one canonical item per device: the viewer pages would
     * otherwise draw every packing row eighteen times over for a difference of glass.
     */
    public static final List<Item> COLORED_BONGS = registerColoredBongs();

    // Same shape as a vanilla common disc (single-stack, uncommon, jukebox-playable). The song data
    // — length, comparator output, "Now Playing" label — lives in the JUKEBOX_SONG entry it points at.
    public static final Item MUSIC_DISC_MOONLIGHT = registerItem("music_disc_moonlight", settings -> new Item(settings.stacksTo(1).rarity(Rarity.UNCOMMON).jukeboxPlayable(ModSounds.MOONLIGHT_SONG)));
    public static final Item MUSIC_DISC_ROBADOB = registerItem("music_disc_robadob", settings -> new Item(settings.stacksTo(1).rarity(Rarity.UNCOMMON).jukeboxPlayable(ModSounds.ROBADOB_SONG)));

    /**
     * Every disc the mod ships, in one place — the creative tab, the two disc tags and the chest
     * loot pool all read this, so a new disc is one entry here plus its item, song and sounds.json
     * lines. Same "one list, no per-item plumbing" shape as {@link ModStrains#BUILT_IN}.
     */
    public static final List<Item> MUSIC_DISCS = List.of(MUSIC_DISC_MOONLIGHT, MUSIC_DISC_ROBADOB);

    // The beanie is armour in every way but how it is drawn. With no equipment model, vanilla draws a
    // head-slot item as its own item model, the way a carved pumpkin is worn, and the beanie's model
    // is a slouchy tam (items/hemp_beanie.json, the "head" case). So the equippable component is
    // armor()'s minus the model.
    public static final Item HEMP_BEANIE = registerItem("hemp_beanie", settings -> new Item(settings
            .humanoidArmor(ModArmorMaterials.HEMP_ARMOR_MATERIAL, ArmorType.HELMET)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).build())));
    public static final Item HEMP_SHIRT = registerItem("hemp_shirt", settings -> new Item(settings
            .humanoidArmor(ModArmorMaterials.HEMP_ARMOR_MATERIAL, ArmorType.CHESTPLATE)));
    public static final Item HEMP_HAREM_PANTS = registerItem("hemp_harem_pants", settings -> new Item(settings
            .humanoidArmor(ModArmorMaterials.HEMP_ARMOR_MATERIAL, ArmorType.LEGGINGS)));
    public static final Item FLIP_FLOPS = registerItem("flip_flops", settings -> new Item(settings
            .humanoidArmor(ModArmorMaterials.HEMP_ARMOR_MATERIAL, ArmorType.BOOTS)));

    private static Item registerDevice(DeviceType device) {
        Item item = registerItem(device.baseName(), settings -> {
            // Repair material is a component since 1.21.5, not an Item override: every device
            // repairs with the material it is built from — pipe planks, bong glass, vaporizer
            // iron. Nothing in vanilla repairs with redstone, so redstone-as-repair would have been
            // the modded tell.
            deviceSettings(settings, device);
            switch (device) {
                case PIPE -> settings.repairable(ItemTags.PLANKS);
                case BONG -> settings.repairable(Items.GLASS);
                case VAPORIZER -> settings.repairable(Items.IRON_INGOT);
            }
            // Null for everything but the bong: a device with no block does not place.
            return new SmokingDeviceItem(device, ModBlocks.DEVICE_BLOCKS.get(device.baseName()), settings);
        });
        DEVICES.put(device, item);
        return item;
    }

    private static List<Item> registerColoredBongs() {
        List<Item> bongs = new ArrayList<>();
        bongs.add(registerBong("tinted_bong", Items.TINTED_GLASS));
        for (DyeColor color : ModBlocks.DYE_ORDER) {
            bongs.add(registerBong(color.getName() + "_bong",
                    BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(color.getName() + "_stained_glass"))));
        }
        return List.copyOf(bongs);
    }

    /** A bong in coloured glass, repaired with the glass it is blown from. */
    private static Item registerBong(String name, Item glass) {
        return registerItem(name, settings -> new SmokingDeviceItem(DeviceType.BONG,
                ModBlocks.DEVICE_BLOCKS.get(name), deviceSettings(settings, DeviceType.BONG).repairable(glass)));
    }

    private static Item.Properties deviceSettings(Item.Properties settings, DeviceType device) {
        return settings.stacksTo(1).durability(device.maxDamage()).rarity(Rarity.COMMON)
                .enchantable(device.enchantability());
    }

    /** Every bong, clear glass first — for anything that means "a bong" rather than one colour. */
    public static List<Item> bongs() {
        List<Item> all = new ArrayList<>();
        all.add(BONG);
        all.addAll(COLORED_BONGS);
        return all;
    }

    /**
     * Every device, in enum order — the one place anything should iterate devices from. See
     * {@link #DEVICES}.
     */
    public static Map<DeviceType, Item> devices() {
        return Collections.unmodifiableMap(DEVICES);
    }

    /**
     * The smokeables the creative <em>grid</em> shows: <b>one per strain at dose 1</b>, plus each
     * device empty. Eight entries at two strains, growing by three per strain rather than eight.
     *
     * <h2>Why strain is listed and dose is not</h2>
     *
     * This copies the enchanted book: {@code CreativeModeTabs} pairs
     * {@code generateEnchantmentBookTypesOnlyMaxLevel(…, PARENT_TAB_ONLY)} with
     * {@code generateEnchantmentBookTypesAllLevels(…, SEARCH_TAB_ONLY)}, so the Ingredients tab shows one
     * book per enchantment while every level lives in the search tab.
     *
     * <p><b>Vanilla would arguably enumerate at our size.</b> It shows all 46 potions including the
     * nine "strong" level-II ones, and it lists integer component levels outright — ominous bottle
     * amplifier 0–4, firework flight 1–3. Its dividing line is scale, not levels, and 16 stacks is
     * potion-scale rather than book-scale. <b>What decides it here is that vanilla's variant set is
     * closed and this one is not</b>: every strain is +8 stacks, and mixing — the thing
     * {@link SmokeContents} is list-shaped for — multiplies the matrix rather than adding to it.
     * Collapsing now costs nothing and means the tab never needs reorganising as content lands.
     *
     * <p><b>Nothing is lost to a modpack by that.</b> Both recipe viewers read the search set, not
     * the visible grid: JEI's {@code ItemStackListFactory} walks {@code getDisplayItems()} <em>and</em>
     * {@code getSearchTabDisplayItems()}, and EMI's {@code EmiStackList} reads
     * {@code getSearchTabDisplayItems()} outright. A search-only stack is a fully listed stack to both.
     *
     * <p>The showcase carries <b>dose 1</b> where vanilla's book carries the max level. Deliberate,
     * and the same reason vanilla writes "Potion of Strength" for the level-I one: dose 1 is the
     * ordinary form of a smokeable — cheapest, and the only one that can never green you out.
     *
     * @see #allSmokeables()
     */
    public static List<ItemStack> showcaseSmokeables(HolderLookup.Provider registries) {
        List<ItemStack> out = new ArrayList<>();
        List<Holder.Reference<Strain>> strains = Strain.all(registries);
        // Plants only: a pure-hash spliff has no recipe (a joint needs something to burn), so
        // offering one in the tab would be a stack nothing can make. Pipes and bongs take anything.
        for (Holder.Reference<Strain> strain : rollable(strains)) {
            out.add(loaded(SPLIFF, strain, 1, 0));
        }
        for (Map.Entry<DeviceType, Item> entry : DEVICES.entrySet()) {
            DeviceType device = entry.getKey();
            Item item = entry.getValue();
            out.add(new ItemStack(item));
            DeviceStats.Bowl bowl = DeviceStats.bowl(registries, device);
            for (Holder<Strain> strain : strains) {
                // The smallest load that strain can actually make in that device -- one item's
                // worth. For everything but rosin that is dose 1, exactly as before; for rosin it is
                // dose 3, and in the two devices that cannot hold it there is nothing to show.
                int dose = strain.value().dosePerItem();
                if (dose <= bowl.maxDose()) {
                    out.add(loaded(item, strain, dose, bowl.hits()));
                }
            }
        }
        return out;
    }

    /**
     * Every smokeable that exists: each device empty, and one stack per device per dose per active
     * strain. This is the {@code SEARCH_TAB_ONLY} half of the pair — what the creative search field
     * and the recipe viewers see. It is a superset of {@link #showcaseSmokeables()}, and re-adding those
     * stacks is safe because the duplicate guard in {@code CreativeModeTab.ItemDisplayBuilder#accept}
     * exempts search-only entries. Vanilla's two enchanted-book passes overlap the same way.
     */
    public static List<ItemStack> allSmokeables(HolderLookup.Provider registries) {
        List<ItemStack> out = new ArrayList<>();
        List<Holder.Reference<Strain>> strains = Strain.all(registries);
        for (Holder.Reference<Strain> strain : rollable(strains)) {
            for (int dose = 1; dose <= SPLIFF_MAX_DOSE; dose++) {
                out.add(loaded(SPLIFF, strain, dose, 0));
            }
            // The hash spliffs, exactly as ModRecipeProvider rolls them: a plant strain's one or two
            // buds with a pinch of a built-in resin. Schwag is never rolled with hash, and a
            // concentrate (dose per item above one) is no pinch.
            if (strain.value().wildFlower().isEmpty()) {
                continue;
            }
            for (Holder.Reference<Strain> hash : strains) {
                if (ModStrains.BUILT_IN.contains(hash.key()) && hash.value().wildFlower().isEmpty()
                        && hash.value().dosePerItem() <= 1) {
                    for (int buds = 1; buds < SPLIFF_MAX_DOSE; buds++) {
                        ItemStack stack = new ItemStack(SPLIFF);
                        stack.set(ModComponents.SMOKE_CONTENTS, SmokeContents.of(strain, buds, hash, 1));
                        out.add(stack);
                    }
                }
            }
        }
        for (Map.Entry<DeviceType, Item> entry : DEVICES.entrySet()) {
            DeviceType device = entry.getKey();
            Item item = entry.getValue();
            out.add(new ItemStack(item));
            DeviceStats.Bowl bowl = DeviceStats.bowl(registries, device);
            for (Holder<Strain> strain : strains) {
                // Dose climbs one ITEM at a time, not one point at a time. They are the same thing
                // for every strain but rosin, whose one piece is worth three -- so a rosin bong at
                // dose 1 or 2 is a state no recipe can reach and does not belong in the search tab.
                int step = Math.max(1, strain.value().dosePerItem());
                for (int dose = step; dose <= bowl.maxDose(); dose += step) {
                    out.add(loaded(item, strain, dose, bowl.hits()));
                }
            }
        }
        return out;
    }

    /**
     * One moon rock per plant strain, hashish-coated — the grid's half. A charas or filtered-hashish
     * coat differs from it by the coat alone, so those live in search, the way the coloured bongs
     * list empty only.
     *
     * @see #moonRocks
     */
    public static List<ItemStack> showcaseMoonRocks(HolderLookup.Provider registries) {
        return moonRocks(registries, List.of(ModStrains.HASHISH));
    }

    /**
     * Every moon rock a recipe makes: each plant strain under each of its three coats — hashish,
     * charas, filtered hashish — loaded exactly as its recipe loads it, the plant at 3 with the coat
     * riding along. The search half; a superset of {@link #showcaseMoonRocks}.
     *
     * <p>Built from the registry rather than listed, so a new strain gets its entries the day it
     * exists. The coats are looked up rather than named for the same reason a datapack that renames
     * or replaces one keeps working; a coat that is gone takes its moon rocks with it, which is the
     * honest answer.
     */
    public static List<ItemStack> moonRocks(HolderLookup.Provider registries) {
        return moonRocks(registries, List.of(ModStrains.HASHISH, ModStrains.CHARAS, ModStrains.FILTERED_HASHISH));
    }

    private static List<ItemStack> moonRocks(HolderLookup.Provider registries, List<ResourceKey<Strain>> coats) {
        List<ItemStack> out = new ArrayList<>();
        for (Holder.Reference<Strain> strain : Strain.all(registries)) {
            if (strain.value().wildFlower().isEmpty()) {
                continue;
            }
            for (ResourceKey<Strain> coat : coats) {
                Strain.registry(registries).get(coat).ifPresent(hash -> out.add(moonRock(strain, hash)));
            }
        }
        return out;
    }

    /** The exact stack {@code ModRecipeProvider} bakes, so the tab and the recipe cannot disagree. */
    public static ItemStack moonRock(Holder<Strain> strain, Holder<Strain> hashish) {
        ItemStack stack = new ItemStack(MOON_ROCK);
        stack.set(ModComponents.SMOKE_CONTENTS, moonRockContents(strain, hashish));
        return stack;
    }

    /** What a moon rock of {@code strain} coated in {@code hashish} carries: one place says it. */
    public static SmokeContents moonRockContents(Holder<Strain> strain, Holder<Strain> hashish) {
        return SmokeContents.of(strain, MOON_ROCK_DOSE, hashish, MOON_ROCK_HASH_DOSE);
    }

    /**
     * The plant's share of a moon rock, and the hashish coat's.
     *
     * <p>Three is what makes it a full bowl and what confines it to the bong; one is a coat rather
     * than a second material. Together they total four, which is over every device's
     * {@code maxDose} and deliberately harmless — {@code PackingRecipe} caps the largest entry, not
     * the sum, and green-out already clamps its dose index.
     */
    public static final int MOON_ROCK_DOSE = 3;
    public static final int MOON_ROCK_HASH_DOSE = 1;

    /**
     * The moon rocks one craft makes: this many buds and as many pinches of coat over a single rosin,
     * since a little oil coats several nugs. Each rock is still one bud and one coat; only the rosin
     * is shared. Every rock takes the buds' band and tier averaged and rounded down, and the coats' tier
     * the same way under the rosin's, as nothing says which bud went into which ({@code Stamping#carry}).
     */
    public static final int MOON_ROCK_BATCH = 3;

    /**
     * The strains a spliff can be rolled from on its own — plant matter, schwag included.
     *
     * <p>A joint needs something to burn and this mod has no tobacco, so pure hash never rolls;
     * it goes in <em>alongside</em> the buds instead. Schwag has no plant of its own but is still a
     * bud, and the schwag joint is the archetype.
     */
    private static List<Holder.Reference<Strain>> rollable(List<Holder.Reference<Strain>> strains) {
        return strains.stream().filter(ModStrains::isPlantMatter).toList();
    }

    /** Highest dose a spliff can be rolled at. Devices carry their own ceiling on {@link DeviceType}. */
    public static final int SPLIFF_MAX_DOSE = 3;

    // ---------------------------------------------------------------------
    // Cannabutter and the edibles, for the creative tab
    //
    // Same split as the smokeables above: the grid shows one real form of
    // each, the whole matrix goes in the search tab. What is different is
    // that these have *two* level axes and no identity axis at all, so the
    // search pass is a cross-product -- which is exactly what vanilla's
    // generateEnchantmentBookTypesAllLevels does with enchantment x level.
    //
    // The grid entries carry components where they used to carry none.
    // A potency-0 edible does nothing and no recipe can make one, so listing
    // it was listing the mod's own uncraftable potion; vanilla lists neither
    // that nor a blank enchanted book.
    // ---------------------------------------------------------------------

    /**
     * One strength per potency tier: the <b>lowest</b> hemp count that reaches each — the same floor
     * rule the grid entries follow, and it is what makes the grid's strength-1 butter a member of the
     * search set rather than a stack that exists nowhere else.
     */
    private static final int[] TIER_STRENGTHS = {1, 7, 13, 19};

    /**
     * Cannabutter as the grid shows it, and the rule both this and {@link #showcaseEdibles()} follow:
     * <b>the floor of both axes</b> — the lowest tier the item can reach, at Rough. The weakest real
     * form, matching the smokeables showing dose 1, and honest about what an unimproved batch gives.
     *
     * <p>It sits with the processed hemp rather than with the edibles because it <em>is</em> one — the
     * last thing the machines make. Vanilla splits the same way, wheat and sugar in Ingredients while
     * the bread and the cake are in Food & Drinks.
     */
    public static ItemStack showcaseCannabutter() {
        return butter(1, Quality.ROUGH);
    }

    /**
     * The edibles as the grid shows them, in vanilla's food order: the baked run first (bread, cookie,
     * cake is vanilla's own sequence), then the confection, then <b>the drink last</b> — Food & Drinks
     * ends with the milk bucket and the honey bottle for the same reason.
     */
    public static List<ItemStack> showcaseEdibles() {
        List<ItemStack> out = new ArrayList<>();
        for (InfusedEdible edible : INFUSED_EDIBLES) {
            out.add(dosed(edible.item(), edible.minTier(), Quality.ROUGH));
        }
        out.add(dosed(BHANG_BUCKET, 1, Quality.ROUGH));
        return out;
    }

    /**
     * Every dosed stack the mod can produce: cannabutter at each tier × each quality, and every
     * edible across its own reachable tiers × each quality. The {@code SEARCH_TAB_ONLY} half.
     *
     * <p>Cannabutter's raw strength is 1–24, but <b>only its tier is ever read</b>
     * ({@link EdibleEffects#tierFromStrength}), so listing 24 stacks per quality would be listing the
     * same four things six times over. One strength per quartile stands in for the tier.
     */
    public static List<ItemStack> allDosed() {
        List<ItemStack> out = new ArrayList<>();
        for (int strength : TIER_STRENGTHS) {
            for (Quality quality : Quality.values()) {
                out.add(butter(strength, quality));
            }
        }
        for (InfusedEdible edible : INFUSED_EDIBLES) {
            for (int tier = edible.minTier(); tier <= edible.maxTier(); tier++) {
                for (Quality quality : Quality.values()) {
                    out.add(dosed(edible.item(), tier, quality));
                }
            }
        }
        // Bhang has one form and always will: no butter to inherit from, and its recipe pins it.
        out.add(dosed(BHANG_BUCKET, 1, Quality.ROUGH));
        return out;
    }

    private static ItemStack butter(int strength, Quality quality) {
        ItemStack stack = new ItemStack(CANNABUTTER);
        stack.set(ModComponents.STRENGTH, strength);
        stack.set(ModComponents.QUALITY, quality);
        return stack;
    }

    private static ItemStack dosed(ItemLike item, int potency, Quality quality) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.POTENCY, potency);
        stack.set(ModComponents.QUALITY, quality);
        return stack;
    }

    /** A spliff or device holding {@code dose} buds of one strain, with a full bowl where it has one. */
    private static ItemStack loaded(Item item, Holder<Strain> strain, int dose, int charges) {
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.SMOKE_CONTENTS, SmokeContents.of(strain, dose));
        if (charges > 0) {
            stack.set(ModComponents.CHARGES, charges);
        }
        return stack;
    }

    // Since 1.21.3 an item is built from settings that already carry its own ResourceKey, so the
    // caller hands over a factory rather than a finished Item.
    private static Item registerItem(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }
    public static void registerModItems(){
        Hempdustry.LOGGER.info("Registering Mod Items for " + Hempdustry.MOD_ID);
    }
}
