package com.warlonmhite.hempdustry.test.forge;

import net.minecraftforge.registries.DataPackRegistriesHooks;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraft.world.level.block.ComposterBlock;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.util.LazyOptional;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.api.AfterEatEvent;
import com.warlonmhite.hempdustry.api.AfterInfuseEvent;
import com.warlonmhite.hempdustry.api.AfterSmokeEvent;
import com.warlonmhite.hempdustry.api.AllowSmokeEvent;
import com.warlonmhite.hempdustry.test.TestPlatform;
import com.google.gson.JsonElement;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootTable;

import java.nio.file.Path;
import java.util.List;

public final class ForgeTestPlatform implements TestPlatform {
    private AddonProbe probe;
    private CropGrowthProbe growth;

    @Override
    public String loaderName() {
        return "forge";
    }

    @Override
    public List<ResourceLocation> registriesClosedEarly() {
        return ForgeGameTests.closedEarly();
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
        return roots(ForgeGameTests.MOD_ID);
    }

    @Override
    public LootTable lootTable(ResourceLocation id, JsonElement file) {
        return ForgeHooks.loadLootTable(LootDataType.TABLE.parser(), id, file, false);
    }

    @Override
    public float compostChance(ItemLike item) {
        // Vanilla's own table, which Forge 47's composter reads.
        return ComposterBlock.COMPOSTABLES.getOrDefault(item.asItem(), -1.0F);
    }

    @Override
    public int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
    }

    @Override
    public Flammability flammability(Block block) {
        // Vanilla's table, which Forge's fire reads unless a block says otherwise.
        FireBlock fire = (FireBlock) Blocks.FIRE;
        BlockState state = block.defaultBlockState();
        return new Flammability(fire.getIgniteOdds(state), fire.getBurnOdds(state));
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
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).resolve().orElseThrow()
                .setEquippedCurio("back", 0, stack);
        return true;
    }

    @Override
    public boolean wearInTravelersSlot(ServerPlayer player, ItemStack stack) {
        if (!ModList.get().isLoaded("travelersbackpack")) {
            return false;
        }
        // Straight into the slot: the mod's own equipBackpack takes nothing but its backpacks.
        ((com.tiviacz.travelersbackpack.capability.TravelersBackpackWearable) com.tiviacz.travelersbackpack.capability.CapabilityUtils
                .getCapability(player).resolve().orElseThrow()).backpack = stack;
        return true;
    }

    @Override
    public synchronized AddonProbe addonProbe() {
        if (probe == null) {
            AddonProbe p = new AddonProbe();
            MinecraftForge.EVENT_BUS.addListener((AllowSmokeEvent event) -> {
                p.heard("ALLOW_SMOKE", event.getPlayer(), event.getContents(), event.getDevice());
                if (p.refusing()) {
                    event.setCanceled(true);
                }
            });
            MinecraftForge.EVENT_BUS.addListener(
                    (AfterSmokeEvent event) -> p.heard("AFTER_SMOKE", event.getPlayer(), event.getContents(), event.getDevice()));
            MinecraftForge.EVENT_BUS.addListener(
                    (AfterEatEvent event) -> p.heard("AFTER_EAT", event.getPlayer(), event.getTier(), event.getQuality()));
            MinecraftForge.EVENT_BUS.addListener(
                    (AfterInfuseEvent event) -> p.heard("AFTER_INFUSE", event.getLevel(), event.getPos(), event.getStrength(), event.getQuality()));
            probe = p;
        }
        return probe;
    }

    @Override
    public synchronized CropGrowthProbe cropGrowthProbe() {
        if (growth == null) {
            CropGrowthProbe p = new CropGrowthProbe();
            MinecraftForge.EVENT_BUS.addListener((BlockEvent.CropGrowEvent.Pre event) -> {
                p.heard("PRE", event.getPos());
                if (p.refusing(event.getPos())) {
                    event.setResult(Event.Result.DENY);
                }
            });
            MinecraftForge.EVENT_BUS.addListener((BlockEvent.CropGrowEvent.Post event) -> p.heard("POST", event.getPos()));
            growth = p;
        }
        return growth;
    }

    private static List<Path> roots(String modId) {
        return List.of(ModList.get().getModFileById(modId).getFile().getSecureJar().getRootPath());
    }

    @Override
    public long emptyRoom(ServerLevel level, BlockPos pos, Direction side) {
        net.minecraft.world.level.block.entity.BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = blockEntity == null ? null
                : blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve().orElse(null);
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
        // Forge 47's item handlers keep no transaction to roll back: a move a storage network gives up is
        // one it only simulated. So both lookups insert simulated, root or nested alike, and the jar is to be
        // left as it was.
        return new int[]{simulatedInsert(level, pos, side, first), simulatedInsert(level, pos, side, second)};
    }

    private static int simulatedInsert(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        IItemHandler handler = handlerAt(level, pos, side);
        return stack.getCount() - ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).getCount();
    }

    private static IItemHandler handlerAt(ServerLevel level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos).getCapability(ForgeCapabilities.ITEM_HANDLER, side)
                .orElseThrow(() -> new IllegalStateException("no item handler at " + pos));
    }

    @Override
    public int[] insertStacked(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        IItemHandler handler = handlerAt(level, pos, side);
        int simulated = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).getCount();
        int real = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false).getCount();
        return new int[]{simulated, real};
    }

    @Override
    public int emptySlots(ServerLevel level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = blockEntity == null ? null
                : blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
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
        // A bottle is a third of Forge's thousand-millibucket bucket; three ask for the whole bucket. This version's
        // handlers have no transaction: a rolled-back move is a simulated one.
        int asked = bottles >= 3 ? 1000 * (bottles / 3) : bottles * 333;
        long taken = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = fluidsAt(level, pos, side);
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
    public double drawWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort) {
        int asked = (int) Math.floor(buckets * 1000 + 1e-9);
        long taken = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = fluidsAt(level, pos, side);
            if (handler == null) {
                return -1;
            }
            taken += handler.drain(new FluidStack(Fluids.WATER, asked),
                    abort ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE).getAmount();
        }
        return taken / 1000.0;
    }

    @Override
    public java.util.function.DoubleUnaryOperator heldWaterSource(ServerLevel level, BlockPos pos, Direction side) {
        IFluidHandler handler = fluidsAt(level, pos, side);
        return buckets -> handler == null ? -1 : handler.drain((int) Math.floor(buckets * 1000 + 1e-9),
                IFluidHandler.FluidAction.EXECUTE).getAmount() / 1000.0;
    }

    /** The fluid handler a pipe on {@code side} of {@code pos} finds, or null: on this version only a block entity has one. */
    private static IFluidHandler fluidsAt(ServerLevel level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity == null ? null : blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, side).resolve().orElse(null);
    }

    @Override
    public int insertFluid(ServerLevel level, BlockPos pos, Direction side, boolean milk, boolean bucket, int lookups, boolean abort) {
        // The milk is Forge's own, switched on by the test mod (ForgeGameTests).
        int measure = bucket ? 1000 : 250;
        long poured = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = fluidsAt(level, pos, side);
            if (handler == null) {
                return -1;
            }
            poured += handler.fill(new FluidStack(milk ? ForgeMod.MILK.get() : Fluids.WATER, measure),
                    abort ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
        }
        return (int) (poured / measure);
    }

    @Override
    public java.util.function.BooleanSupplier watchFluidStorage(ServerLevel level, BlockPos pos, Direction side) {
        // What a pipe does on this version: it keeps what it found until that says it is gone, then looks again.
        AtomicReference<LazyOptional<IFluidHandler>> kept = new AtomicReference<>(LazyOptional.empty());
        return () -> {
            if (!kept.get().isPresent()) {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                kept.set(blockEntity == null ? LazyOptional.empty()
                        : blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, side));
            }
            return kept.get().isPresent();
        };
    }

    @Override
    public double offerWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort) {
        int offered = (int) Math.floor(buckets * 1000 + 1e-9);
        long poured = 0;
        for (int i = 0; i < lookups; i++) {
            IFluidHandler handler = fluidsAt(level, pos, side);
            if (handler == null) {
                return -1;
            }
            poured += handler.fill(new FluidStack(Fluids.WATER, offered),
                    abort ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE);
        }
        return poured / 1000.0;
    }

    @Override
    public double pipeWater(ServerLevel level, BlockPos from, Direction fromSide, BlockPos to, Direction toSide, double buckets) {
        IFluidHandler source = fluidsAt(level, from, fromSide);
        IFluidHandler target = fluidsAt(level, to, toSide);
        if (source == null || target == null) {
            return -1;
        }
        // Drains and fills simulated first, then moves what both sides agreed on, as most pipes do.
        return net.minecraftforge.fluids.FluidUtil.tryFluidTransfer(target, source,
                (int) Math.floor(buckets * 1000 + 1e-9), true).getAmount() / 1000.0;
    }
}
