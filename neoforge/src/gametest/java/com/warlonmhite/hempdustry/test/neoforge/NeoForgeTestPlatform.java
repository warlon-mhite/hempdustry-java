package com.warlonmhite.hempdustry.test.neoforge;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.api.AfterEatEvent;
import com.warlonmhite.hempdustry.api.AfterInfuseEvent;
import com.warlonmhite.hempdustry.api.AfterSmokeEvent;
import com.warlonmhite.hempdustry.api.AllowSmokeEvent;
import com.warlonmhite.hempdustry.test.TestPlatform;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.registries.DataPackRegistriesHooks;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

import java.nio.file.Path;
import java.util.List;

public final class NeoForgeTestPlatform implements TestPlatform {
    private AddonProbe probe;
    private CropGrowthProbe growth;

    @Override
    public String loaderName() {
        return "neoforge";
    }

    @Override
    public List<RegistryDataLoader.RegistryData<?>> dynamicRegistries() {
        return DataPackRegistriesHooks.getDataPackRegistries();
    }

    @Override
    public List<Path> modRoots() {
        return roots(Hempdustry.MOD_ID);
    }

    @Override
    public List<Path> testModRoots() {
        return roots(NeoForgeGameTests.MOD_ID);
    }

    @Override
    public float compostChance(ItemLike item) {
        Compostable compostable = item.asItem().builtInRegistryHolder().getData(NeoForgeDataMaps.COMPOSTABLES);
        return compostable == null ? -1.0F : compostable.chance();
    }

    @Override
    public int burnTime(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING);
    }

    @Override
    public Flammability flammability(Block block) {
        // Vanilla's table, which NeoForge's fire reads unless a block says otherwise.
        FireBlock fire = (FireBlock) Blocks.FIRE;
        BlockState state = block.defaultBlockState();
        return new Flammability(fire.getIgniteOdds(state), fire.getBurnOdds(state));
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        return FakePlayerFactory.getMinecraft(level);
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
        return FakePlayerFactory.get(level, profile);
    }

    @Override
    public boolean wearOnTheBack(ServerPlayer player, ItemStack stack) {
        if (!ModList.get().isLoaded("curios")) {
            return false;
        }
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).orElseThrow()
                .setEquippedCurio("back", 0, stack);
        return true;
    }

    @Override
    public boolean wearInTravelersSlot(ServerPlayer player, ItemStack stack) {
        if (!ModList.get().isLoaded("travelersbackpack")) {
            return false;
        }
        var own = com.tiviacz.travelersbackpack.capability.AttachmentUtils.getAttachment(player).orElseThrow();
        if (stack.isEmpty()) {
            own.removeWearable();
        } else {
            own.equipBackpack(stack);
        }
        return true;
    }

    @Override
    public ItemStack travelersBackpack(java.util.List<ItemStack> inside) {
        if (!ModList.get().isLoaded("travelersbackpack")) {
            return ItemStack.EMPTY;
        }
        ItemStack backpack = new ItemStack(com.tiviacz.travelersbackpack.init.ModItems.STANDARD_TRAVELERS_BACKPACK.get());
        backpack.set(com.tiviacz.travelersbackpack.init.ModDataComponents.BACKPACK_CONTAINER.get(),
                com.tiviacz.travelersbackpack.components.BackpackContainerContents.fromItems(27, storage(inside)));
        return backpack;
    }

    /** {@code inside} as a storage of 27 slots: Traveler's Backpack reads one stack per slot, the empty ones too. */
    private static java.util.List<ItemStack> storage(java.util.List<ItemStack> inside) {
        java.util.List<ItemStack> slots = new java.util.ArrayList<>(inside);
        while (slots.size() < 27) {
            slots.add(ItemStack.EMPTY);
        }
        return slots;
    }

    @Override
    public synchronized AddonProbe addonProbe() {
        if (probe == null) {
            AddonProbe p = new AddonProbe();
            NeoForge.EVENT_BUS.addListener(AllowSmokeEvent.class, event -> {
                p.heard("ALLOW_SMOKE", event.getPlayer(), event.getContents(), event.getDevice());
                if (p.refusing()) {
                    event.setCanceled(true);
                }
            });
            NeoForge.EVENT_BUS.addListener(AfterSmokeEvent.class,
                    event -> p.heard("AFTER_SMOKE", event.getPlayer(), event.getContents(), event.getDevice()));
            NeoForge.EVENT_BUS.addListener(AfterEatEvent.class,
                    event -> p.heard("AFTER_EAT", event.getPlayer(), event.getTier(), event.getQuality()));
            NeoForge.EVENT_BUS.addListener(AfterInfuseEvent.class,
                    event -> p.heard("AFTER_INFUSE", event.getLevel(), event.getPos(), event.getStrength(), event.getQuality()));
            probe = p;
        }
        return probe;
    }

    @Override
    public synchronized CropGrowthProbe cropGrowthProbe() {
        if (growth == null) {
            CropGrowthProbe p = new CropGrowthProbe();
            NeoForge.EVENT_BUS.addListener(CropGrowEvent.Pre.class, event -> {
                p.heard("PRE", event.getPos());
                if (p.refusing(event.getPos())) {
                    event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
                }
            });
            NeoForge.EVENT_BUS.addListener(CropGrowEvent.Post.class, event -> p.heard("POST", event.getPos()));
            growth = p;
        }
        return growth;
    }

    private static List<Path> roots(String modId) {
        return List.of(ModList.get().getModFileById(modId).getFile().getSecureJar().getRootPath());
    }

    @Override
    public long emptyRoom(ServerLevel level, BlockPos pos, Direction side) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        long room = 0;
        if (handler != null) {
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (handler.getStackInSlot(slot).isEmpty()) {
                    room += handler.getSlotLimit(slot);
                }
            }
        }
        return room;
    }

    @Override
    public int[] insertThroughTwoLookupsAndAbort(ServerLevel level, BlockPos pos, Direction side, ItemStack first,
                                                 ItemStack second, boolean nested) {
        // NeoForge 21.1's item handlers keep no transaction to roll back: a move a storage network gives up is
        // one it only simulated. So both lookups insert simulated, root or nested alike, and the jar is to be
        // left as it was.
        return new int[]{simulatedInsert(level, pos, side, first), simulatedInsert(level, pos, side, second)};
    }

    private static int simulatedInsert(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return stack.getCount() - ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).getCount();
    }

    @Override
    public int[] insertStacked(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        int simulated = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).getCount();
        int real = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false).getCount();
        return new int[]{simulated, real};
    }

    @Override
    public int emptySlots(ServerLevel level, BlockPos pos, Direction side) {
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        int empty = 0;
        for (int slot = 0; handler != null && slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).isEmpty()) {
                empty++;
            }
        }
        return empty;
    }

    @Override
    public int extractWater(ServerLevel level, BlockPos pos, Direction side, int bottles, int lookups, boolean abort) {
        // A bottle is a third of NeoForge's thousand-millibucket bucket; three ask for the whole bucket. This version's
        // handlers have no transaction: a rolled-back move is a simulated one.
        int asked = bottles >= 3 ? 1000 * (bottles / 3) : bottles * 333;
        long taken = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            if (handler == null) {
                return -1;
            }
            taken += handler.drain(new FluidStack(Fluids.WATER, asked),
                    abort ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE).getAmount();
        }
        // 333 mB is a bottle as much as 1000 is three: rounded, not cut.
        return (int) Math.round(taken * 3 / 1000.0);
    }

    @Override
    public int insertFluid(ServerLevel level, BlockPos pos, Direction side, boolean milk, boolean bucket, int lookups, boolean abort) {
        // The milk is NeoForge's own, switched on by the test mod (NeoForgeGameTests).
        int measure = bucket ? 1000 : 250;
        long poured = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            if (handler == null) {
                return -1;
            }
            poured += handler.fill(new FluidStack(milk ? NeoForgeMod.MILK.get() : Fluids.WATER, measure),
                    abort ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
        }
        return (int) (poured / measure);
    }

    @Override
    public java.util.function.BooleanSupplier watchFluidStorage(ServerLevel level, BlockPos pos, Direction side) {
        // The lambda holds the cache: the level keeps it only weakly.
        BlockCapabilityCache<IFluidHandler, Direction> cache =
                BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, level, pos.immutable(), side);
        return () -> cache.getCapability() != null;
    }

    @Override
    public double offerWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort) {
        int offered = (int) Math.floor(buckets * 1000 + 1e-9);
        long poured = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            if (handler == null) {
                return -1;
            }
            poured += handler.fill(new FluidStack(Fluids.WATER, offered),
                    abort ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
        }
        return poured / 1000.0;
    }

    @Override
    public double drawWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort) {
        int asked = (int) Math.floor(buckets * 1000 + 1e-9);
        long taken = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
            if (handler == null) {
                return -1;
            }
            taken += handler.drain(new FluidStack(Fluids.WATER, asked),
                    abort ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE).getAmount();
        }
        return taken / 1000.0;
    }

    @Override
    public double pipeWater(ServerLevel level, BlockPos from, Direction fromSide, BlockPos to, Direction toSide, double buckets) {
        IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, from, fromSide);
        IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, to, toSide);
        if (source == null || target == null) {
            return -1;
        }
        // Drains and fills simulated first, then moves what both sides agreed on, as most pipes do.
        return net.neoforged.neoforge.fluids.FluidUtil.tryFluidTransfer(target, source,
                (int) Math.floor(buckets * 1000 + 1e-9), true).getAmount() / 1000.0;
    }

    @Override
    public java.util.function.DoubleUnaryOperator heldWaterSource(ServerLevel level, BlockPos pos, Direction side) {
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        return buckets -> handler == null ? -1 : handler.drain((int) Math.floor(buckets * 1000 + 1e-9),
                IFluidHandler.FluidAction.EXECUTE).getAmount() / 1000.0;
    }
}
