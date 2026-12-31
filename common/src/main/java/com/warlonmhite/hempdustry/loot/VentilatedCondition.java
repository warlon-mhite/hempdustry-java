package com.warlonmhite.hempdustry.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import java.util.Set;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import com.google.common.collect.ImmutableSet;

/**
 * {@code hempdustry:ventilated} — passes for the root of a ripe plant that grew in a running Grow Fan's wind at
 * every step ({@link PlantRecordBlockEntity#ventilated}). The crop tables pay such a plant one stem more: wind
 * thickens a stalk. Only a root keeps a record, so the other segments of a tall plant never pass, and a break
 * with no record to read (a table rolled by a command) never does either.
 *
 * <pre>{ "condition": "hempdustry:ventilated" }</pre>
 */
public final class VentilatedCondition implements LootItemCondition {
    private static final VentilatedCondition INSTANCE = new VentilatedCondition();

    private VentilatedCondition() {
    }

    @Override
    public LootItemConditionType getType() {
        return ModLootEntryTypes.VENTILATED;
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return ImmutableSet.of(LootContextParams.BLOCK_ENTITY, LootContextParams.BLOCK_STATE, LootContextParams.ORIGIN);
    }

    @Override
    public boolean test(LootContext context) {
        PlantRecordBlockEntity record = HarvestedRecord.of(context);
        return record != null && record.ventilated()
                && record.getBlockState().getBlock() instanceof CropBlock crop && crop.isMaxAge(record.getBlockState());
    }

    /** The condition as a loot table builder takes it. */
    public static LootItemCondition.Builder ventilated() {
        return () -> INSTANCE;
    }

    /** Its file form, which names nothing beside the condition's id. */
    public static final class Serializer implements net.minecraft.world.level.storage.loot.Serializer<VentilatedCondition> {
        @Override
        public void serialize(JsonObject json, VentilatedCondition condition, JsonSerializationContext context) {
        }

        @Override
        public VentilatedCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            return INSTANCE;
        }
    }
}
