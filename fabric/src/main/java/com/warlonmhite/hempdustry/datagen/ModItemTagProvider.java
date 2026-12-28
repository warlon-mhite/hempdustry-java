package com.warlonmhite.hempdustry.datagen;

import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.concurrent.CompletableFuture;

public class ModItemTagProvider extends FabricTagProvider.ItemTagProvider {
    public ModItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        getOrCreateTagBuilder(ModTags.Items.HEMP_SEEDS)
                .add(ModCrops.ALL.stream().map(ModCrops.Crop::seeds).toArray(Item[]::new));

        // Grown only where the world puts them, never in another mod's pot machine: White Widow (its light leak
        // and timer are the strain) and Maui Wowie (the sea is its home).
        getOrCreateTagBuilder(ModTags.Items.FIELD_ONLY_SEEDS)
                .add(ModItems.WHITE_WIDOW_SEEDS)
                .add(ModItems.MAUI_WOWIE_SEEDS);

        // Striders eat warped fungus, and only that; Warped Kush grows beside it. Joining the tag is
        // the whole feature -- breeding, and #minecraft:strider_tempt_items includes it, so a strider
        // follows the seeds too. Seeds rather than buds, the way chickens take seed: breeding
        // should never burn a smokeable.
        getOrCreateTagBuilder(ItemTags.STRIDER_FOOD)
                .add(ModItems.WARPED_KUSH_SEEDS);

        // Piglins covet it. PiglinAi reads this tag to stare at a player holding one, run to one
        // on the ground, admire it and pocket it (they drop it on death). They never barter for it --
        // bartering is hardcoded to the gold ingot. The lore is placement, not text: a bastion's
        // treasure keeps the buds beside the gold, as a 2,700-year-old grave kept flower beside a
        // warrior's bow, and piglins barter the seed.
        getOrCreateTagBuilder(ItemTags.PIGLIN_LOVED)
                .add(ModItems.WARPED_KUSH_BUDS);

        // Hoglins eat crimson fungus, and only that; Crimson Weed hangs over it. Joining the tag is
        // breeding, and nothing more -- a hoglin follows no food. Seeds rather than buds, as for the
        // striders: breeding should never burn a smokeable. A Crimson Weed farm is a hoglin ranch,
        // and the hoglins bring the piglins that hunt them.
        getOrCreateTagBuilder(ItemTags.HOGLIN_FOOD)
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
        getOrCreateTagBuilder(ModTags.Items.MILK_BUCKETS)
                .add(Items.MILK_BUCKET)
                .add(ModItems.HEMP_MILK_BUCKET)
                .addOptionalTag(ConventionalItemTags.MILK_BUCKETS);

        // The outbound half, and the same reasoning as #c:strings below: nothing in vanilla reads
        // #c:buckets/milk, and the entire value is other mods' recipes taking hemp milk for free.
        getOrCreateTagBuilder(ConventionalItemTags.MILK_BUCKETS)
                .add(ModItems.HEMP_MILK_BUCKET);

        // The dosed foods, as one group. Space Cake is absent on purpose: a slice is eaten by using
        // the *block*, which never fires minecraft:consume_item — see ModTags.Items.EDIBLES.
        getOrCreateTagBuilder(ModTags.Items.EDIBLES)
                .add(ModItems.CANNABUTTER_TOAST)
                .add(ModItems.SPACE_COOKIE)
                .add(ModItems.SPACE_BROWNIE)
                .add(ModItems.BHANG_BUCKET)
                .add(ModItems.DAWAMESK);

        // The undosed foods, as one group — the counterpart of EDIBLES above, and disjoint from it.
        getOrCreateTagBuilder(ModTags.Items.HEMP_SEED_FOODS)
                .add(ModItems.TOASTED_HEMP_SEEDS)
                .add(ModItems.HEMP_FLAPJACK)
                .add(ModItems.SIEMIENIOTKA);

        // Strain-agnostic: any hemp seed variant (future Lemon Haze included) feeds/tames parrots,
        // same as vanilla's wheat/melon/pumpkin/beetroot seeds.
        getOrCreateTagBuilder(ItemTags.PARROT_FOOD)
                .addTag(ModTags.Items.HEMP_SEEDS);

        // Vanilla's chicken food is literally *every seed in the game* — wheat, melon, pumpkin,
        // beetroot, torchflower and pitcher pod — so hemp seeds being absent read as an oversight
        // rather than a decision, especially with parrots already fed above. Hemp seed is also the
        // classic European bird feed: chènevis is what's in a caged-bird mix, and it is standard
        // coarse-fishing bait for the same reason birds and fish both go for it.
        getOrCreateTagBuilder(ItemTags.CHICKEN_FOOD)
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
        getOrCreateTagBuilder(ItemTags.GOAT_FOOD)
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
        getOrCreateTagBuilder(ConventionalItemTags.STRINGS)
                .add(ModItems.HEMP_FIBER);

        // Only the two garments: the beanie and the flip-flops have models of their own, and vanilla's
        // trim textures are painted for the armour shape, so a trim on either would never be drawn.
        getOrCreateTagBuilder(ItemTags.TRIMMABLE_ARMOR)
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
        getOrCreateTagBuilder(ItemTags.CHEST_ARMOR).add(ModItems.HEMP_SHIRT);
        getOrCreateTagBuilder(ItemTags.LEG_ARMOR).add(ModItems.HEMP_HAREM_PANTS);

        // The beanie and the flip-flops stay out of #head_armor and #foot_armor, because vanilla
        // builds #trimmable_armor from those two tags as well, and a tag cannot take an entry back
        // out of another: joining them would put both on the smithing table again, with a trim that
        // is never drawn. So they join, one by one, the four enchantable tags that read the base
        // tags; enchantable/armor and /vanishing are built on these, and follow by themselves.
        getOrCreateTagBuilder(ItemTags.HEAD_ARMOR_ENCHANTABLE).add(ModItems.HEMP_BEANIE);
        getOrCreateTagBuilder(ItemTags.FOOT_ARMOR_ENCHANTABLE).add(ModItems.FLIP_FLOPS);
        getOrCreateTagBuilder(ItemTags.DURABILITY_ENCHANTABLE).add(ModItems.HEMP_BEANIE).add(ModItems.FLIP_FLOPS);
        getOrCreateTagBuilder(ItemTags.EQUIPPABLE_ENCHANTABLE).add(ModItems.HEMP_BEANIE).add(ModItems.FLIP_FLOPS);

        // The beanie is the warm piece: knitted, a winter hat. Hemp cloth itself is no warmer than
        // cotton, so the shirt, the pants and above all the flip-flops stay out. One piece in this tag
        // is full immunity (LivingEntity#canFreeze returns false on the first one it finds), and
        // armour points never help in powder snow: freeze damage is in #minecraft:bypasses_armor.
        // Walking on powder snow is a different check, leather boots by name, so flip-flops sink.
        getOrCreateTagBuilder(ItemTags.FREEZE_IMMUNE_WEARABLES).add(ModItems.HEMP_BEANIE);

        // The two garments take dye, through vanilla's own armour-dye recipe, which reads this tag.
        // The beanie keeps its stripes and the flip-flops their soles: a single tint over them would
        // flatten the one and muddy the other. The cauldron wash is registered item by item, as
        // vanilla registers leather's (ModCauldronBehaviors).
        getOrCreateTagBuilder(ItemTags.DYEABLE)
                .add(ModItems.HEMP_SHIRT)
                .add(ModItems.HEMP_HAREM_PANTS);

        // Canvas is leather-tier by the mod's own standing rule — it substitutes wherever vanilla
        // uses leather, and the cloth chain's balance anchors are set at leather parity — so the
        // convention tag is that rule extended to the mods that asked for it. Nothing in vanilla
        // reads #c:leathers; the whole effect is cross-mod.
        getOrCreateTagBuilder(ConventionalItemTags.LEATHERS).add(ModItems.HEMP_CANVAS);

        getOrCreateTagBuilder(ConventionalItemTags.ARMORS)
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
        getOrCreateTagBuilder(ConventionalItemTags.SOUP_FOODS).add(ModItems.SIEMIENIOTKA);
        getOrCreateTagBuilder(ConventionalItemTags.COOKIE_FOODS).add(ModItems.SPACE_COOKIE);
        getOrCreateTagBuilder(ConventionalItemTags.EDIBLE_WHEN_PLACED_FOODS).add(ModBlocks.SPACE_CAKE.asItem());

        // Everything with no subtag that fits. The dosed half is in here on purpose: a Space Brownie
        // is food, and a pack's food-handling machinery should treat it as such — which does mean an
        // auto-feeder could pick one. That is the honest answer and a funny one.
        //
        // hemp_milk_bucket is deliberately absent: it is not food, exactly as a cow's milk bucket is
        // not food and is likewise not in this tag. See food.md.
        getOrCreateTagBuilder(ConventionalItemTags.FOODS)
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
        var flower = getOrCreateTagBuilder(ModTags.Items.SIFTABLE_FLOWER);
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
        var buds = getOrCreateTagBuilder(ModTags.Items.BUDS);
        for (ResourceKey<Strain> key : ModStrains.BUILT_IN) {
            Strain strain = strains.getOrThrow(key).value();
            if (strain.wildFlower().isPresent()) {
                buds.add(strain.buds());
            }
        }
        getOrCreateTagBuilder(ModTags.Items.STASH_JAR_STORABLE)
                .addTag(ModTags.Items.BUDS)
                .add(ModItems.SCHWAG);
        // The carried bags that let the smell of buds out (StashSmell); everything else that holds items holds it in.
        // Vanilla's bundle, and the backpack mods that keep their contents on the stack or behind the loader's item API, each optional: Sophisticated Backpacks by id, Traveler's Backpack and Nemo's
        // Backpacks by the tags that list every backpack of theirs, yyz's Backpack by id.
        getOrCreateTagBuilder(ModTags.Items.LEAKS_THE_SMELL)
                .add(Items.BUNDLE)
                .addOptional(item("sophisticatedbackpacks", "backpack"))
                .addOptional(item("sophisticatedbackpacks", "copper_backpack"))
                .addOptional(item("sophisticatedbackpacks", "iron_backpack"))
                .addOptional(item("sophisticatedbackpacks", "gold_backpack"))
                .addOptional(item("sophisticatedbackpacks", "diamond_backpack"))
                .addOptional(item("sophisticatedbackpacks", "netherite_backpack"))
                .addOptionalTag(ResourceLocation.fromNamespaceAndPath("travelersbackpack", "custom_travelers_backpack"))
                .addOptionalTag(ResourceLocation.fromNamespaceAndPath("nemos_backpacks", "backpacks/all"))
                .addOptional(item("yyzsbackpack", "iron_backpack"))
                .addOptional(item("yyzsbackpack", "gold_backpack"))
                .addOptional(item("yyzsbackpack", "diamond_backpack"))
                .addOptional(item("yyzsbackpack", "netherite_backpack"));
        // Serene Seasons names a seed's seasons in its tooltip from these: the same rule as the crops' block tags.
        for (TagKey<Item> season : ModTags.SereneSeasons.GROWING_SEASON_SEEDS) {
            var growing = getOrCreateTagBuilder(season);
            ModCrops.ALL.stream().filter(crop -> !crop.seasons().yearRound()).forEach(crop -> growing.addOptional(BuiltInRegistries.ITEM.getKey(crop.seeds())));
        }
        var yearRound = getOrCreateTagBuilder(ModTags.SereneSeasons.YEAR_ROUND_SEEDS);
        ModCrops.ALL.stream().filter(crop -> crop.seasons().yearRound()).forEach(crop -> yearRound.addOptional(BuiltInRegistries.ITEM.getKey(crop.seeds())));
        getOrCreateTagBuilder(ModTags.Conventional.QUICKLIME_DUSTS).add(ModItems.QUICKLIME);
        // TerraFirmaCraft's lime is in no common tag.
        getOrCreateTagBuilder(ModTags.Items.LIME_SOURCES)
                .add(ModItems.QUICKLIME)
                .addOptionalTag(ModTags.Conventional.QUICKLIME_DUSTS.location())
                .addOptional(ResourceLocation.fromNamespaceAndPath("tfc", "powder/lime"));
        getOrCreateTagBuilder(ModTags.Items.SIFTABLE_RESINOUS)
                .add(ModItems.BELDIA_BUDS);
        getOrCreateTagBuilder(ModTags.Items.SIFTABLE_TRIM)
                .add(ModItems.HEMP_LEAF);
        // The re-sift. Only kief is in here: bubble hash and filtered kief are each already the
        // clean end of their own road, and a further pass on either would be a pure loss for no
        // mechanical gain. No route through this block may be a trap.
        getOrCreateTagBuilder(ModTags.Items.SIFTABLE_KIEF)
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
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_CROPS)
                .add(ModCrops.ALL.stream().flatMap(crop -> crop.buds().stream()).toArray(Item[]::new))
                .add(ModItems.HEMP_LEAF);
        getOrCreateTagBuilder(ConventionalItemTags.CROPS)
                .addOptionalTag(ModTags.Conventional.HEMP_CROPS);

        getOrCreateTagBuilder(ModTags.Conventional.HEMP_BRICKS).add(ModItems.HEMP_BRICK);
        getOrCreateTagBuilder(ConventionalItemTags.BRICKS)
                .addOptionalTag(ModTags.Conventional.HEMP_BRICKS);

        // The bale is the crop's 9:1 storage block, which is exactly where vanilla files the hay
        // block (c:storage_blocks/wheat).
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_STORAGE_BLOCKS).add(ModBlocks.HEMP_BALE.asItem());
        getOrCreateTagBuilder(ConventionalItemTags.STORAGE_BLOCKS)
                .addOptionalTag(ModTags.Conventional.HEMP_STORAGE_BLOCKS);

        // Hempcrete as concrete is a judgement, not an identity: the real material is hemp hurd in a
        // lime binder, a bio-composite, where Minecraft's concrete stands in for the Portland kind.
        // It joins anyway because these tags describe what a block *is for* in a modded world --
        // a set building block whose powder cures on contact with water, which is precisely what
        // hempcrete does and precisely what a mod reading #c:concretes wants to find. Both are flat
        // item lists in the convention set, so these go in directly rather than as a subtag.
        getOrCreateTagBuilder(ConventionalItemTags.CONCRETES).add(ModBlocks.HEMPCRETE_BLOCK.asItem());
        getOrCreateTagBuilder(ConventionalItemTags.CONCRETE_POWDERS)
                .add(ModBlocks.HEMPCRETE_POWDER_BLOCK.asItem());

        // What the other mods of a big pack read, measured in All the Mods 10 (November 2026). Each is
        // only a door: the recipes behind it are theirs.
        //
        // Seeds go into c:seeds, whose readers press oil from any seed, crush it into bio fuel or
        // plant it in an automated farm -- the truest use of a hemp seed, whose kernel is about half fat. Not
        // c:seeds/hemp: that names Immersive Engineering's industrial hemp seed, and a pack asking for
        // it means that crop.
        getOrCreateTagBuilder(ModTags.Conventional.SEEDS)
                .addOptionalTag(ModTags.Items.HEMP_SEEDS);
        // Immersive Engineering's industrial hemp fibre is ours by another name: its hemp fabric,
        // string (three to one; ours stays one to one) and wire coils take either.
        getOrCreateTagBuilder(ModTags.Conventional.FIBER_HEMP).add(ModItems.HEMP_FIBER);
        // Pam's HarvestCraft files plant fibres by crop (cotton, flax, jute, kenaf, sisal, yucca) and
        // spins any two into a string. Hemp is the oldest of them.
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_FIBERS).add(ModItems.HEMP_FIBER);
        getOrCreateTagBuilder(ModTags.Conventional.FIBERS)
                .addOptionalTag(ModTags.Conventional.HEMP_FIBERS);
        // The hemp-seed foods in the kitchens other mods cook from. Pam's already counts soy milk as
        // milk and sunflower seeds as nuts; hemp milk and toasted hemp seeds are the same kind of
        // thing, and hemp flour is a real flour. The bucket comes back from a crafting grid
        // (craftRemainder), as a bucket of milk does. Nothing activated joins these: cannabutter in
        // c:butter or bhang in c:milk would be spent as plain butter and milk, effect and all.
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_FLOUR).add(ModItems.HEMP_FLOUR);
        getOrCreateTagBuilder(ModTags.Conventional.FLOURS)
                .addOptionalTag(ModTags.Conventional.HEMP_FLOUR);
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_FLOURS).add(ModItems.HEMP_FLOUR);
        getOrCreateTagBuilder(ModTags.Conventional.FLOURS_PLURAL)
                .addOptionalTag(ModTags.Conventional.HEMP_FLOURS);
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_MILK).add(ModItems.HEMP_MILK_BUCKET);
        getOrCreateTagBuilder(ModTags.Conventional.MILKS)
                .addOptionalTag(ModTags.Conventional.HEMP_MILK);
        getOrCreateTagBuilder(ModTags.Conventional.HEMP_SEED_NUTS).add(ModItems.TOASTED_HEMP_SEEDS);
        getOrCreateTagBuilder(ModTags.Conventional.NUTS)
                .addOptionalTag(ModTags.Conventional.HEMP_SEED_NUTS);

        // What a Grow Pot takes as feed: every mod's fertiliser in c:fertilizers, and the ones whose mods
        // leave them out of it. One charge whatever is used, so none of them is an upgrade.
        getOrCreateTagBuilder(ModTags.Items.FERTILIZERS)
                .addOptionalTag(ModTags.Conventional.FERTILIZERS)
                .addOptional(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "fertilizer"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("farmingforblockheads", "red_fertilizer"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("farmingforblockheads", "green_fertilizer"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("farmingforblockheads", "yellow_fertilizer"));

        // Farmer villagers plant what is in this vanilla tag and reap it ripe with destroyBlock, which takes a
        // tall plant whole; a village with a hemp seed grows a hemp field, as villages grew it for rope and
        // cloth. Every crop that stands on farmland, and only those: a villager plants on farmland without
        // asking whether the plant survives there (Beldía, a sand plant, would pop off and be planted again).
        getOrCreateTagBuilder(ItemTags.VILLAGER_PLANTABLE_SEEDS)
                .add(ModCrops.ALL.stream().filter(ModCrops.Crop::farmland).map(ModCrops.Crop::seeds)
                        .toArray(Item[]::new));

        // The stalk is hemp straw, and shiv bound with clay or lime is a real daub: Supplementaries' daub
        // takes it beside wheat and flax.
        getOrCreateTagBuilder(ModTags.OtherMods.SUPPLEMENTARIES_STRAW).add(ModItems.HEMP_STEM);
        // Retted stalks into Create's pulp, as hurds go into paperboard. The retted one, not the raw: Create's
        // mixer prefers the recipe with more ingredients, so raw stems there would turn a basin loaded for
        // hempcrete (two stems, limestone, water) into pulp the moment it held four.
        getOrCreateTagBuilder(ModTags.OtherMods.CREATE_PULPIFIABLE).add(ModItems.RETTED_HEMP_STEM);
        // Forbidden Arcanus' magical farmland doubles a ripe crop's drops; it keeps vanilla's seeds out of it,
        // and ours too, since seeds are what the breeding game is scarce in. The buds still double, as wheat does.
        getOrCreateTagBuilder(ModTags.OtherMods.MAGICAL_FARMLAND_BLACKLISTED)
                .addOptionalTag(ModTags.Items.HEMP_SEEDS);
        // Bibliocraft's cookie jar shows what it holds, as Supplementaries' jar already does.
        getOrCreateTagBuilder(ModTags.OtherMods.COOKIE_JAR_COOKIES).add(ModItems.SPACE_COOKIE);
        // Functional Storage's compacting drawers turn nine pieces into the block they pack into, and back, by item
        // alone: one CBD Epic hashish bar came out as nine THC Dank hashish. Every block packed from stamped matter
        // stays out of its drawers; the loose pieces still go in, and a drawer set up from them makes the block
        // through our own recipe, which stamps it.
        getOrCreateTagBuilder(ModTags.OtherMods.DRAWER_STORAGE_DENYLIST)
                .addOptional(BuiltInRegistries.ITEM.getKey(ModBlocks.HASHISH_BAR.asItem()))
                .addOptional(BuiltInRegistries.ITEM.getKey(ModBlocks.FILTERED_HASHISH_BAR.asItem()))
                .addOptional(BuiltInRegistries.ITEM.getKey(ModBlocks.HEMP_LEAVES.asItem()))
                .addOptional(BuiltInRegistries.ITEM.getKey(ModBlocks.CHARAS_BALL.asItem()));
        // Hemp seed (chènevis) has been bird food for as long as canaries and finches were kept: the seed-eating
        // birds of other mods eat it, come to it, and Alex's Mobs' crows take it to be tamed and bred, as they
        // take pumpkin seeds.
        for (TagKey<Item> birdFood : ModTags.OtherMods.BIRD_FOODS) {
            getOrCreateTagBuilder(birdFood).addOptionalTag(ModTags.Items.HEMP_SEEDS);
        }
        // Toasted hemp seed is the coarse angler's bait the fisher's chest already holds: on Starcatcher's hook too.
        getOrCreateTagBuilder(ModTags.OtherMods.STARCATCHER_BAITS).add(ModItems.TOASTED_HEMP_SEEDS);
        // The strains that grow only where the world puts them stay out of Industrial Foregoing's simulated bed, as
        // they stay out of every pot: it harvests a seed over and over with no plant at all.
        getOrCreateTagBuilder(ModTags.OtherMods.HYDROPONIC_SIMULATION_BLACKLIST)
                .addOptionalTag(ModTags.Items.FIELD_ONLY_SEEDS);

        getOrCreateTagBuilder(ItemTags.PLANKS).add(ModBlocks.HEMP_PLANKS.asItem());
        getOrCreateTagBuilder(ItemTags.WOODEN_SLABS).add(ModBlocks.HEMP_PLANKS_SLAB.asItem());
        // The rest of the plank set's wooden tags, as the block side has them. Vanilla makes every one
        // of them fuel; #minecraft:non_flammable_wood below takes the set out again.
        getOrCreateTagBuilder(ItemTags.WOODEN_STAIRS).add(ModBlocks.HEMP_PLANKS_STAIRS.asItem());
        getOrCreateTagBuilder(ItemTags.WOODEN_FENCES).add(ModBlocks.HEMP_PLANKS_FENCE.asItem());
        getOrCreateTagBuilder(ItemTags.FENCE_GATES).add(ModBlocks.HEMP_PLANKS_FENCE_GATE.asItem());
        getOrCreateTagBuilder(ItemTags.WOODEN_DOORS).add(ModBlocks.HEMP_PLANKS_DOOR.asItem());
        getOrCreateTagBuilder(ItemTags.WOODEN_TRAPDOORS).add(ModBlocks.HEMP_PLANKS_TRAPDOOR.asItem());
        getOrCreateTagBuilder(ItemTags.WOODEN_BUTTONS).add(ModBlocks.HEMP_PLANKS_BUTTON.asItem());
        getOrCreateTagBuilder(ItemTags.WOODEN_PRESSURE_PLATES).add(ModBlocks.HEMP_PLANKS_PRESSURE_PLATE.asItem());
        getOrCreateTagBuilder(ItemTags.WALLS).add(ModBlocks.HEMP_BRICKS_WALL.asItem());

        getOrCreateTagBuilder(ItemTags.SIGNS).add(ModItems.HEMP_PLANKS_SIGN);
        getOrCreateTagBuilder(ItemTags.HANGING_SIGNS).add(ModItems.HEMP_PLANKS_HANGING_SIGN);

        // Hemp lumber is intentionally fire-immune (like Crimson/Warped nether wood): this is
        // the item-side "can't be used as furnace fuel" half; the block-side "fire won't spread
        // to it" half is simply never registering these blocks in FlammableBlockRegistry.
        getOrCreateTagBuilder(ItemTags.NON_FLAMMABLE_WOOD)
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
                // The parquet is in no fuel tag, and joins so the rule stays "the whole family",
                // not a list to keep checking.
                .add(ModBlocks.HEMP_PARQUET.asItem())
                .add(ModBlocks.HEMP_PARQUET_STAIRS.asItem())
                .add(ModBlocks.HEMP_PARQUET_SLAB.asItem());

        getOrCreateTagBuilder(ItemTags.STAIRS).add(ModBlocks.HEMP_PARQUET_STAIRS.asItem()).add(ModBlocks.HEMP_BRICKS_STAIRS.asItem());
        getOrCreateTagBuilder(ItemTags.SLABS).add(ModBlocks.HEMP_PARQUET_SLAB.asItem()).add(ModBlocks.HEMP_BRICKS_SLAB.asItem());
        getOrCreateTagBuilder(ItemTags.BEDS).add(ModBlocks.HEMP_BED.asItem());

        // Every empty device accepts Unbreaking/Mending (and enchants at the table). Packed variants
        // inherit any enchantment through the component copy, so they don't need listing here.
        // Built from devices() so a device added later cannot be left out, as the vaporizer was;
        // the coloured bongs are not in devices(), which keeps one canonical item per device.
        var durabilityEnchantable = getOrCreateTagBuilder(ItemTags.DURABILITY_ENCHANTABLE);
        ModItems.devices().values().forEach(durabilityEnchantable::add);
        ModItems.COLORED_BONGS.forEach(durabilityEnchantable::add);

        // Puts our discs on exactly the same footing as vanilla's twelve common discs: the
        // creeper loot table rolls this tag (expand:true, one entry each) when a skeleton lands
        // the kill, so joining the tag *is* the drop — no loot-table surgery needed. Each disc
        // added here is one more equal-weight entry, so it also dilutes the others slightly.
        var creeperDiscs = getOrCreateTagBuilder(ItemTags.CREEPER_DROP_MUSIC_DISCS);
        // Cross-mod convention tag, so anything that reasons about discs (jukebox blocks, storage
        // filters, JEI-style lookups) picks ours up too.
        var conventionDiscs = getOrCreateTagBuilder(ConventionalItemTags.MUSIC_DISCS);
        for (Item disc : ModItems.MUSIC_DISCS) {
            creeperDiscs.add(disc);
            conventionDiscs.add(disc);
        }

        // The item half of the vibration damping granted in ModBlockTagProvider — vanilla keeps
        // #minecraft:dampens_vibrations as both a block and an item tag, so hemp wool joins both.
        getOrCreateTagBuilder(ItemTags.DAMPENS_VIBRATIONS)
                .add(ModBlocks.HEMP_WOOL.asItem());

        // The carpet's damping and its 67-tick fuel time both ride on this tag rather than being
        // granted separately — see ModBlockTagProvider for why #wool_carpets is safe to join.
        getOrCreateTagBuilder(ItemTags.WOOL_CARPETS)
                .add(ModBlocks.HEMP_CARPET.asItem());
        }

    /** Another mod's item, named for an optional tag entry. */
    private static ResourceLocation item(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
    

    /** An entry's key, which is what a tag entry written as optional is named by. */
    private static <T> ResourceKey<T> keyOf(Registry<T> registry, T value) {
        return ResourceKey.create(registry.key(), registry.getKey(value));
    }
}
