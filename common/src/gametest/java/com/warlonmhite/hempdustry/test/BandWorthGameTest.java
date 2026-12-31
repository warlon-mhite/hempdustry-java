package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import net.minecraft.resources.ResourceLocation;
import com.warlonmhite.hempdustry.strain.internal.Dosing;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.recipe.DecarboxylatingRecipe;
import com.warlonmhite.hempdustry.recipe.ModRecipes;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.List;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;

/**
 * What a potency band is worth beyond the oven: in a bowl the level rounds down and the exact THC buys
 * time (THC-labelled effects only, at most twice); the strain's base is the one count the oven and the
 * bowl share; a moon rock counts its bud's band once; a bowl's CBD sets how long a CBD-labelled effect
 * lasts. Mid is 2.1 exactly throughout.
 */
public final class BandWorthGameTest {

    /** A device duration every stretch in this file divides evenly. */
    private static final int TICKS = 800;

    /**
     * THC-labelled effects last the device's duration × (1 + (D − b) ÷ 2), at most × 2; strain- and
     * smoke-labelled ones keep the bud count rule, so a band never lengthens Beldía's Invisibility.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aBandBuysTimeNotLevel(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Holder<Strain> kush = strain(world, ModStrains.INDICA);
        Holder<Strain> beldia = strain(world, ModStrains.BELDIA);

        // Mid is 2.1 exactly: one bud and a pipe of two last the device's time, a bong of three half again.
        expect(context, kush, 1, PotencyBand.MID, MobEffects.HUNGER, 800);
        expect(context, kush, 2, PotencyBand.MID, MobEffects.HUNGER, 800);
        expect(context, kush, 3, PotencyBand.MID, MobEffects.HUNGER, 1200);
        // High buys an eighth, a quarter, seven eighths; low takes an eighth from one bud.
        expect(context, kush, 1, PotencyBand.HIGH, MobEffects.HUNGER, 900);
        expect(context, kush, 2, PotencyBand.HIGH, MobEffects.HUNGER, 1000);
        expect(context, kush, 3, PotencyBand.HIGH, MobEffects.HUNGER, 1500);
        expect(context, kush, 1, PotencyBand.LOW, MobEffects.HUNGER, 700);
        expect(context, kush, 2, PotencyBand.LOW, MobEffects.HUNGER, 1000);
        // Extra-high pipe of two: dose 3, level III and a half again; a bong of three stops at twice.
        expect(context, kush, 2, PotencyBand.EXTRA_HIGH, MobEffects.HUNGER, 1200);
        expect(context, kush, 3, PotencyBand.EXTRA_HIGH, MobEffects.HUNGER, 1600);
        Line.equal(context, find(load(kush, 2, PotencyBand.EXTRA_HIGH), MobEffects.HUNGER).getAmplifier(), 2,
                "an extra-high pipe of two's Hunger level, which the band moves");
        // The buff is held at II whatever the band: the band bought time, never a level past the cap.
        Line.equal(context, find(load(kush, 3, PotencyBand.EXTRA_HIGH), MobEffects.DAMAGE_RESISTANCE).getAmplifier(), 1,
                "an extra-high bong of three's Resistance level");

        // A balanced bong of three has less THC in it: its THC effects stretch a quarter, not a half...
        expect(context, beldia, 3, PotencyBand.MID, MobEffects.HUNGER, 1000);
        // ...while its strain effect keeps the bud count rule, band or none.
        expect(context, beldia, 3, PotencyBand.MID, MobEffects.INVISIBILITY, 1200);
        expect(context, beldia, 3, PotencyBand.EXTRA_HIGH, MobEffects.INVISIBILITY, 1200);
        expect(context, beldia, 1, PotencyBand.LOW, MobEffects.INVISIBILITY, 800);

        // Balanced rosin weighs 1½ where THC rosin weighs 3, with no press rule of its own: one piece
        // is three units of a strainless concentrate at half the THC, level I, and the half buys time.
        Holder<Strain> rosin = strain(world, ModStrains.ROSIN);
        SmokeContents balancedRosin = Dosing.load(rosin, rosin.value().dosePerItem(), Chemotype.BALANCED);
        context.assertTrue(Math.abs(Dosing.thcUnits(balancedRosin.entries().get(0)) - 1.5) < 1e-9,
                "a piece of balanced rosin's THC: " + Dosing.thcUnits(balancedRosin.entries().get(0)));
        Line.equal(context, Dosing.thcDose(balancedRosin), 1, "a piece of balanced rosin's THC dose");
        context.succeed();
    }

    /**
     * The strain's {@code potency.base} is the one count the oven and the bowl share: every bud recipe
     * the mod ships takes it, and a recipe that writes its own count moves the oven alone.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theStrainsBaseIsTheOvensCount(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        HolderLookup.Provider registries = DataRegistries.of(world);
        int buds = 0;
        for (DecarboxylatingRecipe recipe : world.getRecipeManager().getAllRecipesFor(ModRecipes.DECARBOXYLATING_TYPE)) {
            for (net.minecraft.world.item.Item item : java.util.Arrays.stream(recipe.ingredient().getItems()).map(ItemStack::getItem).distinct().collect(Collectors.toList())) {
                boolean bud = Strain.fromBuds(registries, item)
                        .filter(strain -> strain.value().wildFlower().isPresent()).isPresent();
                if (bud) {
                    buds++;
                    context.assertTrue(recipe.countFromStrain(), recipe.getId()
                            + " writes its own count for a plant's bud, so the oven and the bowl can part");
                }
            }
        }
        context.assertTrue(buds >= 7, "saw only " + buds + " bud recipes");

        // A count of its own moves the oven alone; taking the strain's ignores what the result says.
        ItemStack kush = new ItemStack(ModItems.INDICA_BUDS);
        ItemStack nine = new ItemStack(ModItems.DECARBOXYLATED_HEMP, 9);
        Line.equal(context, new DecarboxylatingRecipe(new net.minecraft.resources.ResourceLocation("hempdustry", "test"), Ingredient.of(ModItems.INDICA_BUDS), nine, true)
                .midCount(kush, registries), 4, "a bud recipe taking the strain's count");
        Line.equal(context, new DecarboxylatingRecipe(new net.minecraft.resources.ResourceLocation("hempdustry", "test"), Ingredient.of(ModItems.INDICA_BUDS), nine)
                .midCount(kush, registries), 9, "a bud recipe writing its own count");
        // A leaf has no strain, so "the strain's" falls back to the recipe's own count.
        Line.equal(context, new DecarboxylatingRecipe(new net.minecraft.resources.ResourceLocation("hempdustry", "test"), Ingredient.of(ModItems.HEMP_LEAF), nine, true)
                .midCount(new ItemStack(ModItems.HEMP_LEAF), registries), 9, "a leaf recipe asking for a strain's count");
        context.succeed();
    }

    /**
     * A client's viewer reads the oven's recipes off the wire, so "the strain's count" must go with the
     * recipe there too, or a bud's page would show the written count.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theStrainsCountReachesTheClient(GameTestHelper context) {
        for (boolean fromStrain : new boolean[] {true, false}) {
            DecarboxylatingRecipe sent = new DecarboxylatingRecipe(new ResourceLocation("hempdustry", "test"),
                    Ingredient.of(ModItems.INDICA_BUDS), new ItemStack(ModItems.DECARBOXYLATED_HEMP, 9), fromStrain);
            net.minecraft.network.FriendlyByteBuf wire = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            ModRecipes.DECARBOXYLATING.toNetwork(wire, sent);
            DecarboxylatingRecipe got = ModRecipes.DECARBOXYLATING.fromNetwork(sent.getId(), wire);
            Line.equal(context, got.countFromStrain(), fromStrain, "a recipe sent with count_from_strain " + fromStrain);
            Line.equal(context, got.result().getCount(), 9, "the count sent beside it");
        }
        context.succeed();
    }

    /**
     * A moon rock is one bud, a share of a rosin and a coat: its plant entry carries the bud's band once,
     * since the other two units are concentrate and carry none. Three buds of one band over one rosin
     * make three rocks, each at that band.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aMoonRockCountsItsBandOnce(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        for (PotencyBand band : PotencyBand.values()) {
            ItemStack bud = Bands.stamp(new ItemStack(ModItems.ENDER_HAZE_BUDS), band);
            ItemStack hashish = new ItemStack(ModItems.HASHISH);
            CraftingInput grid = CraftingInput.of(3, 3, ImmutableList.of(bud, bud.copy(), bud.copy(), new ItemStack(ModItems.ROSIN),
                    hashish, hashish.copy(), hashish.copy(), ItemStack.EMPTY, ItemStack.EMPTY));
            ItemStack rock = world.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, world)
                    .map(recipe -> recipe.assemble(grid)).orElse(ItemStack.EMPTY);
            SmokeContents load = ModComponents.SMOKE_CONTENTS.getOrDefault(rock, SmokeContents.EMPTY);
            context.assertTrue(rock.getItem() == ModItems.MOON_ROCK && !load.isEmpty(), "a " + band + " Ender Haze moon rock came out " + rock);
            SmokeContents.Entry plant = load.entries().stream()
                    .filter(entry -> entry.strain().value().wildFlower().isPresent()).findFirst().get();
            Line.equal(context, plant.potency(), band.offset(),
                    "a " + band + " moon rock's plant entry's band, which counts once and not per unit");
        }
        context.succeed();
    }

    /**
     * A bowl's CBD: CBD-labelled smoke effects at level I for 50 ticks per unit of CBD, the band moving
     * it too, at most 150, whatever the device.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aCbdBowlLastsByItsCbd(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        HolderLookup.Provider registries = DataRegistries.of(world);
        // No strain the mod ships has a CBD-labelled smoke effect yet; a datapack's would read like this.
        Strain cbd = Strain.CODEC.parse(JsonOps.INSTANCE, new JsonParser().parse("""
                {"translation_key": "test.cbd", "color": 0, "buds": "hempdustry:indica_buds",
                 "flower": "hempdustry:indica_flower", "chemotype": "cbd_dominant",
                 "effects": [{"effect": "minecraft:regeneration", "label": "cbd"}]}""")).getOrThrow(false, error -> { });
        Holder<Strain> holder = Holder.direct(cbd);
        int[] mid = {50, 100, 150};
        for (int count = 1; count <= 3; count++) {
            MobEffectInstance regeneration = find(Dosing.load(holder, count, Chemotype.THC_DOMINANT, PotencyBand.MID),
                    MobEffects.REGENERATION);
            Line.equal(context, regeneration.getDuration(), mid[count - 1], "a CBD load of " + count + "'s Regeneration ticks");
            Line.equal(context, regeneration.getAmplifier(), 0, "a CBD load of " + count + "'s Regeneration level");
        }
        // The band moves the CBD: a high bud is 5/4 of a mid one; an extra-high bong of three stops at 150.
        Line.equal(context, find(Dosing.load(holder, 1, Chemotype.THC_DOMINANT, PotencyBand.HIGH),
                MobEffects.REGENERATION).getDuration(), 63, "a high CBD bud's Regeneration ticks");
        Line.equal(context, find(Dosing.load(holder, 3, Chemotype.THC_DOMINANT, PotencyBand.EXTRA_HIGH),
                MobEffects.REGENERATION).getDuration(), 150, "an extra-high CBD bong of three's Regeneration ticks");
        // Whatever the device: the device's duration plays no part.
        Line.equal(context, find(Dosing.load(holder, 2, Chemotype.THC_DOMINANT, PotencyBand.MID).effects(
                4000, false, Line.lowest()), MobEffects.REGENERATION).getDuration(), 100, "a CBD pipe of two's ticks on a long device");
        // Half the CBD in a balanced bud: Beldía's CBD is worth half a CBD bud's.
        context.assertTrue(Math.abs(Dosing.cbdUnits(SmokeContents.of(strain(world, ModStrains.BELDIA), 3).entries().get(0)) - 1.5) < 1e-9,
                "a balanced bong of three's CBD");
        context.succeed();
    }

    private static Holder<Strain> strain(ServerLevel world, ResourceKey<Strain> key) {
        return Strain.registry(DataRegistries.of(world)).getOrThrow(key);
    }

    private static SmokeContents load(Holder<Strain> strain, int count, PotencyBand band) {
        return Dosing.load(strain, count, Chemotype.THC_DOMINANT, band);
    }

    private static void expect(GameTestHelper context, Holder<Strain> strain, int count, PotencyBand band,
                               net.minecraft.world.effect.MobEffect effect, int ticks) {
        Line.equal(context, find(load(strain, count, band), effect).getDuration(), ticks,
                strain.unwrapKey().get().location().getPath() + " × " + count + " " + band + " " + net.minecraft.core.Registry.MOB_EFFECT.getKey(effect) + " ticks");
    }

    private static MobEffectInstance find(SmokeContents contents, net.minecraft.world.effect.MobEffect wanted) {
        return find(contents.effects(TICKS, false, Line.lowest()), wanted);
    }

    private static MobEffectInstance find(List<MobEffectInstance> effects, net.minecraft.world.effect.MobEffect wanted) {
        for (MobEffectInstance effect : effects) {
            if (effect.getEffect() == wanted) {
                return effect;
            }
        }
        throw new AssertionError("no " + net.minecraft.core.Registry.MOB_EFFECT.getKey(wanted) + " in " + effects);
    }

    private BandWorthGameTest() {
    }
}
