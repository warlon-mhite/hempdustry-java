package com.warlonmhite.hempdustry.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;

/**
 * How wide a recipe's card may be in REI, and a note broken over as many lines as that takes.
 *
 * <p>REI sizes the panel behind its cards once, from the middle of the widths of every category open at that moment,
 * not from the widest one. A card as wide as a long note hung out of the panel on both sides, and REI's item list was
 * drawn over the end of the sentence. The panel is never narrower than {@link #REI_PANEL}, and REI keeps
 * {@link #REI_MARGIN} of it round the card and its button, so a card up to {@link #MAX_WIDTH} fits whatever else is open.
 *
 * <p>JEI and EMI size their panel to the card, so their notes stay on one line. Nothing here is a viewer's class or the
 * client's: the font is handed in as a measure, so a game test can lay out every locale.
 */
public final class NoteCard {

    /** The narrowest panel REI draws. */
    public static final int REI_PANEL = 190;
    /** What REI adds to a card's width for its panel: the border, and the button beside the card. */
    public static final int REI_MARGIN = 38;
    /** The widest card that fits every REI panel. */
    public static final int MAX_WIDTH = REI_PANEL - REI_MARGIN;

    /** A bare number or a range of them, as notes write them. */
    private static final Pattern NUMBER = Pattern.compile("[0-9]+([–-][0-9]+)?");

    private NoteCard() {
    }

    /**
     * {@code note} over lines no wider than {@code width} by {@code measure}, broken at spaces, in the note's own
     * style, with no line ending on a number. A single word wider than a line is cut, since left whole it would hang out as the sentence did. A
     * no-break space stays inside its line, so a French "4 : 5" is not parted from its colon.
     */
    public static List<Component> wrap(Component note, int width, ToIntFunction<String> measure) {
        String text = note.getString();
        if (measure.applyAsInt(text) <= width) {
            return List.of(note);
        }
        List<Component> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (measure.applyAsInt(longer) <= width) {
                line = longer;
                continue;
            }
            // a number stays with the word it counts: "1 in 4" is not left with its 1 on the line before
            int last = line.lastIndexOf(' ');
            if (last > 0 && NUMBER.matcher(line.substring(last + 1)).matches()) {
                word = line.substring(last + 1) + " " + word;
                line = line.substring(0, last);
            }
            if (!line.isEmpty()) {
                lines.add(styled(line, note));
            }
            line = word;
            while (measure.applyAsInt(line) > width && line.length() > 1) {
                int cut = line.length() - 1;
                while (cut > 1 && measure.applyAsInt(line.substring(0, cut)) > width) {
                    cut--;
                }
                lines.add(styled(line.substring(0, cut), note));
                line = line.substring(cut);
            }
        }
        if (!line.isEmpty()) {
            lines.add(styled(line, note));
        }
        return lines;
    }

    private static Component styled(String line, Component note) {
        return Component.literal(line).withStyle(note.getStyle());
    }
}
