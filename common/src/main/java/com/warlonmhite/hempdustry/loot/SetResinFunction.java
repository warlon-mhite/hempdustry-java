package com.warlonmhite.hempdustry.loot;

import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.strain.internal.Resins;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.strain.ResinStep;
import java.util.List;
import com.warlonmhite.hempdustry.strain.ResinTexture;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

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
        return Set.of(LootContextParams.BLOCK_ENTITY);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (!SetPotencyFunction.isBud(stack, context.getLevel().registryAccess())) {
            return stack;
        }
        BlockEntity blockEntity = context.getParamOrNull(LootContextParams.BLOCK_ENTITY);
        if (!(blockEntity instanceof PlantRecordBlockEntity record)) {
            return stack;
        }
        ResinTexture texture = Strain.fromBuds(context.getLevel().registryAccess(), stack.getItem())
                .map(strain -> strain.value().traits().resin().texture()).orElse(ResinTexture.EVEN);
        return Resins.stamp(Genetics.of(context.getLevel().registryAccess()), stack, record.resin(), texture);
    }

    /** The function as a loot table builder takes it. */
    public static LootItemConditionalFunction.Builder<?> setResin() {
        return simpleBuilder(SetResinFunction::new);
    }

    /** The function's JSON: its conditions only; 1.20.1 reads loot through Gson, not codecs. */
    public static final class Serializer extends LootItemConditionalFunction.Serializer<SetResinFunction> {
        @Override
        public SetResinFunction deserialize(JsonObject json, JsonDeserializationContext context,
                                LootItemCondition[] conditions) {
            return new SetResinFunction(conditions);
        }
    }
}
