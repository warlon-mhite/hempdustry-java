package com.warlonmhite.hempdustry.component;

import com.warlonmhite.hempdustry.strain.internal.Resins;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.google.common.collect.ImmutableList;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.warlonmhite.hempdustry.Hempdustry;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.block.custom.stash.StashPieces;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.ResinStep;
import com.warlonmhite.hempdustry.util.ModTags;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.util.Mth;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import com.github.bsideup.jabel.Desugar;
import com.warlonmhite.hempdustry.util.Stacks;
import com.warlonmhite.hempdustry.util.Codecs;

/**
 * What a Stash Jar holds ({@code hempdustry:stash_contents}): an ordered list of entries, the last one
 * put in first, as a vanilla bundle keeps its stacks. A jar's room is counted in slots of {@link #SLOT}:
 * each entry fills whole slots, so mixing strains is possible and costs room.
 *
 * <h2>The jar blends</h2>
 *
 * Every bud of one strain is one {@link Entry}, whatever tier, potency band and resin it came in: the entry
 * keeps how many buds there are and the exact sums of their tiers (Mids 0 to Epic 3), bands (Low −1 to
 * Extra-High +2) and resin steps (very low −2 to very rich +2), and lays them out as evenly as whole steps
 * allow ({@link Entry#parts}). So nothing is
 * made or lost (the steps out add up to the steps in, and the oven bakes the same decarboxylated hemp from
 * them), nothing comes out past the best or the worst that went in, the order things went in does not
 * matter, and taking buds out and putting them back changes nothing. Strains never blend with each other
 * and a chemotype never blends either: schwag is an entry per chemotype. A stack carrying anything else
 * (a name from an anvil, another mod's data) is kept exactly as it is, an entry of its own.
 *
 * <p>Not vanilla's {@code bundle_contents}, because a bundle is measured in weight and holds one stack's
 * worth at most. A jar is measured in slots of items, and how many is the jar's, not the component's: the same
 * list fits every jar, Stash to Netherite, so an upgrade only changes the item around it.
 *
 * <p>The selected entry is the one the inventory's scroll menu points at. Like the bundle's it is never
 * saved and plays no part in equality, so selecting does not make two jars different.
 */
public final class StashContents {
    public static final StashContents EMPTY = new StashContents(ImmutableList.of());
    /**
     * Places in one of a jar's slots: a chest's stack, which buds already stack to. A jar's room is
     * counted in slots, and an entry takes as many whole slots as its items fill ({@link #slotsOf}), so
     * one lone bud of a strain holds a slot as one item holds a chest slot. What a slot buys over a chest
     * is that 64 buds of one strain in any tier, band and resin share it. A capacity is the jar's slots
     * times this.
     */
    public static final int SLOT = 64;

    /** The slots of the largest jar, the Netherite one: no stash, wherever it was read from, holds more. */
    public static final int MOST_SLOTS = 16;

    /** The items the largest jar holds. */
    public static final int LARGEST = MOST_SLOTS * SLOT;

    private static final Codec<List<Entry>> ENTRIES = Entry.CODEC.listOf();

    /**
     * A stash in a save, a command or a data pack. It is read entry by entry and then held to what the largest jar
     * holds ({@link #held}), so it never fails as a whole: a component that failed would take its whole stack with
     * it, and a chest would reload with the slot empty. An entry that cannot be read (an item a removed mod named, a
     * count below one) is left out alone, and so is a Stash Jar put inside one.
     *
     * <p>Each entry names its item as Minecraft 1.20.1 writes a stack ({@code id}, {@code Count},
     * {@code tag}) under {@code item}, so the vanilla data fixer reads the buds inside as stacks when a
     * world moves to a newer Minecraft. A creative client's stack reaches the server as its tag, read through
     * this codec too, so it is held the same way.
     */
    public static final Codec<StashContents> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<StashContents, T>> decode(DynamicOps<T> ops, T input) {
            return ops.getList(input).map(list -> {
                List<Entry> entries = new ArrayList<>();
                List<String> dropped = new ArrayList<>();
                list.accept(element -> {
                    DataResult<Entry> entry = Entry.CODEC.parse(ops, element);
                    entry.result().ifPresent(entries::add);
                    entry.error().ifPresent(error -> dropped.add(error.message()));
                });
                return Pair.of(held(entries, dropped), ops.empty());
            });
        }

        @Override
        public <T> DataResult<T> encode(StashContents contents, DynamicOps<T> ops, T prefix) {
            return ENTRIES.encode(contents.entries, ops, prefix);
        }
    };

    /** No entry selected. */
    public static final int NONE = -1;

    private final List<Entry> entries;
    private final int selected;
    private final int count;
    // The pieces' colours, worked out once per value: the item's tints ask every frame.
    private volatile @Nullable Pieces pieces;

    private StashContents(List<Entry> entries) {
        this(entries, NONE);
    }

    private StashContents(List<Entry> entries, int selected) {
        this.entries = ImmutableList.copyOf(entries);
        this.selected = selected;
        int total = 0;
        for (Entry entry : this.entries) {
            total += entry.count();
        }
        this.count = total;
    }

    /**
     * {@code entries}, read from data, as a jar can hold them. A Stash Jar inside a jar is left out (one never goes
     * in: {@link StashJarItem#canFitInsideContainerItems}), and the entries past the largest jar's slots are cut,
     * the oldest first (the last in the list), the one that crosses the line down to the room left. So no stash,
     * whatever wrote it, ever spills more than the largest jar's slots in stacks, and every count and sum in it stays
     * far inside an {@code int}. What is left out is said once, as a warning. An item the tag no longer takes stays:
     * a data pack may take an item out of the tag, and an honest jar must not empty itself for that (the tag is the
     * gate for what goes in, not for what is kept).
     */
    private static StashContents held(List<Entry> entries, List<String> dropped) {
        List<Entry> kept = new ArrayList<>(Math.min(entries.size(), MOST_SLOTS));
        int slots = 0;
        long cut = 0;
        for (Entry entry : entries) {
            // On this version an item id no registry knows reads as air instead of failing: left out as unreadable.
            if (entry.item().isEmpty()) {
                dropped.add(entry.count() + " of an item that cannot be read");
                continue;
            }
            if (holdsAStash(entry.item())) {
                dropped.add(entry.count() + " " + entry.item() + ", a Stash Jar inside a jar");
                continue;
            }
            int room = (MOST_SLOTS - slots) * SLOT;
            if (entry.count() > room) {
                cut += entry.count() - room;
                if (room <= 0) {
                    continue;
                }
                entry = entry.cutTo(room);
            }
            kept.add(entry);
            slots += slotsOf(entry.count());
        }
        if (cut > 0 || !dropped.isEmpty()) {
            Hempdustry.LOGGER.warn("A Stash Jar was read with some of it left out: kept {} items in {} slots, cut {} past the "
                    + "largest jar's {}, left out {}", kept.stream().mapToInt(Entry::count).sum(), slots, cut, LARGEST,
                    dropped.isEmpty() ? "nothing else" : dropped);
        }
        return kept.size() == entries.size() && cut == 0 ? new StashContents(entries) : new StashContents(kept);
    }

    /** Whether {@code item} is a Stash Jar, or anything else carrying a stash of its own. */
    private static boolean holdsAStash(ItemStack item) {
        return item.getItem() instanceof StashJarItem || ModComponents.STASH_CONTENTS.has(item);
    }

    /** Whether {@code stack} may go into a jar at all: the tag, and nothing else. */
    public static boolean storable(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().is(ModTags.Items.STASH_JAR_STORABLE);
    }

    /** The entries, the last one put in first. */
    public List<Entry> entries() {
        return entries;
    }

    /** Every stack that would come out, entry by entry (newest first), each entry's best first; stacks may pass their item's stack size. */
    public List<ItemStack> parts() {
        List<ItemStack> parts = new ArrayList<>();
        for (Entry entry : entries) {
            parts.addAll(entry.parts());
        }
        return parts;
    }

    /**
     * Beside each of {@link #parts()}, the room its kind has left in the slots it already fills: the whole of an
     * entry's own room on its first part, nothing on the rest. With the free slots, it is what a pipe is told each
     * stack can still take, and every room told adds up to the jar's slots.
     */
    public List<Integer> partRooms() {
        List<Integer> rooms = new ArrayList<>();
        for (Entry entry : entries) {
            int parts = entry.parts().size();
            rooms.add(slotsOf(entry.count()) * SLOT - entry.count());
            for (int more = 1; more < parts; more++) {
                rooms.add(0);
            }
        }
        return rooms;
    }

    /** Every stack that would come out, cut to stack size: what a jar destroyed as an item lets out. */
    public List<ItemStack> spill() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack part : parts()) {
            int max = part.getMaxStackSize();
            for (int left = part.getCount(); left > 0; left -= max) {
                out.add(Stacks.copyWithCount(part, Math.min(left, max)));
            }
        }
        return out;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Items inside, every entry counted by its items, whatever their stack size. */
    public int count() {
        return count;
    }

    public int size() {
        return entries.size();
    }

    public int selected() {
        return selected;
    }

    public @Nullable Entry selectedEntry() {
        return selected < 0 || selected >= entries.size() ? null : entries.get(selected);
    }

    /** How many entries the inventory's grid shows, the bundle's rule (twelve, or eleven and a count). */
    public int shown() {
        int stacks = entries.size();
        int available = stacks > 12 ? 11 : 12;
        int onLastRow = stacks % 4;
        int gaps = onLastRow == 0 ? 0 : 4 - onLastRow;
        return Math.min(stacks, available - gaps);
    }

    /** The slots {@code count} items of one entry fill. */
    public static int slotsOf(int count) {
        return -Math.floorDiv(-count, SLOT);
    }

    /** The slots every entry fills together. */
    public int usedSlots() {
        return usedSlots(entries);
    }

    private static int usedSlots(List<Entry> entries) {
        int used = 0;
        for (Entry entry : entries) {
            used += slotsOf(entry.count());
        }
        return used;
    }

    /** How many of a jar of {@code capacity} items' slots no entry fills: the room left for another kind. */
    public int freeSlots(int capacity) {
        return Math.max(0, capacity / SLOT - usedSlots());
    }

    /** How full a jar of {@code capacity} items is, 0 to 1. */
    public float fullness(int capacity) {
        return capacity <= 0 ? 1.0F : Mth.clamp((float) count / capacity, 0.0F, 1.0F);
    }

    /** These contents with entry {@code index} selected, or the selection cleared if it already was or is out of range. */
    public StashContents toggleSelected(int index) {
        int next = index != selected && index >= 0 && index < entries.size() ? index : NONE;
        return next == selected ? this : new StashContents(entries, next);
    }

    /** These contents with no entry selected: what a jar set down or moved keeps, so its next stack out is the newest. */
    public StashContents withoutSelection() {
        return selected == NONE ? this : new StashContents(entries, NONE);
    }

    /**
     * The body and pistil colours of each stash piece a jar of {@code capacity} holding these shows,
     * largest share first ({@link StashPieces}). Kept on the value, which never changes, for the capacity
     * and registries last asked.
     */
    public StashPieces.Colours pieceColours(int capacity, @Nullable HolderLookup.Provider registries) {
        Pieces memo = pieces;
        if (memo == null || memo.capacity != capacity || memo.registries != registries) {
            memo = new Pieces(capacity, registries, StashPieces.colours(this, capacity, registries));
            pieces = memo;
        }
        return memo.colours;
    }

    @Desugar
    private record Pieces(int capacity, @Nullable HolderLookup.Provider registries, StashPieces.Colours colours) {
    }

    public Mutable mutable() {
        return new Mutable(this);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof StashContents contents && entries.equals(contents.entries);
    }

    @Override
    public int hashCode() {
        return entries.hashCode();
    }

    @Override
    public String toString() {
        return "StashContents" + entries;
    }

    /**
     * One kind in a jar: {@code item} (count one) with every component that does not blend, and how many,
     * with the exact sums of their tier ranks, band offsets and resin offsets.
     *
     * <p>An entry <em>blends</em> when its item carries nothing but a chemotype: every bud and schwag a
     * plant gave. Its buds come out spread as evenly as whole steps allow: with {@code q = ⌊T / n⌋} and
     * {@code r = T − q·n}, {@code r} buds at tier {@code q + 1} and the rest at {@code q}, the same for
     * bands and for resin, the best tier paired with the best band and the best resin, so an entry holds at
     * most two neighbouring values of each, four different stacks at most. Taking any of those stacks out
     * leaves the rest laid out the same way, with nothing to work out again. Any other entry is an exact
     * stack: its item keeps its tier, band, resin and everything else, and its sums only follow from them.
     */
    @Desugar
    public record Entry(ItemStack item, int count, int tierSum, int bandSum, int resinSum) {
        /**
         * An absent sum reads Dank, Mid and the resin a bud with none written sieves as ({@link Resins#legacy});
         * an exact entry's sums are its item's own; a sum past the steps is held to them. A count past any jar is
         * read as written: the stash it is in cuts it to the room left ({@link #held}), and says so.
         */
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemStack.CODEC.fieldOf("item").forGetter(Entry::item),
                Codecs.POSITIVE_INT.fieldOf("count").forGetter(Entry::count),
                Codec.INT.optionalFieldOf("tier_sum").forGetter(entry -> entry.blends() ? Optional.of(entry.tierSum) : Optional.empty()),
                Codec.INT.optionalFieldOf("band_sum").forGetter(entry -> entry.blends() ? Optional.of(entry.bandSum) : Optional.empty()),
                Codec.INT.optionalFieldOf("resin_sum").forGetter(entry -> entry.blends() ? Optional.of(entry.resinSum) : Optional.empty())
        ).apply(instance, (item, count, tier, band, resin) -> of(Stacks.copyWithCount(item, 1), count,
                tier.orElse(times(count, BudTier.DANK.rank())), band.orElse(PotencyBand.MID.offset()),
                resin.orElseGet(() -> times(count, Resins.legacy(Stacks.copyWithCount(item, 1)).offset())))));

        /**
         * This entry down to {@code n} of its items, {@code n} below its count: an exact one keeps its item, a blending
         * one keeps the share of each sum its items had, rounded down (in {@code long}, then held to the steps).
         */
        private Entry cutTo(int n) {
            return of(item, n, share(tierSum, n), share(bandSum, n), share(resinSum, n));
        }

        private int share(int sum, int n) {
            return (int) Math.floorDiv((long) sum * n, count);
        }

        /**
         * An entry with these values; an exact one takes its sums from its item, whatever was passed, and a
         * blending one's sums are held between all Mids, Low, very low and all Epic, Extra-High, very rich.
         */
        public static Entry of(ItemStack item, int count, int tierSum, int bandSum, int resinSum) {
            ItemStack one = Stacks.copyWithCount(item, 1);
            if (!blends(one)) {
                return new Entry(one, count, times(count, BudTier.of(one).rank()), times(count, PotencyBand.of(one).offset()),
                        times(count, ResinStep.of(one).offset()));
            }
            return new Entry(one, count,
                    between(tierSum, count, BudTier.MIDS.rank(), BudTier.EPIC.rank()),
                    between(bandSum, count, PotencyBand.LOW.offset(), PotencyBand.EXTRA_HIGH.offset()),
                    between(resinSum, count, ResinStep.VERY_LOW.offset(), ResinStep.VERY_RICH.offset()));
        }

        // An entry read from data may count past any jar until its stash cuts it (held), so the count times a step
        // is worked out in long. Held between two ints, the answer is one again.
        private static int times(int count, int step) {
            return (int) clamp((long) count * step, Integer.MIN_VALUE, Integer.MAX_VALUE);
        }

        // sum held between count times low and count times high: an int sum held between two bounds stays an int
        private static int between(int sum, int count, int low, int high) {
            return (int) clamp((long) sum, (long) count * low, (long) count * high);
        }

        /** Whether an entry of {@code item} blends: it carries no component but a chemotype. */
        private static boolean blends(ItemStack item) {
            CompoundTag tag = item.getTag();
            if (tag == null) {
                return true;
            }
            CompoundTag rest = tag.copy();
            rest.remove(ModComponents.CHEMOTYPE.key());
            return rest.isEmpty();
        }

        /** Whether this entry's buds blend, or it is one exact stack. */
        public boolean blends() {
            return blends(item);
        }

        /** Equal by kind and sums: a stack has no value equality of its own. */
        @Override
        public boolean equals(Object other) {
            return this == other || other instanceof Entry entry && count == entry.count && tierSum == entry.tierSum
                    && bandSum == entry.bandSum && resinSum == entry.resinSum && Stacks.isSameItemSameTags(item, entry.item);
        }

        @Override
        public int hashCode() {
            return Objects.hash(item.getItem(), item.getTag(), count, tierSum, bandSum, resinSum);
        }

        /**
         * The stacks this entry gives back, best first: the top tier with the top band and the top resin. At
         * most four for a blending entry, one for an exact one; each stack may pass its item's stack size.
         */
        public List<ItemStack> parts() {
            if (!blends()) {
                return ImmutableList.of(Stacks.copyWithCount(item, count));
            }
            int tier = Math.floorDiv(tierSum, count);
            int tierUp = tierSum - tier * count;
            int band = Math.floorDiv(bandSum, count);
            int bandUp = bandSum - band * count;
            int resin = Math.floorDiv(resinSum, count);
            int resinUp = resinSum - resin * count;
            // The first tierUp buds take the tier above, the first bandUp the band above, the first resinUp the
            // resin above: cut the run of buds at each of those, and every piece between two cuts is one stack.
            int[] cuts = {0, tierUp, bandUp, resinUp, count};
            Arrays.sort(cuts);
            List<ItemStack> parts = new ArrayList<>(4);
            for (int i = 0; i + 1 < cuts.length; i++) {
                int from = cuts[i];
                int n = cuts[i + 1] - from;
                if (n > 0) {
                    parts.add(stamped(item, n, Tiers.ofRank(from < tierUp ? tier + 1 : tier),
                            Bands.ofOffset(from < bandUp ? band + 1 : band),
                            Resins.ofOffset(from < resinUp ? resin + 1 : resin)));
                }
            }
            return parts;
        }

        /** The first stack out, as a grid shows it: the best buds, counted as the whole entry. */
        public ItemStack icon() {
            return Stacks.copyWithCount(parts().get(0), count);
        }

        /** This entry with {@code stack} added; {@code stack} must be of its kind ({@link #keyOf}). */
        private Entry plus(ItemStack stack, int n) {
            return new Entry(item, count + n, tierSum + n * BudTier.of(stack).rank(), bandSum + n * PotencyBand.of(stack).offset(),
                    resinSum + n * ResinStep.of(stack).offset());
        }

        /** This entry without {@code n} of {@code part}, one of its own parts; null once nothing is left. */
        private @Nullable Entry minus(ItemStack part, int n) {
            if (n >= count) {
                return null;
            }
            return new Entry(item, count - n, tierSum - n * BudTier.of(part).rank(), bandSum - n * PotencyBand.of(part).offset(),
                    resinSum - n * ResinStep.of(part).offset());
        }
    }

    /**
     * The entry key {@code stack} files under: its item with its blending components set aside, when the
     * stack is exactly what that key would give back at its tier, band and resin; otherwise the stack itself,
     * kept exact.
     */
    static ItemStack keyOf(ItemStack stack) {
        ItemStack key = Stacks.copyWithCount(stack, 1);
        ModComponents.BUD_TIER.remove(key);
        ModComponents.POTENCY_BAND.remove(key);
        ModComponents.RESIN_STEP.remove(key);
        if (Entry.blends(key)
                && Stacks.isSameItemSameTags(stamped(key, 1, BudTier.of(stack), PotencyBand.of(stack),
                        ResinStep.of(stack)), stack)) {
            return key;
        }
        return Stacks.copyWithCount(stack, 1);
    }

    private static ItemStack stamped(ItemStack key, int n, BudTier tier, PotencyBand band, ResinStep resin) {
        ItemStack stack = Stacks.copyWithCount(key, n);
        Tiers.stamp(stack, tier);
        Bands.stamp(stack, band);
        Resins.stamp(stack, resin);
        return stack;
    }

    /** A working copy: what the jar's every way in and out edits, then freezes back. */
    public static final class Mutable {
        private final List<Entry> entries;
        private int selected;
        private int count;

        private Mutable(StashContents from) {
            this.entries = new ArrayList<>(from.entries);
            this.selected = from.selected;
            this.count = from.count;
        }

        public int count() {
            return count;
        }

        public boolean isEmpty() {
            return entries.isEmpty();
        }

        /**
         * Puts as much of {@code stack} in as a jar of {@code capacity} items has room for ({@link #room}),
         * shrinking it by what went in, and returns that many. Refuses anything {@link #storable} refuses.
         * The items blend into their strain's entry, which then moves to the front as a bundle's stack does,
         * or start one there.
         */
        public int insert(ItemStack stack, int capacity) {
            return add(stack, Math.min(stack.getCount(), room(stack, capacity)));
        }

        /**
         * How many items of {@code stack}'s kind a jar of {@code capacity} items still takes: what is left
         * of the last slot its entry fills, plus a whole slot for each slot no entry fills. So a strain fills
         * its own slot before asking for another, and a new kind is refused once every slot is taken, by
         * hand, hopper and pipe alike. Nothing for what {@link #storable} refuses, and nothing at all while the
         * entries fill more slots than the jar has (a stash read from data is held only to the largest jar: one
         * written onto a small jar keeps what it holds, but takes nothing more until it is back under).
         */
        public int room(ItemStack stack, int capacity) {
            if (!storable(stack) || usedSlots(entries) > capacity / SLOT) {
                return 0;
            }
            ItemStack key = keyOf(stack);
            long own = 0;
            for (Entry entry : entries) {
                if (Stacks.isSameItemSameTags(entry.item(), key)) {
                    own = (long) slotsOf(entry.count()) * SLOT - entry.count();
                    break;
                }
            }
            long free = Math.max(0L, (long) (capacity / SLOT) - usedSlots(entries));
            return (int) Math.min(Integer.MAX_VALUE, own + free * SLOT);
        }

        /**
         * Puts {@code stack}, just taken out, back in whole, whatever the tag or the room say: a stack
         * that came out of the jar and found no place to go must not be lost because a datapack changed
         * the tag in between. Its sums go back exactly, so the entry is what it was.
         */
        public void putBack(ItemStack stack) {
            add(stack, stack.getCount());
        }

        private int add(ItemStack stack, int moving) {
            if (moving <= 0 || stack.isEmpty()) {
                return 0;
            }
            ItemStack key = keyOf(stack);
            Entry entry = null;
            for (int i = 0; i < entries.size(); i++) {
                if (Stacks.isSameItemSameTags(entries.get(i).item(), key)) {
                    entry = entries.remove(i).plus(stack, moving);
                    break;
                }
            }
            if (entry == null) {
                entry = Entry.of(key, 0, 0, 0, 0).plus(stack, moving);
            }
            entries.add(0, entry);
            stack.shrink(moving);
            count += moving;
            selected = NONE;
            return moving;
        }

        /**
         * Takes out the selected entry's best stack, else the last entry's, up to a stack of its item;
         * empty when there is none. Clears the selection.
         */
        public ItemStack removeOne() {
            if (entries.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int index = selected >= 0 && selected < entries.size() ? selected : 0;
            selected = NONE;
            ItemStack best = entries.get(index).parts().get(0);
            return take(index, best, Math.min(best.getCount(), best.getMaxStackSize()));
        }

        /**
         * Takes up to {@code max} items that {@code matches} accepts, newest entries first and each
         * entry's best first, and returns them, one stack per kind taken. A pipe's way out: it names what
         * it wants and how much.
         */
        public List<ItemStack> extract(Predicate<ItemStack> matches, int max) {
            List<ItemStack> out = new ArrayList<>();
            int taken = 0;
            for (int i = 0; i < entries.size() && taken < max; ) {
                ItemStack part = null;
                for (ItemStack candidate : entries.get(i).parts()) {
                    if (matches.test(candidate)) {
                        part = candidate;
                        break;
                    }
                }
                if (part == null) {
                    i++;
                    continue;
                }
                int n = Math.min(part.getCount(), max - taken);
                boolean emptied = n >= entries.get(i).count();
                out.add(take(i, part, n));
                taken += n;
                if (!emptied && n == part.getCount()) {
                    continue; // the next part of the same entry may match too
                }
                if (!emptied) {
                    i++;
                }
            }
            if (taken > 0) {
                selected = NONE;
            }
            return out;
        }

        private ItemStack take(int index, ItemStack part, int n) {
            Entry left = entries.get(index).minus(part, n);
            if (left == null) {
                entries.remove(index);
            } else {
                entries.set(index, left);
            }
            count -= n;
            return Stacks.copyWithCount(part, n);
        }

        public StashContents toImmutable() {
            return new StashContents(ImmutableList.copyOf(entries), selected);
        }
    }

    /** {@code Mth}'s own for longs is the client's alone on 1.16.5. */
    private static long clamp(long value, long least, long most) {
        return Math.max(least, Math.min(most, value));
    }
}
