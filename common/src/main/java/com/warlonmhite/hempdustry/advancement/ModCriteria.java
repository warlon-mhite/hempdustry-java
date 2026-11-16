package com.warlonmhite.hempdustry.advancement;

import com.warlonmhite.hempdustry.Hempdustry;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.resources.ResourceLocation;

/**
 * Custom advancement criteria (triggers). Registered eagerly at class-load; {@link #registerCriteria()}
 * only forces that init, mirroring the mod's other holder classes.
 */
public class ModCriteria {

    public static final SmokeCriterion SMOKE = CriteriaTriggers.register(new SmokeCriterion());

    public static final HarvestHempCriterion HARVEST_HEMP = CriteriaTriggers.register(new HarvestHempCriterion());

    public static final EdibleKicksInCriterion EDIBLE_KICKS_IN = CriteriaTriggers.register(new EdibleKicksInCriterion());

    /**
     * A sculk sensor or a Warden let a vibration of yours go because of Hush: vanilla's
     * {@code avoid_vibration} (Sneak 100) in the same shape, for the smoke instead of the sneak. Fired
     * where vanilla fires that one, by a listener that can, so a vibration only a shrieker or an allay
     * would have heard does not count.
     */
    public static final PlayerTrigger HUSH_AVOIDED_VIBRATION = CriteriaTriggers.register(
            new PlayerTrigger(new ResourceLocation(Hempdustry.MOD_ID, "hush_avoided_vibration")));

    public static void registerCriteria() {
        Hempdustry.LOGGER.info("Registering Advancement Criteria for " + Hempdustry.MOD_ID);
    }
}
