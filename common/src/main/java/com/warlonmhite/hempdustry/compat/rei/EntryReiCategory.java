package com.warlonmhite.hempdustry.compat.rei;

import com.warlonmhite.hempdustry.compat.NoteCard;
import com.warlonmhite.hempdustry.compat.ViewerRecipes;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * One {@link EntryReiDisplay} drawn as a REI page: the inputs in a row, an arrow, the output, and
 * the display's notes underneath.
 *
 * <p>One class serving every category — they differ only in their identifier, title and icon,
 * all of which are constructor arguments. This is the same layout the JEI and EMI sides draw, from
 * the same model; see {@link ViewerRecipes} for why all three viewers read one.
 */
public class EntryReiCategory implements DisplayCategory<EntryReiDisplay> {

    private static final int SLOT = 18;
    private static final int ARROW_WIDTH = 24;
    private static final int PADDING = 5;
    private static final int LINE_HEIGHT = 10;
    /** Widest an entry gets: the Infuser's four inputs. Fixed, so pages in a category line up. */
    private static final int MAX_INPUTS = 4;
    /** The width a note has: the widest card's, inside its padding. REI's button stands beside the card, not on it. */
    private static final int NOTE_WIDTH = NoteCard.MAX_WIDTH - PADDING * 2;
    /** REI's own note colours, light theme then dark — {@code DefaultFuelCategory} uses this pair. */
    private static final int NOTE_LIGHT = 0xFF404040;
    private static final int NOTE_DARK = 0xFFBBBBBB;

    private final CategoryIdentifier<EntryReiDisplay> id;
    private final Component title;
    private final Renderer icon;
    private final int noteLines;
    /** Every row this category shows, so each page is as wide and as tall as the largest of them needs. */
    private volatile List<ViewerRecipes.Entry> entries = List.of();
    /** {@link #entries} laid out in the language they were last measured in, or null to measure again. */
    private volatile @Nullable Layout layout;

    /** The widest note line, the most note lines and the most outputs over a category's rows, in one language. */
    private record Layout(String language, int widest, int lines, int outputs) {
    }

    public EntryReiCategory(ResourceLocation id, ItemLike icon, int noteLines) {
        this.id = CategoryIdentifier.of(id);
        // The same key JEI's and EMI's titles come from, rather than REI's default
        // category.rei.<namespace>.<path> — one set of titles across eight locales, and no two
        // viewers can end up saying different words for the same category.
        this.title = Component.translatable("hempdustry.category." + id.getPath());
        this.icon = EntryStacks.of(icon);
        this.noteLines = noteLines;
    }

    @Override
    public CategoryIdentifier<? extends EntryReiDisplay> getCategoryIdentifier() {
        return id;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public Renderer getIcon() {
        return icon;
    }

    /** Keeps this category's rows for {@link #getDisplayWidth} and {@link #getDisplayHeight}. */
    public void fitted(List<ViewerRecipes.Entry> entries) {
        this.entries = entries;
        this.layout = null;
    }

    /** The rows' notes as they are drawn, measured again when the language changes. Render thread only. */
    private Layout layout() {
        String language = Minecraft.getInstance().getLanguageManager().getSelected();
        Layout known = layout;
        if (known != null && known.language().equals(language)) {
            return known;
        }
        Font font = Minecraft.getInstance().font;
        int widest = 0;
        int most = 0;
        for (ViewerRecipes.Entry entry : entries) {
            List<Component> lines = lines(entry.notes());
            most = Math.max(most, lines.size());
            for (Component line : lines) {
                widest = Math.max(widest, font.width(line));
            }
        }
        int outputs = entries.stream().mapToInt(entry -> entry.outputs().size()).max().orElse(1);
        Layout measured = new Layout(language, widest, most, outputs);
        layout = measured;
        return measured;
    }

    private static List<Component> lines(List<Component> notes) {
        Font font = Minecraft.getInstance().font;
        List<Component> lines = new ArrayList<>();
        for (Component note : notes) {
            lines.addAll(NoteCard.wrap(note, NOTE_WIDTH, font::width));
        }
        return lines;
    }

    /**
     * The slots' width, or the widest note line's if that is wider. A note is translated text, and
     * "Needs a heat source underneath" is already wider than the Infuser's slots in English. It never
     * passes {@link NoteCard#MAX_WIDTH}, so a card stays inside REI's panel: a longer note takes a
     * second line instead.
     *
     * <p>Measured over <b>every row in the category</b>, not just this one, so the rows stacked on
     * one page are one width: sized each on its own, the wash rows came out a few pixels apart and
     * their corner buttons did not line up.
     *
     * <p>Only on the render thread: REI also asks while validating displays on its reload thread,
     * and measuring text there bakes glyphs, which 1.21.11 refuses off the render thread. The
     * validator only wants a width, so it gets the slots'; the page is laid out on the render thread.
     */
    @Override
    public int getDisplayWidth(EntryReiDisplay display) {
        int slots = MAX_INPUTS * SLOT + ARROW_WIDTH + SLOT;
        if (!Minecraft.getInstance().isSameThread()) {
            return slots + PADDING * 2;
        }
        Layout page = layout();
        return Math.max(slots + (page.outputs() - 1) * SLOT, page.widest()) + PADDING * 2;
    }

    /** The slots, and room for the most note lines any of the category's rows takes, for the same reason. */
    @Override
    public int getDisplayHeight() {
        int lines = Minecraft.getInstance().isSameThread() ? layout().lines() : noteLines;
        return SLOT + PADDING + lines * LINE_HEIGHT + PADDING * 2;
    }

    @Override
    public List<Widget> setupDisplay(EntryReiDisplay display, Rectangle bounds) {
        List<Widget> widgets = new ArrayList<>();
        widgets.add(Widgets.createRecipeBase(bounds));

        int x = bounds.x + PADDING;
        int y = bounds.y + PADDING;
        for (EntryIngredient input : display.getInputEntries()) {
            widgets.add(Widgets.createSlot(new Point(x, y)).entries(input).markInput());
            x += SLOT;
        }
        // Measured from the widest entry rather than from this one, so the output column does not
        // jump between pages of the same category.
        int outputX = bounds.x + PADDING + MAX_INPUTS * SLOT + ARROW_WIDTH;
        widgets.add(Widgets.createArrow(new Point(bounds.x + PADDING + MAX_INPUTS * SLOT, y + 1)));
        for (EntryIngredient output : display.getOutputEntries()) {
            widgets.add(Widgets.createSlot(new Point(outputX, y)).entries(output).markOutput());
            outputX += SLOT;
        }

        int noteY = y + SLOT + PADDING;
        for (Component note : lines(display.notes())) {
            widgets.add(Widgets.createLabel(new Point(bounds.x + PADDING, noteY), note)
                    .color(NOTE_LIGHT, NOTE_DARK).noShadow().leftAligned());
            noteY += LINE_HEIGHT;
        }
        return widgets;
    }
}
