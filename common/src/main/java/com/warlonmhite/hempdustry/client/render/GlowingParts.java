package com.warlonmhite.hempdustry.client.render;

import com.warlonmhite.hempdustry.Hempdustry;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.ImmutableMap;

/**
 * The parts of a few block models that glow in the dark: the Hemp Press's hot plate, the Hydro Tray's lit LED and the
 * UV-C Lamp's lit tube. In the models each such element carries the level it glows at in keys later versions of the
 * game and of Forge read; 1.16.5 reads neither, so the loader raises the block light of every quad of these blocks
 * drawn with one of these textures to the level here: never full-bright, and shaded as the rest of the block.
 */
public final class GlowingParts {
    /** The blocks whose models have a glowing part. */
    public static final Set<String> BLOCKS = ImmutableSet.of("hemp_press", "hydro_tray", "uvc_lamp");
    private static final ResourceLocation PRESS_PLATE = id("block/hemp_press_plate_hot");
    /** Every texture a glowing element is drawn with, and no other, and the level it glows at. */
    private static final Map<ResourceLocation, Integer> LEVELS = ImmutableMap.of(
            PRESS_PLATE, 12, id("block/hydro_tray_led_on"), 15, id("block/uvc_lamp_tube_on"), 15);
    /** The glowing textures. */
    public static final Set<ResourceLocation> TEXTURES = LEVELS.keySet();

    private GlowingParts() {
    }

    /**
     * The level a face drawn with {@code texture} glows at, 0 for none. {@code topRow} is the topmost texel row the face
     * reads (0 to 16): the Hemp Press's plate glows at 12 and its grate, the rows from 13 down of the same texture, at 15.
     */
    public static int level(ResourceLocation texture, float topRow) {
        Integer level = LEVELS.get(texture);
        if (level == null) {
            return 0;
        }
        return texture.equals(PRESS_PLATE) && topRow > 12.99F ? 15 : level;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(Hempdustry.MOD_ID, path);
    }
}
