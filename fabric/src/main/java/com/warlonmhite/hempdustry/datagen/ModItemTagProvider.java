package com.warlonmhite.hempdustry.datagen;

import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.concurrent.CompletableFuture;

public class ModItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
    public ModItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    /** {@code tag}'s builder, taking items rather than their keys (see {@link ValueTagAppender}). */
    private ValueTagAppender<Item> valueLookupBuilder(TagKey<Item> tag) {
        return new ValueTagAppender<>(builder(tag), BuiltInRegistries.ITEM);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        valueLookupBuilder(ModTags.Items.HEMP_SEEDS)
                .addAll(ModCrops.ALL.stream().map(ModCrops.Crop::seeds));

        // Grown only where the world puts them, never in another mod's pot machine: White Widow (its light leak
        // and timer are the strain) and Maui Wowie (the sea is its home).
        valueLookupBuilder(ModTags.Items.FIELD_ONLY_SEEDS)
                .add(ModItems.WHITE_WIDOW_SEEDS)
                .add(ModItems.MAUI_WOWIE_SEEDS);

        // Striders eat warped fungus, and only that; Warped Kush grows beside it. Joining the tag is
        // the whole feature -- breeding, and #minecraft:strider_tempt_items includes it, so a strider
        // follows the seeds too. Seeds rather than buds, the way chickens take seed: breeding
        // should never burn a smokeable.
        valueLookupBuilder(ItemTags.STRIDER_FOOD)
                .add(ModItems.WARPED_KUSH_SEEDS);

        // Piglins covet it. PiglinAi reads this tag to stare at a player holding one, run to one
        // on the ground, admire it and pocket it (they drop it on death). They never barter for it --
        // bartering is hardcoded to the gold ingot. The lore is placement, not text: a bastion's
        // treasure keeps the buds beside the gold, as a 2,700-year-old grave kept flower beside a
        // warrior's bow, and piglins barter the seed.
        valueLookupBuilder(ItemTags.PIGLIN_LOVED)
                .add(ModItems.WARPED_KUSH_BUDS);

        // Hoglins eat crimson fungus, and only that; Crimson Weed hangs over it. Joining the tag is
        // breeding, and nothing more -- a hoglin follows no food. Seeds rather than buds, as for the
        // striders: breeding should never burn a smokeable. A Crimson Weed farm is a hoglin ranch,
        // and the hoglins bring the piglins that hunt them.
        valueLookupBuilder(ItemTags.HOGLIN_FOOD)
                .add(ModItems.CRIMSON_SEEDS);

        // A tag rather than a hard milk_bucket check in the Infuser, so another mod's milk works
        // and a datapack can widen it without a code change.
        //
        // The mod's own hemp seed milk belongs in here on the merits, not as a courtesy: what the
        // Infuser is actually doing is dissolving cannabinoids into fat, and hemp seed milk is a
        // pressed-seed emulsion carrying real hemp seed oil — the same solvent, from the same plant.
        // It also closes the chain: crop -> Decarboxylator -> cauldron -> hemp milk -> cannabutter
        // can now be walked without ever finding a cow, which is the version of this mod a player
        // is probably imagining. Not an economy shortcut either way, since a cow is free and
        // endlessly reusable where hemp milk costs three seeds a bucket.
        //
        // It also folds in the ecosystem's own #c:buckets/milk, which is the half of this that
        // reaches other mods. A tag cannot retrofit somebody else's recipe -- a recipe accepts a tag
        // only if its author asked for one -- so the only lever that works across mods is for both
        // sides to name the same convention tag. Optional rather than a hard include: an absent tag
        // in a required entry fails the whole tag load, and vanilla's milk is listed outright above
        // precisely so this one can never take the Infuser's milk slot down with it.
        valueLookupBuilder(ModTags.Items.MILK_BUCKETS)
                .add(Items.MILK_BUCKET)
                .add(ModItems.HEMP_MILK_BUCKET)
                .addOptionalTag(ConventionalItemTags.MILK_BUCKETS);

        // The outbound half, and the same reasoning as #c:strings below: nothing in vanilla reads
        // #c:buckets/milk, and the entire value is other mods' recipes taking hemp milk for free.
        valueLookupBuilder(ConventionalItemTags.MILK_BUCKETS)
                .add(ModItems.HEMP_MILK_BUCKET);

        // The dosed foods, as one group. Space Cake is absent on purpose: a slice is eaten by using
        // the *block*, which never fires minecraft:consume_item — see ModTags.Items.EDIBLES.
        valueLookupBuilder(ModTags.Items.EDIBLES)
                .add(ModItems.CANNABUTTER_TOAST)
                .add(ModItems.SPACE_COOKIE)
                .add(ModItems.SPACE_BROWNIE)
                .add(ModItems.BHANG_BUCKET)
                .add(ModItems.DAWAMESK);

        // The undosed foods, as one group — the counterpart of EDIBLES above, and disjoint from it.
        valueLookupBuilder(ModTags.Items.HEMP_SEED_FOODS)
                .add(ModItems.TOASTED_HEMP_SEEDS)
                .add(ModItems.HEMP_FLAPJACK)
                .add(ModItems.SIEMIENIOTKA);

        // Strain-agnostic: any hemp seed variant (future Lemon Haze included) feeds/tames parrots,
        // same as vanilla's wheat/melon/pumpkin/beetroot seeds.
        valueLookupBuilder(ItemTags.PARROT_FOOD)
                .addTag(ModTags.Items.HEMP_SEEDS);

        // Vanilla's chicken food is literally *every seed in the game* — wheat, melon, pumpkin,
        // beetroot, torchflower and pitcher pod — so hemp seeds being absent read as an oversight
        // rather than a decision, especially with parrots already fed above. Hemp seed is also the
        // classic European bird feed: chènevis is what's in a caged-bird mix, and it is standard
        // coarse-fishing bait for the same reason birds and fish both go for it.
        valueLookupBuilder(ItemTags.CHICKEN_FOOD)
                .addTag(ModTags.Items.HEMP_SEEDS);

        // Goats browse. Vanilla's goat food is wheat and nothing else, and a fan leaf is exactly the
        // kind of thing a real goat would strip off a plant — they eat leaves and shrubs rather than
        // grazing grass, which is the one genuine difference between them and vanilla's sheep and
        // cows. Deliberately goats *only*: making hemp leaf feed every farm animal would just be a
        // worse wheat, where one animal that eats it is a fact worth knowing.
        //
        // Joining the tag is the whole feature — Goat#isFood reads it, and the tempt
        // goal is built from that same check, so breeding, leading a goat around and speeding up a
        // kid all come for free. These per-animal food tags are Mojang's own extension point.
        valueLookupBuilder(ItemTags.GOAT_FOOD)
                .add(ModItems.HEMP_LEAF);

        // Cross-mod cordage. This was agreed as `#c:ropes` and is deliberately `#c:strings` instead:
        // hemp fibre crafts 1:1 into vanilla string, which makes it string-tier, while `#c:ropes` by
        // convention means an actual laid rope — the hangable, climbable kind Supplementaries and
        // Farmer's Delight ship. Fibre is what rope is *made from*, not rope. Putting it in `#c:ropes`
        // would hand every mod that expects a rope something four-to-a-stem cheap.
        //
        // `#c:ropes` is the right tag the day the mod has a real hemp_rope item, and it should have
        // one — rope is the single most archetypal hemp product there is.
        //
        // Nothing in vanilla reads `#c:strings`; the whole value here is other mods' recipes, which
        // now take fibre directly and skip a 1:1 crafting step. No balance change, just less friction.
        valueLookupBuilder(ConventionalItemTags.STRINGS)
                .add(ModItems.HEMP_FIBER);

        // Only the two garments: the beanie and the flip-flops have models of their own, and vanilla's
        // trim textures are painted for the armour shape, so a trim on either would never be drawn.
        valueLookupBuilder(ItemTags.TRIMMABLE_ARMOR)
            .add(ModItems.HEMP_SHIRT)
            .add(ModItems.HEMP_HAREM_PANTS);

        // The base armour tags, and they are the whole enchantment story: every
        // #minecraft:enchantable/* tag is built on top of them, so a modded armour item that joins
        // none of them can be enchanted with *nothing* — not Protection, not Unbreaking, not even a
        // curse. The set shipped that way, which made `enchantability 20` on the material a dead
        // letter and, because #minecraft:trimmable_armor *was* joined, made it look deliberate.
        // Joining these grants enchantable/armor, /durability, /equippable, /vanishing and the
        // per-slot tags transitively.
        //
        // It stays bad armour (1/2/1/1) — this buys the *right* to enchant, not protection.
        valueLookupBuilder(ItemTags.CHEST_ARMOR).add(ModItems.HEMP_SHIRT);
        valueLookupBuilder(ItemTags.LEG_ARMOR).add(ModItems.HEMP_HAREM_PANTS);

        // The beanie and the flip-flops stay out of #head_armor and #foot_armor, because vanilla
        // builds #trimmable_armor from those two tags as well, and a tag cannot take an entry back
        // out of another: joining them would put both on the smithing table again, with a trim that
        // is never drawn. So they join, one by one, the four enchantable tags that read the base
        // tags; enchantable/armor and /vanishing are built on these, and follow by themselves.
        valueLookupBuilder(ItemTags.HEAD_ARMOR_ENCHANTABLE).add(ModItems.HEMP_BEANIE);
        valueLookupBuilder(ItemTags.FOOT_ARMOR_ENCHANTABLE).add(ModItems.FLIP_FLOPS);
        valueLookupBuilder(ItemTags.DURABILITY_ENCHANTABLE).add(ModItems.HEMP_BEANIE).add(ModItems.FLIP_FLOPS);
        valueLookupBuilder(ItemTags.EQUIPPABLE_ENCHANTABLE).add(ModItems.HEMP_BEANIE).add(ModItems.FLIP_FLOPS);

        // What mends the set on an anvil: the fibre it is woven from, as on the 1.21.1 line, where
        // repair is an Ingredient. Since 1.21.4 the material names a tag instead, and until 2.0.3
        // nothing wrote this one, so nothing repaired the set at all.
        valueLookupBuilder(ModTags.Items.HEMP_ARMOR_REPAIR)
                .add(ModItems.HEMP_FIBER);

        // The beanie is the warm piece: knitted, a winter hat. Hemp cloth itself is no warmer than
        // cotton, so the shirt, the pants and above all the flip-flops stay out. One piece in this tag
        // is full immunity (LivingEntity#canFreeze returns false on the first one it finds), and
        // armour points never help in powder snow: freeze damage is in #minecraft:bypasses_armor.
        // Walking on powder snow is a different check, leather boots by name, so flip-flops sink.
        valueLookupBuilder(ItemTags.FREEZE_IMMUNE_WEARABLES).add(ModItems.HEMP_BEANIE);

        // The leaf is a banner pattern item, beside vanilla's ten. Since 26.1 the loom's pattern slot
        // takes an item only when it is in this tag *and* carries provides_banner_patterns (1.21.11
        // read the component alone), so without it the leaf stays in the hotbar.
        valueLookupBuilder(ItemTags.LOOM_PATTERNS).add(ModItems.HEMP_LEAF);

        // The two garments take dye -- a dye recipe each, as vanilla gives each leather piece since
        // 26.1 (ModRecipeProvider) -- and a water cauldron washes it out, which is this tag. The
        // beanie keeps its stripes and the flip-flops their soles: a single tint over them would
        // flatten the one and muddy the other.
        valueLookupBuilder(ItemTags.CAULDRON_CAN_REMOVE_DYE)
                .add(ModItems.HEMP_SHIRT)
                .add(ModItems.HEMP_HAREM_PANTS);

        // Canvas is leather-tier by the mod's own standing rule — it substitutes wherever vanilla
        // uses leather, and the cloth chain's balance anchors are set at leather parity — so the
        // convention tag is that rule extended to the mods that asked for it. Nothing in vanilla
        // reads #c:leathers; the whole effect is cross-mod.
        valueLookupBuilder(ConventionalItemTags.LEATHERS).add(ModItems.HEMP_CANVAS);

        valueLookupBuilder(ConventionalItemTags.ARMORS)
                .add(ModItems.HEMP_BEANIE)
                .add(ModItems.HEMP_SHIRT)
                .add(ModItems.HEMP_HAREM_PANTS)
                .add(ModItems.FLIP_FLOPS);

        // #c:foods. Each item goes in the most specific subtag that fits and nowhere else, because
        // #c:foods already includes every subtag — listing an item twice would be noise.
        //
        // NOTE the singular names. Fabric ships plural aliases (foods/soups, foods/cookies, …) which
        // carry @Deprecated and the note "this tag was typoed"; #c:foods lists only the singulars.
        // A plural would still *work* — each singular includes its plural as an optional entry, so
        // an item in foods/soups reaches #c:foods one hop later — but it is the deprecated spelling
        // and the compatibility shim is not something to write new code against.
        valueLookupBuilder(ConventionalItemTags.SOUP_FOODS).add(ModItems.SIEMIENIOTKA);
        valueLookupBuilder(ConventionalItemTags.COOKIE_FOODS).add(ModItems.SPACE_COOKIE);
        valueLookupBuilder(ConventionalItemTags.EDIBLE_WHEN_PLACED_FOODS).add(ModBlocks.SPACE_CAKE.asItem());

        // Everything with no subtag that fits. The dosed half is in here on purpose: a Space Brownie
        // is food, and a pack's food-handling machinery should treat it as such — which does mean an
        // auto-feeder could pick one. That is the honest answer and a funny one.
        //
        // hemp_milk_bucket is deliberately absent: it is not food, exactly as a cow's milk bucket is
        // not food and is likewise not in this tag. See food.md.
        valueLookupBuilder(ConventionalItemTags.FOODS)
                .add(ModItems.TOASTED_HEMP_SEEDS)
                .add(ModItems.HEMP_FLAPJACK)
                .add(ModItems.CANNABUTTER_TOAST)
                .add(ModItems.SPACE_BROWNIE)
                .add(ModItems.DAWAMESK)
                .add(ModItems.BHANG_BUCKET);

        // What the Sifting Box will shake resin out of, split by how much resin there is to shake.
        // Flower is where the trichomes actually are, so a bud fills a level every time; leaf is
        // bulk with a thin dusting on it and takes about three. The two rates *are* the balance of
        // the block, which is why they are two tags rather than one — see SiftingBoxBlock.
        //
        // Buds come off the strain registry rather than being named, exactly as the spliff and
        // decarboxylating recipes do, so a third strain is siftable the moment it exists.
        HolderLookup.RegistryLookup<Strain> strains = Strain.registry(wrapperLookup);
        var flower = valueLookupBuilder(ModTags.Items.SIFTABLE_FLOWER);
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            Strain strain = strains.getOrThrow(key).value();
            // Only things that grew on a plant are plant matter. Hashish is a strain entry too, but
            // its "buds" are resin, and resin never goes back into the screen: only kief re-sifts.
            // Beldía's buds sit in their own tag below, at their own rate. A strain with no cannabinoids
            // has no resin worth the screen, and the box refuses it.
            if (strain.wildFlower().isPresent() && strain.buds() != ModItems.BELDIA_BUDS
                    && strain.traits().chemotype() != Chemotype.CANNABINOID_FREE) {
                flower.add(strain.buds());
            }
        }
        // Every bud that grew on a plant of a strain. Off the strain registry like the screen's, so a new
        // strain's buds go in the day it exists. A Stash Jar takes them, and schwag.
        var buds = valueLookupBuilder(ModTags.Items.BUDS);
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            Strain strain = strains.getOrThrow(key).value();
            if (strain.wildFlower().isPresent()) {
                buds.add(strain.buds());
            }
        }
        valueLookupBuilder(ModTags.Items.STASH_JAR_STORABLE)
                .addTag(ModTags.Items.BUDS)
                .add(ModItems.SCHWAG);
        // Hemp seed (chènevis) has been bird food for as long as canaries and finches were kept: the seed-eating
        // birds of other mods eat it, come to it, and Alex's Mobs' crows take it to be tamed and bred, as they
        // take pumpkin seeds.
        for (TagKey<Item> birdFood : ModTags.OtherMods.BIRD_FOODS) {
            valueLookupBuilder(birdFood).addOptionalTag(ModTags.Items.HEMP_SEEDS);
        }
        // Toasted hemp seed is the coarse angler's bait the fisher's chest already holds: on Starcatcher's hook too.
        valueLookupBuilder(ModTags.OtherMods.STARCATCHER_BAITS).add(ModItems.TOASTED_HEMP_SEEDS);
        // Retted stalks into Create's pulp, as hurds go into paperboard. The retted one, not the raw: Create's
        // mixer prefers the recipe with more ingredients, so raw stems there would turn a basin loaded for
        // hempcrete (two stems, limestone, water) into pulp the moment it held four.
        valueLookupBuilder(ModTags.OtherMods.CREATE_PULPIFIABLE).add(ModItems.RETTED_HEMP_STEM);
        // Raw hemp seed gives oil in Rustic Delight's cooking pot, as cotton and pumpkin seed do.
        valueLookupBuilder(ModTags.OtherMods.COOKING_OIL_INGREDIENTS).addOptionalTag(ModTags.Items.HEMP_SEEDS);
        // The carried bags that let the smell of buds out (StashSmell); everything else that holds items holds it in.
        // Vanilla's bundles, and the backpack mods of Minecraft 26.3 that keep their contents on the stack or behind
        // the loader's item API, each optional: Sophisticated Backpacks by id, Traveler's Backpack and Nemo's
        // Backpacks by the tags that list every backpack of theirs, yyz's Backpack by id.
        builder(ModTags.Items.LEAKS_THE_SMELL)
                .forceAddTag(ItemTags.BUNDLES)
                .addOptional(item("sophisticatedbackpacks", "backpack"))
                .addOptional(item("sophisticatedbackpacks", "copper_backpack"))
                .addOptional(item("sophisticatedbackpacks", "iron_backpack"))
                .addOptional(item("sophisticatedbackpacks", "gold_backpack"))
                .addOptional(item("sophisticatedbackpacks", "diamond_backpack"))
                .addOptional(item("sophisticatedbackpacks", "netherite_backpack"))
                .addOptionalTag(TagKey.create(Registries.ITEM,
                        Identifier.fromNamespaceAndPath("travelersbackpack", "custom_travelers_backpack")))
                .addOptionalTag(TagKey.create(Registries.ITEM,
                        Identifier.fromNamespaceAndPath("nemos_backpacks", "backpacks/all")))
                .addOptional(item("yyzsbackpack", "iron_backpack"))
                .addOptional(item("yyzsbackpack", "gold_backpack"))
                .addOptional(item("yyzsbackpack", "diamond_backpack"))
                .addOptional(item("yyzsbackpack", "netherite_backpack"));
        // Serene Seasons names a seed's seasons in its tooltip from these: the same rule as the crops' block tags.
        for (TagKey<Item> season : ModTags.SereneSeasons.GROWING_SEASON_SEEDS) {
            valueLookupBuilder(season).addAllOptional(ModCrops.ALL.stream()
                    .filter(crop -> !crop.seasons().yearRound()).map(ModCrops.Crop::seeds));
        }
        valueLookupBuilder(ModTags.SereneSeasons.YEAR_ROUND_SEEDS).addAllOptional(ModCrops.ALL.stream()
                .filter(crop -> crop.seasons().yearRound()).map(ModCrops.Crop::seeds));
        valueLookupBuilder(ModTags.Conventional.QUICKLIME_DUSTS).add(ModItems.QUICKLIME);
        // TerraFirmaCraft's lime is in no common tag.
        valueLookupBuilder(ModTags.Items.LIME_SOURCES)
                .add(ModItems.QUICKLIME)
                .addOptionalTag(ModTags.Conventional.QUICKLIME_DUSTS);
        builder(ModTags.Items.LIME_SOURCES).addOptional(item("tfc", "powder/lime"));
        valueLookupBuilder(ModTags.Items.SIFTABLE_RESINOUS)
                .add(ModItems.BELDIA_BUDS);
        valueLookupBuilder(ModTags.Items.SIFTABLE_TRIM)
                .add(ModItems.HEMP_LEAF);
        // The re-sift. Only kief is in here: bubble hash and filtered kief are each already the
        // clean end of their own road, and a further pass on either would be a pure loss for no
        // mechanical gain. No route through this block may be a trap.
        valueLookupBuilder(ModTags.Items.SIFTABLE_KIEF)
                .add(ModItems.KIEF);

        // ---------------------------------------------------------------------
        // Convention tags, the outbound half. Nothing in vanilla reads any of these; the entire
        // value is other mods' recipes and machinery finding this mod's materials without either
        // side having heard of the other.
        //
        // c:crops, c:bricks and c:storage_blocks hold nothing but subtags, so each gets a
        // c:<parent>/hemp folded into its parent rather than the item shoved in at the top level --
        // see ModTags.Conventional. The parent references are optional, which costs nothing and
        // means a stripped-down Fabric API that omits one cannot take the whole tag down with it
        // (one unresolvable *required* entry drops every other entry in the file).
        valueLookupBuilder(ModTags.Conventional.HEMP_CROPS)
                .addAll(ModCrops.ALL.stream().flatMap(crop -> crop.buds().stream()))
                .add(ModItems.HEMP_LEAF);
        valueLookupBuilder(ConventionalItemTags.CROPS)
                .addOptionalTag(ModTags.Conventional.HEMP_CROPS);

        valueLookupBuilder(ModTags.Conventional.HEMP_BRICKS).add(ModItems.HEMP_BRICK);
        valueLookupBuilder(ConventionalItemTags.BRICKS)
                .addOptionalTag(ModTags.Conventional.HEMP_BRICKS);

        // The bale is the crop's 9:1 storage block, which is exactly where vanilla files the hay
        // block (c:storage_blocks/wheat).
        valueLookupBuilder(ModTags.Conventional.HEMP_STORAGE_BLOCKS).add(ModBlocks.HEMP_BALE.asItem());
        valueLookupBuilder(ConventionalItemTags.STORAGE_BLOCKS)
                .addOptionalTag(ModTags.Conventional.HEMP_STORAGE_BLOCKS);

        // Hempcrete as concrete is a judgement, not an identity: the real material is hemp hurd in a
        // lime binder, a bio-composite, where Minecraft's concrete stands in for the Portland kind.
        // It joins anyway because these tags describe what a block *is for* in a modded world --
        // a set building block whose powder cures on contact with water, which is precisely what
        // hempcrete does and precisely what a mod reading #c:concretes wants to find. Both are flat
        // item lists in the convention set, so these go in directly rather than as a subtag.
        valueLookupBuilder(ConventionalItemTags.CONCRETES).add(ModBlocks.HEMPCRETE_BLOCK.asItem());
        valueLookupBuilder(ConventionalItemTags.CONCRETE_POWDERS)
                .add(ModBlocks.HEMPCRETE_POWDER_BLOCK.asItem());

        // What the other mods of a big pack read, measured in All the Mods 10 (November 2026). Each is
        // only a door: the recipes behind it are theirs.
        //
        // Seeds go into c:seeds, whose readers press oil from any seed, crush it into bio fuel or
        // plant it in an automated farm -- the truest use of a hemp seed, whose kernel is about half fat. Not
        // c:seeds/hemp: that names Immersive Engineering's industrial hemp seed, and a pack asking for
        // it means that crop.
        valueLookupBuilder(ModTags.Conventional.SEEDS)
                .addOptionalTag(ModTags.Items.HEMP_SEEDS);
        // Immersive Engineering's industrial hemp fibre is ours by another name: its hemp fabric,
        // string (three to one; ours stays one to one) and wire coils take either.
        valueLookupBuilder(ModTags.Conventional.FIBER_HEMP).add(ModItems.HEMP_FIBER);
        // Pam's HarvestCraft files plant fibres by crop (cotton, flax, jute, kenaf, sisal, yucca) and
        // spins any two into a string. Hemp is the oldest of them.
        valueLookupBuilder(ModTags.Conventional.HEMP_FIBERS).add(ModItems.HEMP_FIBER);
        valueLookupBuilder(ModTags.Conventional.FIBERS)
                .addOptionalTag(ModTags.Conventional.HEMP_FIBERS);
        // The hemp-seed foods in the kitchens other mods cook from. Pam's already counts soy milk as
        // milk and sunflower seeds as nuts; hemp milk and toasted hemp seeds are the same kind of
        // thing, and hemp flour is a real flour. The bucket comes back from a crafting grid
        // (craftRemainder), as a bucket of milk does. Nothing activated joins these: cannabutter in
        // c:butter or bhang in c:milk would be spent as plain butter and milk, effect and all.
        valueLookupBuilder(ModTags.Conventional.HEMP_FLOUR).add(ModItems.HEMP_FLOUR);
        valueLookupBuilder(ModTags.Conventional.FLOURS)
                .addOptionalTag(ModTags.Conventional.HEMP_FLOUR);
        valueLookupBuilder(ModTags.Conventional.HEMP_FLOURS).add(ModItems.HEMP_FLOUR);
        valueLookupBuilder(ModTags.Conventional.FLOURS_PLURAL)
                .addOptionalTag(ModTags.Conventional.HEMP_FLOURS);
        valueLookupBuilder(ModTags.Conventional.HEMP_MILK).add(ModItems.HEMP_MILK_BUCKET);
        valueLookupBuilder(ModTags.Conventional.MILKS)
                .addOptionalTag(ModTags.Conventional.HEMP_MILK);
        valueLookupBuilder(ModTags.Conventional.HEMP_SEED_NUTS).add(ModItems.TOASTED_HEMP_SEEDS);
        valueLookupBuilder(ModTags.Conventional.NUTS)
                .addOptionalTag(ModTags.Conventional.HEMP_SEED_NUTS);

        // What a Grow Pot takes as feed: every mod's fertiliser in c:fertilizers, and the ones whose mods
        // leave them out of it. One charge whatever is used, so none of them is an upgrade.
        builder(ModTags.Items.FERTILIZERS)
                .addOptionalTag(ModTags.Conventional.FERTILIZERS)
                .addOptional(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("immersiveengineering", "fertilizer")))
                .addOptional(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("farmingforblockheads", "red_fertilizer")))
                .addOptional(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("farmingforblockheads", "green_fertilizer")))
                .addOptional(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("farmingforblockheads", "yellow_fertilizer")));

        // Farmer villagers plant what is in this vanilla tag and reap it ripe with destroyBlock, which takes a
        // tall plant whole; a village with a hemp seed grows a hemp field, as villages grew it for rope and
        // cloth. Every crop that stands on farmland, and only those: a villager plants on farmland without
        // asking whether the plant survives there (Beldía, a sand plant, would pop off and be planted again).
        valueLookupBuilder(ItemTags.VILLAGER_PLANTABLE_SEEDS)
                .addAll(ModCrops.ALL.stream().filter(ModCrops.Crop::farmland).map(ModCrops.Crop::seeds));

        valueLookupBuilder(ItemTags.PLANKS).add(ModBlocks.HEMP_PLANKS.asItem());
        valueLookupBuilder(ItemTags.WOODEN_SLABS).add(ModBlocks.HEMP_PLANKS_SLAB.asItem());
        // The rest of the plank set's wooden tags, as the block side has them. Vanilla makes every one
        // of them fuel; #minecraft:non_flammable_wood below takes the set out again.
        valueLookupBuilder(ItemTags.WOODEN_STAIRS).add(ModBlocks.HEMP_PLANKS_STAIRS.asItem());
        valueLookupBuilder(ItemTags.WOODEN_FENCES).add(ModBlocks.HEMP_PLANKS_FENCE.asItem());
        valueLookupBuilder(ItemTags.FENCE_GATES).add(ModBlocks.HEMP_PLANKS_FENCE_GATE.asItem());
        valueLookupBuilder(ItemTags.WOODEN_DOORS).add(ModBlocks.HEMP_PLANKS_DOOR.asItem());
        valueLookupBuilder(ItemTags.WOODEN_TRAPDOORS).add(ModBlocks.HEMP_PLANKS_TRAPDOOR.asItem());
        valueLookupBuilder(ItemTags.WOODEN_BUTTONS).add(ModBlocks.HEMP_PLANKS_BUTTON.asItem());
        valueLookupBuilder(ItemTags.WOODEN_PRESSURE_PLATES).add(ModBlocks.HEMP_PLANKS_PRESSURE_PLATE.asItem());
        valueLookupBuilder(ItemTags.WALLS).add(ModBlocks.HEMP_BRICKS_WALL.asItem());

        valueLookupBuilder(ItemTags.SIGNS).add(ModItems.HEMP_PLANKS_SIGN);
        valueLookupBuilder(ItemTags.HANGING_SIGNS).add(ModItems.HEMP_PLANKS_HANGING_SIGN);

        // Hemp lumber is intentionally fire-immune (like Crimson/Warped nether wood): this is
        // the item-side "can't be used as furnace fuel" half; the block-side "fire won't spread
        // to it" half is simply never registering these blocks in FlammableBlockRegistry.
        valueLookupBuilder(ItemTags.NON_FLAMMABLE_WOOD)
                .add(ModBlocks.HEMP_PLANKS.asItem())
                .add(ModBlocks.HEMP_PLANKS_STAIRS.asItem())
                .add(ModBlocks.HEMP_PLANKS_SLAB.asItem())
                .add(ModBlocks.HEMP_PLANKS_FENCE.asItem())
                .add(ModBlocks.HEMP_PLANKS_FENCE_GATE.asItem())
                .add(ModBlocks.HEMP_PLANKS_DOOR.asItem())
                .add(ModBlocks.HEMP_PLANKS_TRAPDOOR.asItem())
                .add(ModBlocks.HEMP_PLANKS_BUTTON.asItem())
                .add(ModBlocks.HEMP_PLANKS_PRESSURE_PLATE.asItem())
                .add(ModItems.HEMP_PLANKS_SIGN)
                .add(ModItems.HEMP_PLANKS_HANGING_SIGN)
                // The shelf needs it: #minecraft:wooden_shelves is 300-tick fuel, and this tag is
                // how vanilla's crimson and warped shelves opt out. The parquet is in no fuel tag,
                // and joins so the rule stays "the whole family", not a list to keep checking.
                .add(ModBlocks.HEMP_PLANKS_SHELF.asItem())
                .add(ModBlocks.HEMP_PARQUET.asItem())
                .add(ModBlocks.HEMP_PARQUET_STAIRS.asItem())
                .add(ModBlocks.HEMP_PARQUET_SLAB.asItem());

        valueLookupBuilder(BlockItemTags.STAIRS.item()).add(ModBlocks.HEMP_PARQUET_STAIRS.asItem()).add(ModBlocks.HEMP_BRICKS_STAIRS.asItem());
        valueLookupBuilder(BlockItemTags.SLABS.item()).add(ModBlocks.HEMP_PARQUET_SLAB.asItem()).add(ModBlocks.HEMP_BRICKS_SLAB.asItem());
        valueLookupBuilder(ItemTags.WOODEN_SHELVES).add(ModBlocks.HEMP_PLANKS_SHELF.asItem());
        valueLookupBuilder(ItemTags.BEDS).add(ModBlocks.HEMP_BED.asItem());
        // Not decoration: a happy ghast's ropes are drawn only for a harness in this tag.
        valueLookupBuilder(ItemTags.HARNESSES).add(ModItems.HEMP_HARNESS);

        // Every empty device accepts Unbreaking/Mending (and enchants at the table). Packed variants
        // inherit any enchantment through the component copy, so they don't need listing here.
        // Built from devices() so a device added later cannot be left out, as the vaporizer was;
        // the coloured bongs are not in devices(), which keeps one canonical item per device.
        var durabilityEnchantable = valueLookupBuilder(ItemTags.DURABILITY_ENCHANTABLE);
        ModItems.devices().values().forEach(durabilityEnchantable::add);
        ModItems.COLORED_BONGS.forEach(durabilityEnchantable::add);

        // Puts our discs on exactly the same footing as vanilla's twelve common discs: the
        // creeper loot table rolls this tag (expand:true, one entry each) when a skeleton lands
        // the kill, so joining the tag *is* the drop — no loot-table surgery needed. Each disc
        // added here is one more equal-weight entry, so it also dilutes the others slightly.
        var creeperDiscs = valueLookupBuilder(ItemTags.CREEPER_DROP_MUSIC_DISCS);
        // Cross-mod convention tag, so anything that reasons about discs (jukebox blocks, storage
        // filters, JEI-style lookups) picks ours up too.
        var conventionDiscs = valueLookupBuilder(ConventionalItemTags.MUSIC_DISCS);
        for (Item disc : ModItems.MUSIC_DISCS) {
            creeperDiscs.add(disc);
            conventionDiscs.add(disc);
        }

        // The item half of the vibration damping granted in ModBlockTagProvider — vanilla keeps
        // #minecraft:dampens_vibrations as both a block and an item tag, so hemp wool joins both.
        valueLookupBuilder(ItemTags.DAMPENS_VIBRATIONS)
                .add(ModBlocks.HEMP_WOOL.asItem());

        // The carpet's damping and its 67-tick fuel time both ride on this tag rather than being
        // granted separately — see ModBlockTagProvider for why #wool_carpets is safe to join.
        valueLookupBuilder(ItemTags.WOOL_CARPETS)
                .add(ModBlocks.HEMP_CARPET.asItem());

        // A sulfur cube that swallows a hemp bale becomes a footbag (data/hempdustry/
        // sulfur_cube_archetype/footbag.json). The archetype only says how a cube moves; whether a
        // cube takes the block at all is #minecraft:sulfur_cube_swallowable, so the tag joins it.
        valueLookupBuilder(ModTags.Items.FOOTBAG)
                .add(ModBlocks.HEMP_BALE.asItem());
        valueLookupBuilder(ItemTags.SULFUR_CUBE_SWALLOWABLE)
                .addTag(ModTags.Items.FOOTBAG);
        }

    /** Another mod's item, named for an optional tag entry. */
    private static ResourceKey<Item> item(String namespace, String path) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }
    }

