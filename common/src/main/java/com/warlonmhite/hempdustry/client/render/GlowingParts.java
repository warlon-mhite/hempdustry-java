package com.warlonmhite.hempdustry.client.render;

import com.warlonmhite.hempdustry.Hempdustry;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The parts of a few block models that glow in the dark: Echo OG's ripe pistils, the Hemp Press's hot plate, the
 * Hydro Tray's lit LED and the UV-C Lamp's lit tube. In the models each such element carries the level it glows at
 * twice: {@code light_emission}, the key later Minecraft versions read, and {@code neoforge_data}'s
 * {@code block_light}/{@code sky_light}, which NeoForge reads on this one. This Minecraft gives Fabric no key for it,
 * so Fabric raises the block light of every quad of these blocks drawn with one of these textures to the level here,
 * as the later versions do with {@code light_emission}: never full-bright, and shaded as the rest of the block.
 */
public final class GlowingParts {
    /** The blocks whose models have a glowing part. */
    public static final Set<String> BLOCKS = Set.of("echo_og_crop", "hemp_press", "hydro_tray", "uvc_lamp");
    private static final ResourceLocation PRESS_PLATE = id("block/hemp_press_plate_hot");
    /** Every texture a glowing element is drawn with, and no other, and the level it glows at. */
    private static final Map<ResourceLocation, Integer> LEVELS = Map.of(
            id("block/echo_og_crop_stage7_glow"), 15, id("block/echo_og_crop_stage11_glow"), 15,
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
        return ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, path);
    }
}
