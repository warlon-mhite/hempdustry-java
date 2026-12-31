package com.warlonmhite.hempdustry.loot;

import net.minecraft.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import com.mojang.serialization.JsonOps;
import com.google.gson.JsonSyntaxException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonObject;
import com.google.gson.JsonDeserializationContext;
import com.warlonmhite.hempdustry.block.custom.ChemotypeBlocks;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.block.custom.TierBlocks;
import com.warlonmhite.hempdustry.block.entity.custom.SiftingBoxBlockEntity;
import com.warlonmhite.hempdustry.recipe.Stamping;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.Optional;
import java.util.Set;
import com.warlonmhite.hempdustry.registry.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.google.common.collect.ImmutableSet;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * {@code hempdustry:set_chemotype} — stamps a dropped piece of hemp matter with the chemotype of what
 * it came from. Three sources, asked in this order:
 *
 * <ol>
 *   <li>{@code "from_block": true} — the broken block's own {@code chemotype} state, for the blocks
 *       that store nine stamped items (the leaf block, the hash bars, the charas ball), and its {@code tier}
 *       with it where it holds one (the hash bars); a ready Sifting Box's batch is read off its {@code matter}
 *       and its {@code tier_sum};</li>
 *   <li>{@code "strain": "<id>"} — the named strain's chemotype as the world loaded it, so a datapack
 *       that makes Purple Kush CBD-dominant gets CBD leaves without touching a loot table. The strain
 *       is named by key and looked up when the loot rolls: a strain this world does not define stamps
 *       nothing, and nothing fails to load;</li>
 *   <li>{@code "chemotype": "<name>"} — a fixed chemotype, for the plants with no strain record
 *       (Industrial Hemp, Ditchweed).</li>
 * </ol>
 *
 * <p>Only stamped matter takes it (a leaf, schwag, hash, a block of them): a plant's buds and seeds
 * are their strain and stay unstamped, so the function can sit on a whole crop table.
 */
public final class SetChemotypeFunction extends LootItemConditionalFunction {

    private final boolean fromBlock;
    private final Optional<ResourceKey<Strain>> strain;
    private final Optional<Chemotype> chemotype;

    private SetChemotypeFunction(LootItemCondition[] conditions, boolean fromBlock,
                                 Optional<ResourceKey<Strain>> strain, Optional<Chemotype> chemotype) {
        super(conditions);
        this.fromBlock = fromBlock;
        this.strain = strain;
        this.chemotype = chemotype;
    }

    @Override
    public LootItemFunctionType getType() {
        return ModLootEntryTypes.SET_CHEMOTYPE;
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return fromBlock ? ImmutableSet.of(LootContextParams.BLOCK_STATE) : ImmutableSet.of();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (fromBlock) {
            BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
            if (state != null && state.getBlock() instanceof SiftingBoxBlock) {
                // A ready box's batch: its chemotype and its tier are read off what it is made of, its
                // record; without one (a 2.1 box) it is what 2.1 sifted, THC-dominant and Dank.
                int level = state.getValue(SiftingBoxBlock.LEVEL);
                return context.getParamOrNull(LootContextParams.BLOCK_ENTITY) instanceof SiftingBoxBlockEntity box
                        ? Stamping.applyTier(Stamping.apply(stack, box.chemotype(level)), box.tier(level))
                        : Stamping.applyTier(Stamping.apply(stack, Chemotype.THC_DOMINANT), BudTier.DANK);
            }
            if (state != null && state.hasProperty(ChemotypeBlocks.CHEMOTYPE)) {
                // A block that holds a tier (a hash bar, a Sifting Box's batch) hands it back too.
                ItemStack stamped = Stamping.apply(stack, state.getValue(ChemotypeBlocks.CHEMOTYPE));
                return state.hasProperty(TierBlocks.TIER) ? Stamping.applyTier(stamped, TierBlocks.of(state)) : stamped;
            }
        }
        if (strain.isPresent()) {
            Optional<Holder.Reference<Strain>> loaded =
                    Strain.registry(DataRegistries.of(context.getLevel())).get(strain.get());
            if (loaded.isPresent()) {
                return Stamping.apply(stack, loaded.get().value().traits().chemotype());
            }
            return stack;
        }
        return chemotype.map(value -> Stamping.apply(stack, value)).orElse(stack);
    }

    /** Stamps with the broken block's own chemotype state. */
    public static LootItemConditionalFunction.Builder<?> fromBlock() {
        return simpleBuilder(condition -> new SetChemotypeFunction(condition, true, Optional.empty(), Optional.empty()));
    }

    /** Stamps with {@code strain}'s chemotype as the world loaded it. */
    public static LootItemConditionalFunction.Builder<?> ofStrain(ResourceKey<Strain> strain) {
        return simpleBuilder(condition -> new SetChemotypeFunction(condition, false, Optional.of(strain), Optional.empty()));
    }

    /** Stamps with a fixed chemotype. */
    public static LootItemConditionalFunction.Builder<?> of(Chemotype chemotype) {
        return simpleBuilder(condition -> new SetChemotypeFunction(condition, false, Optional.empty(), Optional.of(chemotype)));
    }

    /** The function's JSON, as the comment above shows it; 1.20.1 reads loot through Gson, not codecs. */
    public static final class Serializer extends LootItemConditionalFunction.Serializer<SetChemotypeFunction> {
        @Override
        public void serialize(JsonObject json, SetChemotypeFunction function, JsonSerializationContext context) {
            super.serialize(json, function, context);
            if (function.fromBlock) {
                json.addProperty("from_block", true);
            }
            function.strain.ifPresent(key -> json.addProperty("strain", key.location().toString()));
            function.chemotype.ifPresent(value -> json.addProperty("chemotype", value.getSerializedName()));
        }

        @Override
        public SetChemotypeFunction deserialize(JsonObject json, JsonDeserializationContext context,
                                                LootItemCondition[] conditions) {
            boolean fromBlock = GsonHelper.getAsBoolean(json, "from_block", false);
            Optional<ResourceKey<Strain>> strain = json.has("strain")
                    ? Optional.of(ResourceKey.create(Strain.REGISTRY_KEY, new ResourceLocation(GsonHelper.getAsString(json, "strain"))))
                    : Optional.empty();
            Optional<Chemotype> chemotype = Optional.empty();
            if (json.has("chemotype")) {
                String name = GsonHelper.getAsString(json, "chemotype");
                chemotype = Optional.of(Chemotype.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(name)).result()
                        .orElseThrow(() -> new JsonSyntaxException("Unknown chemotype '" + name + "'")));
            }
            return new SetChemotypeFunction(conditions, fromBlock, strain, chemotype);
        }
    }
}
