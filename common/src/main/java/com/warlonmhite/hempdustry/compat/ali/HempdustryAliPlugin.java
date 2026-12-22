package com.warlonmhite.hempdustry.compat.ali;

import com.warlonmhite.hempdustry.Hempdustry;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IPlugin;
import com.yanny.ali.api.IServerRegistry;

/**
 * Advanced Loot Info's plugin. ALI finds it by the annotation on NeoForge and by the {@code ali} entrypoint on Fabric,
 * and nothing else loads it.
 *
 * <p>The plant pages ({@link AliSpoilingPages}) are built on the table model ALI brought in 3.0. Packs still ship
 * ALI 1.x and 2.x, whose API has no such model; there this class stays loadable (it names nothing ALI 3 added) and
 * registers nothing, so ALI draws the plants' tables as it reads them, with no error in the log.
 */
@AliEntrypoint
public final class HempdustryAliPlugin implements IPlugin {

    private static final String MODEL_CLASS = "com.yanny.ali.api.LootModel";

    @Override
    public String getModId() {
        return Hempdustry.MOD_ID;
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        if (hasModel()) {
            AliSpoilingPages.register(registry);
        } else {
            Hempdustry.LOGGER.debug("Advanced Loot Info before 3.0: the plant pages are left to ALI");
        }
    }

    private static boolean hasModel() {
        try {
            Class.forName(MODEL_CLASS, false, HempdustryAliPlugin.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }
}
