package com.warlonmhite.hempdustry.block.entity;

import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.entity.custom.BongBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempBedBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.GrowMediumBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempBrakeBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.MortarTroughBlockEntity;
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

    public static final BlockEntityType<HempBrakeBlockEntity> HEMP_BRAKE =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "hemp_brake"),
                    BlockEntityType.Builder.of(HempBrakeBlockEntity::new,
                            ModBlocks.HEMP_BRAKE).build(null));

    public static final BlockEntityType<MortarTroughBlockEntity> MORTAR_TROUGH =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "mortar_trough"),
                    BlockEntityType.Builder.of(MortarTroughBlockEntity::new,
                            ModBlocks.MORTAR_TROUGH).build(null));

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

    // On the root of every crop: the plant's own rolls (see PlantRecordBlockEntity). Industrial Hemp grows
    // no buds and keeps one all the same, for what it rolls beside them.
    public static final BlockEntityType<PlantRecordBlockEntity> PLANT_RECORD =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "plant_record"),
                    BlockEntityType.Builder.of(PlantRecordBlockEntity::new, ModCrops.blocks()).build(null));

    // A placed Stash Jar's contents, one type for every jar.
    public static final BlockEntityType<StashJarBlockEntity> STASH_JAR =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "stash_jar"),
                    BlockEntityType.Builder.of(StashJarBlockEntity::new,
                            ModBlocks.STASH_JARS.toArray(Block[]::new)).build(null));

    // A Sifting Box's batch: what its levels are made of (see SiftingBoxBlockEntity).
    public static final BlockEntityType<SiftingBoxBlockEntity> SIFTING_BOX =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "sifting_box"),
                    BlockEntityType.Builder.of(SiftingBoxBlockEntity::new, ModBlocks.SIFTING_BOX).build(null));

    // A Dehumidifier's condensate short of a level (see DehumidifierBlockEntity).
    public static final BlockEntityType<DehumidifierBlockEntity> DEHUMIDIFIER =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "dehumidifier"),
                    BlockEntityType.Builder.of(DehumidifierBlockEntity::new, ModBlocks.DEHUMIDIFIER).build(null));

    // What pipes have paid toward a Hydro Tray's or a Grow Pot's next measure (see GrowMediumBlockEntity).
    public static final BlockEntityType<GrowMediumBlockEntity> GROW_MEDIUM =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "grow_medium"),
                    BlockEntityType.Builder.of(GrowMediumBlockEntity::new, ModBlocks.GROW_POT, ModBlocks.HYDRO_TRAY).build(null));

    public static void registerBlockEntities() {
        Hempdustry.LOGGER.info("Registering Block Entities for " + Hempdustry.MOD_ID);
    }
}
