package com.warlonmhite.hempdustry.strain;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.effect.ModEffects;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Strain.SmokeEffect;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The strains this mod ships, and the registration of the registry itself.
 *
 * <h2>Two lists, and the difference matters</h2>
 *
 * <ul>
 *   <li>{@link #BUILT_IN} — the strains the mod ships <b>art and recipes</b> for. Code-side, ordered,
 *       and read by datagen: the spliff models and their override indices, the per-strain recipes,
 *       the item tags. A datapack cannot extend it, because a datapack cannot add a texture.</li>
 *   <li><b>The registry</b> — every strain <em>loaded</em>, whatever a datapack has done to it. Read
 *       at runtime by the creative tab, the loot pools, packing and smoking. This is the one that
 *       decides behaviour.</li>
 * </ul>
 *
 * The two are the same at the moment, and they are meant to drift: editing Purple Kush's effects
 * changes the registry and not this file.
 *
 * <h2>Model indices are assigned here, once</h2>
 *
 * {@link #modelIndex} is a strain's position in {@link #BUILT_IN} plus one, and that number is
 * written into the entry the bootstrap builds. It is <b>not</b> a registry ordinal, which would not
 * be stable — see {@link Strain} for what that would break. Both the datagen'd model overrides and
 * the client's item property read this same number, so there is one source for it.
 *
 * <h2>Who may use which index</h2>
 *
 * {@code model_index} is a number in shared data with no namespace, so two addons picking the same
 * one is a real possibility and its symptom is one strain wearing another's art — a silent, visual
 * failure. The range is therefore split, and {@link #validateModelIndices} logs anything that
 * breaks the split or collides outright, so it fails in the log instead of only on screen:
 *
 * <ul>
 *   <li><b>0</b> — "no bespoke art of my own", and the <b>normal</b> value. Such a strain takes the
 *       shared look and is told apart by its {@code color}. Anything a datapack adds should use
 *       this, since a datapack cannot ship a texture.</li>
 *   <li><b>{@value #RESERVED_MODEL_INDEX_MIN}–{@value #RESERVED_MODEL_INDEX_MAX}</b> — reserved for
 *       Hempdustry's own strains, which is where {@link #BUILT_IN} sits.</li>
 *   <li><b>{@value #THIRD_PARTY_MODEL_INDEX_MIN} and up</b> — for another mod shipping its own art
 *       and its own resource-pack overrides.</li>
 * </ul>
 */
public class ModStrains {

    public static final ResourceKey<Strain> INDICA = key("indica");
    public static final ResourceKey<Strain> SATIVA = key("sativa");
    /** Not a plant: kief from the Sifting Box, pressed. Strainless by construction; no seeds, no flower. */
    public static final ResourceKey<Strain> HASHISH = key("hashish");
    /** Not a plant either: resin rubbed off a ripe living plant with the shears. */
    public static final ResourceKey<Strain> CHARAS = key("charas");
    /** Not a plant either: kief re-sifted at a finer mesh, or bubble hash, pressed. */
    public static final ResourceKey<Strain> FILTERED_HASHISH = key("filtered_hashish");
    public static final ResourceKey<Strain> ROSIN = key("rosin");
    /** The Rif's landrace, grown on sand beside water for the sieve. Its wild flower is its own crop. */
    public static final ResourceKey<Strain> BELDIA = key("beldia");

    /** The Nether's plant, grown on warped nylium. Its wild flower is its own crop, generated ripe. */
    public static final ResourceKey<Strain> WARPED_KUSH = key("warped_kush");
    /** The wild ancestor, dug up rather than found growing. Its flower is its own crop, never generated. */
    public static final ResourceKey<Strain> RUDERALIS = key("ruderalis");
    /**
     * Crimson Weed, the crimson forest's plant, hanging from its canopy. Its wild flower is its own
     * crop, generated ripe. The id is plain {@code crimson}: the display name lives in the lang files.
     */
    public static final ResourceKey<Strain> CRIMSON = key("crimson");
    /** The End's plant, five tall on end stone. Its wild flower is its own crop, generated ripe on the outer islands. */
    public static final ResourceKey<Strain> ENDER_HAZE = key("ender_haze");
    /** The CBD plant, Purple Kush's body. Its wild flower is a flower of its own, Purple Kush's kind, in cherry groves. */
    public static final ResourceKey<Strain> CHERRY_WINE = key("cherry_wine");
    /** The pale garden's plant, Purple Kush's body, touchy about its light. Its wild flower opens at night. */
    public static final ResourceKey<Strain> WHITE_WIDOW = key("white_widow");
    /**
     * The cannabinoid-free plant, Purple Kush's body with the fibre family's outline. It has no wild
     * plant: its {@code flower} is its own crop, which the world never generates, and it is found as a
     * sport of ripe Industrial Hemp and in shipwrecks' stores.
     */
    public static final ResourceKey<Strain> DUD_WEED = key("dud_weed");
    /**
     * The Ancient City's plant, Purple Kush's body on sculk, fed by experience and shunning light. Its wild
     * flower is its own crop, generated ripe inside Ancient Cities.
     */
    public static final ResourceKey<Strain> ECHO_OG = key("echo_og");
    /**
     * The ocean's plant, Lemon Haze's three-block body under water, holding its own water as seagrass does. Its
     * wild flower is a flower of its own, in warm and lukewarm shallows.
     */
    public static final ResourceKey<Strain> MAUI_WOWIE = key("maui_wowie");
    /**
     * Not a plant and not resin: spent hemp, smoked for what little is left in it. <b>Deliberately
     * outside {@link #BUILT_IN}</b> — it has no art and no recipes of its own, so it takes
     * {@code model_index} 0 and the shared tinted look, and none of the per-strain datagen loops
     * (spliffs, hash spliffs, moon rocks, the oven) ever see it. It is loaded like any datapack
     * strain would be, which is exactly what it is shaped like.
     */
    public static final ResourceKey<Strain> SCORCHED_HEMP = key("scorched_hemp");
    /**
     * A plant's bud gone wrong. Outside {@link #BUILT_IN} for the same reasons as scorched hemp — no
     * art of its own, the shared tinted look — but unlike it, <b>plant matter</b>: see
     * {@link #isPlantMatter}.
     */
    public static final ResourceKey<Strain> SCHWAG = key("schwag");

    /**
     * The strains the mod ships art and recipes for. <b>Append only, and never reorder</b> —
     * {@link #modelIndex} is a position in this list, so moving an entry silently repaints every
     * stack in every existing world with somebody else's art. That is the exact failure
     * {@code model_index} exists to prevent, and it fails visually rather than loudly.
     *
     * <p>Not all of them are plants. {@code HASHISH} has no seeds and no flower; see {@link Strain}.
     */
    public static final List<ResourceKey<Strain>> BUILT_IN =
            List.of(INDICA, SATIVA, HASHISH, CHARAS, FILTERED_HASHISH, ROSIN, BELDIA, WARPED_KUSH, RUDERALIS,
                    CRIMSON, ENDER_HAZE, CHERRY_WINE, WHITE_WIDOW, DUD_WEED, ECHO_OG, MAUI_WOWIE);

    /** First {@code model_index} this mod claims for its own art. */
    public static final int RESERVED_MODEL_INDEX_MIN = 1;
    /** Last {@code model_index} this mod claims. Generous on purpose — it costs nothing to reserve. */
    public static final int RESERVED_MODEL_INDEX_MAX = 99;
    /** First {@code model_index} another mod may use for art of its own. */
    public static final int THIRD_PARTY_MODEL_INDEX_MIN = 100;

    /**
     * Ender Haze's Levitation lasts a tenth of the hit: about three and a half seconds off a pipe, five
     * off a bong. Long enough to open an elytra at the top of it; short enough that only a greedy dose
     * carries you off an island.
     */
    static final float LEVITATION_DURATION_FACTOR = 0.1F;

    /**
     * Echo OG's Darkness lasts a quarter of the hit, as Beldía's Blindness does: about nine seconds off a
     * pipe, against a Warden's own pulse of thirteen. Long enough to cost a raid its sight, short enough not
     * to cancel the Hush it comes with.
     */
    static final float ECHO_DARKNESS_DURATION_FACTOR = 0.25F;

    /**
     * Maui Wowie's Mining Fatigue lasts a quarter of the hit, on the exhale, as Echo OG's Darkness does: about
     * nine seconds off a pipe. It bites while you swim back out and lifts before you set to work.
     */
    static final float MAUI_FATIGUE_DURATION_FACTOR = 0.25F;

    /**
     * The registry itself is registered with the other datapack registries, before anything else
     * ({@link Hempdustry#registerDynamicRegistries}).
     */
    public static void registerStrains() {
        // Checked once, at startup: a datapack is exactly where a clashing index comes from, and the
        // registry is read only when the world opens — /reload keeps the strains it has.
        Services.EVENTS.onServerStarted(server -> validateModelIndices(server.registryAccess()));
        Services.EVENTS.onServerStarted(StrainOverrides::report);
        Hempdustry.LOGGER.info("Registering Strains for " + Hempdustry.MOD_ID);
    }

    /**
     * Complains about {@code model_index} values that will misbehave, so a problem whose only other
     * symptom is <em>the wrong picture on an item</em> also shows up somewhere greppable.
     *
     * <p>Two things are worth a warning. A <b>collision</b> is the serious one: model overrides match
     * on {@code >=}, so two strains sharing an index means whichever override is listed last wins for
     * both, and one strain silently wears the other's art. A <b>strain from another namespace sitting
     * in this mod's reserved range</b> is the near miss — harmless until Hempdustry ships a strain
     * with that index, at which point it becomes a collision in someone else's build.
     *
     * <p>Warnings only, never a hard failure: a wrong texture is not worth refusing to load a world
     * over, and the server owner may not be the person who can fix the datapack.
     */
    private static void validateModelIndices(HolderLookup.Provider registries) {
        Map<Integer, ResourceLocation> claimed = new HashMap<>();
        for (Holder.Reference<Strain> entry : Strain.all(registries)) {
            int index = entry.value().modelIndex();
            if (index == 0) {
                continue; // "no art of my own" — shared by design, never a clash
            }
            ResourceLocation id = entry.key().location();
            ResourceLocation previous = claimed.putIfAbsent(index, id);
            if (previous != null) {
                Hempdustry.LOGGER.warn(
                        "Strains {} and {} both declare model_index {} — one will wear the other's art. "
                                + "Give one of them a different index, or 0 to take the shared look.",
                        previous, id, index);
            } else if (!Hempdustry.MOD_ID.equals(id.getNamespace())
                    && index >= RESERVED_MODEL_INDEX_MIN && index <= RESERVED_MODEL_INDEX_MAX) {
                Hempdustry.LOGGER.warn(
                        "Strain {} declares model_index {}, which is inside Hempdustry's reserved range "
                                + "{}-{}. Use {} or above for a strain with art of its own, or 0 to take "
                                + "the shared look.",
                        id, index, RESERVED_MODEL_INDEX_MIN, RESERVED_MODEL_INDEX_MAX,
                        THIRD_PARTY_MODEL_INDEX_MIN);
            }
        }
    }

    /**
     * Whether a strain is plant matter — grown on a plant and never made into resin.
     *
     * <p>{@code wildFlower().isPresent()} is the narrower question, "a strain with a plant of its own",
     * and it stays the predicate for everything that needs one: the seed pools, the creative tab's
     * runs, the Sifting Box, moon rocks. Schwag answers no to that and yes to this, because it grew
     * on a plant that was never its own. So it burns in a furnace, rolls into a spliff and leaves a
     * spent bowl in a vaporizer like any bud, and it is sifted, coated or found in the grass like
     * none of them.
     */
    public static boolean isPlantMatter(Holder<Strain> strain) {
        return strain.value().wildFlower().isPresent() || isSchwag(strain);
    }

    /**
     * Whether {@code strain} is schwag: by its id when it has one, and by its buds when it has none, so a load of a
     * strain with no id (a bred one) is schwag exactly when its registered twin is. Asking the id alone answered no
     * for every such load, and an id-less schwag smoked as a tiered Dank bud and burnt to nothing.
     */
    public static boolean isSchwag(Holder<Strain> strain) {
        return strain.unwrapKey().map(SCHWAG::equals).orElseGet(() -> strain.value().buds() == ModItems.SCHWAG);
    }

    /** The art index a built-in strain gets. Datagen and the bootstrap both read this. */
    public static int modelIndex(ResourceKey<Strain> key) {
        int index = BUILT_IN.indexOf(key);
        return index < 0 ? 0 : index + RESERVED_MODEL_INDEX_MIN;
    }

    /** The registry id's path — {@code indica} — which is what texture and recipe names are built on. */
    public static String id(ResourceKey<Strain> key) {
        return key.location().getPath();
    }

    /**
     * Every plant strain names its most likely resistance step per phenomenon, in the order dry ground,
     * overwatering and overfeeding, light, mildew ({@link #resistances}); a plant rolls around it by the shared
     * spread. A strain smoked for its effects sums to between −3 and +3 on the hardiness scale, with at most one
     * very resistant and one very weak step; only a plant with nothing to smoke for goes above.
     */
    public static void bootstrap(BootstrapContext<Strain> context) {
        // Purple Kush — the body high: hard to hurt, hard to get anything done.
        //
        // The colour is every tinted Purple Kush load (pipe, bong, vaporizer LED, moon rock), and a
        // tint is a multiply: it can only come out as bright as this value. The old 0x8E6FB5 sat at
        // the vaporizer's gunmetal luminance and a packed one read as empty, so it is a brighter,
        // more saturated violet -- still purple beside the buds, readable on grey, wood and glass.
        context.register(INDICA, new Strain("hempdustry.strain.indica", 0xB57BFF, modelIndex(INDICA),
                Optional.of(ModItems.INDICA_SEEDS), ModItems.INDICA_BUDS,
                Optional.of(ModBlocks.INDICA_FLOWER), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.DAMAGE_RESISTANCE, 0, true),
                        new SmokeEffect(MobEffects.HUNGER, 0, true),
                        new SmokeEffect(MobEffects.DIG_SLOWDOWN, 0, true)))
                .withTraits(Strain.Traits.DEFAULT
                        .withTerpene(Terpene.LINALOOL)
                        .withResistances(resistances(Resistance.NEUTRAL, Resistance.RESISTANT, Resistance.NEUTRAL, Resistance.WEAK))
                        .withResin(resin(0, 5, 25, 50, 20, ResinTexture.EVEN))));

        // Lemon Haze — the head high, and a deliberate mirror of Purple Kush: where indica buffs
        // defence and taxes mining, sativa buffs movement and mining and taxes melee damage. Hunger
        // is in both because the munchies don't care which strain you smoked -- but they do care how
        // much: Hunger scales with the dose like any other cost, I to III.
        context.register(SATIVA, new Strain("hempdustry.strain.sativa", 0xC7D14A, modelIndex(SATIVA),
                Optional.of(ModItems.SATIVA_SEEDS), ModItems.SATIVA_BUDS,
                Optional.of(ModBlocks.SATIVA_FLOWER), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.MOVEMENT_SPEED, 0, true),
                        new SmokeEffect(MobEffects.DIG_SPEED, 0, true),
                        new SmokeEffect(MobEffects.HUNGER, 0, true),
                        new SmokeEffect(MobEffects.WEAKNESS, 0, true)))
                .withTraits(Strain.Traits.DEFAULT
                        .withTerpene(Terpene.LIMONENE)
                        .withQuality(quality(0, 25, 50, 20, 5))
                        .withResistances(resistances(Resistance.RESISTANT, Resistance.WEAK, Resistance.NEUTRAL, Resistance.RESISTANT))
                        .withResin(resin(10, 40, 40, 10, 0, ResinTexture.EVEN))));

        // Beldía -- the Rif's traditional landrace ("of the country" in Darija), grown for the sieve
        // rather than the bowl: its plants are nearly all very rich in dry resin, so its buds count about
        // double at the Sifting Box, and its flower smokes harsh.
        //
        // "MIRAGE". INVISIBILITY is the signature, flat because a level buys nothing. BLINDNESS is the
        // tax -- streaming eyes from leafy, unfiltered smoke -- and it lands with the exhale, for a
        // quarter of the hit: a bong's 50 s of Invisibility opens on about 12 s of Blindness. Blindness
        // stops sprinting and critical hits (Player#canSprint, #canCriticalAttack), so this is a
        // sneak-past, never a fight. Priced against the potion: a golden carrot and a fermented spider
        // eye, mid-game and cheap, so a farmable bud skips no gate. Hunger, as ever. Neither buff
        // scales -- the one plant with no scaling effect, because it is grown to be sifted.
        //
        // cough_factor 0.5: the same smoke, twice the coughing.
        //
        // Balanced, half THC and half CBD: the old Rif landrace and its hash were milder and richer in
        // CBD than the modern hybrids. Twice the kief, half the strength -- quantity against strength.
        //
        // Warm amber rather than Lemon Haze's yellow-green, so the two read apart on a packed device.
        context.register(BELDIA, new Strain("hempdustry.strain.beldia", 0xD9A94E, modelIndex(BELDIA),
                Optional.of(ModItems.BELDIA_SEEDS), ModItems.BELDIA_BUDS,
                Optional.of(ModBlocks.BELDIA_CROP), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.INVISIBILITY, 0, false),
                        new SmokeEffect(MobEffects.BLINDNESS, 0, false, 0.25F, true),
                        new SmokeEffect(MobEffects.HUNGER, 0, true)),
                0.5F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.BALANCED)
                        .withTerpene(Terpene.MYRCENE)
                        .withPotency(Bands.odds(30, 50, 20, 0))
                        // Base luck -1: a hardy landrace grown for its kief, not its flower.
                        .withQuality(quality(-1, 25, 50, 20, 5))
                        .withResistances(resistances(Resistance.VERY_RESISTANT, Resistance.WEAK, Resistance.NEUTRAL, Resistance.RESISTANT))
                        .withResin(resin(0, 0, 0, 20, 80, ResinTexture.DRY))));
        // Warped Kush -- the Nether's plant, after Blueberry and Blue Dream, and a strain that
        // literally gets you high.
        //
        // FIRE RESISTANCE is the signature, flat because vanilla gives its level II nothing more. The
        // grounding is the plant's own: cannabinoids are first of all a protective system against
        // radiation and heat for the flower's tissue, and a plant that grew up beside lava would carry
        // a lot of it -- which is also why it is rich in sticky resin and rubs charas at nearly 1-in-2. Weighed against vanilla, it is
        // weaker per unit than brewing (one magma cream is three eight-minute potions; a bong bud is
        // about 200 s). What it sells is convenience -- buds stack to 64, potions to one -- and it
        // skips no gate, because it has to be grown from the Nether.
        //
        // JUMP BOOST is the scaling buff: the Nether is vertical, and level III is its own fall-
        // damage risk. DARKNESS is the tax -- the warp -- and a real one in a world lit by lava;
        // vanilla already ships a slider for its pulsing. Hunger, as ever.
        //
        // Teal, bright enough to read on a packed vaporizer's gunmetal (see Purple Kush above).
        context.register(WARPED_KUSH, new Strain("hempdustry.strain.warped_kush", 0x35D0B4, modelIndex(WARPED_KUSH),
                Optional.of(ModItems.WARPED_KUSH_SEEDS), ModItems.WARPED_KUSH_BUDS,
                Optional.of(ModBlocks.WARPED_KUSH_CROP), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.FIRE_RESISTANCE, 0, false),
                        new SmokeEffect(MobEffects.JUMP, 0, true),
                        new SmokeEffect(MobEffects.DARKNESS, 0, false),
                        new SmokeEffect(MobEffects.HUNGER, 0, true)))
                .withTraits(Strain.Traits.DEFAULT
                        .withTerpene(Terpene.EUCALYPTOL)
                        .withPotency(Bands.odds(20, 50, 25, 5))
                        // Base luck +2 stands in for the light record and the Hydro Tray it can never take.
                        .withQuality(quality(2, 15, 50, 25, 10))
                        .withResistances(resistances(Resistance.RESISTANT, Resistance.NEUTRAL, Resistance.VERY_RESISTANT, Resistance.NEUTRAL))
                        .withResin(resin(0, 0, 10, 30, 60, ResinTexture.STICKY))));

        // Ruderalis -- the feral ancestor, and the lucky one.
        //
        // LUCK, flat, and nearly inert by design. The potion has no brewing recipe, so this is the
        // only way to have the effect in a survival world -- and exactly one vanilla loot table reads
        // it (gameplay/fishing, the only one with a "quality"). The weakest strain grants the effect
        // that makes you feel lucky while almost nothing happens. Do not give the mod's own pools a
        // quality weight to "fix" that: the inertness is the joke.
        //
        // Nothing scales, so a bong of three hits exactly like a pipe of one -- the one strain where
        // dosing buys nothing, and that is its price. Hunger, as ever, is the THC's: balanced, a bowl of
        // three is still a THC dose of one.
        //
        // green_out_factor 2.0 halves the risk: there is not enough in ditch weed to overdo.
        // cough_factor 0.5 doubles the coughing: feral and seedy smoke is harsh.
        //
        // Balanced: feral cannabis drifts back to a little of each.
        //
        // Plain field green, the one strain that is simply green on a packed device.
        context.register(RUDERALIS, new Strain("hempdustry.strain.ruderalis", 0x8CCB5E, modelIndex(RUDERALIS),
                Optional.of(ModItems.RUDERALIS_SEEDS), ModItems.RUDERALIS_BUDS,
                Optional.of(ModBlocks.RUDERALIS_CROP), 2.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.LUCK, 0, false),
                        labelled(MobEffects.HUNGER, 0, EffectLabel.THC, 1.0F, false, 1.0F, SmokeEffect.NO_CAP)),
                0.5F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.BALANCED)
                        .withTerpene(Terpene.PINENE)
                        .withPotency(Bands.odds(50, 40, 10, 0))
                        // Reliable, not good: it takes no care luck, so it is never Epic in plain survival.
                        .withQuality(quality(0, 30, 50, 18, 2))
                        .withResistances(resistances(Resistance.RESISTANT, Resistance.NEUTRAL, Resistance.VERY_RESISTANT, Resistance.NEUTRAL))
                        .withResin(resin(25, 50, 25, 0, 0, ResinTexture.DRY))));

        // Crimson Weed -- the crimson forest's plant, Warped Kush's opposite number.
        //
        // STRENGTH is the signature and it scales: the fight lane, where the mod puts its plants, and
        // the one major combat buff no strain had. Priced against the potion, it skips no gate --
        // Strength is blaze powder and nether wart, both from the Nether, and this plant grows only
        // there. maxBuffLevel holds it to vanilla's own Strength II however big the dose.
        //
        // GLOWING is the tax, the red eyes: outlined through walls, to everyone. Where Warped Kush
        // blinds you, this one gives you away. Vanilla files Glowing as neutral, so it is in
        // #hempdustry:counts_as_harmful, and debuffs=false takes it away like every other strain's
        // cost. Hunger, as ever.
        //
        // Deep red, the anthocyanins of a plant grown in the crimson forest -- a colour, never a
        // strength -- and bright enough to read on a packed vaporizer's gunmetal.
        context.register(CRIMSON, new Strain("hempdustry.strain.crimson", 0xE8364F, modelIndex(CRIMSON),
                Optional.of(ModItems.CRIMSON_SEEDS), ModItems.CRIMSON_BUDS,
                Optional.of(ModBlocks.CRIMSON_CROP), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.DAMAGE_BOOST, 0, true),
                        new SmokeEffect(MobEffects.GLOWING, 0, false),
                        new SmokeEffect(MobEffects.HUNGER, 0, true)))
                .withTraits(Strain.Traits.DEFAULT
                        .withTerpene(Terpene.CARYOPHYLLENE)
                        .withPotency(Bands.odds(20, 50, 25, 5))
                        // As Warped Kush: +2 for the light record and the tray it can never take.
                        .withQuality(quality(2, 15, 50, 25, 10))
                        // Neutral to mildew, as Warped Kush: it never catches it, so its gene says nothing either way.
                        .withResistances(resistances(Resistance.RESISTANT, Resistance.NEUTRAL, Resistance.VERY_RESISTANT, Resistance.NEUTRAL))
                        .withResin(resin(0, 0, 20, 50, 30, ResinTexture.STICKY))));

        // Ender Haze -- the End's plant, and the second Haze: Speed is the family's, as Hunger is
        // everyone's.
        //
        // AVERTED GAZE is the signature, flat because a level buys nothing: endermen do not see you,
        // as if you wore a carved pumpkin, and harvesting the plant wakes none of them. The pumpkin is
        // free and forever and costs the helmet slot; this costs an End farm and lasts a hit -- the
        // turtle shell and the potion of Water Breathing are the same pair. Dose 1 is the right answer
        // for the job you smoke it for: only Speed and the tax scale.
        //
        // LEVITATION is the tax, the End's own effect from the End's own mob, and it lands on the
        // exhale for a tenth of the hit: you take the hit, and then the ground leaves. It is the
        // plant's own, not the THC's, so it is flat and stays on whatever this strain is ever crossed
        // with. Harmful to vanilla, so debuffs=false takes it and leaves the signature. Hunger, as ever.
        //
        // Balanced, the second native strain to be: the End's plant never had the breeders' push toward
        // THC.
        //
        // The End's own sky colour, declared in its dimension type and never applied to its light.
        context.register(ENDER_HAZE, new Strain("hempdustry.strain.ender_haze", 0xE580FF, modelIndex(ENDER_HAZE),
                Optional.of(ModItems.ENDER_HAZE_SEEDS), ModItems.ENDER_HAZE_BUDS,
                Optional.of(ModBlocks.ENDER_HAZE_CROP), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.MOVEMENT_SPEED, 0, true),
                        new SmokeEffect(ModEffects.AVERTED_GAZE, 0, false),
                        labelled(MobEffects.LEVITATION, 0, EffectLabel.STRAIN, LEVITATION_DURATION_FACTOR, true,
                                1.0F, SmokeEffect.NO_CAP),
                        new SmokeEffect(MobEffects.HUNGER, 0, true)),
                1.0F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.BALANCED)
                        .withTerpene(Terpene.TERPINOLENE)
                        .withPotency(Bands.odds(28, 50, 20, 2))
                        .withQuality(quality(0, 15, 45, 30, 10))
                        .withResistances(resistances(Resistance.NEUTRAL, Resistance.WEAK, Resistance.RESISTANT, Resistance.RESISTANT))
                        .withResin(resin(5, 25, 50, 15, 5, ResinTexture.EVEN))));

        // Cherry Wine -- the CBD plant, a real high-CBD cultivar bred from hemp for its flower, and the
        // first strain whose smoke carries CBD-labelled effects only.
        //
        // REGENERATION is the signature, a game shortcut for CBD's one modest medical claim, and
        // SLOWNESS the tax: sleepiness is purified CBD's commonest side effect. Both are CBD's, so both
        // stay at level I and last 50 ticks for each mid bud's worth of CBD in the bowl, at most 150
        // (com.warlonmhite.hempdustry.strain.internal.Dosing#cbdTicks): one bud heals half a heart, a bong of three a heart and a half, less
        // than a Potion of Regeneration. Butter is the stronger CBD route, as edibles last longer.
        //
        // NO HUNGER, and no rule needed for it: the munchies are THC-labelled, and a CBD-dominant bud
        // carries no THC, so its THC dose is 0 -- no high, no Hunger, nothing to green you out with.
        // green_out_factor 0 says the same in the codec's own words. Nothing here cancels THC: smoked
        // while greened out, the Nausea stays.
        //
        // Cherry-blossom pink, the grove it grows in, and readable on a packed vaporizer's gunmetal.
        context.register(CHERRY_WINE, new Strain("hempdustry.strain.cherry_wine", 0xF4799E, modelIndex(CHERRY_WINE),
                Optional.of(ModItems.CHERRY_WINE_SEEDS), ModItems.CHERRY_WINE_BUDS,
                Optional.of(ModBlocks.CHERRY_WINE_FLOWER), 0.0F, 1,
                List.of(
                        labelled(MobEffects.REGENERATION, 0, EffectLabel.CBD, 1.0F, false, 1.0F, SmokeEffect.NO_CAP),
                        labelled(MobEffects.MOVEMENT_SLOWDOWN, 0, EffectLabel.CBD, 1.0F, false, 1.0F, SmokeEffect.NO_CAP)),
                1.0F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.CBD_DOMINANT)
                        .withTerpene(Terpene.GERANIOL)
                        .withPotency(Bands.odds(40, 50, 10, 0))
                        .withResistances(resistances(Resistance.NEUTRAL, Resistance.RESISTANT, Resistance.NEUTRAL, Resistance.WEAK))
                        .withResin(resin(0, 10, 30, 45, 15, ResinTexture.EVEN))));

        // White Widow -- the pale garden's plant, and the resin strain: the real cultivar is named
        // for the white frost of trichomes on its buds, and the pale garden is vanilla's resin garden.
        //
        // HEALTH BOOST is the signature, the one buff no strain had, and it scales with the THC like
        // every high: hard to kill, as a Cup winner should be. HUNGER, as ever, is the THC's.
        //
        // WEAVING and BAD LUCK are the plant's own, flat, and both are the tax. Weaving is the widow's
        // web -- cobwebs slow you less, and you leave webs where you die. Bad Luck is the garden's
        // curse, Ruderalis's Luck turned round, and nearly as inert for now: vanilla's one reader is
        // fishing. Both are harmful to vanilla, so debuffs=false takes them and keeps the signature.
        //
        // Night Vision would have suited a plant of the night, but it is the dry-sift hash's own.
        //
        // Frost white, the trichomes; bright, so a packed device still reads it on gunmetal.
        context.register(WHITE_WIDOW, new Strain("hempdustry.strain.white_widow", 0xE9ECE4, modelIndex(WHITE_WIDOW),
                Optional.of(ModItems.WHITE_WIDOW_SEEDS), ModItems.WHITE_WIDOW_BUDS,
                Optional.of(ModBlocks.WHITE_WIDOW_FLOWER), 1.0F, 1,
                List.of(
                        labelled(MobEffects.HEALTH_BOOST, 0, EffectLabel.THC, 1.0F, false, 1.0F, 0),
                        labelled(MobEffects.HUNGER, 0, EffectLabel.THC, 1.0F, false, 1.0F, SmokeEffect.NO_CAP),
                        labelled(MobEffects.WEAVING, 0, EffectLabel.STRAIN, 1.0F, false, 1.0F, SmokeEffect.NO_CAP),
                        labelled(MobEffects.UNLUCK, 0, EffectLabel.STRAIN, 1.0F, false, 1.0F, SmokeEffect.NO_CAP)),
                1.0F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.THC_DOMINANT)
                        .withTerpene(Terpene.NEROLIDOL)
                        .withPotency(Bands.odds(20, 50, 25, 5))
                        .withQuality(quality(0, 18, 48, 28, 6))
                        .withResistances(resistances(Resistance.NEUTRAL, Resistance.NEUTRAL, Resistance.VERY_WEAK, Resistance.NEUTRAL))
                        .withResin(resin(0, 0, 15, 50, 35, ResinTexture.STICKY))));

        // Dud Weed -- the cannabinoid-free plant. Real cannabinoid-free lines were bred out of fibre
        // hemp (de Meijer et al. 2009), and the trait is recessive, so it turns up in a hemp field
        // now and then, which is where this one is found.
        //
        // NO EFFECTS, by its chemistry rather than by a rule: it makes neither THC nor CBD, so a bowl of
        // it has a THC dose of 0 (no high, no Hunger, no green-out) and nothing for a CBD effect to read.
        // What is left is the smoke, its humulene colour, and the cough. green_out_factor 0 says the same
        // in the codec's own words. The oven and the Infuser turn its flowers away (com.warlonmhite.hempdustry.strain.internal.Chemotypes#infusable).
        //
        // Potency odds 60 / 40 / 0 / 0, the lowest in the mod: the band weighs nothing on a plant with no
        // THC, but it is rolled and kept like any plant's, and hardiness comes at that price.
        //
        // The khaki of Industrial Hemp's ripe tops, the fibre crop it comes from.
        context.register(DUD_WEED, new Strain("hempdustry.strain.dud_weed", 0xB9B764, modelIndex(DUD_WEED),
                Optional.of(ModItems.DUD_WEED_SEEDS), ModItems.DUD_WEED_BUDS,
                Optional.of(ModBlocks.DUD_WEED_CROP), 0.0F, 1,
                List.of(),
                1.0F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.CANNABINOID_FREE)
                        .withTerpene(Terpene.HUMULENE)
                        .withPotency(Bands.odds(60, 40, 0, 0))
                        .withQuality(quality(0, 30, 50, 18, 2))
                        .withResistances(resistances(Resistance.VERY_RESISTANT, Resistance.VERY_RESISTANT, Resistance.RESISTANT, Resistance.VERY_RESISTANT))
                        .withResin(resin(80, 12, 8, 0, 0, ResinTexture.EVEN))));

        // Echo OG -- the Ancient City's plant, and the first CBG-dominant strain: its chemistry stops at the
        // precursor the THC and CBD synthases work on (de Meijer & Hammond 2005; the French hemp cultivar
        // Santhica 27), so it is smoked as a tool, not for a high. OG, one of weed's oldest naming families,
        // read here as "original": the oldest chemistry, in a city from before.
        //
        // HUSH is the signature, flat because a level buys nothing: your own body makes no vibrations --
        // steps, eating, drinking, armour, gliding -- while everything you do to the world is still heard.
        // It is the plant's own, so it stays on whatever this strain is ever crossed with.
        //
        // DARKNESS is the tax, the Warden's own effect, landing on the exhale for a quarter of the hit, and
        // the smoke has a second one no data can say: a Warden smells a Hushed player from twice as far
        // (HushEffect#SNIFF_DISTANCE). Both are the plant's, and Darkness is harmful to vanilla, so
        // debuffs=false takes it and leaves the signature.
        //
        // NO HUNGER, and no rule needed for it: the munchies are THC-labelled, and a CBG-dominant bud carries
        // neither THC nor CBD, so its THC dose is 0 -- no high, no Hunger, nothing to green you out with.
        // green_out_factor 0 says the same in the codec's own words. The oven and the Infuser turn its
        // flowers away (com.warlonmhite.hempdustry.strain.internal.Chemotypes#infusable).
        //
        // Base luck +2, as the Nether pair's: it can take no lamp and no tray. Gene odds 12 / 46 / 32 / 10,
        // the best of any strain, for the hardest to obtain. Resin low and even: a plant that never sees the
        // sun makes less of the resin that is first of all its shield against it.
        //
        // Sculk's own glowing cyan, the colour of a sensor's tendrils when it hears something.
        context.register(ECHO_OG, new Strain("hempdustry.strain.echo_og", 0x29DFEB, modelIndex(ECHO_OG),
                Optional.of(ModItems.ECHO_OG_SEEDS), ModItems.ECHO_OG_BUDS,
                Optional.of(ModBlocks.ECHO_OG_CROP), 0.0F, 1,
                List.of(
                        labelled(ModEffects.HUSH, 0, EffectLabel.STRAIN, 1.0F, false, 1.0F, SmokeEffect.NO_CAP),
                        labelled(MobEffects.DARKNESS, 0, EffectLabel.STRAIN, ECHO_DARKNESS_DURATION_FACTOR, true,
                                1.0F, SmokeEffect.NO_CAP)),
                1.0F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.CBG_DOMINANT)
                        .withTerpene(Terpene.BORNEOL)
                        .withPotency(Bands.odds(20, 50, 25, 5))
                        .withQuality(quality(2, 12, 46, 32, 10))
                        .withResistances(resistances(Resistance.NEUTRAL, Resistance.NEUTRAL, Resistance.VERY_WEAK, Resistance.WEAK))
                        .withResin(resin(15, 40, 35, 10, 0, ResinTexture.EVEN))));

        // Maui Wowie -- the ocean's plant: an island sativa of the 1960s and 70s, one of the stoner classics.
        // Its "Hawaiian landrace" history is seed-bank folklore, so the game calls it an island name and no more.
        //
        // WATER BREATHING and DOLPHIN'S GRACE are the signature, both the plant's own and both flat, because
        // vanilla reads neither one's level: more buds buy a longer dive instead, half the device's duration for
        // every bud past the first (a bong of three, 100 s, well under a potion's 3:00). Dolphin's Grace is the
        // draw: no potion gives it, and a dolphin gives it five seconds at a time. Both do nothing on land.
        //
        // MINING FATIGUE is the tax, the elder guardian's own curse, on the exhale and for a quarter of the hit:
        // it bites while you swim back out and lifts before you work. Shared with Purple Kush as Darkness is
        // shared with Warped Kush. HUNGER, as ever, is the THC's.
        //
        // Type I, Lemon Haze's band odds, Purple Kush's gene odds. Overwatering and mildew both very resistant,
        // the one smoke strain allowed two (its roots breathe water as in deep-water culture, and water on the
        // leaves washes powdery mildew's spores off); a dry bed is its weakness, though nothing under water
        // dries. Resin low to medium and Sticky: warm water keeps the trichome heads soft.
        //
        // The coral of its pistils, the reef it grows beside.
        context.register(MAUI_WOWIE, new Strain("hempdustry.strain.maui_wowie", 0xFF6F4F, modelIndex(MAUI_WOWIE),
                Optional.of(ModItems.MAUI_WOWIE_SEEDS), ModItems.MAUI_WOWIE_BUDS,
                Optional.of(ModBlocks.MAUI_WOWIE_FLOWER), 1.0F, 1,
                List.of(
                        dosedByTime(MobEffects.WATER_BREATHING),
                        dosedByTime(MobEffects.DOLPHINS_GRACE),
                        labelled(MobEffects.DIG_SLOWDOWN, 0, EffectLabel.STRAIN, MAUI_FATIGUE_DURATION_FACTOR, true,
                                1.0F, SmokeEffect.NO_CAP),
                        labelled(MobEffects.HUNGER, 0, EffectLabel.THC, 1.0F, false, 1.0F, SmokeEffect.NO_CAP)),
                1.0F)
                .withTraits(Strain.Traits.DEFAULT
                        .withChemotype(Chemotype.THC_DOMINANT)
                        .withTerpene(Terpene.OCIMENE)
                        .withQuality(quality(0, 20, 50, 25, 5))
                        .withResistances(resistances(Resistance.WEAK, Resistance.VERY_RESISTANT, Resistance.NEUTRAL, Resistance.VERY_RESISTANT))
                        .withResin(resin(5, 35, 45, 15, 0, ResinTexture.STICKY))));

        // Hashish -- strainless by construction. Sifting keeps the trichome heads and throws the
        // plant away, and a trichome head is a trichome head whichever plant grew it. Its identity
        // is the product's, not the cultivar's, which is how hash is actually named and sold.
        //
        // Resistance + Slowness + Hunger is the hash-family body: heavy, sedating, hard to bother,
        // hard to hurry, hungry. Where the two plants share only Hunger, the hash entries share
        // three effects and differ by one signature -- a family, against two individuals.
        //
        // Night Vision is this one's signature and it is sourced. Moroccan kif is *sifted resin*,
        // which is exactly what this block makes, and Russo et al. (2004) measured dark adaptation
        // and scotopic sensitivity in Rif-mountain kif smokers after the local fishermen's own
        // reports, with a double-blinded graduated-THC arm alongside the field study. Small n and a
        // case study rather than a trial -- but real, peer-reviewed, and about this exact product.
        //
        // Neither Night Vision nor Slowness scales: Night Vision has no meaningful amplifier in
        // vanilla (level II is identical to level I), so flat is forced there rather than chosen.
        // Resistance is the one scaling buff (Hunger scales too, as in every strain, but it is a
        // cost), which is what stops dosing hash being a pure downside -- but one piece is usually the right answer, which is a genuinely different
        // dose curve from the plants' and is also how hash is used.
        context.register(HASHISH, new Strain("hempdustry.strain.hashish", 0x6B4A2F, modelIndex(HASHISH),
                Optional.empty(), ModItems.HASHISH, Optional.empty(), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.NIGHT_VISION, 0, false),
                        new SmokeEffect(MobEffects.DAMAGE_RESISTANCE, 0, true),
                        new SmokeEffect(MobEffects.MOVEMENT_SLOWDOWN, 0, false),
                        new SmokeEffect(MobEffects.HUNGER, 0, true))));

        // Charas -- the same hash body as hashish, and the family's second signature.
        //
        // SLOW FALLING, and the deciding argument is a rarity one rather than a flavour one. Every
        // hash signature has to be matched against the vanilla source of the same effect:
        //
        //   Night Vision  golden carrot     trivial to get       <- hashish, made in bulk from waste
        //   Slow Falling  phantom membrane  three nights awake   <- charas, ~4 plants, by hand, never automatable
        //
        // The scarcity of the mod item matches the scarcity of the vanilla alternative it competes
        // with, which is what stops either being a shortcut past a gate vanilla already charges for.
        // Charas is not "rare hashish"; it is the cheap route to the effect vanilla makes you stay
        // awake for, and that is a niche it keeps for ever rather than a stage it passes through.
        // The heavy, floaty body stone made mechanical is the flavour that agrees with it.
        //
        // Flat, like every signature in the family: Night Vision has no meaningful amplifier in
        // vanilla, so hashish's is forced flat, and this one matches rather than diverging.
        //
        // Near-black, because that is what resin taken off a living plant and never dried actually
        // looks like -- oxidised as it forms. Colour follows process here and means nothing else:
        // a gold bar and a black bar can test the same, and no colour in this mod claims a number.
        context.register(CHARAS, new Strain("hempdustry.strain.charas", 0x2B2118, modelIndex(CHARAS),
                Optional.empty(), ModItems.CHARAS, Optional.empty(), 1.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.SLOW_FALLING, 0, false),
                        new SmokeEffect(MobEffects.DAMAGE_RESISTANCE, 0, true),
                        new SmokeEffect(MobEffects.MOVEMENT_SLOWDOWN, 0, false),
                        new SmokeEffect(MobEffects.HUNGER, 0, true))));

        // Filtered hashish -- HASHISH's effect list, unchanged, and half the green-out odds.
        //
        // That is the whole design and the restraint is the point: purity buys SMOOTHNESS, NOT
        // POWER. Filtration is a sieve pass at a finer mesh with the leaf pulled out, so what you
        // remove is chlorophyll and plant matter -- less bitterness, less coughing -- and never a
        // milligram more cannabinoid per hit. A cleaner grade that hit harder would be the same lie
        // as grading three colours weak-to-strong.
        //
        // Not named for a pass count. It was "Triple-Filtered" until 2026-09-09, which was wrong
        // arithmetic -- the dry road runs two passes -- but the fix is a plain name rather than
        // "Double", because a number in the name promises a ladder and purity here is one sidegrade.
        //
        // green_out_factor 2.0 doubles the 1-in-N, i.e. halves the risk. The dry re-sift takes about
        // three kief for each filtered kief, so this is a true sidegrade: you pay two thirds of your
        // kief, or an ice wash, for a gentler ride, and the effects you get are identical.
        //
        // Paler than hashish because less oxidation and less leaf really is blonder -- colour
        // follows process here as everywhere else in the family, and claims nothing about strength.
        context.register(FILTERED_HASHISH, new Strain("hempdustry.strain.filtered_hashish", 0xC9A566,
                modelIndex(FILTERED_HASHISH),
                Optional.empty(), ModItems.FILTERED_HASHISH, Optional.empty(), 2.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.NIGHT_VISION, 0, false),
                        new SmokeEffect(MobEffects.DAMAGE_RESISTANCE, 0, true),
                        new SmokeEffect(MobEffects.MOVEMENT_SLOWDOWN, 0, false),
                        new SmokeEffect(MobEffects.HUNGER, 0, true))));

        // Rosin -- the hash body with the signature stripped out, and the only smokeable in the mod
        // with nothing to explore with. That is the design, not an oversight: concentration costs
        // character, which is a real complaint about this plant and a better trade than a bigger
        // number. Its pitch is entirely economic -- one piece fills a bowl, so it is 3x the item
        // efficiency of the filtered hashish it was pressed from, and it buys that by giving up the
        // Night Vision that is the only reason anybody smokes hash in the first place.
        //
        // greenOutFactor 2.0 is inherited from that filtered hashish: purity carries.
        //
        // dosePerItem 3 is what makes one piece a whole bowl -- and, for free, what makes it
        // bong-only. PackingRecipe measures the largest entry against the device's maxDose, and only
        // the bong's is 3. A concentrate has to be vaporised off a hot surface; a rolled paper is
        // not one, and a pipe's bowl is not either.
        context.register(ROSIN, new Strain("hempdustry.strain.rosin", 0xD8A93A, modelIndex(ROSIN),
                Optional.empty(), ModItems.ROSIN, Optional.empty(), 2.0F, 3,
                List.of(
                        new SmokeEffect(MobEffects.DAMAGE_RESISTANCE, 0, true),
                        new SmokeEffect(MobEffects.MOVEMENT_SLOWDOWN, 0, false),
                        new SmokeEffect(MobEffects.HUNGER, 0, true))));

        // Scorched hemp -- the high is gone; the couch and the munchies are not.
        //
        // Re-vaping already-vaped bud is a real habit, and what comes off the second pass is mostly
        // what was never the point: the cannabinoids that survived have largely oxidised toward CBN,
        // which is far weaker than THC (its "sleepy" reputation is marketing more than evidence). So
        // it keeps the family's side effects and drops every buff. NOTHING HERE MAY EVER BE A BUFF:
        // a furnace turns any leaf into this, and a buff would make leaves a smoking material.
        //
        // Slowness does not scale, so a pipe or bong of it is the same level I as a vaporizer's --
        // more of it is just more of nothing, and more Hunger, which scales as in every strain. greenOutFactor 0 is the codec's own spelling of "never
        // greens you out" (Smoking#smoothed), and it is the honest one: there is nothing left in it
        // to overdo.
        //
        // Colour is the item's charred brown, so a packed device reads as holding exactly that.
        context.register(SCORCHED_HEMP, new Strain("hempdustry.strain.scorched_hemp", 0x614329,
                modelIndex(SCORCHED_HEMP),
                Optional.empty(), ModItems.SCORCHED_HEMP, Optional.empty(), 0.0F, 1,
                List.of(
                        new SmokeEffect(MobEffects.MOVEMENT_SLOWDOWN, 0, false),
                        new SmokeEffect(MobEffects.HUNGER, 0, true))));

        // Schwag -- the poisonous potato of the bud system, and smoked the way the potato is eaten:
        // a gamble with nothing to win. POISON, the smoke's own and not the THC's, on 60% of hits, the potato's odds, for a seventh of
        // the device's duration -- 100 ticks from a pipe, the potato's number again -- and no buff at
        // all. Poison scales like any effect but STOPS AT II, the highest survival vanilla ever
        // gives (the strong potion, the pufferfish): a bong of two is about 12 damage over seven
        // seconds, and a bong of three, whose dose past the cap buys half as long again, about 17
        // over eleven. Uncapped, a bong of three was Poison III and took a full-health player to
        // half a heart -- one arrow from dead in Hardcore, for smoking the worst thing in the mod.
        //
        // green_out_factor 0: there is nothing in it to overdo. cough_factor 0.5: stems and popping
        // seeds, twice the coughing. Hunger, scaling with the dose, as every strain.
        //
        // Colour is the item's dull brown, so a packed device reads as holding exactly that.
        context.register(SCHWAG, new Strain("hempdustry.strain.schwag", 0x8C6A3C,
                modelIndex(SCHWAG),
                Optional.empty(), ModItems.SCHWAG, Optional.empty(), 0.0F, 1,
                List.of(
                        labelled(MobEffects.POISON, 0, EffectLabel.SMOKE, SCHWAG_POISON_SHARE, false,
                                SCHWAG_POISON_CHANCE, SCHWAG_POISON_MAX_AMPLIFIER),
                        new SmokeEffect(MobEffects.HUNGER, 0, true)),
                0.5F)
                .withTraits(Strain.Traits.DEFAULT
                        .withSmokeColor(SCHWAG_SMOKE)));
    }

    /**
     * Schwag's smoke: stale hay, the colour of spoiled bud burning. It has no terpene -- the smell is
     * what spoiled -- so it names no line on a tooltip, only this colour in its smoke and vapour.
     */
    private static final int SCHWAG_SMOKE = 0xA89A6E;

    /** A pipe's 700 ticks times this is 100, the poisonous potato's Poison. */
    private static final float SCHWAG_POISON_SHARE = 1.0F / 7.0F;
    /** The poisonous potato's odds of poisoning, as vanilla's consumable component has them. */
    private static final float SCHWAG_POISON_CHANCE = 0.6F;
    /** Poison II: vanilla's own survival ceiling for the effect. */
    private static final int SCHWAG_POISON_MAX_AMPLIFIER = 1;

    /** A sheet of most likely steps, each spread by the shared spread, in phenomenon order. */
    private static Resistances resistances(Resistance dryGround, Resistance overwatering, Resistance light,
                                           Resistance mildew) {
        return new Resistances(Map.of(StressPhenomenon.DRY_GROUND, ResistanceOdds.spread(dryGround),
                StressPhenomenon.OVERWATERING, ResistanceOdds.spread(overwatering),
                StressPhenomenon.LIGHT, ResistanceOdds.spread(light),
                StressPhenomenon.MILDEW, ResistanceOdds.spread(mildew)));
    }

    /** A quality sheet: the base luck, then the weights poor, average, good, elite. */
    private static GrowQuality quality(int baseLuck, int poor, int average, int good, int elite) {
        return new GrowQuality(baseLuck, Map.of(QualityGene.POOR, poor, QualityGene.AVERAGE, average,
                QualityGene.GOOD, good, QualityGene.ELITE, elite));
    }

    /** A resin sheet: the weights very low to very rich, then the texture. */
    private static ResinSheet resin(int veryLow, int low, int average, int rich, int veryRich, ResinTexture texture) {
        return new ResinSheet(Map.of(ResinStep.VERY_LOW, veryLow, ResinStep.LOW, low, ResinStep.AVERAGE, average,
                ResinStep.RICH, rich, ResinStep.VERY_RICH, veryRich), texture);
    }

    /** An effect with its label named, its {@code scales} flag kept in step for older readers. */
    private static SmokeEffect labelled(Holder<MobEffect> effect, int baseAmplifier, EffectLabel label,
                                        float durationFactor, boolean onExhale, float chance, int maxAmplifier) {
        return new SmokeEffect(effect, baseAmplifier, label.scales(), durationFactor, onExhale, chance, maxAmplifier,
                Optional.of(label), false);
    }

    /**
     * A flat effect of the plant's own whose every bud past the first buys time, never a level (Maui
     * Wowie's Water Breathing and Dolphin's Grace, which vanilla reads at no level).
     */
    private static SmokeEffect dosedByTime(Holder<MobEffect> effect) {
        return new SmokeEffect(effect, 0, false, 1.0F, false, 1.0F, SmokeEffect.NO_CAP, Optional.of(EffectLabel.STRAIN),
                true);
    }

    private static ResourceKey<Strain> key(String name) {
        return ResourceKey.create(Strain.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, name));
    }
}
