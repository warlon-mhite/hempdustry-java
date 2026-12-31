package com.warlonmhite.hempdustry.test.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Test mod only: whether a chunk is still held in memory, loaded or waiting to be saved. A test that
 * reads a chunk back from disk waits until it is in neither map; otherwise loading it again hands back
 * the copy in memory.
 */
@Mixin(ChunkMap.class)
public interface ChunkMapAccess {
    @Accessor("updatingChunkMap")
    Long2ObjectLinkedOpenHashMap<ChunkHolder> hempdustryTest$updating();

    @Accessor("pendingUnloads")
    Long2ObjectLinkedOpenHashMap<ChunkHolder> hempdustryTest$pendingUnloads();
}
