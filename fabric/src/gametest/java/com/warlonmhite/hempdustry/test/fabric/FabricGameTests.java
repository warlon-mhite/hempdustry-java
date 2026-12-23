package com.warlonmhite.hempdustry.test.fabric;

import com.warlonmhite.hempdustry.test.HempdustryGameTests;
import com.warlonmhite.hempdustry.test.SemVerGameTest;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.EmptyFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/** The test mod's entry point on Fabric: every shared test, and the one that only Fabric can answer. */
public class FabricGameTests implements ModInitializer {
    /**
     * Milk as a fluid, for the pipe tests: Fabric has none of its own (mods that pipe milk each register one and put it
     * in {@code #c:milk}), so the test mod does the same with a stand-in that only has to exist and be tagged.
     */
    public static final Fluid MILK = Registry.register(BuiltInRegistries.FLUID,
            Identifier.fromNamespaceAndPath(HempdustryGameTests.NAMESPACE, "milk"), new StandInMilk());

    @Override
    public void onInitialize() {
        HempdustryGameTests.registerAll();
        HempdustryGameTests.register("the_update_checker_orders_versions_like_fabric", SemVerGameTest::semVerOrdersLikeFabric);
        HempdustryGameTests.register("another_mods_every_pool_entry_stays_out_of_our_pools",
                OtherModsPoolsGameTest::anotherModsEveryPoolEntryStaysOutOfOurPools);
        OtherModsPoolsGameTest.standInForAnotherMod();
    }

    /** A still fluid with no block and no bucket: enough for a transfer API to carry it. */
    private static final class StandInMilk extends EmptyFluid {
        StandInMilk() {
            super(Fluid.Properties.of());
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }

        @Override
        public boolean isEmpty() {
            return false;
        }
    }
}
