package com.warlonmhite.hempdustry.loot;

import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The record of the plant a harvest's loot is rolled for. Normally the loot context carries it, as the broken
 * block's block entity. Other mods' harvesters do not always hand it over: a farmer that asks the block for its
 * drops with no block entity at all (vanilla's {@code Block.dropResources(state, level, pos)} does the same), or a
 * farming machine that passes its own block entity in its place. Their drops are rolled before they take the plant
 * away, so the record is still on the root at the roll's origin: it is read from there, as long as the block there is
 * the one the loot is rolled for. Without it every bud of such a harvest came out unbanded, Mids and without its
 * resin step, as if the plant had no genetics.
 */
final class HarvestedRecord {
    private HarvestedRecord() {
    }

    /** The record of the plant this loot is rolled for, or {@code null} when there is none to read. */
    static @Nullable PlantRecordBlockEntity of(LootContext context) {
        BlockEntity given = context.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (given instanceof PlantRecordBlockEntity record) {
            return record;
        }
        BlockState state = context.getOptionalParameter(LootContextParams.BLOCK_STATE);
        Vec3 origin = context.getOptionalParameter(LootContextParams.ORIGIN);
        if (state == null || origin == null) {
            return null;
        }
        BlockPos pos = BlockPos.containing(origin);
        if (!context.getLevel().isLoaded(pos) || !context.getLevel().getBlockState(pos).is(state.getBlock())) {
            return null;
        }
        return context.getLevel().getBlockEntity(pos) instanceof PlantRecordBlockEntity record ? record : null;
    }
}
