package com.warlonmhite.hempdustry.client;

import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A Stash Jar's contents in its tooltip, drawn as this version draws a bundle's
 * ({@code ClientBundleTooltip}): the same grid, newest first and highlighted as the one a click takes
 * out of, the same slots after them, blocked once the jar is full. What changes: full means items
 * against this jar's capacity, where a bundle's weight is measured against one stack; each slot is one
 * strain, its best buds drawn with the whole count; and under the grid one line per strain says exactly
 * what it will give back ({@link StashJarItem#entryLine}). An empty jar says what it takes instead of
 * showing an empty grid.
 */
public final class StashJarTooltip implements ClientTooltipComponent {
    // 1.20.1 draws a bundle from one sheet, not sprites: ClientBundleTooltip.TEXTURE_LOCATION and its Texture rows.
    private static final ResourceLocation SHEET = new ResourceLocation("textures/gui/container/bundle.png");
    private static final int[] SLOT = {0, 0, 18, 20};
    private static final int[] BLOCKED_SLOT = {0, 40, 18, 20};
    private static final int[] BORDER_VERTICAL = {0, 18, 1, 20};
    private static final int[] BORDER_HORIZONTAL_TOP = {0, 20, 18, 1};
    private static final int[] BORDER_HORIZONTAL_BOTTOM = {0, 60, 18, 1};
    private static final int[] BORDER_CORNER_TOP = {0, 20, 1, 1};
    private static final int[] BORDER_CORNER_BOTTOM = {0, 60, 1, 1};
    private static final int SLOT_WIDTH = 18;
    private static final int SLOT_HEIGHT = 20;
    private static final int MARGIN_Y = 4;
    private static final int LINE_HEIGHT = 10;
    private static final int TEXT_WIDTH = 96;
    private static final Component EMPTY_DESCRIPTION = Component.translatable("item.hempdustry.stash_jar.empty.description");
    private static final Component NO_FREE_SLOT = Component.translatable("item.hempdustry.stash_jar.no_free_slot")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);

    private final StashContents contents;
    private final int capacity;
    private final List<Component> lines;

    public StashJarTooltip(StashJarItem.StashTooltip tooltip) {
        this.contents = tooltip.contents();
        this.capacity = tooltip.capacity();
        List<Component> lines = new ArrayList<>(contents.entries().stream()
                .map(entry -> (Component) StashJarItem.entryLine(entry).copy().withStyle(ChatFormatting.GRAY))
                .toList());
        // Room left, but only for what is already inside: every slot holds some kind.
        if (!contents.isEmpty() && contents.count() < capacity && contents.freeSlots(capacity) == 0) {
            lines.add(NO_FREE_SLOT);
        }
        this.lines = List.copyOf(lines);
    }

    @Override
    public int getHeight() {
        return contents.isEmpty() ? emptyDescriptionHeight(Minecraft.getInstance().font) + MARGIN_Y
                : gridRows() * SLOT_HEIGHT + 2 + MARGIN_Y + lines.size() * LINE_HEIGHT;
    }

    @Override
    public int getWidth(Font font) {
        if (contents.isEmpty()) {
            return TEXT_WIDTH;
        }
        int width = gridColumns() * SLOT_WIDTH + 2;
        for (Component line : lines) {
            width = Math.max(width, font.width(line));
        }
        return width;
    }

    private int gridColumns() {
        return Math.max(2, (int) Math.ceil(Math.sqrt(contents.size() + 1.0)));
    }

    private int gridRows() {
        return (int) Math.ceil((contents.size() + 1.0) / gridColumns());
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        if (contents.isEmpty()) {
            graphics.drawWordWrap(font, EMPTY_DESCRIPTION, x, y, TEXT_WIDTH, 0xFFAAAAAA);
            return;
        }
        int columns = gridColumns();
        int rows = gridRows();
        boolean full = contents.count() >= capacity;
        List<StashContents.Entry> entries = contents.entries();
        int slot = 0;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int slotX = x + column * SLOT_WIDTH + 1;
                int slotY = y + row * SLOT_HEIGHT + 1;
                if (slot < entries.size()) {
                    blit(graphics, slotX, slotY, SLOT);
                    ItemStack stack = entries.get(slot).icon();
                    graphics.renderItem(stack, slotX + 1, slotY + 1, slot);
                    // The icon carries the whole strain's count, which may pass a stack.
                    graphics.renderItemDecorations(font, stack, slotX + 1, slotY + 1);
                    if (slot == 0) {
                        AbstractContainerScreen.renderSlotHighlight(graphics, slotX + 1, slotY + 1, 0);
                    }
                } else {
                    blit(graphics, slotX, slotY, full ? BLOCKED_SLOT : SLOT);
                }
                slot++;
            }
        }
        drawBorder(x, y, columns, rows, graphics);
        int lineY = y + rows * SLOT_HEIGHT + 2 + MARGIN_Y;
        for (Component line : lines) {
            graphics.drawString(font, line, x, lineY, -1);
            lineY += LINE_HEIGHT;
        }
    }

    /** The grid's frame, as {@code ClientBundleTooltip#drawBorder} draws it on this version. */
    private static void drawBorder(int x, int y, int columns, int rows, GuiGraphics graphics) {
        blit(graphics, x, y, BORDER_CORNER_TOP);
        blit(graphics, x + columns * SLOT_WIDTH + 1, y, BORDER_CORNER_TOP);
        for (int column = 0; column < columns; column++) {
            blit(graphics, x + 1 + column * SLOT_WIDTH, y, BORDER_HORIZONTAL_TOP);
            blit(graphics, x + 1 + column * SLOT_WIDTH, y + rows * SLOT_HEIGHT, BORDER_HORIZONTAL_BOTTOM);
        }
        for (int row = 0; row < rows; row++) {
            blit(graphics, x, y + row * SLOT_HEIGHT + 1, BORDER_VERTICAL);
            blit(graphics, x + columns * SLOT_WIDTH + 1, y + row * SLOT_HEIGHT + 1, BORDER_VERTICAL);
        }
        blit(graphics, x, y + rows * SLOT_HEIGHT, BORDER_CORNER_BOTTOM);
        blit(graphics, x + columns * SLOT_WIDTH + 1, y + rows * SLOT_HEIGHT, BORDER_CORNER_BOTTOM);
    }

    private static void blit(GuiGraphics graphics, int x, int y, int[] part) {
        graphics.blit(SHEET, x, y, 0, part[0], part[1], part[2], part[3], 128, 128);
    }

    private static int emptyDescriptionHeight(Font font) {
        return font.split(EMPTY_DESCRIPTION, TEXT_WIDTH).size() * 9;
    }
}
