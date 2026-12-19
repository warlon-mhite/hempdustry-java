package com.warlonmhite.hempdustry.forge;

import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import java.util.List;
import java.util.ArrayList;
import net.minecraftforge.registries.RegistryManager;
import net.minecraftforge.registries.ForgeRegistry;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.forge.compat.ClocheStanding;
import com.warlonmhite.hempdustry.forge.data.ForgeData;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.common.util.NonNullSupplier;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import com.warlonmhite.hempdustry.forge.client.HempdustryForgeClient;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.registries.DataPackRegistryEvent;
import net.minecraftforge.registries.RegisterEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/** Forge's entry point: the mod, as the rest of the code registers it, at the moments Forge sets. */
@Mod(Hempdustry.MOD_ID)
public final class HempdustryForge {
    private static final ResourceLocation ITEM_HANDLER = new ResourceLocation(Hempdustry.MOD_ID, "items");
    private static final ResourceLocation FLUID_HANDLER = new ResourceLocation(Hempdustry.MOD_ID, "fluids");

    private static final String STARCATCHER = "starcatcher";
    /** The pack under {@code resources/resourcepacks/} that holds Starcatcher's bait entry for toasted hemp seeds. */
    private static final String STARCATCHER_PACK = "starcatcher_bait";

    public HempdustryForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeNetwork.register();
        ForgeRegistration registration = (ForgeRegistration) Services.REGISTRATION;
        // Forge asks for the datapack registries before any registry event.
        modBus.addListener((DataPackRegistryEvent.NewRegistry event) -> {
            Hempdustry.registerDynamicRegistries();
            registration.onNewDatapackRegistries(event);
        });
        // The mod's holders are plain static fields, as on Fabric, registered in one pass in
        // Hempdustry.init's order, from inside the block registry's event. The pass needs every
        // registry open, so it opens those that are not and closes them again; each still gets its own
        // event afterwards, and is opened and closed by Forge for it as usual.
        modBus.addListener((RegisterEvent event) -> {
            if (event.getRegistryKey().equals(Registries.BLOCK)) {
                ForgePlayerData.register();
                withEveryRegistryOpen(Hempdustry::init);
            }
        });
        modBus.addListener(ForgeData::gather);
        // Data for another mod's data map lives in a pack of its own, added only beside that mod: the loader Starcatcher
        // brings warns of a data map file whose type nobody registered, before it reads any condition in it.
        modBus.addListener((AddPackFindersEvent event) -> {
            if (event.getPackType() == PackType.SERVER_DATA && ModList.get().isLoaded(STARCATCHER)) {
                event.addRepositorySource(packs -> packs.accept(starcatcherPack()));
            }
        });
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            Hempdustry.setup();
            // The furnace recipes of each chemotype take their input by this ingredient (ChemotypeIngredient).
            CraftingHelper.register(ChemotypeIngredient.ID, ForgeChemotypeIngredient.SERIALIZER);
            // The Garden Cloche draws our plants by a render of ours, which its recipes name.
            if (ModList.get().isLoaded("immersiveengineering")) {
                ClocheStanding.register();
            }
        }));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            HempdustryForgeClient.init(modBus);
        }
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, HempdustryForge::exposeContainers);
        MinecraftForge.EVENT_BUS.addListener((FurnaceFuelBurnTimeEvent event) -> registration.burnTime(event));
    }

    private static Pack starcatcherPack() {
        Path files = ModList.get().getModFileById(Hempdustry.MOD_ID).getFile().findResource("resourcepacks", STARCATCHER_PACK);
        return Pack.readMetaAndCreate(Hempdustry.MOD_ID + "/" + STARCATCHER_PACK, Component.literal("Hempdustry for Starcatcher"),
                true, id -> new PathPackResources(id, true, files), PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN);
    }

    /**
     * Runs {@code work} with every registry open, and leaves each as it was found. Forge 47 closes a registry once its
     * own event is over, so during the block registry's event most of them are still open, and other mods register into
     * them there too (Applied Energistics 2 its items, block entities and menus): closing one of those early stops
     * the game from starting for every mod that comes after this one.
     */
    private static void withEveryRegistryOpen(Runnable work) {
        List<ForgeRegistry<?>> opened = new ArrayList<>();
        for (ResourceLocation key : BuiltInRegistries.REGISTRY.keySet()) {
            ForgeRegistry<?> registry = RegistryManager.ACTIVE.getRegistry(key);
            if (registry != null && !key.equals(Registries.BLOCK.location())) {
                if (registry.isLocked()) {
                    opened.add(registry);
                }
                // Also when it is open: the vanilla-facing side of it has a lock of its own.
                registry.unfreeze();
            }
        }
        try {
            work.run();
        } finally {
            opened.forEach(ForgeRegistry::freeze);
        }
    }

    /**
     * Every block entity of the mod that holds items answers a pipe, a hopper or a storage network the
     * way a vanilla container does, sided where it says so. Fabric's transfer API wraps every container
     * on its own; Forge's only vanilla's, so the mod's own are given the capability here, by namespace
     * rather than by name, so a new machine is covered the day it registers. The Stash Jar is no container
     * (its entries are a list that grows and shrinks) and answers through a handler of its own.
     */
    private static void exposeContainers(AttachCapabilitiesEvent<BlockEntity> event) {
        BlockEntity blockEntity = event.getObject();
        ResourceLocation type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
        if (type == null || !type.getNamespace().equals(Hempdustry.MOD_ID)) {
            return;
        }
        if (blockEntity instanceof DehumidifierBlockEntity tank) {
            // A Dehumidifier's tank gives its water to a pipe, as a water cauldron does.
            exposeFluids(event, () -> tank.transferHandler(ForgeDehumidifierHandler::new));
            return;
        }
        if (blockEntity instanceof PipeFill.Held) {
            // A pipe waters the trays and pots and pours milk into the Infuser, the way a bucket or a bottle does.
            exposeFluids(event, () -> new ForgePipeFillHandler(blockEntity));
        }
        ItemHandlers handlers;
        if (blockEntity instanceof StashJarBlockEntity jar) {
            handlers = new ItemHandlers(null, () -> jar.transferHandler(ForgeStashJarHandler::new));
        } else if (blockEntity instanceof Container container) {
            handlers = new ItemHandlers(container instanceof WorldlyContainer worldly ? worldly : null,
                    () -> new InvWrapper(container));
        } else {
            return;
        }
        event.addCapability(ITEM_HANDLER, handlers);
        event.addListener(handlers::invalidate);
    }

    /** Answers a pipe on any side of the block entity with the one fluid handler {@code make} gives. */
    private static void exposeFluids(AttachCapabilitiesEvent<BlockEntity> event, NonNullSupplier<IFluidHandler> make) {
        LazyOptional<IFluidHandler> handler = LazyOptional.of(make);
        event.addCapability(FLUID_HANDLER, new ICapabilityProvider() {
            @Override
            public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
                return capability == ForgeCapabilities.FLUID_HANDLER ? handler.cast() : LazyOptional.empty();
            }
        });
        event.addListener(handler::invalidate);
    }

    /** The item handlers of one block entity: one per side when it is sided, one for all otherwise. */
    private static final class ItemHandlers implements ICapabilityProvider {
        private final @Nullable WorldlyContainer worldly;
        private final Map<Direction, LazyOptional<IItemHandler>> sided = new EnumMap<>(Direction.class);
        private final LazyOptional<IItemHandler> unsided;

        ItemHandlers(@Nullable WorldlyContainer worldly, NonNullSupplier<IItemHandler> unsided) {
            this.worldly = worldly;
            this.unsided = LazyOptional.of(unsided);
        }

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
            if (capability != ForgeCapabilities.ITEM_HANDLER) {
                return LazyOptional.empty();
            }
            if (side != null && worldly != null) {
                return sided.computeIfAbsent(side, face -> LazyOptional.of(() -> new SidedInvWrapper(worldly, face))).cast();
            }
            return unsided.cast();
        }

        void invalidate() {
            unsided.invalidate();
            sided.values().forEach(LazyOptional::invalidate);
        }
    }
}
