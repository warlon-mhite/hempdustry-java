package com.warlonmhite.hempdustry.loot;

import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.block.custom.HempLeavesBlock;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.Set;
import com.warlonmhite.hempdustry.registry.HolderLookup;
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
 * {@code hempdustry:set_potency} — hands a harvested plant's potency band to what comes off it: its
 * buds carry the band, and its leaves the <i>High potency</i> mark when the plant is high or
 * extra-high. Sits on a whole crop table; seeds, stems and schwag are passed through untouched (schwag
 * is spoiled bud, its THC lost). On the Block of Hemp Leaves it hands the block's own mark back to the
 * block item ({@link HempLeavesBlock#HIGH_POTENCY}), writing nothing for an unmarked block, so its item
 * still stacks with every one 2.1 made — which vanilla's {@code copy_state} would not.
 *
 * <p>The band is the plant's record's ({@link PlantRecordBlockEntity}), which vanilla hands every block
 * loot table that breaks a block entity. A break with no record to read (a harvester that passes none,
 * a loot table rolled by a command) gives mid, which is what every bud 2.1 made reads as. The function
 * never draws on the loot table's random: the plant rolled its band when it was planted.
 */
public final class SetPotencyFunction extends LootItemConditionalFunction {

    private SetPotencyFunction(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType getType() {
        return ModLootEntryTypes.SET_POTENCY;
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return ImmutableSet.of(LootContextParams.BLOCK_ENTITY, LootContextParams.BLOCK_STATE, LootContextParams.ORIGIN);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state != null && state.hasProperty(HempLeavesBlock.HIGH_POTENCY) && stack.getItem() == state.getBlock().asItem()) {
            return HempLeavesBlock.markBlockItem(stack,
                    state.getValue(HempLeavesBlock.HIGH_POTENCY) ? PotencyBand.HIGH : PotencyBand.MID);
        }
        PlantRecordBlockEntity record = HarvestedRecord.of(context);
        if (record == null) {
            return stack;
        }
        if (stack.getItem() == ModItems.HEMP_LEAF) {
            PotencyBand band = record.band();
            return Bands.marksLeaf(band) ? Bands.stamp(stack, PotencyBand.HIGH) : stack;
        }
        if (isBud(stack, DataRegistries.of(context.getLevel()))) {
            return Bands.stamp(stack, record.band());
        }
        return stack;
    }

    /** Whether {@code stack} is the buds of a plant strain (not schwag, not hash). */
    static boolean isBud(ItemStack stack, HolderLookup.Provider registries) {
        return Strain.fromBuds(registries, stack.getItem())
                .filter(strain -> strain.value().wildFlower().isPresent())
                .isPresent();
    }

    /** The function as a loot table builder takes it. */
    public static LootItemConditionalFunction.Builder<?> setPotency() {
        return simpleBuilder(SetPotencyFunction::new);
    }

    /** The function's JSON: its conditions only; 1.20.1 reads loot through Gson, not codecs. */
    public static final class Serializer extends LootItemConditionalFunction.Serializer<SetPotencyFunction> {
        @Override
        public SetPotencyFunction deserialize(JsonObject json, JsonDeserializationContext context,
                                              LootItemCondition[] conditions) {
            return new SetPotencyFunction(conditions);
        }
    }
}
