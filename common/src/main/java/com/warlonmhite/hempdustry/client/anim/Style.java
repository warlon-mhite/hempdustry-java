package com.warlonmhite.hempdustry.client.anim;

import com.warlonmhite.hempdustry.config.ClientConfig;
import com.warlonmhite.hempdustry.platform.Services;
import org.jetbrains.annotations.Nullable;

/**
 * How the player animations move a body, picked per client by what it runs:
 *
 * <ul>
 *   <li><b>Vanilla</b>: rigid arms, a held pose that follows the look while an item is used, the
 *       swing's curve for any short move, no easing.</li>
 *   <li><b>Eased</b>, beside Not Enough Animations: the same poses, eased in and out the way it eases
 *       its eating — its own arm smoothing does the arms, and the head is eased here.</li>
 * </ul>
 */
public enum Style {
    VANILLA,
    EASED;

    private static final boolean NOT_ENOUGH_ANIMATIONS = Services.PLATFORM.isModLoaded("notenoughanimations");

    /** The style this client animates a body in, or {@code null} when the player turned the animations off. */
    public static @Nullable Style now() {
        switch (ClientConfig.get().animations()) {
            case OFF:
                return null;
            case VANILLA:
                return VANILLA;
            default:
                return NOT_ENOUGH_ANIMATIONS ? EASED : VANILLA;
        }
    }

    /** Whether the moves only a richer setup adds are drawn: a hand cupping the pipe, a hand to the mouth. */
    public boolean rich() {
        return this != VANILLA;
    }
}
