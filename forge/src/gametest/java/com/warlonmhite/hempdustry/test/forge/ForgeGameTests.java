package com.warlonmhite.hempdustry.test.forge;

import com.warlonmhite.hempdustry.forge.mixin.LootPoolAccessor;
import com.warlonmhite.hempdustry.forge.mixin.LootTableAccessor;
import com.warlonmhite.hempdustry.test.HempdustryGameTests;
import com.warlonmhite.hempdustry.test.framework.GameTestRunner;
import com.warlonmhite.hempdustry.test.framework.TestFunction;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import com.warlonmhite.hempdustry.test.OtherModsPoolsGameTest;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.RegistryEvent;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The test mod's entry point on Forge, and its test server.
 *
 * <p>Minecraft 1.16.5 ships no game-test server, so the dev server the {@code gameTestServer} run starts
 * becomes one here: once it has started, every test runs in the overworld ({@link GameTestRunner}), one
 * step per server tick; when the last has ended the server stops, and the process exits with the
 * number of required tests that failed, as the newer lines' test server does. The run passes
 * {@code -Dhempdustry.gametest=true}; without it the mod does nothing, so a server that happens to
 * carry it is left alone.
 */
@Mod(ForgeGameTests.MOD_ID)
public final class ForgeGameTests {
    /** The test mod's id; a Forge mod id cannot hold the hyphen of the tests' own namespace. */
    public static final String MOD_ID = "hempdustry_gametest";

    private static final Logger LOGGER = LogManager.getLogger("GameTest");

    private GameTestRunner runner;
    private boolean started;
    private int exitCode = 1;

    /**
     * The registries closed between this mod's construction and its turn in the block registry's event, which is
     * the first of them all; null until then.
     */
    private static List<ResourceLocation> closedEarly;

    public ForgeGameTests() {
        if (!Boolean.getBoolean("hempdustry.gametest")) {
            return;
        }
        MinecraftForge.EVENT_BUS.addListener(this::serverStarted);
        MinecraftForge.EVENT_BUS.addListener(this::serverTick);
        MinecraftForge.EVENT_BUS.addListener(this::serverStopped);
        // Forge's own milk fluid, which a mod switches on when it pipes milk (the pipe tests pour it).
        ForgeMod.enableMilkFluid();
        List<ResourceLocation> expected = closed();
        // This mod loads after the one it tests, so its turn in the block registry's event is what any mod that
        // comes later finds.
        FMLJavaModLoadingContext.get().getModEventBus().addGenericListener(Block.class, (RegistryEvent.Register<Block> event) -> {
            closedEarly = closed();
            closedEarly.removeAll(expected);
        });
        // What a mod that adds its crops to every pool of a chest does, after the mod's own entries. The mod's listener
        // registers from the block registry's event, so one registered here at the normal priority would run before it.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, (LootTableLoadEvent event) -> {
            if (event.getName().equals(OtherModsPoolsGameTest.MARKED)) {
                for (LootPool pool : ((LootTableAccessor) event.getTable()).hempdustry$pools()) {
                    ((LootPoolAccessor) pool).hempdustry$entries().add(OtherModsPoolsGameTest.marker().build());
                }
            }
        });
    }

    private void serverStarted(FMLServerStartedEvent event) {
        List<TestFunction> tests = HempdustryGameTests.all();
        String only = System.getProperty("hempdustry.gametest.only");
        if (only != null && !only.isEmpty()) {
            Pattern pattern = Pattern.compile(only);
            tests = tests.stream().filter(test -> pattern.matcher(test.getTestName()).find()).collect(Collectors.toList());
            LOGGER.info("Only the {} tests matching {}", tests.size(), only);
        }
        runner = new GameTestRunner(event.getServer().overworld(), tests);
    }

    /** After the worlds have ticked, as vanilla ticks its tests; the first tick lays out the first batch. */
    private void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || runner == null || runner.isFinished()) {
            return;
        }
        if (!started) {
            started = true;
            runner.start();
        } else {
            runner.tick();
        }
        if (runner.isFinished()) {
            runner.finish(Paths.get("gametest-results.txt"));
            exitCode = runner.failedRequiredCount();
            MinecraftServer server = net.minecraftforge.fml.server.ServerLifecycleHooks.getCurrentServer();
            server.halt(false);
        }
    }

    /**
     * The exit code, once the server thread has ended. Exiting from the server thread itself would
     * hang: the dedicated server's shutdown hook waits for that thread to end.
     */
    private void serverStopped(FMLServerStoppedEvent event) {
        Thread serverThread = Thread.currentThread();
        int code = runner != null && runner.isFinished() ? exitCode : 1;
        if (code != exitCode || runner == null) {
            LOGGER.error("The test server stopped before every test had run");
        }
        Thread exit = new Thread(() -> {
            try {
                serverThread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            System.exit(code);
        }, "Game test exit");
        exit.start();
    }

    /** The registries the mod under test left closed, {@code TestPlatform#registriesClosedEarly}. */
    static List<ResourceLocation> closedEarly() {
        if (closedEarly == null) {
            throw new IllegalStateException("the block registry's event never reached the test mod");
        }
        return closedEarly;
    }

    /** Every registry of Forge's that takes nothing at this moment. */
    private static List<ResourceLocation> closed() {
        List<ResourceLocation> closed = new ArrayList<>();
        for (ResourceLocation key : Registry.REGISTRY.keySet()) {
            ForgeRegistry<?> registry = RegistryManager.ACTIVE.getRegistry(key);
            if (registry != null && registry.isLocked()) {
                closed.add(key);
            }
        }
        return closed;
    }
}
