package com.warlonmhite.hempdustry.strain;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Strain.SmokeEffect;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffect;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.warlonmhite.hempdustry.registry.DataRegistries;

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
    /** The CBD plant, Purple Kush's body. Its wild flower is a flower of its own, Purple Kush's kind, in flower forests here. */
    public static final ResourceKey<Strain> CHERRY_WINE = key("cherry_wine");
    /** The woodland mansion's plant, Purple Kush's body, touchy about its light. Its wild flower opens at night, and grows nowhere here. */
    public static final ResourceKey<Strain> WHITE_WIDOW = key("white_widow");
    /**
     * The cannabinoid-free plant, Purple Kush's body with the fibre family's outline. It has no wild
     * plant: its {@code flower} is its own crop, which the world never generates, and it is found as a
     * sport of ripe Industrial Hemp and in shipwrecks' stores.
     */
    public static final ResourceKey<Strain> DUD_WEED = key("dud_weed");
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
            ImmutableList.of(INDICA, SATIVA, HASHISH, CHARAS, FILTERED_HASHISH, ROSIN, BELDIA, WARPED_KUSH, RUDERALIS,
                    CRIMSON, ENDER_HAZE, CHERRY_WINE, WHITE_WIDOW, DUD_WEED, MAUI_WOWIE);

    /**
     * The index of Echo OG, the Ancient City's strain, which this Minecraft has no home for. Its number stays
     * empty here, so every strain after it wears the same number, and the same art, on every version.
     */
    private static final int ECHO_OG_MODEL_INDEX = 15;

    /** First {@code model_index} this mod claims for its own art. */
    public static final int RESERVED_MODEL_INDEX_MIN = 1;
    /** Last {@code model_index} this mod claims. Generous on purpose — it costs nothing to reserve. */
    public static final int RESERVED_MODEL_INDEX_MAX = 99;
    /** First {@code model_index} another mod may use for art of its own. */
    public static final int THIRD_PARTY_MODEL_INDEX_MIN = 100;

    /**
     * The registry itself is registered with the other datapack registries, before anything else
     * ({@link Hempdustry#registerDynamicRegistries}).
     */
    public static void registerStrains() {
        // Checked once, at startup: a datapack is exactly where a clashing index comes from. On this version
        // /reload reads the strains again, and those are not checked until the next start.
        Services.EVENTS.onServerStarted(server -> validateModelIndices(DataRegistries.of(server)));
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
        int position = BUILT_IN.indexOf(key);
        if (position < 0) {
            return 0;
        }
        int index = position + RESERVED_MODEL_INDEX_MIN;
        return index < ECHO_OG_MODEL_INDEX ? index : index + 1;
    }

    /** The registry id's path — {@code indica} — which is what texture and recipe names are built on. */
    public static String id(ResourceKey<Strain> key) {
        return key.location().getPath();
    }

    /** A pipe's 700 ticks times this is 100, the poisonous potato's Poison. */
    private static final float SCHWAG_POISON_SHARE = 1.0F / 7.0F;
    /** The poisonous potato's odds of poisoning, as vanilla's consumable component has them. */
    private static final float SCHWAG_POISON_CHANCE = 0.6F;
    /** Poison II: vanilla's own survival ceiling for the effect. */
    private static final int SCHWAG_POISON_MAX_AMPLIFIER = 1;

    /** A sheet of most likely steps, each spread by the shared spread, in phenomenon order. */
    private static Resistances resistances(Resistance dryGround, Resistance overwatering, Resistance light,
                                           Resistance mildew) {
        return new Resistances(ImmutableMap.of(StressPhenomenon.DRY_GROUND, ResistanceOdds.spread(dryGround),
                StressPhenomenon.OVERWATERING, ResistanceOdds.spread(overwatering),
                StressPhenomenon.LIGHT, ResistanceOdds.spread(light),
                StressPhenomenon.MILDEW, ResistanceOdds.spread(mildew)));
    }

    /** A quality sheet: the base luck, then the weights poor, average, good, elite. */
    private static GrowQuality quality(int baseLuck, int poor, int average, int good, int elite) {
        return new GrowQuality(baseLuck, ImmutableMap.of(QualityGene.POOR, poor, QualityGene.AVERAGE, average,
                QualityGene.GOOD, good, QualityGene.ELITE, elite));
    }

    /** A resin sheet: the weights very low to very rich, then the texture. */
    private static ResinSheet resin(int veryLow, int low, int average, int rich, int veryRich, ResinTexture texture) {
        return new ResinSheet(ImmutableMap.of(ResinStep.VERY_LOW, veryLow, ResinStep.LOW, low, ResinStep.AVERAGE, average,
                ResinStep.RICH, rich, ResinStep.VERY_RICH, veryRich), texture);
    }

    /** An effect with its label named, its {@code scales} flag kept in step for older readers. */
    private static SmokeEffect labelled(MobEffect effect, int baseAmplifier, EffectLabel label,
                                        float durationFactor, boolean onExhale, float chance, int maxAmplifier) {
        return new SmokeEffect(effect, baseAmplifier, label.scales(), durationFactor, onExhale, chance, maxAmplifier,
                Optional.of(label), false);
    }

    /**
     * A flat effect of the plant's own whose every bud past the first buys time, never a level (Maui
     * Wowie's Water Breathing and Dolphin's Grace, which vanilla reads at no level).
     */
    private static SmokeEffect dosedByTime(MobEffect effect) {
        return new SmokeEffect(effect, 0, false, 1.0F, false, 1.0F, SmokeEffect.NO_CAP, Optional.of(EffectLabel.STRAIN),
                true);
    }

    private static ResourceKey<Strain> key(String name) {
        return ResourceKey.create(Strain.REGISTRY_KEY, new ResourceLocation(Hempdustry.MOD_ID, name));
    }
}
