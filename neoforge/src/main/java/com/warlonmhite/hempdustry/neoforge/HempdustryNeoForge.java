package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.network.PlayerGesture;
import com.warlonmhite.hempdustry.network.ServerSettings;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import com.warlonmhite.hempdustry.block.entity.custom.HandWorkedBlockEntity;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.neoforge.compat.ClocheStanding;
import com.warlonmhite.hempdustry.neoforge.data.NeoForgeData;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge's entry point: the mod, as the rest of the code registers it, at the moments NeoForge sets. */
@Mod(Hempdustry.MOD_ID)
public final class HempdustryNeoForge {
    private static final String STARCATCHER = "starcatcher";
    /** The pack under {@code resources/resourcepacks/} that holds Starcatcher's bait entry for toasted hemp seeds. */
    public static final String STARCATCHER_PACK = "starcatcher_bait";

    public HempdustryNeoForge(IEventBus modBus) {
        NeoForgeRegistration registration = (NeoForgeRegistration) Services.REGISTRATION;
        // NeoForge asks for the datapack registries before any registry event.
        modBus.addListener(DataPackRegistryEvent.NewRegistry.class, event -> {
            Hempdustry.registerDynamicRegistries();
            registration.onNewDatapackRegistries(event);
        });
        // The game's registries are open only while NeoForge registers, and they stay open until the
        // last registry event, so the mod's holders -- plain static fields, as on Fabric -- are first
        // touched from inside the first of those events, the block registry's, in Hempdustry.init's order.
        modBus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey().equals(Registries.BLOCK)) {
                NeoForgePlayerData.register();
                Hempdustry.init();
            }
            // The furnace recipes of each chemotype take their input by this ingredient (ChemotypeIngredient).
            if (event.getRegistryKey().equals(NeoForgeRegistries.Keys.INGREDIENT_TYPES)) {
                event.register(NeoForgeRegistries.Keys.INGREDIENT_TYPES, ChemotypeIngredient.ID, () -> NeoForgeChemotypeIngredient.TYPE);
            }
        });
        modBus.addListener(BlockEntityTypeAddBlocksEvent.class, registration::onAddBlocks);
        // Optional, so a connection without the channel is not refused for it; NeoForgeNetwork never sends there.
        // The handler is the client's (NeoForgeNetwork.onGesture), run on the client's main thread.
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1").optional()
                .playToClient(PlayerGesture.TYPE, PlayerGesture.CODEC,
                        (payload, context) -> NeoForgeNetwork.onGesture.accept(payload))
                .commonToClient(ServerSettings.TYPE, ServerSettings.CODEC,
                        (payload, context) -> NeoForgeNetwork.onSettings.accept(payload)));
        // The server's displayed values go out while the connection is configured, before the recipe viewers build
        // their pages, and again in play after /hempdustry reload.
        modBus.addListener(RegisterConfigurationTasksEvent.class, event -> {
            if (event.getListener().hasChannel(ServerSettings.TYPE)) {
                event.register(ServerSettings.task(() -> ((ServerConfigurationPacketListenerImpl) event.getListener())
                        .finishCurrentTask(ServerSettings.CONFIGURATION_STEP)));
            }
        });
        modBus.addListener(RegisterCapabilitiesEvent.class, HempdustryNeoForge::exposeContainers);
        modBus.addListener(GatherDataEvent.class, NeoForgeData::gather);
        // Data for another mod's data map lives in a pack of its own, added only beside that mod: NeoForge warns of a
        // data map file whose type nobody registered, before it reads any condition in it.
        modBus.addListener(AddPackFindersEvent.class, event -> {
            if (ModList.get().isLoaded(STARCATCHER)) {
                event.addPackFinders(ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "resourcepacks/" + STARCATCHER_PACK),
                        PackType.SERVER_DATA, Component.literal("Hempdustry for Starcatcher"), PackSource.BUILT_IN, true,
                        Pack.Position.TOP);
            }
        });
        // The Garden Cloche draws a plant three blocks or taller by a render of ours, which its recipes name.
        modBus.addListener(FMLCommonSetupEvent.class, event -> {
            if (ModList.get().isLoaded("immersiveengineering")) {
                event.enqueueWork(ClocheStanding::register);
            }
        });
    }

    /**
     * Every block entity of the mod that holds items answers a pipe, a hopper or a storage network the
     * way a vanilla container does, sided where it says so. Fabric's transfer API wraps every container
     * on its own; NeoForge's only vanilla's, so the mod's are listed here, by registry rather than by
     * name, so a new machine is covered the day it registers. The Stash Jar is no container (its entries
     * are a list that grows and shrinks) and answers through a handler of its own.
     */
    private static void exposeContainers(RegisterCapabilitiesEvent event) {
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            if (BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type).getNamespace().equals(Hempdustry.MOD_ID)) {
                expose(event, type);
            }
        }
        // A Dehumidifier's tank gives its water to a pipe, as a water cauldron does.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.DEHUMIDIFIER,
                (tank, side) -> tank.transferHandler(NeoForgeDehumidifierHandler::new));
        // A pipe waters the trays and pots and pours milk into the Infuser, the way a bucket or a bottle does.
        event.registerBlock(Capabilities.FluidHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> new NeoForgePipeFillHandler(level, pos, PipeFill.HYDRO_TRAY),
                ModBlocks.HYDRO_TRAY);
        event.registerBlock(Capabilities.FluidHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> new NeoForgePipeFillHandler(level, pos, PipeFill.GROW_POT),
                ModBlocks.GROW_POT);
        event.registerBlock(Capabilities.FluidHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> new NeoForgePipeFillHandler(level, pos, PipeFill.MORTAR_TROUGH),
                ModBlocks.MORTAR_TROUGH);
        event.registerBlock(Capabilities.FluidHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> new NeoForgePipeFillHandler(level, pos, PipeFill.INFUSER),
                ModBlocks.INFUSER);
    }

    private static <T extends BlockEntity> void expose(RegisterCapabilitiesEvent event, BlockEntityType<T> type) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (blockEntity, side) ->
                blockEntity instanceof StashJarBlockEntity jar ? jar.transferHandler(NeoForgeStashJarHandler::new)
                        : blockEntity instanceof HandWorkedBlockEntity work ? new HandWorkedHandler(work, side)
                        : blockEntity instanceof WorldlyContainer sided ? new SidedInvWrapper(sided, side)
                        : blockEntity instanceof Container container ? new InvWrapper(container)
                        : null);
    }

    /**
     * NeoForge's wrapper marks a container changed before it puts the stack in, and the brake and the trough show what
     * is in them when they are marked: a batch a pipe laid on would not have been seen. So they are marked again after.
     */
    private static final class HandWorkedHandler extends SidedInvWrapper {
        HandWorkedHandler(HandWorkedBlockEntity work, Direction side) {
            super(work, side);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            ItemStack left = super.insertItem(slot, stack, simulate);
            if (!simulate && left.getCount() != stack.getCount()) {
                inv.setChanged();
            }
            return left;
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            super.setStackInSlot(slot, stack);
            inv.setChanged();
        }
    }
}
