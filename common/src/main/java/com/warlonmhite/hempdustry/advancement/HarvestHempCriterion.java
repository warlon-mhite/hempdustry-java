package com.warlonmhite.hempdustry.advancement;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.strain.internal.Strains;
import com.warlonmhite.hempdustry.block.custom.Defoliation;
import com.warlonmhite.hempdustry.block.custom.GrowLight;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import java.util.Optional;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceKey;
import com.warlonmhite.hempdustry.strain.Strain;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.advancements.critereon.EntityPredicate;

/**
 * Fires when a player harvests a <em>mature</em> hemp plant, carrying how many of the two
 * defoliation windows that plant was cut in. Strain-agnostic, like {@link SmokeCriterion}: both
 * crops route through {@link #trigger}, and a third would too.
 *
 * <p>This needs to be a custom criterion because nothing in vanilla can see it. The payout of a
 * fully-trimmed plant is a different <em>quantity</em> of the same items, which no inventory check
 * can distinguish, and the two trim flags live in the block state rather than on anything the
 * player holds.
 *
 * <p><b>Why the harvest and not the second cut.</b> Making the late cut and reaping what it bought
 * are two different moments, and the reaping is the one the player can see — four buds instead of
 * two. It is also the robust one: {@code minecraft:item_used_on_block} reports the <em>clicked</em>
 * position, which for a two- or three-tall plant may be a segment that doesn't carry the flags at
 * all, so a state predicate on the trim booleans would only fire when the player happened to shear
 * the bottom block.
 *
 * <p><b>What it can filter on</b>, each optional: the number of {@code cuts}; the {@code condition} the
 * plant kept a record of (read off the plant, never off the lamp, so it cannot be cheated at the
 * last moment); and the {@code bed} it grew in, a vanilla {@link BlockPredicate} tested against the
 * block under the LOWER segment — so a datapack can ask for a Hydro Tray, a Grow Pot, or a tray that
 * was fed, in the same vocabulary as {@code minecraft:location}; and the {@code strain} the plant is,
 * a key in the datapack strain registry, read off the plant's block ({@link Strains#ofPlant}) so a
 * strain a pack adds can be asked for exactly as the mod's own are; and {@code saw_night}, whether the plant stood
 * through a dark night while flowering, read off its plant record ({@link PlantRecordBlockEntity#sawNight}), so a
 * harvest can ask that a lamp went out at night and not that the plant was rushed through one day.
 */
public class HarvestHempCriterion extends SimpleCriterionTrigger<HarvestHempCriterion.Conditions> {
    static final ResourceLocation ID = new ResourceLocation(Hempdustry.MOD_ID, "harvest_hemp");

    public static void trigger(Player player, ServerLevel world, BlockPos lowerPos, BlockState lowerState) {
        if (!(player instanceof ServerPlayer serverPlayer)
                || !lowerState.hasProperty(Defoliation.TRIMMED_EARLY)) {
            return;
        }
        int cuts = Defoliation.cutCount(lowerState);
        Optional<GrowLight> light = lowerState.getOptionalValue(GrowLight.PROPERTY);
        BlockPos bedPos = lowerPos.below();
        Block plant = lowerState.getBlock();
        boolean sawNight = world.getBlockEntity(lowerPos) instanceof PlantRecordBlockEntity record && record.sawNight();
        ModCriteria.HARVEST_HEMP.trigger(serverPlayer,
                conditions -> conditions.matches(cuts, light, world, bedPos, plant, sawNight));
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected Conditions createInstance(JsonObject json, EntityPredicate.Composite player, DeserializationContext context) {
        Optional<GrowLight> light = Optional.empty();
        if (json.has("condition")) {
            String name = GsonHelper.getAsString(json, "condition");
            light = Optional.of(java.util.Arrays.stream(GrowLight.values())
                    .filter(value -> value.getSerializedName().equals(name)).findFirst()
                    .orElseThrow(() -> new JsonSyntaxException("Unknown condition '" + name + "'")));
        }
        return new Conditions(player,
                MinMaxBounds.Ints.fromJson(json.get("cuts")),
                light,
                json.has("bed") ? Optional.of(BlockPredicate.fromJson(json.get("bed"))) : Optional.empty(),
                json.has("strain")
                        ? Optional.of(ResourceKey.create(Strain.REGISTRY_KEY, new ResourceLocation(GsonHelper.getAsString(json, "strain"))))
                        : Optional.empty(),
                json.has("saw_night") ? Optional.of(GsonHelper.getAsBoolean(json, "saw_night")) : Optional.empty());
    }

    /**
     * The optional fields are additive: a criterion written before {@code condition}, {@code bed}, {@code strain}
     * and {@code saw_night} existed decodes with them empty and means exactly what it meant.
     */
    public static class Conditions extends AbstractCriterionTriggerInstance {
        private final MinMaxBounds.Ints cuts;
        private final Optional<GrowLight> light;
        private final Optional<BlockPredicate> bed;
        private final Optional<ResourceKey<Strain>> strain;
        private final Optional<Boolean> sawNight;

        public Conditions(EntityPredicate.Composite player, MinMaxBounds.Ints cuts, Optional<GrowLight> light,
                          Optional<BlockPredicate> bed, Optional<ResourceKey<Strain>> strain,
                          Optional<Boolean> sawNight) {
            super(ID, player);
            this.cuts = cuts;
            this.light = light;
            this.bed = bed;
            this.strain = strain;
            this.sawNight = sawNight;
        }

        /** The four fields before {@code strain}, for a criterion that asks no strain. */
        public Conditions(EntityPredicate.Composite player, MinMaxBounds.Ints cuts, Optional<GrowLight> light,
                          Optional<BlockPredicate> bed) {
            this(player, cuts, light, bed, Optional.empty(), Optional.empty());
        }

        /** The five fields before {@code saw_night}, for a criterion that asks nothing of the plant's nights. */
        public Conditions(EntityPredicate.Composite player, MinMaxBounds.Ints cuts, Optional<GrowLight> light,
                          Optional<BlockPredicate> bed, Optional<ResourceKey<Strain>> strain) {
            this(player, cuts, light, bed, strain, Optional.empty());
        }

        public MinMaxBounds.Ints cuts() {
            return cuts;
        }

        public Optional<GrowLight> light() {
            return light;
        }

        public Optional<BlockPredicate> bed() {
            return bed;
        }

        public Optional<ResourceKey<Strain>> strain() {
            return strain;
        }

        public Optional<Boolean> sawNight() {
            return sawNight;
        }

        /**
         * A plant with no light record (a crop without the property) never matches a light filter, nor
         * a plant no strain names (Industrial Hemp) a strain filter.
         */
        public boolean matches(int cuts, Optional<GrowLight> light, ServerLevel world, BlockPos bedPos, Block plant) {
            return matches(cuts, light, world, bedPos, plant, false);
        }

        /** As above, for a plant that has ({@code sawNight}) or has not stood through a dark night while flowering. */
        public boolean matches(int cuts, Optional<GrowLight> light, ServerLevel world, BlockPos bedPos, Block plant,
                               boolean sawNight) {
            return this.cuts.matches(cuts)
                    && (!this.sawNight.isPresent() || this.sawNight.get() == sawNight)
                    && (!this.light.isPresent() || this.light.equals(light))
                    && (!this.bed.isPresent() || this.bed.get().matches(world, bedPos))
                    && (!this.strain.isPresent() || Strains.ofPlant(plant, DataRegistries.of(world))
                            .filter(entry -> entry.is(this.strain.get())).isPresent());
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            if (!cuts.isAny()) {
                json.add("cuts", cuts.serializeToJson());
            }
            light.ifPresent(value -> json.addProperty("condition", value.getSerializedName()));
            bed.ifPresent(predicate -> json.add("bed", predicate.serializeToJson()));
            strain.ifPresent(key -> json.addProperty("strain", key.location().toString()));
            sawNight.ifPresent(value -> json.addProperty("saw_night", value));
            return json;
        }

        public static Conditions fullyTrimmed() {
            return create(MinMaxBounds.Ints.exactly(2), Optional.empty(), Optional.empty());
        }

        public static Conditions grownUnder(GrowLight light) {
            return create(MinMaxBounds.Ints.ANY, Optional.of(light), Optional.empty());
        }

        public static Conditions grownIn(BlockPredicate.Builder bed) {
            return create(MinMaxBounds.Ints.ANY, Optional.empty(), Optional.of(bed.build()));
        }

        /** Only counts {@code strain}, kept under {@code light} all the way to harvest, by a harvester matching {@code player}. */
        public static Conditions strainGrownUnder(ResourceKey<Strain> strain, GrowLight light, EntityPredicate.Composite player) {
            return new Conditions(player, MinMaxBounds.Ints.ANY, Optional.of(light), Optional.empty(), Optional.of(strain));
        }

        /** As {@link #strainGrownUnder}, and only a plant that stood through a dark night while flowering. */
        public static Conditions strainGrownUnderThroughANight(ResourceKey<Strain> strain, GrowLight light,
                                                               EntityPredicate.Composite player) {
            return new Conditions(player, MinMaxBounds.Ints.ANY, Optional.of(light), Optional.empty(),
                    Optional.of(strain), Optional.of(true));
        }

        public static Conditions create(MinMaxBounds.Ints cuts, Optional<GrowLight> light, Optional<BlockPredicate> bed) {
            return new Conditions(EntityPredicate.Composite.ANY, cuts, light, bed);
        }
    }
}
