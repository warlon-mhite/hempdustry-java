package com.warlonmhite.hempdustry.test.forge;

import com.warlonmhite.hempdustry.forge.mixin.LootPoolAccessor;
import com.warlonmhite.hempdustry.forge.mixin.LootTableAccessor;
import com.warlonmhite.hempdustry.test.HempdustryGameTests;
import com.warlonmhite.hempdustry.test.OtherModsPoolsGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryManager;
import org.apache.commons.lang3.ArrayUtils;

import java.util.ArrayList;
import java.util.List;

/** The test mod's entry point on Forge: every shared test, added to the game's test functions. */
@Mod(ForgeGameTests.MOD_ID)
public final class ForgeGameTests {
    /** The test mod's id; a Forge mod id cannot hold the hyphen of the tests' own namespace. */
    public static final String MOD_ID = "hempdustry_gametest";

    /**
     * The registries closed between this mod's construction and its turn in the block registry's event, but for those
     * whose own event was already over; null until then.
     */
    private static List<ResourceLocation> closedEarly;

    public ForgeGameTests() {
        // Forge's own milk fluid, which a mod switches on when it pipes milk (the pipe tests pour it).
        ForgeMod.enableMilkFluid();
        List<ResourceLocation> expected = closed();
        FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterEvent event) -> {
            // This mod loads after the one it tests, so its turn in the block registry's event is what any mod
            // that comes later finds.
            if (event.getRegistryKey().equals(Registries.BLOCK)) {
                closedEarly = closed();
                closedEarly.removeAll(expected);
            }
            // Forge closes a registry once its own event is over.
            expected.add(event.getRegistryKey().location());
        });
        // Forge's own registration reads the annotations its way; the shared tests are named and
        // placed as on Fabric instead, so they are handed to the game directly when Forge asks.
        FMLJavaModLoadingContext.get().getModEventBus().addListener((RegisterGameTestsEvent event) -> HempdustryGameTests.register());
        // What a mod that adds its crops to every pool of a chest does, after the mod's own entries. The mod's listener
        // registers from the block registry's event, so one registered here at the normal priority would run before it.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, (LootTableLoadEvent event) -> {
            if (event.getName().equals(OtherModsPoolsGameTest.MARKED)) {
                for (LootPool pool : ((LootTableAccessor) event.getTable()).hempdustry$pools()) {
                    LootPoolAccessor access = (LootPoolAccessor) pool;
                    access.hempdustry$setEntries(ArrayUtils.add(access.hempdustry$entries(),
                            OtherModsPoolsGameTest.marker().build()));
                }
            }
        });
    }

    static List<ResourceLocation> closedEarly() {
        if (closedEarly == null) {
            throw new IllegalStateException("the block registry's event never reached the test mod");
        }
        return closedEarly;
    }

    private static List<ResourceLocation> closed() {
        List<ResourceLocation> closed = new ArrayList<>();
        for (ResourceLocation key : BuiltInRegistries.REGISTRY.keySet()) {
            ForgeRegistry<?> registry = RegistryManager.ACTIVE.getRegistry(key);
            if (registry != null && registry.isLocked()) {
                closed.add(key);
            }
        }
        return closed;
    }
}
