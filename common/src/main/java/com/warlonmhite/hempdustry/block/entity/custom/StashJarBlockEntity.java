package com.warlonmhite.hempdustry.block.entity.custom;

import net.minecraft.network.chat.TranslatableComponent;
import com.warlonmhite.hempdustry.block.custom.stash.StashFill;
import com.warlonmhite.hempdustry.block.custom.stash.StashJarBlock;
import com.warlonmhite.hempdustry.block.custom.stash.StashPieces;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.component.StashContents;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Nameable;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import java.util.function.Function;
import java.util.function.Predicate;
import com.warlonmhite.hempdustry.util.BlockFlags;
import com.warlonmhite.hempdustry.util.NbtTypes;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * A placed Stash Jar's contents. The jar is the item set down, so this holds exactly the item's
 * {@code stash_contents} and hands it back to the loot table's {@code copy_nbt} when the block breaks,
 * and a name from the anvil to its {@code copy_name}, as this version's shulker box keeps its own. An
 * empty jar saves no contents, so it drops as plain a jar as a crafted one.
 *
 * <p>Not a {@code Container}: its entries are an ordered list that grows and shrinks, which no fixed
 * slot view can show without its slots shifting under a pipe. Each loader's transfer API reaches it
 * through a storage of its own over {@link #contents()} and {@link #setContentsInTransaction}, and a
 * hopper through that same storage. A container would also spill when its block is replaced
 * ({@code Containers.dropContentsOnDestroy}), which a jar that drops itself whole must never do.
 *
 * <p>The client gets only what it draws: the stash pieces' colours and how many items are inside, never
 * the stash itself, so a full Diamond jar costs a chunk packet a few numbers. The pieces are tinted from
 * those colours when the chunk section is rebuilt, which happens only when they change; no renderer runs
 * each frame.
 */
public class StashJarBlockEntity extends BlockEntity implements Nameable {
    private static final String CONTENTS = "contents";
    private static final String NAME = "CustomName";
    // The client's view, in the update packet only: never saved, never read on the server.
    private static final String BODIES = "piece_bodies";
    private static final String PISTILS = "piece_pistils";
    private static final String COUNT = "count";

    private StashContents contents = StashContents.EMPTY;
    private @Nullable Component name;
    // On the client: what the server last sent. On the server: what it last sent, so it sends only a change.
    private StashPieces.Colours shownPieces = StashPieces.Colours.NONE;
    private int shownCount;
    // The loader's transfer handler over this jar, made on the first lookup and kept for the jar's life.
    // Fabric's storage is a snapshot participant of its own: a pipe that looked the jar up twice in one
    // transaction would hold two over the same contents, and a rollback could restore the wrong one.
    // Forge's handler keeps no transaction on this version; it is kept all the same, one per jar.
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

    public StashJarBlockEntity() {
        super(ModBlockEntities.STASH_JAR);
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
                level.setBlock(worldPosition, state, BlockFlags.UPDATE_ALL);
            }
        }
        setChanged();
        // The client draws only the pieces and needs the count only to know an empty jar: anything
        // else changing sends nothing.
        StashPieces.Colours pieces = pieceColours();
        if (!pieces.equals(shownPieces) || (contents.count() == 0) != (shownCount == 0)) {
            level.sendBlockUpdated(worldPosition, state, state, BlockFlags.UPDATE_CLIENTS);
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
        return contents.pieceColours(capacity(), level == null ? null : DataRegistries.of(level));
    }

    @Override
    public void load(BlockState state, CompoundTag nbt) {
        super.load(state, nbt);
        contents = (nbt.contains(CONTENTS)
                ? StashContents.CODEC.parse(NbtOps.INSTANCE, nbt.get(CONTENTS))
                        .resultOrPartial(Hempdustry.LOGGER::warn).orElse(StashContents.EMPTY)
                : StashContents.EMPTY).withoutSelection();
        name = nbt.contains(NAME, NbtTypes.STRING) ? Component.Serializer.fromJson(nbt.getString(NAME)) : null;
        // The client's update: what it draws. The pieces' colours are baked into the chunk section, so
        // it is rebuilt when they change, and only then.
        int[] bodies = nbt.contains(BODIES, NbtTypes.INT_ARRAY) ? nbt.getIntArray(BODIES) : null;
        int[] pistils = nbt.contains(PISTILS, NbtTypes.INT_ARRAY) ? nbt.getIntArray(PISTILS) : null;
        if (bodies != null && pistils != null && bodies.length == pistils.length) {
            StashPieces.Colours next = new StashPieces.Colours(bodies, pistils);
            boolean changed = !next.equals(shownPieces);
            shownPieces = next;
            shownCount = nbt.getInt(COUNT);
            if (changed && level != null && level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), BlockFlags.UPDATE_ALL);
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        super.save(nbt);
        if (!contents.isEmpty()) {
            StashContents.CODEC.encodeStart(NbtOps.INSTANCE, contents).result()
                    .ifPresent(tag -> nbt.put(CONTENTS, tag));
        }
        if (name != null) {
            nbt.putString(NAME, Component.Serializer.toJson(name));
        }
        return nbt;
    }

    /**
     * Takes the stash and the anvil name of the item set down ({@code StashJarBlock#setPlacedBy}). A
     * scroll choice made in the inventory does not travel into the world: a placed jar gives its newest first.
     */
    public void fromItem(ItemStack stack) {
        contents = ModComponents.STASH_CONTENTS.getOrDefault(stack, StashContents.EMPTY).withoutSelection();
        name = stack.hasCustomHoverName() ? stack.getHoverName() : null;
        contentsChanged();
    }

    /** Puts this jar's stash and name on {@code stack}, the jar it drops in creative. */
    public void toItem(ItemStack stack) {
        if (!contents.isEmpty()) {
            ModComponents.STASH_CONTENTS.set(stack, contents);
        }
        if (name != null) {
            stack.setHoverName(name);
        }
    }

    @Override
    public Component getName() {
        return name != null ? name : new TranslatableComponent(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public @Nullable Component getCustomName() {
        return name;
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

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return new ClientboundBlockEntityDataPacket(worldPosition, 0, getUpdateTag());
    }

    /** {@link #getUpdatePacket}'s tag, on the client: Forge hands it over; 1.16.5's vanilla reads only its own block entities'. */
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        load(getBlockState(), packet.getTag());
    }

    /** The pieces' colours and the count, every time (empty too, so a client never keeps a stash that left). */
    @Override
    public CompoundTag getUpdateTag() {
        StashPieces.Colours pieces = pieceColours();
        shownPieces = pieces;
        shownCount = contents.count();
        // with the position, which 1.16.5 reads a chunk's block entities by
        CompoundTag tag = super.getUpdateTag();
        tag.putIntArray(BODIES, pieces.bodies());
        tag.putIntArray(PISTILS, pieces.pistils());
        tag.putInt(COUNT, shownCount);
        return tag;
    }

    /**
     * How far off the lid is drawn, in blocks: the jar's body is a block model, drawn as far as the chunks are, and a
     * lid drawn only to a block entity's usual 64 blocks left lidless jars past it. 1.16.5 asks the block entity and
     * knows no player's setting here, so this is the longest a client can draw, 32 chunks; it is only a limit.
     */
    @Override
    public double getViewDistance() {
        return 512.0;
    }
}
