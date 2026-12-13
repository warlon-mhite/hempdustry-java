package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.SiftingBoxBlock;
import com.warlonmhite.hempdustry.block.entity.custom.SiftingBoxBlockEntity;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;

/**
 * A client hears what a Sifting Box's batch is made of. The client reads the batch too, to tell whether a piece
 * of another chemotype may join it before the server answers; a box that sent nothing read THC-dominant there,
 * so CBG buds on a CBG batch looked refused and THC buds on it looked taken.
 */
public final class SiftingBoxSyncGameTest {

    private static final BlockPos BOX = new BlockPos(3, 1, 3);

    @GameTest(template = HempdustryGameTests.EMPTY)
    public void aClientHearsTheBoxsBatch(GameTestHelper context) {
        context.setBlock(BOX, ModBlocks.SIFTING_BOX.defaultBlockState().setValue(SiftingBoxBlock.LEVEL, 3));
        BlockPos pos = context.absolutePos(BOX);
        HolderLookup.Provider registries = context.getLevel().registryAccess();
        SiftingBoxBlockEntity box = SiftingBoxBlockEntity.of(context.getLevel(), pos);
        box.add(Chemotype.CBG_DOMINANT, BudTier.EPIC, 3);
        context.assertTrue(box.getUpdatePacket() != null, "the box sends a client no packet of its batch");

        SiftingBoxBlockEntity client = new SiftingBoxBlockEntity(pos, box.getBlockState());
        read(client, box.getUpdateTag(registries), registries);
        context.assertValueEqual(client.chemotype(3), Chemotype.CBG_DOMINANT, "a client's chemotype of three CBG levels");
        context.assertValueEqual(client.tier(3), BudTier.EPIC, "a client's tier of three Epic levels");

        box.clear();
        read(client, box.getUpdateTag(registries), registries);
        context.assertValueEqual(client.chemotype(3), Chemotype.THC_DOMINANT,
                "a client's chemotype of three levels once the batch was forgotten");
        context.succeed();
    }

    /** What a client does with the packet: on this version it skips an empty tag. */
    private static void read(SiftingBoxBlockEntity client, CompoundTag tag, HolderLookup.Provider registries) {
        if (!tag.isEmpty()) {
            client.loadWithComponents(tag, registries);
        }
    }
}
