package com.warlonmhite.hempdustry.datagen;

import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.util.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.concurrent.CompletableFuture;

/** Tags of block entity types: other mods' lists of what they may not pick up. */
public class ModBlockEntityTypeTagProvider extends FabricTagProvider<BlockEntityType<?>> {
    public ModBlockEntityTypeTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, Registries.BLOCK_ENTITY_TYPE, registries);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        // Packing Tape boxes a block with its block entity and sets it down elsewhere. A plant's root is one block of
        // two or three, and lifted out it leaves the rest of the plant standing on nothing; the Hemp Bed is two, and
        // the tape already leaves vanilla's bed alone. Every other block entity of ours stands by itself.
        getOrCreateTagBuilder(ModTags.OtherMods.PACKING_TAPE_BLACKLIST)
                .add(BuiltInRegistries.BLOCK_ENTITY_TYPE.getResourceKey(ModBlockEntities.PLANT_RECORD).orElseThrow())
                .add(BuiltInRegistries.BLOCK_ENTITY_TYPE.getResourceKey(ModBlockEntities.HEMP_BED).orElseThrow());
    }
}
