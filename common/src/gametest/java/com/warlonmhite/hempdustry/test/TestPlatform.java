package com.warlonmhite.hempdustry.test;

import net.minecraft.world.level.block.state.BlockState;
import com.github.bsideup.jabel.Desugar;
import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import com.google.gson.JsonElement;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import java.lang.reflect.Field;
import net.minecraft.world.level.storage.loot.LootTable;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What the game tests ask of the loader they run on, beyond what the mod itself asks of it
 * ({@link Services}). Each loader's test source set ships one implementation, named in its
 * {@code META-INF/services}.
 */
public interface TestPlatform {
    TestPlatform INSTANCE = Services.load(TestPlatform.class);

    /** The loader this test mod was built for, as Modrinth names it -- written down here, not asked of the mod. */
    String loaderName();

    /**
     * Every datapack registry the mod loads, with the codec its files are read with. Minecraft 1.16.5
     * has no datapack registries a mod can add, so the strains and the balance files are the mod's own
     * {@link DataRegistries} on every loader; they are read off its declarations, which it keeps to
     * itself.
     */
    static List<RegistryData<?>> dynamicRegistries() {
        try {
            Field declaredField = DataRegistries.class.getDeclaredField("DECLARED");
            declaredField.setAccessible(true);
            List<RegistryData<?>> out = new ArrayList<>();
            for (Object declared : ((Map<?, ?>) declaredField.get(null)).values()) {
                Field key = declared.getClass().getDeclaredField("key");
                Field codec = declared.getClass().getDeclaredField("codec");
                key.setAccessible(true);
                codec.setAccessible(true);
                out.add(registryData(key.get(declared), codec.get(declared)));
            }
            return out;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("DataRegistries no longer keeps its declarations where the tests read them", e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static RegistryData<?> registryData(Object key, Object codec) {
        return new RegistryData((ResourceKey) key, (Codec) codec);
    }

    /** A datapack registry and the codec its files are read with: vanilla's {@code RegistryDataLoader.RegistryData} from 1.19.3 on. */
    @Desugar
    record RegistryData<T>(ResourceKey<? extends Registry<T>> key, Codec<T> elementCodec) {
    }

    /**
     * The registries this mod's registration left closed that were open before it, as the test mod, loaded after it,
     * found them while the game started.
     */
    List<ResourceLocation> registriesClosedEarly();

    /**
     * Leaves on a mock player's connection what the loader's login handshake leaves on a real
     * client's, so the player list takes the player as it takes one who logged in.
     */
    void markAsHandshaken(net.minecraft.network.Connection connection);

    /**
     * Whether a block in {@code state} keeps a block entity, as the loader asks it: vanilla 1.16.5 asks the block
     * whatever its state, Forge the state.
     */
    boolean hasBlockEntity(BlockState state);

    /** The folders, or the jar, the mod's resources are read from. */
    List<Path> modRoots();

    /** The same for this test mod: its classes, its test files and the frozen release baselines. */
    List<Path> testModRoots();

    /**
     * The chance {@code item} raises a composter's level, as the loader's composter reads it -- a
     * table in code on Fabric, a data map on NeoForge -- or {@code -1} when it does not compost.
     */
    float compostChance(ItemLike item);

    /**
     * The loot table a file holds, read as the server reads one from a data pack. Forge 36 names each pool and
     * entry while it reads, from a context only its own loading sets up, so vanilla's serializer alone throws on
     * any table with a pool.
     */
    LootTable lootTable(ResourceLocation id, JsonElement file);

    /**
     * How many ticks {@code stack} burns in a furnace, as the loader's furnace reads it -- Fabric's fuel
     * registry, NeoForge's data map -- or {@code 0} when it is no fuel.
     */
    int burnTime(ItemStack stack);

    /** How readily {@code block} burns, as the loader's fire reads it: zero and zero for a block that does not. */
    Flammability flammability(Block block);

    /** The odds of catching fire and of burning away, vanilla's {@code igniteOdds} and {@code burnOdds}. */
    @Desugar
    record Flammability(int igniteOdds, int burnOdds) {
    }

    /**
     * A listener on the loader's own bus for each of the four addon events -- Fabric's
     * {@code HempdustryEvents}, NeoForge's classes in {@code com.warlonmhite.hempdustry.api} -- which
     * writes down what each carried. Registered the first time it is asked for, and kept.
     */
    AddonProbe addonProbe();

    /**
     * The loader's fake player in {@code level} under {@code profile}: a machine that borrows its
     * owner's name and UUID, as Create's deployer does.
     */
    ServerPlayer fakePlayer(ServerLevel level, GameProfile profile);

    /** What the addon events carried, as another mod's listener would have heard it. */
    final class AddonProbe {
        private final List<Heard> heard = new ArrayList<>();
        private boolean refuse;

        /** While set, the probe refuses every hit, as a listener may. */
        public void refuseHits(boolean refuse) {
            this.refuse = refuse;
        }

        /** Every event heard since the last call, in order; forgets them. */
        public List<Heard> take() {
            List<Heard> taken = ImmutableList.copyOf(heard);
            heard.clear();
            return taken;
        }

        /** For the loader's listeners: an event, named as Fabric's field is, and its payload in order. */
        public void heard(String event, Object... payload) {
            heard.add(new Heard(event, java.util.Arrays.asList(payload.clone())));
        }

        /** For the loader's listeners: whether to refuse the hit being asked about. */
        public boolean refusing() {
            return refuse;
        }
    }

    @Desugar
    record Heard(String event, List<Object> payload) {
    }

    /**
     * A listener on the loader's crop-growth events -- NeoForge's {@code CropGrowEvent.Pre} and {@code .Post},
     * the ones other mods read growth by -- registered the first time it is asked for, and kept; {@code null}
     * on a loader that has no such events (Fabric).
     */
    CropGrowthProbe cropGrowthProbe();

    /**
     * What the crop-growth events said about one watched block. Only that block is heard and only that block
     * can be held back, so tests running beside it in the same batch grow as they always do.
     */
    final class CropGrowthProbe {
        private final List<String> heard = new ArrayList<>();
        private BlockPos watched;
        private boolean refuse;

        /** Watches {@code pos} from now on, forgetting what was heard; while {@code refuse}, answers its Pre with "do not grow". */
        public synchronized void watch(BlockPos pos, boolean refuse) {
            this.watched = pos.immutable();
            this.refuse = refuse;
            this.heard.clear();
        }

        /** Stops watching. */
        public synchronized void stop() {
            this.watched = null;
            this.refuse = false;
        }

        /** The events heard at the watched block since the last call, in order ({@code PRE}, {@code POST}); forgets them. */
        public synchronized List<String> take() {
            List<String> taken = ImmutableList.copyOf(heard);
            heard.clear();
            return taken;
        }

        /** For the loader's listeners. */
        public synchronized void heard(String event, BlockPos pos) {
            if (pos.equals(watched)) {
                heard.add(event);
            }
        }

        /** For the loader's listeners: whether to hold the crop at {@code pos} back. */
        public synchronized boolean refusing(BlockPos pos) {
            return refuse && pos.equals(watched);
        }
    }

    /**
     * Inserts {@code first} through one lookup of the item storage at {@code pos} and {@code second}
     * through a second lookup, both in the root transaction or, when {@code nested}, both in a nested
     * transaction that commits into it, then rolls the root back, as a storage network that looks a block
     * up twice in one move and gives up would. Answers how many items each lookup took.
     */
    /**
     * The room the item storage at {@code pos} shows on {@code side} for a kind it does not hold yet, as a pipe or a
     * storage network reads it: on Fabric the blank views' capacities, on NeoForge the empty indices' capacities for
     * no resource in particular.
     */
    long emptyRoom(ServerLevel level, BlockPos pos, Direction side);

    int[] insertThroughTwoLookupsAndAbort(ServerLevel level, BlockPos pos, Direction side, ItemStack first,
                                          ItemStack second, boolean nested);

    /**
     * Puts {@code stack} into the item storage at {@code pos} as a storage network does, simulated first and then for
     * real: on NeoForge through {@code ItemHandlerHelper.insertItemStacked}, which asks slot by slot, the stacks it
     * matches and then the empty slots; on Fabric in a transaction, aborted and then committed. Answers what each
     * left of the stack.
     */
    int[] insertStacked(ServerLevel level, BlockPos pos, Direction side, ItemStack stack);

    /** The empty slots (NeoForge) or blank views (Fabric) the item storage at {@code pos} lists on {@code side}. */
    int emptySlots(ServerLevel level, BlockPos pos, Direction side);

    /**
     * Takes water out of the fluid storage the block at {@code pos} exposes on {@code side}, through the loader's own
     * fluid API: {@code lookups} lookups in one root transaction, each asking for {@code bottles} bottles' worth (a
     * third of a bucket each; three is a whole bucket on any loader), then commits, or rolls back if {@code abort}.
     * Answers the water taken in all, in bottles, or -1 when nothing there exposes a fluid storage.
     */
    int extractWater(ServerLevel level, BlockPos pos, Direction side, int bottles, int lookups, boolean abort);

    /**
     * Asks the fluid storage at {@code pos} on {@code side} for water as a pipe does, {@code buckets} of a bucket at a
     * time in the loader's own units (rounded down: 50 mB on Forge, 4,050 droplets on Fabric for a twentieth):
     * {@code lookups} lookups in one root transaction, then commits, or rolls back if {@code abort} (Forge: a
     * simulated drain). Answers what came out, in buckets, or -1 when nothing there exposes a fluid storage.
     */
    double drawWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort);

    /**
     * Looks up the fluid storage at {@code pos} on {@code side} once, now, and keeps it, as a pipe holds the handler of
     * its neighbour: each call of the answer asks that same storage for its argument's worth of water, in buckets,
     * and commits, answering what came out, or -1 when nothing was found there.
     */
    java.util.function.DoubleUnaryOperator heldWaterSource(ServerLevel level, BlockPos pos, Direction side);

    /**
     * Pours water, or milk if {@code milk}, into the fluid storage the block at {@code pos} exposes on {@code side}, through
     * the loader's own fluid API: {@code lookups} lookups in one root transaction, each offering one bucket's worth if
     * {@code bucket}, else one bottle's (250 mB on Forge, Fabric's bottle on Fabric), then commits, or rolls back if
     * {@code abort}. Answers how many of those measures went in, or -1 when nothing there exposes a fluid storage.
     */
    int insertFluid(ServerLevel level, BlockPos pos, Direction side, boolean milk, boolean bucket, int lookups, boolean abort);

    /**
     * Watches the fluid storage at {@code pos} on {@code side} the way a pipe does, through the loader's own cached
     * lookup made now (Fabric's {@code BlockApiCache}; Forge 36 has none, so a pipe there keeps the block entity's
     * {@code LazyOptional} until it is invalidated): each call of the
     * answer says whether that cache finds a fluid storage there at that moment.
     */
    java.util.function.BooleanSupplier watchFluidStorage(ServerLevel level, BlockPos pos, Direction side);

    /**
     * Offers water to the fluid storage at {@code pos} on {@code side} as a pipe does, {@code buckets} of a bucket at a
     * time in the loader's own units (rounded down: a third is 333 mB on Forge, 27,000 droplets on Fabric):
     * {@code lookups} lookups in one root transaction, then commits, or rolls back if {@code abort}. Answers what went
     * in, in buckets, or -1 when nothing there exposes a fluid storage.
     */
    double offerWater(ServerLevel level, BlockPos pos, Direction side, double buckets, int lookups, boolean abort);

    /**
     * Moves up to {@code buckets} of a bucket of water from the fluid storage at {@code from} to the one at {@code to},
     * as a pipe between them does, with the loader's own mover (Forge's {@code FluidUtil.tryFluidTransfer}, Fabric's
     * {@code StorageUtil.move}). Answers what moved, in buckets, or -1 when either end exposes no fluid storage.
     */
    double pipeWater(ServerLevel level, BlockPos from, Direction fromSide, BlockPos to, Direction toSide, double buckets);
}
