package com.warlonmhite.hempdustry.balance;

import com.warlonmhite.hempdustry.util.Codecs;
import com.warlonmhite.hempdustry.strain.EffectLabel;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.item.custom.EdibleEffects;
import com.warlonmhite.hempdustry.item.custom.Quality;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.util.Random;
import com.github.bsideup.jabel.Desugar;

/**
 * What an edible does, as data: {@code data/<namespace>/hempdustry/edible/default.json}. One bundle
 * for every edible, because edibles are strain-agnostic — decarboxylation is where a strain's
 * identity ends, and the cannabutter carries none.
 *
 * <p>Every per-tier list has exactly four entries, tier I first. The tier is an effect amplifier and
 * a block state on the Space Cake, so it is the one thing here a datapack cannot widen.
 * {@link EdibleEffects} turns this into effects, and keeps the reasoning behind the built-in numbers.
 */
@Desugar
public record EdibleBundle(Qualities qualities, List<Float> tierShare, List<Effect> effects) {

    /**
     * When an edible of one quality kicks in: never before {@code min}, never after {@code max}, and
     * most often at {@code mode}. The roll is a triangle over the three, so every tick of the window
     * can come up and the odds thin out evenly towards both ends -- a mode well short of {@code max}
     * is the long late tail an edible is known for.
     */
    @Desugar
    public record Onset(int minTicks, int modeTicks, int maxTicks) {
        public static final Codec<Onset> CODEC = Codecs.validate(RecordCodecBuilder.<Onset>create(instance -> instance.group(
                Codecs.POSITIVE_INT.fieldOf("min").forGetter(Onset::minTicks),
                Codecs.POSITIVE_INT.fieldOf("mode").forGetter(Onset::modeTicks),
                Codecs.POSITIVE_INT.fieldOf("max").forGetter(Onset::maxTicks)
        ).apply(instance, Onset::new)), onset -> onset.minTicks() <= onset.modeTicks()
                && onset.modeTicks() <= onset.maxTicks()
                ? DataResult.success(onset)
                : DataResult.error("onset_ticks wants min <= mode <= max"));

        /** One roll of the triangle, in ticks. */
        public int roll(Random random) {
            if (maxTicks == minTicks) {
                return minTicks;
            }
            double width = maxTicks - minTicks;
            double u = random.nextDouble();
            double rising = (modeTicks - minTicks) / width;
            double ticks = u < rising
                    ? minTicks + Math.sqrt(u * width * (modeTicks - minTicks))
                    : maxTicks - Math.sqrt((1 - u) * width * (maxTicks - modeTicks));
            // Mth.clamp's long form, written out: on 1.16.5 it is client-only, and a dedicated server has none.
            long rounded = Math.round(ticks);
            return (int) (rounded < minTicks ? minTicks : Math.min(rounded, maxTicks));
        }
    }

    /** One quality: when it kicks in, and how long a tier-IV high lasts. */
    @Desugar
    public record Grade(Onset onset, int durationTicks) {
        public static final Codec<Grade> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Onset.CODEC.fieldOf("onset_ticks").forGetter(Grade::onset),
                Codecs.POSITIVE_INT.fieldOf("duration_ticks").forGetter(Grade::durationTicks)
        ).apply(instance, Grade::new));
    }

    /** All four qualities, each written out: an edible of any quality has to know what it does. */
    @Desugar
    public record Qualities(Grade rough, Grade standard, Grade clean, Grade perfect) {
        public static final Codec<Qualities> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Grade.CODEC.fieldOf("rough").forGetter(Qualities::rough),
                Grade.CODEC.fieldOf("standard").forGetter(Qualities::standard),
                Grade.CODEC.fieldOf("clean").forGetter(Qualities::clean),
                Grade.CODEC.fieldOf("perfect").forGetter(Qualities::perfect)
        ).apply(instance, Qualities::new));

        public Grade of(Quality quality) {
            return switch (quality) {
                case ROUGH -> rough;
                case STANDARD -> standard;
                case CLEAN -> clean;
                case PERFECT -> perfect;
            };
        }
    }

    /**
     * One effect of the bundle. It lands {@code arrives_ticks} after the edible kicks in and lasts to
     * the end of the high, so everything ends together, unless it has a length of its own per tier.
     * {@code amplifier_by_quality} replaces the per-tier amplifiers for the qualities it names.
     *
     * <p>{@code labels} names what the effect answers to: {@code thc} (every 2.1 effect, the default)
     * takes the butter's THC tier, {@code cbd} its CBD tier, flat at level I. An effect with both
     * comes from whichever tier gives it the longer run, never from the two added together.
     */
    @Desugar
    public record Effect(MobEffect effect, List<Integer> amplifierByTier, int arrivesTicks,
                         Optional<List<Integer>> durationByTier, Map<Quality, List<Integer>> amplifierByQuality,
                         List<EffectLabel> labels) {

        /** An effect written before labels: the THC's, as every 2.1 effect was. */
        public Effect(MobEffect effect, List<Integer> amplifierByTier, int arrivesTicks,
                      Optional<List<Integer>> durationByTier, Map<Quality, List<Integer>> amplifierByQuality) {
            this(effect, amplifierByTier, arrivesTicks, durationByTier, amplifierByQuality, ImmutableList.of(EffectLabel.THC));
        }

        public boolean answers(EffectLabel label) {
            return labels.contains(label);
        }

        private static final Codec<List<Integer>> AMPLIFIERS =
                Codecs.listOf(Codec.intRange(0, 255), EdibleEffects.MAX_TIER, EdibleEffects.MAX_TIER);
        private static final Codec<List<Integer>> TICKS =
                Codecs.listOf(Codecs.POSITIVE_INT, EdibleEffects.MAX_TIER, EdibleEffects.MAX_TIER);

        public static final Codec<Effect> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Registry.MOB_EFFECT.fieldOf("effect").forGetter(Effect::effect),
                AMPLIFIERS.fieldOf("amplifier_by_tier").forGetter(Effect::amplifierByTier),
                Codecs.NON_NEGATIVE_INT.fieldOf("arrives_ticks").forGetter(Effect::arrivesTicks),
                Codecs.optionalField(TICKS, "duration_by_tier").forGetter(Effect::durationByTier),
                Codecs.optionalField(Codec.unboundedMap(Quality.CODEC, AMPLIFIERS), "amplifier_by_quality", ImmutableMap.of())
                        .forGetter(Effect::amplifierByQuality),
                Codecs.optionalField(EffectLabel.CODEC.listOf(), "labels", ImmutableList.of(EffectLabel.THC)).forGetter(Effect::labels)
        ).apply(instance, Effect::new));

        /** The amplifier at {@code tierIndex} (tier I is 0) for an edible of {@code quality}. */
        public int amplifier(int tierIndex, Quality quality) {
            return amplifierByQuality.getOrDefault(quality, amplifierByTier).get(tierIndex);
        }
    }

    public static final ResourceKey<Registry<EdibleBundle>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(new ResourceLocation(Hempdustry.MOD_ID, "edible"));

    public static final ResourceKey<EdibleBundle> DEFAULT =
            ResourceKey.create(REGISTRY_KEY, new ResourceLocation(Hempdustry.MOD_ID, "default"));

    public static final Codec<EdibleBundle> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Qualities.CODEC.fieldOf("qualities").forGetter(EdibleBundle::qualities),
            Codecs.listOf(Codecs.POSITIVE_FLOAT, EdibleEffects.MAX_TIER, EdibleEffects.MAX_TIER)
                    .fieldOf("tier_share").forGetter(EdibleBundle::tierShare),
            Effect.CODEC.listOf().fieldOf("effects").forGetter(EdibleBundle::effects)
    ).apply(instance, EdibleBundle::new));

    /**
     * The built-in bundle: 2.0.1's effects and durations, 2.1's onsets.
     *
     * <ul>
     *   <li><b>Onset</b> (2.1): the worse the batch, the wider the window and the later it most
     *       likely lands. Perfect is 87 to 93 s, around 90; Clean 1:05 to 2:15, most likely 1:30;
     *       Standard 0:55 to 3:15, most likely 1:40; Rough 0:45 to 4:20, most likely 2:00 -- it can
     *       catch you early or keep you waiting, which is the edible's own trap. A good batch buys
     *       certainty and an earlier come-up, never a stronger one. Until 2.1 every quality shared
     *       one centre and a clamp, which piled a tenth of Rough's rolls onto the window's first
     *       tick and never reached its last fifteen seconds.</li>
     *   <li><b>Duration</b> is anchored on vanilla's potions, not on a real-world ratio: Rough lasts a
     *       plain potion's 3:00, Perfect an extended one's 8:00. Tiers I to IV take 62.5, 75, 87.5
     *       and 100% of it — what a stronger butter buys, now that the levels mostly stay put.</li>
     *   <li><b>The ramp</b>, from the moment it kicks in: Slowness alone and first, the tell that it
     *       has started; Absorption and Resistance at +8 s; the munchies at +20 s, to the end;
     *       Regeneration I last, at +30 s, for 5 to 20 s by tier (5 s is the golden apple's).
     *       Perfect butter's Slowness never passes I. Absorption asks for the tier and the config's
     *       {@code maxBuffLevel} stops it, at II by default.</li>
     *   <li><b>Labels</b> (2.2): Slowness and Regeneration answer THC and CBD -- somnolence is the
     *       commonest effect of purified CBD, and Regeneration is the game's shortcut for its
     *       reputation -- so CBD butter gives Slowness I and Regeneration I and nothing else: no
     *       munchies, no high. Absorption, Resistance and Hunger are the THC's alone.</li>
     * </ul>
     */
    public static final EdibleBundle BUILT_IN = new EdibleBundle(
            new Qualities(new Grade(new Onset(900, 2400, 5200), 3600), new Grade(new Onset(1100, 2000, 3900), 5400),
                    new Grade(new Onset(1300, 1800, 2700), 7200), new Grade(new Onset(1740, 1800, 1860), 9600)),
            ImmutableList.of(0.625F, 0.75F, 0.875F, 1.0F),
            ImmutableList.of(
                    new Effect(MobEffects.MOVEMENT_SLOWDOWN, ImmutableList.of(0, 0, 1, 1), 0, Optional.empty(),
                            ImmutableMap.of(Quality.PERFECT, ImmutableList.of(0, 0, 0, 0)), ImmutableList.of(EffectLabel.THC, EffectLabel.CBD)),
                    new Effect(MobEffects.ABSORPTION, ImmutableList.of(0, 1, 2, 3), 160, Optional.empty(), ImmutableMap.of()),
                    new Effect(MobEffects.DAMAGE_RESISTANCE, ImmutableList.of(0, 0, 0, 0), 160, Optional.empty(), ImmutableMap.of()),
                    new Effect(MobEffects.HUNGER, ImmutableList.of(0, 0, 0, 0), 400, Optional.empty(), ImmutableMap.of()),
                    new Effect(MobEffects.REGENERATION, ImmutableList.of(0, 0, 0, 0), 600,
                            Optional.of(ImmutableList.of(100, 200, 300, 400)), ImmutableMap.of(),
                            ImmutableList.of(EffectLabel.THC, EffectLabel.CBD))));

    /** The bundle every edible gives in this world. */
    public static EdibleBundle of(HolderLookup.Provider registries) {
        return ModBalance.entry(registries, REGISTRY_KEY, DEFAULT, BUILT_IN);
    }
}
