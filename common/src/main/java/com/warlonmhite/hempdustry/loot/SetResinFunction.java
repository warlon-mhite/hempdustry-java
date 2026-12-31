package com.warlonmhite.hempdustry.loot;

import com.warlonmhite.hempdustry.strain.internal.Resins;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.strain.ResinStep;
import java.util.Set;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.google.common.collect.ImmutableSet;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * {@code hempdustry:set_resin} — hands a harvested plant's resin step ({@link ResinStep}) to every bud that comes off
 * it, Fortune's extras and the light's bonus buds included. Sits on a whole crop table beside
 * {@code hempdustry:set_potency} and {@code hempdustry:set_tier}; leaves, seeds, stems and schwag pass through
 * untouched, since they carry no resin worth a step.
 *
 * <p>The step is the plant's record's ({@link PlantRecordBlockEntity}), rolled when the plant was planted, so the
 * function never draws on the loot table's random. A break with no record to read (a loot table rolled by a
 * command, a harvester that passes none) writes nothing: the buds sieve as every bud did before resin.
 */
public final class SetResinFunction extends LootItemConditionalFunction {

    private SetResinFunction(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType getType() {
        return ModLootEntryTypes.SET_RESIN;
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return ImmutableSet.of(LootContextParams.BLOCK_ENTITY, LootContextParams.BLOCK_STATE, LootContextParams.ORIGIN);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (!SetPotencyFunction.isBud(stack, DataRegistries.of(context.getLevel()))) {
            return stack;
        }
        PlantRecordBlockEntity record = HarvestedRecord.of(context);
        if (record == null) {
            return stack;
        }
        return Resins.stamp(stack, record.resin());
    }

    /** The function as a loot table builder takes it. */
    public static LootItemConditionalFunction.Builder<?> setResin() {
        return simpleBuilder(SetResinFunction::new);
    }

    /** The function's JSON: its conditions only; 1.16.5 reads loot through Gson, not codecs. */
    public static final class Serializer extends LootItemConditionalFunction.Serializer<SetResinFunction> {
        @Override
        public SetResinFunction deserialize(JsonObject json, JsonDeserializationContext context,
                                LootItemCondition[] conditions) {
            return new SetResinFunction(conditions);
        }
    }
}
