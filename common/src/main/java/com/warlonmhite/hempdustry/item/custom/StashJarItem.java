package com.warlonmhite.hempdustry.item.custom;

import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.Level;
import com.warlonmhite.hempdustry.block.custom.stash.StashJarBlock;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.entity.ai.StashSmell;
import com.warlonmhite.hempdustry.sound.ModSounds;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.ResinStep;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Optional;

/**
 * A Stash Jar in the inventory: a bundle for buds that blends each strain (see {@link StashContents}).
 * Click a bud onto it to put it in, right-click it onto an empty slot to take the best stack of the last
 * strain out, scroll over it to choose which strain; the tooltip lists what each strain would give back
 * and the bar shows how full it is, against this jar's own capacity. Placed, it is a
 * {@link StashJarBlock}.
 *
 * <p>Vanilla's {@code BundleItem} reads its own component, so its behaviour is written out here
 * against {@code hempdustry:stash_contents}, click for click. One difference by decision: holding
 * right-click in the air does nothing, where a bundle throws its contents out; a jar's right-click
 * is a place. A jar stacks to one, but a storage mod may stack items past their own size (a backpack's
 * stack upgrade); a stack of jars then takes no clicks at all, since one stash written on it would be
 * every jar's.
 *
 * <p>Taking buds out opens the jar for two minutes, as a hand at a placed jar does: its contents then count
 * with its carrier's loose buds when a creeper sniffs them out ({@link StashSmell}). Putting buds in opens
 * nothing; a shut jar keeps its carrier's smell in.
 */
public class StashJarItem extends BlockItem {
    // BundleItem's own colour, so a jar's bar reads as a bundle's. This version's bundle keeps one colour
    // full or not; the jar turns red when full, as the bundle of later versions does, so a full jar shows
    // why it takes nothing more.
    private static final int BAR_COLOR = Mth.color(0.4F, 0.4F, 1.0F);
    private static final int FULL_BAR_COLOR = Mth.color(1.0F, 0.33F, 0.33F);

    public StashJarItem(Block block, Properties settings) {
        super(block, settings);
    }

    /** Items this jar holds. */
    public int capacity() {
        return getBlock() instanceof StashJarBlock jar ? jar.capacity() : 0;
    }

    public static StashContents contentsOf(ItemStack stack) {
        return ModComponents.STASH_CONTENTS.getOrDefault(stack, StashContents.EMPTY);
    }

    /** Sets a jar's contents; an empty jar carries no component, so it is the same as a new one. */
    public static void setContents(ItemStack stack, StashContents contents) {
        if (contents.isEmpty()) {
            ModComponents.STASH_CONTENTS.remove(stack);
        } else {
            ModComponents.STASH_CONTENTS.set(stack, contents);
        }
    }

    /** The jar carried onto a slot: a primary click takes that slot's items in, a secondary one drops the last stack there. */
    @Override
    public boolean overrideStackedOnOther(ItemStack self, Slot slot, ClickAction action, Player player) {
        if (self.getCount() != 1) {
            return false; // a stack of jars (a storage mod's stack upgrade) would share one stash between them
        }
        ItemStack other = slot.getItem();
        StashContents.Mutable contents = contentsOf(self).mutable();
        if (action == ClickAction.PRIMARY && !other.isEmpty()) {
            int room = contents.room(other, capacity());
            ItemStack taken = StashContents.storable(other) && room > 0
                    ? slot.safeTake(other.getCount(), room, player) : ItemStack.EMPTY;
            if (!taken.isEmpty() && contents.insert(taken, capacity()) > 0) {
                playInsertSound(player);
            } else {
                playInsertFailSound(player);
            }
            if (!taken.isEmpty()) {
                slot.safeInsert(taken); // whatever did not fit goes back
            }
            setContents(self, contents.toImmutable());
            broadcastChangesOnContainerMenu(player);
            return true;
        }
        if (action == ClickAction.SECONDARY && other.isEmpty()) {
            ItemStack out = contents.removeOne();
            if (!out.isEmpty()) {
                ItemStack rest = slot.safeInsert(out);
                if (!rest.isEmpty()) {
                    // Back where it came from, whatever the tag says now: it was in the jar a moment ago.
                    contents.putBack(rest);
                } else {
                    playRemoveOneSound(player);
                    StashSmell.openCarriedJar(player);
                }
            }
            setContents(self, contents.toImmutable());
            broadcastChangesOnContainerMenu(player);
            return true;
        }
        return false;
    }

    /** A stack carried onto the jar: a primary click puts it in, a secondary one with nothing carried takes the last stack out. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess carried) {
        if (self.getCount() != 1) {
            return false; // a stack of jars (a storage mod's stack upgrade) would share one stash between them
        }
        if (action == ClickAction.PRIMARY && other.isEmpty()) {
            toggleSelected(self, StashContents.NONE);
            return false;
        }
        StashContents.Mutable contents = contentsOf(self).mutable();
        if (action == ClickAction.PRIMARY) {
            if (slot.allowModification(player) && contents.insert(other, capacity()) > 0) {
                playInsertSound(player);
            } else {
                playInsertFailSound(player);
            }
            setContents(self, contents.toImmutable());
            broadcastChangesOnContainerMenu(player);
            return true;
        }
        if (action == ClickAction.SECONDARY && other.isEmpty()) {
            if (slot.allowModification(player)) {
                ItemStack out = contents.removeOne();
                if (!out.isEmpty()) {
                    playRemoveOneSound(player);
                    carried.set(out);
                    // Only a jar the player carries: one in a chest's slot opens no jar of theirs.
                    if (slot.container == player.getInventory()) {
                        StashSmell.openCarriedJar(player);
                    }
                }
            }
            setContents(self, contents.toImmutable());
            broadcastChangesOnContainerMenu(player);
            return true;
        }
        toggleSelected(self, StashContents.NONE);
        return false;
    }

    /**
     * A jar never goes inside a shulker box, a bundle or another jar, as a shulker box never goes in
     * one: a stash of stashes would carry thousands of buds in one slot and one packet.
     */
    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    /** Points the scroll menu at entry {@code index} (or clears it), as {@code BundleItem#toggleSelectedItem}. */
    public static void toggleSelected(ItemStack stack, int index) {
        StashContents contents = ModComponents.STASH_CONTENTS.get(stack);
        if (contents != null) {
            ModComponents.STASH_CONTENTS.set(stack, contents.toggleSelected(index));
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return contentsOf(stack).count() > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(1 + (int) (contentsOf(stack).fullness(capacity()) * 12), 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return contentsOf(stack).count() >= capacity() ? FULL_BAR_COLOR : BAR_COLOR;
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        // 1.20.1 hides a tooltip's extras by HideFlags, the newer lines' hide_additional_tooltip.
        int hidden = stack.getTag() != null ? stack.getTag().getInt("HideFlags") : 0;
        return (hidden & ItemStack.TooltipPart.ADDITIONAL.getMask()) == 0
                ? Optional.of(new StashTooltip(contentsOf(stack), capacity()))
                : Optional.empty();
    }

    /** How full it is in items, under the grid, as this version's bundle says it in weight. */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.minecraft.bundle.fullness", contentsOf(stack).count(), capacity())
                .withStyle(ChatFormatting.GRAY));
    }

    /** A jar burnt in lava or blown up as an item lets its contents out, as a bundle and a shulker box do. */
    @Override
    public void onDestroyed(ItemEntity entity) {
        StashContents contents = ModComponents.STASH_CONTENTS.get(entity.getItem());
        if (contents != null) {
            ModComponents.STASH_CONTENTS.remove(entity.getItem());
            ItemUtils.onContainerDestroyed(entity, contents.spill().stream());
        }
    }

    private static void playRemoveOneSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private static void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    /** The jar's own refusal: this version's bundle has none to borrow, and refuses in silence itself. */
    private static void playInsertFailSound(Entity entity) {
        entity.playSound(ModSounds.STASH_JAR_INSERT_FAIL, 1.0F, 1.0F);
    }

    private static void broadcastChangesOnContainerMenu(Player player) {
        if (player.containerMenu != null) {
            player.containerMenu.slotsChanged(player.getInventory());
        }
    }

    /**
     * One entry as the tooltip lists it, what will come out and nothing else: "Purple Kush ×11: 3 Dank,
     * 8 Mids", each stack's band where it is not Mid and its resin where it is not average; an item that
     * carries no tier just its count ("Schwag ×40"). Never a chemotype: the tooltip names what comes out, not
     * what it does.
     */
    public static Component entryLine(StashContents.Entry entry) {
        List<ItemStack> parts = entry.parts();
        ItemStack first = parts.get(0);
        MutableComponent what = Component.empty();
        // The items that carry a tier: a plant's buds and sifted resin (no item prototypes to ask on this version).
        if (first.getItem() instanceof StrainPlantItem.Buds || first.getItem() instanceof StampedItem.Resin) {
            for (int i = 0; i < parts.size(); i++) {
                ItemStack part = parts.get(i);
                if (i > 0) {
                    what.append(", ");
                }
                PotencyBand band = PotencyBand.of(part);
                ResinStep resin = ResinStep.of(part);
                Component tier = Component.translatable(BudTier.of(part).getTranslationKey());
                // What sets this stack apart besides its tier, in the order of a bud's own lines: the band where
                // it is not Mid, the resin where it is not average.
                MutableComponent marks = Component.empty();
                if (band != PotencyBand.MID) {
                    marks.append(Component.translatable(band.getTranslationKey()));
                }
                if (resin != ResinStep.AVERAGE) {
                    if (band != PotencyBand.MID) {
                        marks.append(", ");
                    }
                    marks.append(Component.translatable(resin.getTranslationKey()));
                }
                what.append(band == PotencyBand.MID && resin == ResinStep.AVERAGE
                        ? Component.translatable("item.hempdustry.stash_jar.part", part.getCount(), tier)
                        : Component.translatable("item.hempdustry.stash_jar.part_band", part.getCount(), tier, marks));
            }
        } else {
            return Component.translatable("item.hempdustry.stash_jar.entry_plain", first.getHoverName(), entry.count());
        }
        return Component.translatable("item.hempdustry.stash_jar.entry", first.getHoverName(), entry.count(), what);
    }

    /** What the tooltip draws: the contents and the jar's capacity, for the bar. */
    public record StashTooltip(StashContents contents, int capacity) implements TooltipComponent {
    }
}
