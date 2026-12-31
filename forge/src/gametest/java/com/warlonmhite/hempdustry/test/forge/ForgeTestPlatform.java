package com.warlonmhite.hempdustry.test.forge;

import com.google.common.collect.ImmutableList;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraft.world.level.block.ComposterBlock;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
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
import com.warlonmhite.hempdustry.test.HempdustryGameTests;
import com.warlonmhite.hempdustry.test.TestPlatform;
import io.netty.util.AttributeKey;
import net.minecraft.network.Connection;
import net.minecraftforge.fml.loading.moddiscovery.ModFile;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import net.minecraft.world.item.ItemStack;
import com.google.gson.JsonElement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import net.minecraft.world.level.storage.loot.Deserializers;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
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
    public void markAsHandshaken(Connection connection) {
        // What FMLHandshakeHandler leaves on a channel once a modded client has logged in; Forge 36's
        // player list reads it as the player joins (NetworkHooks#getConnectionType), and finds null on
        // a channel no handshake ran on.
        connection.channel().attr(AttributeKey.<String>valueOf("fml:netversion")).set(FMLNetworkConstants.NETVERSION);
    }

    @Override
    public boolean hasBlockEntity(BlockState state) {
        return state.hasTileEntity();
    }

    @Override
    public List<Path> modRoots() {
        return roots(Hempdustry.MOD_ID, Hempdustry.class);
    }

    @Override
    public List<Path> testModRoots() {
        return roots(ForgeGameTests.MOD_ID, HempdustryGameTests.class);
    }

    @Override
    public LootTable lootTable(ResourceLocation id, JsonElement file) {
        // custom: a mod's or a data pack's table, as LootTables#apply reads every file outside vanilla's own
        return ForgeHooks.loadLootTable(Deserializers.createLootTableSerializer().create(), id, file, true,
                ServerLifecycleHooks.getCurrentServer().getLootTables());
    }

    @Override
    public float compostChance(ItemLike item) {
        // Vanilla's own table, which Forge 36's composter reads.
        return ComposterBlock.COMPOSTABLES.getOrDefault(item.asItem(), -1.0F);
    }

    @Override
    public int burnTime(ItemStack stack) {
        return ForgeHooks.getBurnTime(stack);
    }

    @Override
    public Flammability flammability(Block block) {
        // Vanilla's table, which Forge's fire reads unless a block says otherwise; 1.16.5 calls the
        // ignite odds flame odds.
        FireBlock fire = (FireBlock) Blocks.FIRE;
        BlockState state = block.defaultBlockState();
        return new Flammability(fire.getFlameOdds(state), fire.getBurnOdd(state));
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
        return FakePlayerFactory.get(level, profile);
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

    /**
     * Where a mod's files are read from: the root its manifest sits in and the root one of its classes
     * sits in -- two folders of a dev run, or the same jar. Forge 36's class loader names no code
     * source, so the classes' root is found through the mod's file as well.
     */
    private static List<Path> roots(String modId, Class<?> member) {
        ModFile file = ModList.get().getModFileById(modId).getFile();
        Path manifest = file.findResource("META-INF/mods.toml");
        Path type = file.findResource(member.getName().replace('.', '/') + ".class");
        Path classes = type;
        for (int i = 0; i < member.getName().split("\\.").length; i++) {
            classes = classes.getParent();
        }
        Path resources = manifest.getParent().getParent();
        return resources.equals(classes) ? ImmutableList.of(resources) : ImmutableList.of(resources, classes);
    }

    @Override
    public long emptyRoom(ServerLevel level, BlockPos pos, Direction side) {
        net.minecraft.world.level.block.entity.BlockEntity blockEntity = level.getBlockEntity(pos);
        IItemHandler handler = blockEntity == null ? null
                : blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).resolve().orElse(null);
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
        // Forge 36's item handlers keep no transaction to roll back: a move a storage network gives up is
        // one it only simulated. So both lookups insert simulated, root or nested alike, and the jar is to be
        // left as it was.
        return new int[]{simulatedInsert(level, pos, side, first), simulatedInsert(level, pos, side, second)};
    }

    private static int simulatedInsert(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        IItemHandler handler = handlerAt(level, pos, side);
        return stack.getCount() - ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).getCount();
    }

    private static IItemHandler handlerAt(ServerLevel level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side)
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
                : blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).orElse(null);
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
        return blockEntity == null ? null : blockEntity.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side).resolve().orElse(null);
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
                        : blockEntity.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side));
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
