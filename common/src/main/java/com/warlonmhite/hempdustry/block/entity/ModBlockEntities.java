package com.warlonmhite.hempdustry.block.entity;

import com.warlonmhite.hempdustry.block.ModCrops;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.entity.custom.BongBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.DecarboxylatorBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.GrowMediumBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempBrakeBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.HempPressBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.MortarTroughBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.PlantRecordBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.SiftingBoxBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {

    // Through the loader: vanilla's own BlockEntityType.Builder is gone since 1.21.2 and its
    // constructor is private. No datafixer type, which is what a mod wants.
    public static final BlockEntityType<DecarboxylatorBlockEntity> DECARBOXYLATOR =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "decarboxylator"),
                    Services.REGISTRATION.blockEntityType(DecarboxylatorBlockEntity::new,
                            ModBlocks.DECARBOXYLATOR));

    public static final BlockEntityType<InfuserBlockEntity> INFUSER =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "infuser"),
                    Services.REGISTRATION.blockEntityType(InfuserBlockEntity::new,
                            ModBlocks.INFUSER));

    public static final BlockEntityType<HempPressBlockEntity> HEMP_PRESS =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "hemp_press"),
                    Services.REGISTRATION.blockEntityType(HempPressBlockEntity::new,
                            ModBlocks.HEMP_PRESS));

    public static final BlockEntityType<HempBrakeBlockEntity> HEMP_BRAKE =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "hemp_brake"),
                    Services.REGISTRATION.blockEntityType(HempBrakeBlockEntity::new, ModBlocks.HEMP_BRAKE));

    public static final BlockEntityType<MortarTroughBlockEntity> MORTAR_TROUGH =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "mortar_trough"),
                    Services.REGISTRATION.blockEntityType(MortarTroughBlockEntity::new, ModBlocks.MORTAR_TROUGH));

    // One type for every glass: the entity holds components, not anything that differs by colour.
    public static final BlockEntityType<BongBlockEntity> BONG =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "bong"),
                    Services.REGISTRATION.blockEntityType(BongBlockEntity::new,
                            ModBlocks.DEVICE_BLOCKS.values().toArray(Block[]::new)));

    // On the root of every crop: the plant's own rolls (see PlantRecordBlockEntity). Industrial Hemp grows
    // no buds and keeps one all the same, for what it rolls beside them.
    public static final BlockEntityType<PlantRecordBlockEntity> PLANT_RECORD =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "plant_record"),
                    Services.REGISTRATION.blockEntityType(PlantRecordBlockEntity::new, ModCrops.blocks()));

    // A placed Stash Jar's contents, one type for every jar.
    public static final BlockEntityType<StashJarBlockEntity> STASH_JAR =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "stash_jar"),
                    Services.REGISTRATION.blockEntityType(StashJarBlockEntity::new,
                            ModBlocks.STASH_JARS.toArray(Block[]::new)));

    // A Sifting Box's batch: what its levels are made of (see SiftingBoxBlockEntity).
    public static final BlockEntityType<SiftingBoxBlockEntity> SIFTING_BOX =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "sifting_box"),
                    Services.REGISTRATION.blockEntityType(SiftingBoxBlockEntity::new, ModBlocks.SIFTING_BOX));

    // A Dehumidifier's condensate short of a level (see DehumidifierBlockEntity).
    public static final BlockEntityType<DehumidifierBlockEntity> DEHUMIDIFIER =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "dehumidifier"),
                    Services.REGISTRATION.blockEntityType(DehumidifierBlockEntity::new, ModBlocks.DEHUMIDIFIER));

    // What pipes have paid toward a Hydro Tray's or a Grow Pot's next measure (see GrowMediumBlockEntity).
    public static final BlockEntityType<GrowMediumBlockEntity> GROW_MEDIUM =
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath(Hempdustry.MOD_ID, "grow_medium"),
                    Services.REGISTRATION.blockEntityType(GrowMediumBlockEntity::new, ModBlocks.GROW_POT, ModBlocks.HYDRO_TRAY));

    public static void registerBlockEntities() {
        Hempdustry.LOGGER.info("Registering Block Entities for " + Hempdustry.MOD_ID);
    }
}
