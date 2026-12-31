package com.warlonmhite.hempdustry.block.entity.custom;

import com.warlonmhite.hempdustry.block.custom.stash.StashFill;
import com.warlonmhite.hempdustry.block.custom.stash.StashJarBlock;
import com.warlonmhite.hempdustry.block.custom.stash.StashPieces;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.component.StashContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A placed Stash Jar's contents. The jar is the item set down, so this holds exactly the item's
 * {@code stash_contents} and hands it back to the loot table's {@code copy_components} when the block
 * breaks; any other component the item carried (a name from the anvil) rides through untouched.
 *
 * <p>Not a {@code Container}: its entries are an ordered list that grows and shrinks, which no fixed
 * slot view can show without its slots shifting under a pipe. Each loader's transfer API reaches it
 * through a storage of its own over {@link #contents()} and {@link #setContentsInTransaction}, and a
 * hopper through that same storage. A container would also spill on removal
 * ({@code BlockEntity#preRemoveSideEffects}), which a jar that drops itself whole must never do.
 *
 * <p>The client gets only what it draws: the stash pieces' colours and how many items are inside, never
 * the stash itself, so a full Diamond jar costs a chunk packet a few numbers. The pieces are tinted from
 * those colours when the chunk section is rebuilt, which happens only when they change; no renderer runs
 * each frame.
 */
public class StashJarBlockEntity extends BlockEntity {
    private static final String CONTENTS = "contents";
    // Where a world from before Minecraft 1.20.5 keeps a placed jar's anvil name. Read, never written.
    private static final String OLD_NAME = "CustomName";
    // The client's view, in the update packet only: never saved, never read on the server.
    private static final String BODIES = "piece_bodies";
    private static final String PISTILS = "piece_pistils";
    private static final String COUNT = "count";

    private StashContents contents = StashContents.EMPTY;
    // The anvil name an older world saved, from the load until the jar joins its level (setLevel).
    private @Nullable Component oldName;
    // On the client: what the server last sent. On the server: what it last sent, so it sends only a change.
    private StashPieces.Colours shownPieces = StashPieces.Colours.NONE;
    private int shownCount;
    // The loader's transfer handler over this jar, made on the first lookup and kept for the jar's life.
    // Each handler is a snapshot participant of its own: a pipe that looked the jar up twice in one
    // transaction would hold two over the same contents, and a rollback could restore the wrong one.
    private Object transferHandler;
    // On the client only: when a hand last opened this jar (game time) and how, for the lid's renderer.
    private long lidOpenedAt = Long.MIN_VALUE;
    private int lidMotion;
    // On the server only, in memory: the game time until which the jar smells, after a hand opened it. Never
    // saved, so a chunk reloaded is a jar shut again.
    private long smellUntil = Long.MIN_VALUE;

    /**
     * The block event a hand opening the jar sends, so every player near enough sees the lid lift
     * (vanilla's 64 blocks, as a chest's lid). Its value is {@link #lidMotion(StashNose, Direction)}.
     */
    public static final int LID_EVENT = 1;
    /** The lid's motion when buds go in rather than out: a quick lift, no smell to let out. */
    public static final int INSERTED = 7;

    public StashJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STASH_JAR, pos, state);
    }

    /** Items this jar holds at most: its block's, so a Gilded jar placed holds what the Gilded item holds. */
    public int capacity() {
        return getBlockState().getBlock() instanceof StashJarBlock jar ? jar.capacity() : 0;
    }

    /** What this jar holds. On the server only: the client is never sent the stash ({@link #shownCount}). */
    public StashContents contents() {
        return contents;
    }

    /** How many items this jar holds, on either side: the server's count, or the one it last sent. */
    public int shownCount() {
        return level != null && level.isClientSide() ? shownCount : contents.count();
    }

    /** Lets the jar's smell out until {@code gameTime}: a hand opened it. */
    public void letSmellOut(long gameTime) {
        smellUntil = gameTime;
    }

    /** Whether the jar is open and smells at {@code gameTime}, for creepers ({@code StashSmell}). */
    public boolean smells(long gameTime) {
        return gameTime < smellUntil;
    }

    /**
     * Puts as much of {@code stack} in as there is room for, shrinking it, and returns how many went
     * in. Anything outside {@code #hempdustry:stash_jar_storable} is refused.
     */
    public int insert(ItemStack stack) {
        StashContents.Mutable working = contents.mutable();
        int moved = working.insert(stack, capacity());
        if (moved > 0) {
            setContents(working.toImmutable());
        }
        return moved;
    }

    /** Takes out the best stack of the strain put in last, up to a stack, or empty if the jar is. */
    public ItemStack removeLast() {
        StashContents.Mutable working = contents.mutable();
        ItemStack out = working.removeOne();
        if (!out.isEmpty()) {
            setContents(working.toImmutable());
        }
        return out;
    }

    /**
     * This jar's one transfer handler on the running loader, made by {@code make} the first time it is
     * asked for. Every lookup answers the same object, so a transaction sees one snapshot of the
     * contents however many times a pipe or a storage network looks the jar up.
     */
    @SuppressWarnings("unchecked")
    public <T> T transferHandler(Function<StashJarBlockEntity, T> make) {
        if (transferHandler == null) {
            transferHandler = make.apply(this);
        }
        return (T) transferHandler;
    }

    /** Sets the contents and tells the world: the fill level, comparators, the client's copy. */
    public void setContents(StashContents next) {
        contents = next;
        contentsChanged();
    }

    /**
     * Sets the contents inside a transfer transaction, telling no one: the transaction may still roll
     * back, and the loader's journal calls {@link #contentsChanged} once its root commits.
     */
    public void setContentsInTransaction(StashContents next) {
        contents = next;
    }

    /**
     * A pipe's insert, inside its transaction: as much of {@code stack} as fits goes in, the stack is
     * shrunk by it and that many is returned. Refuses what the tag refuses. {@code beforeChange} runs
     * only when something moves (the transaction's snapshot); the world hears of it when the
     * transaction commits ({@link #contentsChanged}).
     */
    public int insertInTransaction(ItemStack stack, Runnable beforeChange) {
        StashContents.Mutable working = contents.mutable();
        int moved = working.insert(stack, capacity());
        if (moved > 0) {
            beforeChange.run();
            contents = working.toImmutable();
        }
        return moved;
    }

    /**
     * A pipe's extract, inside its transaction: up to {@code max} items {@code matches} accepts, newest
     * entry first and each entry's best buds first. {@code beforeChange} runs only when something moves, so a pipe asking every tick for what
     * the jar does not hold takes no snapshot and wakes no one.
     */
    public int extractInTransaction(Predicate<ItemStack> matches, int max, Runnable beforeChange) {
        StashContents.Mutable working = contents.mutable();
        int taken = working.extract(matches, max).stream().mapToInt(ItemStack::getCount).sum();
        if (taken > 0) {
            beforeChange.run();
            contents = working.toImmutable();
        }
        return taken;
    }

    /** After the contents changed: the fill level, the comparator, a save, the client's copy. */
    public void contentsChanged() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(StashFill.PROPERTY)) {
            StashFill fill = StashFill.of(contents.count(), capacity());
            if (state.getValue(StashFill.PROPERTY) != fill) {
                state = state.setValue(StashFill.PROPERTY, fill);
                level.setBlock(worldPosition, state, Block.UPDATE_ALL);
            }
        }
        setChanged();
        // The client draws only the pieces and needs the count only to know an empty jar: anything
        // else changing sends nothing.
        StashPieces.Colours pieces = pieceColours();
        if (!pieces.equals(shownPieces) || (contents.count() == 0) != (shownCount == 0)) {
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * The body and pistil colours of each stash piece the model shows, largest share first: on the
     * server worked out from the contents (and kept on them), on the client the ones last sent.
     */
    public StashPieces.Colours pieceColours() {
        if (level != null && level.isClientSide()) {
            return shownPieces;
        }
        return contents.pieceColours(capacity(), level == null ? null : level.registryAccess());
    }

    @Override
    protected void loadAdditional(ValueInput view) {
        super.loadAdditional(view);
        contents = view.read(CONTENTS, StashContents.CODEC).orElse(StashContents.EMPTY).withoutSelection();
        oldName = parseCustomNameSafe(view, OLD_NAME);
        // The client's update: what it draws. The pieces' colours are baked into the chunk section, so
        // it is rebuilt when they change, and only then.
        int[] bodies = view.getIntArray(BODIES).orElse(null);
        int[] pistils = view.getIntArray(PISTILS).orElse(null);
        if (bodies != null && pistils != null && bodies.length == pistils.length) {
            StashPieces.Colours next = new StashPieces.Colours(bodies, pistils);
            boolean changed = !next.equals(shownPieces);
            shownPieces = next;
            shownCount = view.getIntOr(COUNT, 0);
            if (changed && level != null && level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    /**
     * Moves an anvil name from before Minecraft 1.20.5 to the jar's components, where a jar set down on this version
     * keeps its own, so it is saved and dropped as any other. Not in the load itself: the game sets the components it
     * read right after it.
     */
    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (oldName != null) {
            if (!components().has(DataComponents.CUSTOM_NAME)) {
                setComponents(DataComponentMap.builder().addAll(components()).set(DataComponents.CUSTOM_NAME, oldName).build());
            }
            oldName = null;
        }
    }

    @Override
    protected void saveAdditional(ValueOutput view) {
        super.saveAdditional(view);
        view.store(CONTENTS, StashContents.CODEC, contents);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        // A scroll choice made in the inventory does not travel into the world: a placed jar gives its newest first.
        contents = components.getOrDefault(ModComponents.STASH_CONTENTS, StashContents.EMPTY).withoutSelection();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!contents.isEmpty()) {
            components.set(ModComponents.STASH_CONTENTS, contents);
        }
    }

    @Override
    public void removeComponentsFromTag(ValueOutput view) {
        super.removeComponentsFromTag(view);
        view.discard(CONTENTS);
    }

    /**
     * The block event's value for a hand opening the jar from {@code toward} (the side the opener stands on):
     * the motion in the low bits (a {@link StashNose} ordinal, or {@link #INSERTED}), the side above them.
     */
    public static int lidMotion(int motion, Direction toward) {
        return motion | toward.get2DDataValue() << 3;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        if (id == LID_EVENT) {
            // The server answers yes so the event goes out; the client keeps it for the renderer.
            if (level != null && level.isClientSide()) {
                lidOpenedAt = level.getGameTime();
                lidMotion = param;
            }
            return true;
        }
        return super.triggerEvent(id, param);
    }

    /** Ticks since a hand last opened this jar, on the client, or a negative number if none ever did. */
    public float lidTicks(float partialTick) {
        return level == null || lidOpenedAt == Long.MIN_VALUE ? -1.0F
                : (float) (level.getGameTime() - lidOpenedAt) + partialTick;
    }

    /** How the lid last moved: the event's value ({@link #lidMotion(int, Direction)}). */
    public int lidMotion() {
        return lidMotion;
    }

    /** A jar drops itself with its contents (the loot table); nothing spills. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The pieces' colours and the count, every time (empty too, so a client never keeps a stash that left). */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        StashPieces.Colours pieces = pieceColours();
        shownPieces = pieces;
        shownCount = contents.count();
        CompoundTag tag = new CompoundTag();
        tag.putIntArray(BODIES, pieces.bodies());
        tag.putIntArray(PISTILS, pieces.pistils());
        tag.putInt(COUNT, shownCount);
        return tag;
    }
}
