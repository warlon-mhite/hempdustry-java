package com.warlonmhite.hempdustry.haze;

import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.item.custom.Smoking;
import com.warlonmhite.hempdustry.strain.internal.Dosing;
import com.warlonmhite.hempdustry.strain.internal.Terpenes;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;

/**
 * One breath of smoke or vapour let out into a room, as the haze keeps it ({@link Hotbox}): everything the haze will
 * ever ask of it, copied off the load at the moment it is smoked. <b>It names no strain</b>, so a strain a datapack
 * adds, or one bred in a world, hangs in a room by what is in it, like any other.
 *
 * @param weight how much of a hit it is: {@link #SMOKE} for a hit of anything that burns, {@link #VAPOUR} for a
 *               vaporizer's; a smaller breath (one of many on a shared pipe) says its own
 * @param thc    how strong the THC in it is, from 0 (none) to 1 (THC-dominant hemp of a mid band or better): a
 *               balanced strain's is a half. Read through {@link Dosing}, which weighs chemotype and potency band
 * @param colour what it colours the air, RGB, already mixed into the smoke's grey or the vapour's white
 * @param good   the helpful effects its strain has to give, for the small chance a bystander gets one
 */
public record Breath(float weight, float thc, int colour, List<Holder<MobEffect>> good) {
    /** A hit of a spliff, a pipe or a bong. */
    public static final float SMOKE = 1.0F;
    /** A vaporizer's hit: vapour is thinner than smoke and hangs half as much. */
    public static final float VAPOUR = 0.5F;

    private static final int PLAIN = 0xFFFFFF;

    public Breath {
        good = List.copyOf(good);
    }

    /** A hit's worth of {@code contents} breathed out, as vapour or as smoke. */
    public static Breath of(HolderLookup.Provider registries, SmokeContents contents, boolean vapour) {
        return of(registries, contents, vapour, vapour ? VAPOUR : SMOKE);
    }

    /** As above, for a breath that is only {@code weight} of a hit. */
    public static Breath of(HolderLookup.Provider registries, SmokeContents contents, boolean vapour, float weight) {
        double thc = 0.0;
        for (SmokeContents.Entry entry : contents.entries()) {
            thc += Dosing.thcUnits(entry);
        }
        float strength = (float) Mth.clamp(thc / Math.max(1, contents.dose()), 0.0, 1.0);
        int colour = Smoking.tint(registries, contents)
                .map(tint -> Terpenes.mix(PLAIN, tint, vapour ? Terpenes.VAPOUR_SHARE : Terpenes.SMOKE_SHARE))
                .orElse(PLAIN);
        return new Breath(weight, strength, colour, Dosing.goodEffects(contents));
    }
}
