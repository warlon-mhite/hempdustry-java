package com.warlonmhite.hempdustry.strain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.Encoder;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.util.Codecs;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.strain.internal.Dosing;
import com.warlonmhite.hempdustry.strain.internal.FileFields;
import java.util.Objects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import com.warlonmhite.hempdustry.registry.Holder;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.Registry;
import com.mojang.serialization.DataResult;
import com.warlonmhite.hempdustry.component.StackRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import java.util.Random;
import com.github.bsideup.jabel.Desugar;

/**
 * A smokeable material and what it does: what packs into a device, its colour, and the effects one
 * hit applies. For a plant strain that is buds, seeds and a wild flower; for hashish it is the
 * product alone.
 *
 * <h2>This is a datapack registry, not an enum</h2>
 *
 * Strains live in {@code data/<namespace>/hempdustry/strain/<id>.json} and load into the synced
 * dynamic registry {@link #REGISTRY_KEY}. A server owner rebalances what a strain does by shipping a
 * datapack and restarting — a dynamic registry is read once, when the world opens, and
 * {@code /reload} does not touch it — with no config file, and <b>the definitions reach clients for
 * free</b> because the registry is registered with {@code DynamicRegistries.registerSynced}.
 *
 * <p><b>That path has {@code hempdustry} in it twice for the mod's own strains, and that is correct.</b>
 * {@code RegistryDataLoader} builds a dynamic registry's directory from the registry id: a vanilla
 * registry like {@code minecraft:worldgen/biome} gets {@code worldgen/biome}, but any registry
 * outside the {@code minecraft} namespace gets {@code <namespace>/<path>}. So the folder is
 * {@code hempdustry/strain}, and it sits under whichever pack namespace owns the file — giving
 * {@code data/hempdustry/hempdustry/strain/indica.json} for ours and
 * {@code data/yourpack/hempdustry/strain/whatever.json} for a third party's. A file at
 * {@code data/<namespace>/strain/} is simply never read, and <b>nothing logs a complaint</b> — the
 * strain just silently does not exist, which is a miserable thing to debug.
 *
 * <p>This is the shape vanilla moved enchantments to in 1.21, and the one this mod already used for
 * its paintings and jukebox songs. See {@code roadmap.md} D14 for the decision and its costs.
 *
 * <p><b>It buys editing, not turnkey new strains.</b> A genuinely new strain still needs seeds, buds,
 * a crop block, textures, models and recipes — all code and assets, and the spliff and packing
 * recipes are datagen'd per strain. A datapack can add an entry that reuses existing items; it
 * cannot conjure one from nothing. {@link ModStrains#BUILT_IN} is the list the mod ships art for.
 *
 * <h2>Effects are data, and dose is the amplifier</h2>
 *
 * A strain owns <em>what</em> it does; the device owns <em>how long</em>, and the <em>dose</em> (how
 * many buds went in) owns how strongly:
 *
 * <pre>
 *   amplifier = baseAmplifier + (dose - 1)      // for effects that scale
 *   duration  = the device's own duration       // never touched by dose
 * </pre>
 *
 * <p><b>Duration deliberately does not shrink as the amplifier rises</b>, which is where this departs
 * from vanilla's glowstone rule. That rule works for potions because a potion is single-signed — all
 * buff or all debuff. A strain is a <em>bundle</em> of both (Purple Kush is Resistance <i>and</i>
 * Mining Fatigue), so halving the duration would shorten the penalty too and dosing would partly
 * reward itself. The brake is instead that <b>dose amplifies the debuff as well</b>.
 *
 * <p>Effects flagged {@code scales = false} sit out of that. Hunger used to be one, flat at level I
 * however much you smoked; it scales since 2.0.1, because a flat Hunger I cost a bong of three about
 * one food point, all of it saturation, and a fed player never saw it.
 *
 * <p>The amplifier here is what the strain asks for. {@code EffectPolicy} then stops a buff at
 * {@code maxBuffLevel} and leaves a cost alone, so a dose of three is II of the good part and III of
 * the price.
 *
 * <h2>{@code model_index} is why this is safe for the art</h2>
 *
 * Per-strain art is model overrides keyed on the {@code hempdustry:strain} item property, which used
 * to be the enum's {@code ordinal() + 1}. <b>Registry iteration order is not guaranteed stable</b>,
 * so an ordinal-shaped index would eventually show one strain's texture on another's spliff — a
 * client-side failure that is visual rather than loud. The index therefore lives <em>in the data</em>
 * and is read straight off the entry.
 *
 * <p><b>{@code 0} is the normal value and means "no art of my own"</b>: such a strain takes the
 * shared look and is told apart by its {@link #color}. A non-zero index says "I ship bespoke art at
 * this slot", which is the rarer case and the one {@link ModStrains} splits into reserved ranges.
 * <em>Whether</em> a device is loaded at all is a separate property, {@code hempdustry:packed} —
 * these were once the same number and that was a bug.
 *
 * <p>Display names live in the lang files under the {@code translation_key} each entry names; the
 * folk sativa/indica <em>effect</em> split is genre furniture, not botany: genetic studies find no
 * consistent difference between what is sold under the two labels.
 *
 * <h2>This codec is a public contract</h2>
 *
 * Every field below is read out of JSON that <b>someone else may have written</b> — a server owner's
 * datapack, another mod's data, a pack shipped by a third party. Once 2.0.0 is out, that shape is
 * frozen in the same way a registry id is:
 *
 * <ul>
 *   <li><b>Any field added later must be {@code optionalFieldOf} with a default.</b> A new required
 *       field silently invalidates every strain JSON already in the wild, and the failure surfaces as
 *       a world that will not load rather than as anything naming the mod that changed.</li>
 *   <li><b>No field may be removed or renamed</b>, and none may narrow what it accepts. Widening is
 *       fine.</li>
 *   <li>The same applies to {@link SmokeEffect}, which is nested inside this one.</li>
 * </ul>
 *
 * The same promise covers every id, tag and data shape a released build had, and the game tests
 * fail on any of them going missing.
 *
 * <h2>The code shape: 2.1's ten fields and one traits block</h2>
 *
 * The record's components are the ten 2.1 shipped and {@link Traits}, which holds everything a strain
 * gained since: chemotype, terpene, smoke and jar colours, and the sheets its plants roll from. A trait
 * added later goes inside {@link Traits} as one more accessor and one more {@code with} method, so this
 * record never needs another component or constructor. Every set of genes in it is a map keyed by what
 * each entry is (a phenomenon, a band, a step), never a field per entry, so a gene added later (a fifth
 * phenomenon) is one more key. Build a strain with 2.1's constructor and {@link #withTraits}.
 *
 * <p>The types reachable from here are facts: what a strain is, and what a stack or a load carries. The
 * rules that act on them (how a plant rolls its genes, what a tier or a band does in the bowl, how a batch
 * mixes) live in {@code com.warlonmhite.hempdustry.strain.internal}, which is not API and may change in any
 * release; the breeding update replaces the rolls with inheritance.
 *
 * <h2>A strain may have no registry id</h2>
 *
 * A strain is a sheet. From the breeding update a cross writes a new one, carried by its seeds and buds,
 * that no registry lists. <b>Never assume a {@code Holder<Strain>} has an id</b>: read the strain off
 * {@code value()}, test a known one with {@code is(key)}, which is false for a strain with none, and never
 * {@code unwrapKey().get()}. What a load of such a strain does is the same as its registered twin's
 * already; what cannot be done yet is keep one: a stack writes and sends its strain by id ({@link #ENTRY_CODEC},
 * {@link #ENTRY_PACKET_CODEC}), and both refuse a strain without. They change with the breeding update, before an
 * id-less strain can reach a stack.
 *
 * <h2>A strain is a smokeable material, not necessarily a plant</h2>
 *
 * <b>{@code seeds} and {@code flower} are optional, and {@code buds} is not.</b> Every entry names
 * the item that packs into a spliff, pipe or bong; only the ones that <em>grew on a plant</em> have
 * a seed to sow and a wild flower to find. Hashish, charas and filtered hashish are the strainless
 * ones: sifting keeps the trichome heads and throws the plant away, and a trichome head is a
 * trichome head whichever plant grew it. Their identity is the product's, which is how hash is
 * actually named and sold — by region and method, never by cultivar.
 *
 * <p><b>{@code wildFlower().isPresent()} is therefore the predicate for "this grew on a plant"</b>, and
 * it is the one every guard in the mod keys on: the creative tab's seed and flower runs, the grass
 * seed pools, {@code #hempdustry:siftable/flower}, and the plain spliff recipes. One predicate, and
 * anything hash-shaped added later is covered by it for free.
 *
 * <p>The two fields are {@code seedItem} and {@code wildFlower} in code, though their JSON keys are
 * still {@code seeds} and {@code flower}: 2.0 shipped {@code seeds()} and {@code flower()} returning
 * a plain item and block, and an addon compiled against 2.0 links against exactly those. They are
 * kept below as deprecated bridges, beside 2.0's constructor and {@link #effects(int, int)}.
 *
 * @param translationKey  lang key for the display name, e.g. {@code hempdustry.strain.indica}
 * @param color           packed device / spliff tint, the way a potion tints its liquid layer
 * @param modelIndex      stable art index; {@code 0} means "no art of its own"
 * @param seedItem        the seed item that plants this strain's crop, if it is a plant at all
 * @param buds            the item that packs into a spliff, pipe or bong. Every strain has one
 * @param wildFlower      the wild flower that drops this strain's seeds, if it is a plant at all. Warped
 *                        Kush's is its own crop block, which the world generates ripe
 * @param greenOutFactor  divides the green-out odds; {@code 2.0} halves the risk. Purity buys
 *                        smoothness, never power — see {@code hashish.md} §4
 * @param dosePerItem     how much dose <em>one</em> of {@link #buds} is worth when packed. Almost
 *                        always {@code 1}: a bud is a bud. Rosin is {@code 3}, because a dab is not
 *                        a step on a ladder — one piece <em>is</em> the bowl. See
 *                        {@code PackingRecipe}, where the device's {@code maxDose} is what then
 *                        makes a concentrate bong-only without a rule having to say so
 * @param smokeEffects    what one hit applies, before dose scaling
 * @param coughFactor     widens the device's cough odds the way {@code greenOutFactor} widens the
 *                        green-out's: {@code 2.0} halves them, {@code 0.5} doubles them. Beldía's
 *                        harsh leafy smoke is the {@code 0.5}. The cough is a sound, so this is
 *                        flavour rather than balance
 * @param traits          everything a strain gained after 2.1, in one block that grows (see {@link Traits}): its
 *                        chemotype, terpene, smoke and jar colours, and the sheets its plants roll at planting
 */
@Desugar
public record Strain(String translationKey, int color, int modelIndex,
                     Optional<Item> seedItem, Item buds, Optional<Block> wildFlower,
                     float greenOutFactor, int dosePerItem, List<SmokeEffect> smokeEffects,
                     float coughFactor, Traits traits) {

    /** 2.1's constructor: a strain with the default {@link Traits}, as every strain 2.1 wrote reads. */
    public Strain(String translationKey, int color, int modelIndex,
                  Optional<Item> seedItem, Item buds, Optional<Block> wildFlower,
                  float greenOutFactor, int dosePerItem, List<SmokeEffect> smokeEffects,
                  float coughFactor) {
        this(translationKey, color, modelIndex, seedItem, buds, wildFlower, greenOutFactor, dosePerItem, smokeEffects,
                coughFactor, Traits.DEFAULT);
    }

    /** Every strain written before {@code cough_factor} existed coughs like the device does. */
    public Strain(String translationKey, int color, int modelIndex,
                  Optional<Item> seedItem, Item buds, Optional<Block> wildFlower,
                  float greenOutFactor, int dosePerItem, List<SmokeEffect> smokeEffects) {
        this(translationKey, color, modelIndex, seedItem, buds, wildFlower, greenOutFactor, dosePerItem, smokeEffects, 1.0F);
    }

    /**
     * 2.0's constructor: a plant strain, smoothing and coughing like its device, one dose a bud.
     *
     * @deprecated kept so an addon built against 2.0 still links; use the canonical constructor
     */
    @Deprecated
    public Strain(String translationKey, int color, int modelIndex,
                  Item seeds, Item buds, Block flower, List<SmokeEffect> smokeEffects) {
        this(translationKey, color, modelIndex, Optional.ofNullable(seeds), buds, Optional.ofNullable(flower),
                1.0F, 1, smokeEffects);
    }

    /**
     * 2.0's accessor. Air for a strain that never grew on a plant, which 2.0 never had.
     *
     * @deprecated kept so an addon built against 2.0 still links; use {@link #seedItem()}
     */
    @Deprecated
    public Item seeds() {
        return seedItem.orElse(Items.AIR);
    }

    /**
     * 2.0's accessor. Air for a strain that never grew on a plant, which 2.0 never had.
     *
     * @deprecated kept so an addon built against 2.0 still links; use {@link #wildFlower()}
     */
    @Deprecated
    public Block flower() {
        return wildFlower.orElse(Blocks.AIR);
    }

    /** This strain with {@code traits} in place of its own. */
    public Strain withTraits(Traits traits) {
        return new Strain(translationKey, color, modelIndex, seedItem, buds, wildFlower, greenOutFactor, dosePerItem,
                smokeEffects, coughFactor, traits);
    }

    /**
     * Everything a strain gained after 2.1, in one block that grows: a trait added later is one more field here,
     * read through one more accessor and set through one more {@code with} method, so neither {@link Strain} nor
     * this class ever needs another constructor. Start from {@link #DEFAULT}, what a strain naming none of them
     * reads as, and set what differs:
     *
     * <pre>{@code
     * Strain.Traits.DEFAULT.withChemotype(Chemotype.BALANCED).withTerpene(Terpene.MYRCENE)
     * }</pre>
     *
     * <p>In a strain file every trait keeps its own key: {@code chemotype}, {@code terpene}, {@code smoke_color},
     * {@code potency} and {@code jar_color} at the top level, and what a plant rolls at planting in the
     * {@code plant} object ({@code grow_quality}, {@code resistances}, {@code resin}). Every key is optional.
     *
     * <p>Every value is a fact about the strain, read the same way whether the strain is one of the mod's, a
     * datapack's, or (from the breeding update) a bred one written on a seed.
     */
    public static final class Traits {
        /** A strain that names no trait: THC-dominant, no terpene, its own colour everywhere, the default sheets. */
        public static final Traits DEFAULT = new Traits(Chemotype.THC_DOMINANT, Optional.empty(), Optional.empty(),
                Potency.DEFAULT, Optional.empty(), GrowQuality.DEFAULT, Resistances.DEFAULT, ResinSheet.DEFAULT);

        private final Chemotype chemotype;
        private final Optional<ResourceKey<Terpene>> terpene;
        private final Optional<Integer> smokeColor;
        private final Potency potency;
        private final Optional<Integer> jarColour;
        private final GrowQuality quality;
        private final Resistances resistances;
        private final ResinSheet resin;

        private Traits(Chemotype chemotype, Optional<ResourceKey<Terpene>> terpene, Optional<Integer> smokeColor,
                       Potency potency, Optional<Integer> jarColour, GrowQuality quality, Resistances resistances,
                       ResinSheet resin) {
            this.chemotype = Objects.requireNonNull(chemotype, "chemotype");
            this.terpene = Objects.requireNonNull(terpene, "terpene");
            this.smokeColor = Objects.requireNonNull(smokeColor, "smokeColor");
            this.potency = Objects.requireNonNull(potency, "potency");
            this.jarColour = Objects.requireNonNull(jarColour, "jarColour");
            this.quality = Objects.requireNonNull(quality, "quality");
            this.resistances = Objects.requireNonNull(resistances, "resistances");
            this.resin = Objects.requireNonNull(resin, "resin");
        }

        /**
         * What the plant makes, THC, CBD, both or neither (see {@link Chemotype}). A bud's and a seed's chemotype is
         * always their strain's; everything else from the plant is stamped with it as it drops. THC-dominant when
         * the file names none.
         */
        public Chemotype chemotype() {
            return chemotype;
        }

        /**
         * The terpene its smell is known for (see {@link Terpene}), if any, by key: a strain naming a terpene the
         * world does not define still loads, and smokes plain. A cosmetic: it changes nothing the strain does.
         */
        public Optional<ResourceKey<Terpene>> terpene() {
            return terpene;
        }

        /** The colour its smoke takes, RGB, when it is not its terpene's: schwag has no terpene and smokes stale hay. */
        public Optional<Integer> smokeColor() {
            return smokeColor;
        }

        /**
         * Its potency sheet (see {@link Potency}): a mid bud's worth at the oven and the odds of each band a plant
         * rolls. Read only for the buds of a plant.
         */
        public Potency potency() {
            return potency;
        }

        /**
         * The colour of its buds' pistils in a Stash Jar, RGB, when it is not the strain's own {@code color}: a
         * strain whose colour would vanish on a green bud names another.
         */
        public Optional<Integer> jarColour() {
            return jarColour;
        }

        /** Its quality sheet: the base luck of its harvests and the odds of each quality gene a plant rolls. */
        public GrowQuality quality() {
            return quality;
        }

        /** Its resistance sheet: the odds of each resistance step a plant rolls, per phenomenon. */
        public Resistances resistances() {
            return resistances;
        }

        /** Its resin: the odds of each resin step a plant rolls, and the texture that decides where a rich one pays. */
        public ResinSheet resin() {
            return resin;
        }

        public Traits withChemotype(Chemotype chemotype) {
            return new Traits(chemotype, terpene, smokeColor, potency, jarColour, quality, resistances, resin);
        }

        public Traits withTerpene(ResourceKey<Terpene> terpene) {
            return new Traits(chemotype, Optional.of(terpene), smokeColor, potency, jarColour, quality, resistances, resin);
        }

        /** These traits with no terpene: the strain smokes plain, unless it names a smoke colour of its own. */
        public Traits withoutTerpene() {
            return new Traits(chemotype, Optional.empty(), smokeColor, potency, jarColour, quality, resistances, resin);
        }

        public Traits withSmokeColor(int rgb) {
            return new Traits(chemotype, terpene, Optional.of(rgb), potency, jarColour, quality, resistances, resin);
        }

        /** These traits with no smoke colour of their own: the smoke takes its terpene's colour, if it has one. */
        public Traits withoutSmokeColor() {
            return new Traits(chemotype, terpene, Optional.empty(), potency, jarColour, quality, resistances, resin);
        }

        public Traits withPotency(Potency potency) {
            return new Traits(chemotype, terpene, smokeColor, potency, jarColour, quality, resistances, resin);
        }

        public Traits withJarColour(int rgb) {
            return new Traits(chemotype, terpene, smokeColor, potency, Optional.of(rgb), quality, resistances, resin);
        }

        /** These traits with no jar colour of their own: the pistils in a Stash Jar take the strain's {@code color}. */
        public Traits withoutJarColour() {
            return new Traits(chemotype, terpene, smokeColor, potency, Optional.empty(), quality, resistances, resin);
        }

        public Traits withQuality(GrowQuality quality) {
            return new Traits(chemotype, terpene, smokeColor, potency, jarColour, quality, resistances, resin);
        }

        public Traits withResistances(Resistances resistances) {
            return new Traits(chemotype, terpene, smokeColor, potency, jarColour, quality, resistances, resin);
        }

        public Traits withResin(ResinSheet resin) {
            return new Traits(chemotype, terpene, smokeColor, potency, jarColour, quality, resistances, resin);
        }

        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof Traits that
                    && chemotype == that.chemotype && terpene.equals(that.terpene)
                    && smokeColor.equals(that.smokeColor) && potency.equals(that.potency)
                    && jarColour.equals(that.jarColour) && quality.equals(that.quality)
                    && resistances.equals(that.resistances) && resin.equals(that.resin);
        }

        @Override
        public int hashCode() {
            return Objects.hash(chemotype, terpene, smokeColor, potency, jarColour, quality, resistances, resin);
        }

        @Override
        public String toString() {
            return "Traits[chemotype=" + chemotype + ", terpene=" + terpene + ", smokeColor=" + smokeColor
                    + ", potency=" + potency + ", jarColour=" + jarColour + ", quality=" + quality
                    + ", resistances=" + resistances + ", resin=" + resin + "]";
        }

        /** The file's {@code plant} object: what a plant of the strain rolls at planting. */
        @Desugar
        private record PlantSheets(GrowQuality quality, Resistances resistances, ResinSheet resin) {
            static final PlantSheets DEFAULT = new PlantSheets(GrowQuality.DEFAULT, Resistances.DEFAULT, ResinSheet.DEFAULT);

            static final Codec<PlantSheets> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    FileFields.written(GrowQuality.CODEC, "grow_quality", GrowQuality.DEFAULT).forGetter(PlantSheets::quality),
                    // Always written, as every key here: the spread round neutral is also what four "neutral"s read
                    // as, so a strain neutral on every phenomenon would otherwise lose its sheet from its file.
                    FileFields.written(Resistances.CODEC, "resistances", Resistances.DEFAULT).forGetter(PlantSheets::resistances),
                    FileFields.written(ResinSheet.CODEC, "resin", ResinSheet.DEFAULT).forGetter(PlantSheets::resin)
            ).apply(instance, PlantSheets::new));
        }

        /** The traits' keys in a strain file, beside 2.1's. */
        static final MapCodec<Traits> FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
                FileFields.written(Chemotype.CODEC, "chemotype", Chemotype.THC_DOMINANT).forGetter(Traits::chemotype),
                // By key, looked up when used: a strain naming a terpene the world does not define still
                // loads, and smokes plain.
                Codecs.optionalField(Codecs.key(Terpene.REGISTRY_KEY), "terpene").forGetter(Traits::terpene),
                Codecs.optionalField(Codec.INT, "smoke_color").forGetter(Traits::smokeColor),
                FileFields.written(Potency.CODEC, "potency", Potency.DEFAULT).forGetter(Traits::potency),
                Codecs.optionalField(Codec.INT, "jar_color").forGetter(Traits::jarColour),
                FileFields.written(PlantSheets.CODEC, "plant", PlantSheets.DEFAULT)
                        .forGetter(traits -> new PlantSheets(traits.quality, traits.resistances, traits.resin))
        ).apply(instance, (chemotype, terpene, smokeColor, potency, jarColour, plant) -> new Traits(chemotype, terpene,
                smokeColor, potency, jarColour, plant.quality(), plant.resistances(), plant.resin())));
    }

    /** The dynamic registry itself. Entries load from {@code data/<namespace>/hempdustry/strain/<id>.json}. */
    public static final ResourceKey<Registry<Strain>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(new ResourceLocation(Hempdustry.MOD_ID, "strain"));

    private static final Codec<Strain> FILE = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("translation_key").forGetter(Strain::translationKey),
            Codec.INT.fieldOf("color").forGetter(Strain::color),
            Codecs.optionalField(Codec.INT, "model_index", 0).forGetter(Strain::modelIndex),
            // seeds and flower are optional because a hash entry has neither -- see the class
            // javadoc. Widening a required field to optional is the one schema change compat.md
            // permits: every strain JSON already written keeps parsing unchanged.
            Codecs.optionalField(Registry.ITEM, "seeds").forGetter(Strain::seedItem),
            Registry.ITEM.fieldOf("buds").forGetter(Strain::buds),
            Codecs.optionalField(Registry.BLOCK, "flower").forGetter(Strain::wildFlower),
            Codecs.optionalField(Codec.FLOAT, "green_out_factor", 1.0F).forGetter(Strain::greenOutFactor),
            Codecs.optionalField(Codec.INT, "dose_per_item", 1).forGetter(Strain::dosePerItem),
            Codecs.optionalField(SmokeEffect.CODEC.listOf(), "effects", ImmutableList.of()).forGetter(Strain::smokeEffects),
            Codecs.optionalField(Codec.FLOAT, "cough_factor", 1.0F).forGetter(Strain::coughFactor),
            // Every key a strain gained after 2.1, read into the one traits block; a key added later goes there.
            Traits.FIELDS.forGetter(Strain::traits)
    ).apply(instance, Strain::new));

    /**
     * A strain file. Every key of 2.2 is written in full (see {@link FileFields}), but a strain that grows on no
     * plant (hash, rosin, schwag) is written without the two it would never read: the {@code plant} object, and
     * {@code potency}, which only a plant's buds are weighed by (at the oven and in the bowl). Its {@code chemotype}
     * stays: hash smokes as its strain's chemotype.
     */
    public static final Codec<Strain> CODEC = Codec.of(new Encoder<>() {
        @Override
        public <T> DataResult<T> encode(Strain strain, DynamicOps<T> ops, T prefix) {
            DataResult<T> written = FILE.encode(strain, ops, prefix);
            boolean plant = strain.seedItem().isPresent() || strain.wildFlower().isPresent();
            return plant ? written : written.map(file -> ops.remove(ops.remove(file, "plant"), "potency"));
        }
    }, FILE);

    /**
     * How a <em>reference</em> to a strain is written — in the {@code smoke_contents} component, and
     * anywhere else that points at one. It writes the strain's id and reads it back against the
     * registries of the side doing the reading ({@link StackRegistries#current}), as the newer lines'
     * {@code RegistryFixedCodec} does: never an inline copy of the definition, and an id no loaded strain
     * has is an error, so the stack reads as having no strain rather than a made-up one.
     */
    public static final Codec<Holder<Strain>> ENTRY_CODEC = ResourceLocation.CODEC.comapFlatMap(
            id -> {
                HolderLookup.Provider registries = StackRegistries.current();
                if (registries == null) {
                    return DataResult.error("No strains are loaded to read " + id + " against");
                }
                return registries.<Strain>lookup(REGISTRY_KEY)
                        .flatMap(registry -> registry.get(ResourceKey.create(REGISTRY_KEY, id)))
                        .<DataResult<Holder<Strain>>>map(DataResult::success)
                        .orElseGet(() -> DataResult.error("Unknown strain " + id));
            },
            holder -> holder.unwrapKey()
                    .orElseThrow(() -> new IllegalStateException("A strain made in code has no id to write"))
                    .location());


    /** The strain registry as loaded for this world. */
    public static HolderLookup.RegistryLookup<Strain> registry(HolderLookup.Provider registries) {
        return registries.lookupOrThrow(REGISTRY_KEY);
    }

    /**
     * Every loaded strain, in a <b>deterministic</b> order: by {@link #modelIndex} first, then by id.
     * Registry iteration order is not guaranteed, and this list drives the creative tab and the seed
     * loot pools, so an unstable order would shuffle the tab between launches.
     */
    public static List<Holder.Reference<Strain>> all(HolderLookup.Provider registries) {
        List<Holder.Reference<Strain>> out = new ArrayList<>(registry(registries).listElements().collect(Collectors.toList()));
        out.sort(Comparator.comparingInt((Holder.Reference<Strain> entry) -> entry.value().modelIndex())
                .thenComparing(entry -> entry.key().location()));
        return out;
    }

    /**
     * The strain whose buds are {@code item}, if any is loaded.
     *
     * <p>Deliberately <b>not</b> routed through {@link #all}: a lookup by identity has no use for a
     * defined order, and paying for one here is not free. This runs from
     * {@code PackingRecipe.matches}, which the server calls on <em>every</em> crafting-grid change
     * for every player, once per non-device stack in the grid — so going through {@code all} meant
     * up to nine registry copies and nine sorts per click, all to answer a question that is a scan.
     * Ordering matters where the result is <em>shown</em> (the creative tab, the seed loot pools).
     *
     * <p>It matters here only when two strains name the same buds, which a datapack may do, and then
     * a dynamic registry's order is no answer: the same buds could pack as either strain from one
     * world load to the next. The mod's own strain wins, then the lowest id — one pass with
     * {@code min}, still no copy and no sort.
     */
    public static Optional<Holder.Reference<Strain>> fromBuds(HolderLookup.Provider registries, Item item) {
        return registry(registries).listElements()
                .filter(entry -> entry.value().buds() == item)
                .min(Comparator.comparing((Holder.Reference<Strain> entry) -> !entry.key().location().getNamespace().equals(Hempdustry.MOD_ID))
                        .thenComparing(entry -> entry.key().location()));
    }

    /**
     * Fresh status-effect instances for one hit of this strain at {@code dose}: the ones that land
     * on the hit ({@code onExhale} false) or the ones held back to the exhale ({@code onExhale} true).
     * Each lasts {@code durationTicks} times its own {@link SmokeEffect#durationFactor}, and lands
     * only if its {@link SmokeEffect#chance} comes up on {@code random}. A strain with no effects —
     * including one a datapack has emptied deliberately — simply applies nothing.
     *
     * <p>A strain the world no longer defines never reaches this method at all: the reference is
     * dropped while the {@code smoke_contents} component decodes, leaving the device unpacked. See
     * {@code SmokeContents.ENTRIES_CODEC} for why that has to happen there rather than here.
     */
    public List<MobEffectInstance> effects(int dose, int durationTicks, boolean onExhale, Random random) {
        return effects(dose, durationTicks, onExhale, 0, random);
    }

    /**
     * 2.0's question: everything one hit at {@code dose} applies, the hit's effects and the exhale's
     * together, and every effect with a {@link SmokeEffect#chance} taken as landing (a chance of
     * zero still never does). 2.0 had neither timing nor chance, so this is the whole list it meant.
     *
     * @deprecated kept so an addon built against 2.0 still links; use
     *             {@link #effects(int, int, boolean, Random)}
     */
    @Deprecated
    public List<MobEffectInstance> effects(int dose, int durationTicks) {
        // A generator whose every draw is zero: nextFloat() is 0.0, under any chance above zero.
        Random lands = new Random() {
            @Override
            protected int next(int bits) {
                return 0;
            }
        };
        List<MobEffectInstance> out = new ArrayList<>(effects(dose, durationTicks, false, lands));
        out.addAll(effects(dose, durationTicks, true, lands));
        return out;
    }

    /**
     * As above, with every scaling <em>buff</em> raised by {@code buffBonus} levels on top of the
     * dose: how a bud loaded with a concentrate reaches past the cap. Costs are not raised, because
     * the concentrate is potency, not a bigger dose of the plant. The strain's own chemotype decides
     * which effects there are: a balanced plant's bong of three is a THC dose of one.
     */
    public List<MobEffectInstance> effects(int dose, int durationTicks, boolean onExhale, int buffBonus,
                                              Random random) {
        return Dosing.effects(this, dose, traits.chemotype(), durationTicks, onExhale, buffBonus, random);
    }

    /**
     * One effect a strain grants when smoked.
     *
     * <p>Everything but the effect is optional in JSON so a datapack entry can be as short as
     * {@code {"effect": "minecraft:speed"}} — level I, dose-scaling, lasting the device's whole
     * duration from the hit, which is what almost every shipped effect is.
     *
     * @param baseAmplifier  amplifier at dose 1 (0 = level I)
     * @param scales         whether dose raises it; {@code false} pins it at {@code baseAmplifier}
     * @param durationFactor this effect's share of the device's duration. {@code 1.0} for nearly
     *                       everything; Beldía's Blindness is {@code 0.25}, because a downside that
     *                       lasts as long as Invisibility cancels it rather than pricing it
     * @param onExhale       whether it lands with the exhale puff ({@code Smoking}'s exhale delay)
     *                       rather than on the hit. Streaming eyes come when the smoke comes out
     * @param chance         the odds it lands at all on a given hit, rolled per hit. {@code 1.0} for
     *                       nearly everything; schwag's Poison is {@code 0.6}, the poisonous potato's
     *                       own odds. Vanilla's {@code apply_effects} consume effect calls the same
     *                       number {@code probability}
     * @param maxAmplifier   the highest amplifier dose may scale it to. Unbounded in practice (255,
     *                       vanilla's own ceiling) for nearly everything; schwag's Poison stops at
     *                       {@code 1}, level II, because survival vanilla never goes past Poison II
     *                       (the strong potion, the pufferfish) and level III takes a full-health
     *                       player to half a heart in seven seconds
     * @param declaredLabel  what the effect comes from, and so what makes it stronger (see
     *                       {@link EffectLabel}); when a file names none, {@link #label} reads it off
     *                       {@code scales}
     * @param doseBuysTime   whether every bud past the first lengthens a strain- or smoke-labelled effect
     *                       by half the device's duration ({@link Burn#doseTicks}), where an effect without
     *                       it gains time only from buds past the buff cap. For an effect whose level buys
     *                       nothing, so that a bigger dose still buys something. {@code false} for nearly
     *                       everything; a THC or CBD effect keeps its own clock either way
     */
    @Desugar
    public record SmokeEffect(MobEffect effect, int baseAmplifier, boolean scales,
                              float durationFactor, boolean onExhale, float chance, int maxAmplifier,
                              Optional<EffectLabel> declaredLabel, boolean doseBuysTime) {
        /** Vanilla's highest amplifier, and the default: no cap a dose could reach. */
        public static final int NO_CAP = 255;

        public static final Codec<SmokeEffect> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Registry.MOB_EFFECT.fieldOf("effect").forGetter(SmokeEffect::effect),
                Codecs.optionalField(Codec.INT, "base_amplifier", 0).forGetter(SmokeEffect::baseAmplifier),
                Codecs.optionalField(Codec.BOOL, "scales", true).forGetter(SmokeEffect::scales),
                Codecs.optionalField(Codec.FLOAT, "duration_factor", 1.0F).forGetter(SmokeEffect::durationFactor),
                Codecs.optionalField(Codec.BOOL, "on_exhale", false).forGetter(SmokeEffect::onExhale),
                Codecs.optionalField(Codec.floatRange(0.0F, 1.0F), "chance", 1.0F).forGetter(SmokeEffect::chance),
                Codecs.optionalField(Codec.intRange(0, NO_CAP), "max_amplifier", NO_CAP).forGetter(SmokeEffect::maxAmplifier),
                Codecs.optionalField(EffectLabel.CODEC, "label").forGetter(SmokeEffect::declaredLabel),
                Codecs.optionalField(Codec.BOOL, "dose_buys_time", false).forGetter(SmokeEffect::doseBuysTime)
        ).apply(instance, SmokeEffect::new));

        /** Every effect written before {@code label} existed (2.1's shape): the label its {@code scales} stood for. */
        public SmokeEffect(MobEffect effect, int baseAmplifier, boolean scales,
                           float durationFactor, boolean onExhale, float chance, int maxAmplifier) {
            this(effect, baseAmplifier, scales, durationFactor, onExhale, chance, maxAmplifier, Optional.empty(), false);
        }

        /** What the effect comes from: the label the file names, or the one {@code scales} stood for. */
        public EffectLabel label() {
            return declaredLabel.orElseGet(() -> EffectLabel.fromScales(scales));
        }

        /** The whole duration, from the hit — every effect written before the last four fields existed. */
        public SmokeEffect(MobEffect effect, int baseAmplifier, boolean scales) {
            this(effect, baseAmplifier, scales, 1.0F, false);
        }

        /** Certain to land and uncapped — every effect written before {@code chance} existed. */
        public SmokeEffect(MobEffect effect, int baseAmplifier, boolean scales,
                           float durationFactor, boolean onExhale) {
            this(effect, baseAmplifier, scales, durationFactor, onExhale, 1.0F, NO_CAP);
        }
    }
}
