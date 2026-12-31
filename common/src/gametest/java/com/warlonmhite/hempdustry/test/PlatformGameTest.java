package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.util.SemVer;
import net.minecraft.SharedConstants;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import java.util.List;

/**
 * What the update checker asks the loader, held to what each test mod knows on its own: the loader's
 * name, which picks the builds Modrinth is asked for, and the mod's version, which must come back as
 * the jar was built -- a SemVer with the game's version as its build metadata.
 *
 * <p>The checker says nothing at all about a running version it cannot read, so a loader that handed
 * the version back in another shape would turn the check off on that loader alone, with no error; and
 * the Modrinth query named Fabric on both loaders until this was asked of the platform.
 */
public final class PlatformGameTest {

    @GameTest(template = HempdustryGameTests.EMPTY)
    public void theLoaderNamesItselfAndTheModsVersion(GameTestHelper context) {
        String loader = Services.PLATFORM.loaderName();
        context.assertTrue(loader.equals(TestPlatform.INSTANCE.loaderName()),
                "the mod says it runs on '" + loader + "', the test mod on '" + TestPlatform.INSTANCE.loaderName() + "'");
        String version = Services.PLATFORM.modVersion();
        context.assertTrue(SemVer.parse(version) != null, "the loader's version of the mod, '" + version
                + "', is no version the update checker can read");
        String game = SharedConstants.getCurrentVersion().getName();
        context.assertTrue(version.endsWith("+" + game), "the loader's version of the mod, '" + version
                + "', has lost the build metadata the jar was built with (+" + game + ")");
        context.succeed();
    }

    /**
     * The mod registers everything in one pass, during the block registry's turn, and leaves the other registries as
     * open as it found them: a mod after it may register into them then too, and one it had closed threw there, so
     * the game never started beside Applied Energistics 2.
     */
    @GameTest(template = HempdustryGameTests.EMPTY)
    public void registeringLeavesEveryRegistryOpenToTheNextMod(GameTestHelper context) {
        List<ResourceLocation> closed = TestPlatform.INSTANCE.registriesClosedEarly();
        context.assertTrue(closed.isEmpty(), "registering the mod closed " + closed.size()
                + " registries to the mods after it: " + closed);
        context.succeed();
    }
}
