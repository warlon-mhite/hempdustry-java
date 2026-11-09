package com.warlonmhite.hempdustry.advancement;

import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.Hempdustry;
import java.util.Optional;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

/**
 * Fires when an edible kicks in: the moment its first effect lands, after the come-up, not on the
 * swallow. Triggered from {@link com.warlonmhite.hempdustry.item.custom.EdibleScheduler}, so every
 * edible counts, whichever door it was eaten through.
 *
 * <p>{@code cbd_dominant} narrows it to an edible with more CBD than THC in it — a higher CBD tier
 * than THC tier, which is what its tooltip shows. The {@code player} field is vanilla's, so "while
 * greened out" is the player's own effects, asked the way any advancement asks them.
 */
public class EdibleKicksInCriterion extends SimpleCriterionTrigger<EdibleKicksInCriterion.Conditions> {
    static final ResourceLocation ID = new ResourceLocation(Hempdustry.MOD_ID, "edible_kicks_in");

    /** Call from the server side as an edible's first effect lands. */
    public void trigger(ServerPlayer player, boolean cbdDominant) {
        this.trigger(player, conditions -> conditions.matches(cbdDominant));
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected Conditions createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        return new Conditions(player, json.has("cbd_dominant")
                ? Optional.of(GsonHelper.getAsBoolean(json, "cbd_dominant"))
                : Optional.empty());
    }

    public static class Conditions extends AbstractCriterionTriggerInstance {
        private final Optional<Boolean> cbdDominant;

        public Conditions(ContextAwarePredicate player, Optional<Boolean> cbdDominant) {
            super(ID, player);
            this.cbdDominant = cbdDominant;
        }

        public Optional<Boolean> cbdDominant() {
            return cbdDominant;
        }

        public boolean matches(boolean cbdDominant) {
            return this.cbdDominant.isEmpty() || this.cbdDominant.get() == cbdDominant;
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            cbdDominant.ifPresent(value -> json.addProperty("cbd_dominant", value));
            return json;
        }

        /** A CBD-dominant edible kicking in, for a player {@code player} holds for. */
        public static Conditions cbdDominant(EntityPredicate.Builder player) {
            return new Conditions(EntityPredicate.wrap(player.build()), Optional.of(true));
        }
    }
}
