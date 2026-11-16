package com.warlonmhite.hempdustry.block.entity;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.entity.custom.BongBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempBedBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.SiftingBoxBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {

    // Vanilla's BlockEntityType.Builder, not the deprecated FabricBlockEntityTypeBuilder, with the
    // datafixer type left null, which is what a mod wants.
    public static final BlockEntityType<DecarboxylatorBlockEntity> DECARBOXYLATOR =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "decarboxylator"),
                    BlockEntityType.Builder.of(DecarboxylatorBlockEntity::new,
                            ModBlocks.DECARBOXYLATOR).build(null));

    public static final BlockEntityType<InfuserBlockEntity> INFUSER =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "infuser"),
                    BlockEntityType.Builder.of(InfuserBlockEntity::new,
                            ModBlocks.INFUSER).build(null));

    public static final BlockEntityType<HempPressBlockEntity> HEMP_PRESS =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "hemp_press"),
                    BlockEntityType.Builder.of(HempPressBlockEntity::new,
                            ModBlocks.HEMP_PRESS).build(null));

    // One type for every glass: the entity holds components, not anything that differs by colour.
    public static final BlockEntityType<BongBlockEntity> BONG =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "bong"),
                    BlockEntityType.Builder.of(BongBlockEntity::new,
                            ModBlocks.DEVICE_BLOCKS.values().toArray(Block[]::new)).build(null));

    public static final BlockEntityType<HempBedBlockEntity> HEMP_BED =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "hemp_bed"),
                    BlockEntityType.Builder.of(HempBedBlockEntity::new,
                            ModBlocks.HEMP_BED).build(null));

    // On the root of every crop that grows buds: the plant's own rolls (see PlantRecordBlockEntity).
    // Industrial Hemp grows none and keeps no record.
    public static final BlockEntityType<PlantRecordBlockEntity> PLANT_RECORD =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "plant_record"),
                    BlockEntityType.Builder.of(PlantRecordBlockEntity::new,
                            ModBlocks.INDICA_CROP, ModBlocks.SATIVA_CROP, ModBlocks.BELDIA_CROP,
                            ModBlocks.WARPED_KUSH_CROP, ModBlocks.RUDERALIS_CROP, ModBlocks.CRIMSON_CROP,
                            ModBlocks.ENDER_HAZE_CROP, ModBlocks.CHERRY_WINE_CROP,
                            ModBlocks.WHITE_WIDOW_CROP, ModBlocks.DUD_WEED_CROP, ModBlocks.INDUSTRIAL_HEMP_CROP,
                            ModBlocks.ECHO_OG_CROP, ModBlocks.MAUI_WOWIE_CROP).build(null));

    // A placed Stash Jar's contents, one type for the three jars.
    public static final BlockEntityType<StashJarBlockEntity> STASH_JAR =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "stash_jar"),
                    BlockEntityType.Builder.of(StashJarBlockEntity::new,
                            ModBlocks.STASH_JAR, ModBlocks.GILDED_STASH_JAR, ModBlocks.DIAMOND_STASH_JAR).build(null));

    // A Sifting Box's batch: what its levels are made of (see SiftingBoxBlockEntity).
    public static final BlockEntityType<SiftingBoxBlockEntity> SIFTING_BOX =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "sifting_box"),
                    BlockEntityType.Builder.of(SiftingBoxBlockEntity::new, ModBlocks.SIFTING_BOX).build(null));

    public static void registerBlockEntities() {
        Hempdustry.LOGGER.info("Registering Block Entities for " + Hempdustry.MOD_ID);
    }
}
