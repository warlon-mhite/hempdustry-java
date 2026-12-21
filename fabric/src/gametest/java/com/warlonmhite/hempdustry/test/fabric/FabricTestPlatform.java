package com.warlonmhite.hempdustry.test.fabric;

import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.minecraft.world.level.material.Fluids;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.api.HempdustryEvents;
import com.warlonmhite.hempdustry.test.HempdustryGameTests;
import com.warlonmhite.hempdustry.test.TestPlatform;
import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;

import java.nio.file.Path;
import java.util.List;

public final class FabricTestPlatform implements TestPlatform {
    private AddonProbe probe;

    @Override
    public String loaderName() {
        return "fabric";
    }

    @Override
    public List<RegistryDataLoader.RegistryData<?>> dynamicRegistries() {
        return DynamicRegistries.getDynamicRegistries();
    }

    @Override
    public List<Path> modRoots() {
        return roots(Hempdustry.MOD_ID);
    }

    @Override
    public List<Path> testModRoots() {
        return roots(HempdustryGameTests.NAMESPACE);
    }

    @Override
    public float compostChance(ItemLike item) {
        // Fabric's registry writes vanilla's own table, which the composter reads.
        return ComposterBlock.COMPOSTABLES.getOrDefault(item.asItem(), -1.0F);
    }

    @Override
    public int burnTime(ItemStack stack) {
        Integer ticks = FuelRegistry.INSTANCE.get(stack.getItem());
        return ticks == null ? 0 : ticks;
    }

    @Override
    public Flammability flammability(Block block) {
        // Fabric calls them burn and spread: the odds of catching fire, and of burning away.
        FlammableBlockRegistry.Entry entry = FlammableBlockRegistry.getDefaultInstance().get(block);
        return entry == null ? new Flammability(0, 0) : new Flammability(entry.getBurnChance(), entry.getSpreadChance());
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level) {
        return FakePlayer.get(level);
    }

    @Override
    public ServerPlayer fakePlayer(ServerLevel level, GameProfile profile) {
        return FakePlayer.get(level, profile);
    }

    @Override
    public boolean wearOnTheBack(ServerPlayer player, ItemStack stack) {
        if (!FabricLoader.getInstance().isModLoaded("trinkets")) {
            return false;
        }
        dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(player).orElseThrow()
                .getInventory().get("chest").get("back").setItem(0, stack);
        return true;
    }

    @Override
    public boolean wearInTravelersSlot(ServerPlayer player, ItemStack stack) {
        if (!FabricLoader.getInstance().isModLoaded("travelersbackpack")) {
            return false;
        }
        ((com.tiviacz.travelersbackpack.attachment.TravelersBackpackAttachment) com.tiviacz.travelersbackpack.attachment.AttachmentUtils.getAttachment(player).orElseThrow()).backpack = stack;
        return true;
    }

    @Override
    public ItemStack travelersBackpack(java.util.List<ItemStack> inside) {
        if (!FabricLoader.getInstance().isModLoaded("travelersbackpack")) {
            return ItemStack.EMPTY;
        }
        ItemStack backpack = new ItemStack(com.tiviacz.travelersbackpack.init.ModItems.STANDARD_TRAVELERS_BACKPACK);
        backpack.set(com.tiviacz.travelersbackpack.init.ModDataComponents.BACKPACK_CONTAINER,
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
            HempdustryEvents.ALLOW_SMOKE.register((player, contents, device) -> {
                p.heard("ALLOW_SMOKE", player, contents, device);
                return !p.refusing();
            });
            HempdustryEvents.AFTER_SMOKE.register((player, contents, device) -> p.heard("AFTER_SMOKE", player, contents, device));
            HempdustryEvents.AFTER_EAT.register((player, tier, quality) -> p.heard("AFTER_EAT", player, tier, quality));
            HempdustryEvents.AFTER_INFUSE.register((world, pos, strength, quality) -> p.heard("AFTER_INFUSE", world, pos, strength, quality));
            probe = p;
        }
        return probe;
    }

    /** Fabric has no crop-growth events: nothing of another mod's hears a crop grow there, ours or vanilla's. */
    @Override
    public CropGrowthProbe cropGrowthProbe() {
        return null;
    }

    private static List<Path> roots(String modId) {
        return FabricLoader.getInstance().getModContainer(modId).orElseThrow().getRootPaths();
    }

    @Override
    public int[] insertThroughTwoLookupsAndAbort(ServerLevel level, BlockPos pos, Direction side, ItemStack first,
                                                 ItemStack second, boolean nested) {
        try (Transaction outer = Transaction.openOuter()) {
            int[] took;
            if (nested) {
                try (Transaction inner = outer.openNested()) {
                    took = twoLookups(level, pos, side, first, second, inner);
                    inner.commit();
                }
            } else {
                took = twoLookups(level, pos, side, first, second, outer);
            }
            outer.abort();
            return took;
        }
    }

    private static int[] twoLookups(ServerLevel level, BlockPos pos, Direction side, ItemStack first, ItemStack second,
                                    Transaction transaction) {
        Storage<ItemVariant> a = ItemStorage.SIDED.find(level, pos, side);
        long tookA = a.insert(ItemVariant.of(first), first.getCount(), transaction);
        Storage<ItemVariant> b = ItemStorage.SIDED.find(level, pos, side);
        long tookB = b.insert(ItemVariant.of(second), second.getCount(), transaction);
        return new int[]{(int) tookA, (int) tookB};
    }

    @Override
    public long emptyRoom(ServerLevel level, BlockPos pos, Direction side) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        long room = 0;
        if (storage != null) {
            for (var view : storage) {
                if (view.isResourceBlank()) {
                    room += view.getCapacity() - view.getAmount();
                }
            }
        }
        return room;
    }

    @Override
    public int[] insertStacked(ServerLevel level, BlockPos pos, Direction side, ItemStack stack) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        ItemVariant variant = ItemVariant.of(stack);
        long simulated;
        try (Transaction transaction = Transaction.openOuter()) {
            simulated = storage.insert(variant, stack.getCount(), transaction);
        }
        long real;
        try (Transaction transaction = Transaction.openOuter()) {
            real = storage.insert(variant, stack.getCount(), transaction);
            transaction.commit();
        }
        return new int[]{stack.getCount() - (int) simulated, stack.getCount() - (int) real};
    }

    @Override
    public int emptySlots(ServerLevel level, BlockPos pos, Direction side) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        int blank = 0;
        if (storage != null) {
            for (var view : storage) {
                if (view.isResourceBlank()) {
                    blank++;
                }
            }
        }
        return blank;
    }

    @Override
    public int extractWater(ServerLevel level, BlockPos pos, Direction side, int bottles, int lookups, boolean abort) {
        long taken = 0;
        try (Transaction outer = Transaction.openOuter()) {
            for (int i = 0; i < lookups; i++) {
                Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
                if (storage == null) {
                    return -1;
                }
                taken += storage.extract(FluidVariant.of(Fluids.WATER), bottles * FluidConstants.BOTTLE, outer);
            }
            if (abort) {
                outer.abort();
            } else {
                outer.commit();
            }
        }
        return (int) (taken / FluidConstants.BOTTLE);
    }

    @Override
    public int insertFluid(ServerLevel level, BlockPos pos, Direction side, boolean milk, boolean bucket, int lookups, boolean abort) {
        long measure = bucket ? FluidConstants.BUCKET : FluidConstants.BOTTLE;
        long poured = 0;
        try (Transaction outer = Transaction.openOuter()) {
            for (int i = 0; i < lookups; i++) {
                Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
                if (storage == null) {
                    return -1;
                }
                poured += storage.insert(FluidVariant.of(milk ? FabricGameTests.MILK : Fluids.WATER), measure, outer);
            }
            if (abort) {
                outer.abort();
            } else {
                outer.commit();
            }
        }
        return (int) (poured / measure);
    }

    @Override
    public java.util.function.BooleanSupplier watchFluidStorage(ServerLevel level, BlockPos pos, Direction side) {
        BlockApiCache<Storage<FluidVariant>, Direction> cache = BlockApiCache.create(FluidStorage.SIDED, level, pos.immutable());
        return () -> cache.find(side) != null;
    }

    @Override
    public double offerWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort) {
        long offered = (long) Math.floor(buckets * FluidConstants.BUCKET + 1e-6);
        long poured = 0;
        try (Transaction outer = Transaction.openOuter()) {
            for (int i = 0; i < lookups; i++) {
                Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
                if (storage == null) {
                    return -1;
                }
                poured += storage.insert(FluidVariant.of(Fluids.WATER), offered, outer);
            }
            if (abort) {
                outer.abort();
            } else {
                outer.commit();
            }
        }
        return poured / (double) FluidConstants.BUCKET;
    }

    @Override
    public double drawWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort) {
        long asked = (long) Math.floor(buckets * FluidConstants.BUCKET + 1e-6);
        long taken = 0;
        try (Transaction outer = Transaction.openOuter()) {
            for (int i = 0; i < lookups; i++) {
                Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
                if (storage == null) {
                    return -1;
                }
                taken += storage.extract(FluidVariant.of(Fluids.WATER), asked, outer);
            }
            if (abort) {
                outer.abort();
            } else {
                outer.commit();
            }
        }
        return taken / (double) FluidConstants.BUCKET;
    }

    @Override
    public double pipeWater(ServerLevel level, BlockPos from, Direction fromSide, BlockPos to, Direction toSide, double buckets) {
        Storage<FluidVariant> source = FluidStorage.SIDED.find(level, from, fromSide);
        Storage<FluidVariant> target = FluidStorage.SIDED.find(level, to, toSide);
        if (source == null || target == null) {
            return -1;
        }
        long moved = net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(source, target, variant -> true,
                (long) Math.floor(buckets * FluidConstants.BUCKET + 1e-6), null);
        return moved / (double) FluidConstants.BUCKET;
    }

    @Override
    public java.util.function.DoubleUnaryOperator heldWaterSource(ServerLevel level, BlockPos pos, Direction side) {
        Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
        return buckets -> {
            if (storage == null) {
                return -1;
            }
            try (Transaction outer = Transaction.openOuter()) {
                long taken = storage.extract(FluidVariant.of(Fluids.WATER),
                        (long) Math.floor(buckets * FluidConstants.BUCKET + 1e-6), outer);
                outer.commit();
                return taken / (double) FluidConstants.BUCKET;
            }
        };
    }
}
