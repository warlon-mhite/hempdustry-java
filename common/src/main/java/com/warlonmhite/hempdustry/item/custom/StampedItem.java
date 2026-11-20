package com.warlonmhite.hempdustry.item.custom;

import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.List;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BannerPatternItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * Hemp matter that is the same item whatever plant it came from — a leaf, schwag, decarboxylated and
 * scorched hemp, the hash family — and so carries its plant's chemotype as a stamp
 * ({@code hempdustry:chemotype}). Its tooltip names the chemotype in a word, THC-dominant included:
 * an unstamped stack is THC-dominant, and saying so is what tells it apart from a CBD one beside it.
 */
public class StampedItem extends Item {

    public StampedItem(Properties settings) {
        // THC-dominant on the prototype, so an explicit default stacks with a plain stack.
        super(settings.component(ModComponents.CHEMOTYPE, Chemotype.THC_DOMINANT));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        appendStamp(stack, tooltip);
        if (this instanceof Resin) {
            tooltip.add(Tiers.tooltipLine(BudTier.of(stack)));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    /** The chemotype's line, and a leaf's band: what every piece of stamped matter's tooltip says. */
    static void appendStamp(ItemStack stack, List<Component> tooltip) {
        tooltip.add(Chemotypes.tooltipLine(Chemotype.of(stack)));
        // A leaf of a high or extra-high plant: its one mark. Nothing else stamped carries a band, and
        // the leaf's prototype carries mid, so the question is the value, never whether it is there.
        if (PotencyBand.of(stack) != PotencyBand.MID) {
            tooltip.add(Bands.tooltipLine(PotencyBand.of(stack)));
        }
    }

    /**
     * Whether {@code item} is stamped matter: a {@link StampedItem}, or the hemp leaf, which is a
     * {@link Pattern} on this version, since a loom here takes a pattern only from a
     * {@link BannerPatternItem}. Ask this rather than {@code instanceof StampedItem}.
     */
    public static boolean isStamped(Item item) {
        return item instanceof StampedItem || item instanceof Pattern;
    }

    /**
     * Stamped matter that is also a loom pattern: the hemp leaf. Its tooltip is a {@link StampedItem}'s
     * alone, without the grey {@code <item key>.desc} line {@link BannerPatternItem} adds (vanilla's
     * "Flower Charge"): the leaf is a leaf first.
     */
    public static class Pattern extends BannerPatternItem {
        public Pattern(TagKey<BannerPattern> pattern, Properties settings) {
            // THC-dominant on the prototype, as on every StampedItem.
            super(pattern, settings.component(ModComponents.CHEMOTYPE, Chemotype.THC_DOMINANT));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            appendStamp(stack, tooltip);
        }
    }

    /**
     * Kief, bubble hash, filtered kief and what the Hemp Press makes of them (hashish, filtered hashish,
     * rosin): resin that carries the tier of the batch it was sifted in ({@link BudTier}), Dank on its
     * prototype so an explicit Dank stacks with a plain piece. Charas is rubbed off a living plant, before
     * any harvest has a tier, and is plain stamped matter.
     */
    public static class Resin extends StampedItem {
        public Resin(Properties settings) {
            super(settings.component(ModComponents.BUD_TIER, BudTier.DANK));
        }
    }
}
