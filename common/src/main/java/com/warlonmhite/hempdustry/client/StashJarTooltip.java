package com.warlonmhite.hempdustry.client;

import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * A Stash Jar's contents in its tooltip, drawn as this version draws a bundle's
 * ({@code ClientBundleTooltip}): the same grid of every stack in it, newest first and highlighted as the
 * one a click takes out, the same slots after them, blocked once the jar is full. The one change is
 * what full means: items against this jar's capacity, where a bundle's weight is measured against one
 * stack. An empty jar says what it takes instead of showing an empty grid.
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
    private static final int TEXT_WIDTH = 96;
    private static final Component EMPTY_DESCRIPTION = Component.translatable("item.hempdustry.stash_jar.empty.description");

    private final StashContents contents;
    private final int capacity;

    public StashJarTooltip(StashJarItem.StashTooltip tooltip) {
        this.contents = tooltip.contents();
        this.capacity = tooltip.capacity();
    }

    @Override
    public int getHeight() {
        return contents.isEmpty() ? emptyDescriptionHeight(Minecraft.getInstance().font) + MARGIN_Y
                : gridRows() * SLOT_HEIGHT + 2 + MARGIN_Y;
    }

    @Override
    public int getWidth(Font font) {
        return contents.isEmpty() ? TEXT_WIDTH : gridColumns() * SLOT_WIDTH + 2;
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
        List<ItemStack> items = contents.items();
        int slot = 0;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int slotX = x + column * SLOT_WIDTH + 1;
                int slotY = y + row * SLOT_HEIGHT + 1;
                if (slot < items.size()) {
                    blit(graphics, slotX, slotY, SLOT);
                    ItemStack stack = items.get(slot);
                    graphics.renderItem(stack, slotX + 1, slotY + 1, slot);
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
