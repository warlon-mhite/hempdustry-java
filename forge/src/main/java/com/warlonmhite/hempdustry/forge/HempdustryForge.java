package com.warlonmhite.hempdustry.forge;

import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import com.warlonmhite.hempdustry.block.custom.PipeFill;
import com.warlonmhite.hempdustry.block.entity.custom.DehumidifierBlockEntity;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import java.util.List;
import java.util.ArrayList;
import net.minecraftforge.registries.RegistryManager;
import net.minecraftforge.registries.ForgeRegistry;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.forge.client.HempdustryForgeClient;
import com.warlonmhite.hempdustry.item.ModItemGroups;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.common.util.NonNullSupplier;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLModIdMappingEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.core.Registry;

/** The mod on Forge 36: Minecraft 1.16.5. */
@Mod(Hempdustry.MOD_ID)
public final class HempdustryForge {

    private static final ResourceLocation ITEM_HANDLER = new ResourceLocation(Hempdustry.MOD_ID, "items");
    private static final ResourceLocation FLUID_HANDLER = new ResourceLocation(Hempdustry.MOD_ID, "fluids");

    public HempdustryForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeNetwork.register();
        ForgeRegistration registration = (ForgeRegistration) Services.REGISTRATION;
        // The datapack registries first: everything registered after may read them.
        Hempdustry.registerDynamicRegistries();
        // The mod's holders are plain static fields, registered in one pass in Hempdustry.init's order,
        // which is first touched from inside the first registry event, the block registry's. Forge 36
        // opens each of its registries only during that registry's own event, so the pass opens them all
        // for its length and closes each again; each still gets its own event afterwards, and is opened
        // and closed by Forge for it as usual.
        modBus.addGenericListener(Block.class, EventPriority.HIGHEST, (RegistryEvent.Register<Block> event) -> {
            ForgePlayerData.register();
            withEveryRegistryOpen(() -> {
                Hempdustry.init();
                ModItemGroups.assignTab();
            });
        });
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            Hempdustry.setup();
            // The furnace recipes of each chemotype take their input by this ingredient (ChemotypeIngredient).
            CraftingHelper.register(ChemotypeIngredient.ID, ForgeChemotypeIngredient.SERIALIZER);
        }));
        ForgeDataSync.register();
        // Before any advancement is read: the converted data names several items in one predicate.
        AnyOfItemPredicate.register();
        // A world from GanjaCraft, the mod this one grew out of, opens as a Hempdustry world.
        GanjaCraftMappings.register();
        modBus.addListener((FMLModIdMappingEvent event) -> registration.onIdMapping());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            HempdustryForgeClient.init(modBus);
            ForgeDataSync.Client.register();
        }
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, HempdustryForge::exposeContainers);
        MinecraftForge.EVENT_BUS.addListener((FurnaceFuelBurnTimeEvent event) -> registration.burnTime(event));
        MinecraftForge.EVENT_BUS.addListener(registration::loadBiome);
        // The datapack registries load with the server's data, as the newer lines' vanilla loads them.
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) ->
                DataRegistries.reloadListeners().forEach(event::addListener));
    }

    /**
     * Runs {@code work} with every registry open to vanilla's {@code Registry.register}, which the mod's
     * holders call. Forge 36 keeps two locks on each of its registries: the registry's own, open only
     * during that registry's event, and the vanilla-facing wrapper's, closed for good once vanilla has
     * registered its content, so that mods go through Forge's own register methods. Both are opened
     * for the pass and each left as it was found, so each registry still gets its own event afterwards and
     * is opened and closed by Forge for it as usual, and one another mod holds open stays open.
     */
    private static void withEveryRegistryOpen(Runnable work) {
        List<ForgeRegistry<?>> opened = new ArrayList<>();
        List<Registry<?>> unlocked = new ArrayList<>();
        try {
            for (ResourceLocation key : Registry.REGISTRY.keySet()) {
                ForgeRegistry<?> registry = RegistryManager.ACTIVE.getRegistry(key);
                if (registry != null && !key.equals(Registry.BLOCK_REGISTRY.location())) {
                    if (registry.isLocked()) {
                        registry.unfreeze();
                        opened.add(registry);
                    }
                }
                Registry<?> wrapper = Registry.REGISTRY.get(key);
                if (wrapper != null && isWrapperLocked(wrapper) && setWrapperLock(wrapper, false)) {
                    unlocked.add(wrapper);
                }
            }
            work.run();
        } finally {
            unlocked.forEach(wrapper -> setWrapperLock(wrapper, true));
            opened.forEach(ForgeRegistry::freeze);
        }
    }

    private static boolean isWrapperLocked(Registry<?> wrapper) {
        Field lock = WRAPPER_LOCKS.get(wrapper.getClass());
        try {
            return lock != null && lock.getBoolean(wrapper);
        } catch (IllegalAccessException impossible) {
            throw new IllegalStateException("Could not read " + wrapper, impossible);
        }
    }

    /** Sets a Forge registry wrapper's lock; false for a registry that is not one. */
    private static boolean setWrapperLock(Registry<?> wrapper, boolean locked) {
        Field lock = WRAPPER_LOCKS.get(wrapper.getClass());
        if (lock == null) {
            return false;
        }
        try {
            lock.setBoolean(wrapper, locked);
            return true;
        } catch (IllegalAccessException impossible) {
            throw new IllegalStateException("Could not open " + wrapper, impossible);
        }
    }

    /** Forge 36's two wrappers -- plain, and defaulted (blocks, items) -- each with its own lock. */
    private static final Map<Class<?>, Field> WRAPPER_LOCKS = new java.util.HashMap<>();

    static {
        for (String name : new String[] {"net.minecraftforge.registries.NamespacedWrapper",
                "net.minecraftforge.registries.NamespacedDefaultedWrapper"}) {
            try {
                Field lock = Class.forName(name).getDeclaredField("locked");
                lock.setAccessible(true);
                WRAPPER_LOCKS.put(lock.getDeclaringClass(), lock);
            } catch (ReflectiveOperationException missing) {
                throw new IllegalStateException("Forge's registry wrapper " + name + " is not where Forge 36 keeps it", missing);
            }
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
        ResourceLocation type = Registry.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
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
                return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY ? handler.cast() : LazyOptional.empty();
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
            if (capability != CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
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
