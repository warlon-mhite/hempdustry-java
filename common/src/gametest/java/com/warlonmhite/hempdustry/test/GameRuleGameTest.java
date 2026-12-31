package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.config.ModGameRules;
import com.warlonmhite.hempdustry.config.ModGameRules.Switch;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;

/**
 * The mod's game rules: five switches a world can turn off for itself, each read beside its config key. What each
 * switch then does in the world is tested where its feature is, a rule turned off beside the config key turned off.
 */
public final class GameRuleGameTest {
    private GameRuleGameTest() {
    }

    /**
     * Each switch's rule is in the game's registry under the mod's name, on by default, under a heading, and
     * {@code /gamerule} reads and sets it by that name. The ids are a world's: a renamed one is a lost setting.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theGameRulesAreRegistered(GameTestHelper context) {
        Map<Switch, String> ids = ImmutableMap.of(Switch.EFFECTS, "hempdustry:effects", Switch.GREEN_OUTS, "hempdustry:green_outs",
                Switch.MOBS_DRAWN_TO_HEMP, "hempdustry:mobs_drawn_to_hemp", Switch.MILDEW, "hempdustry:mildew",
                Switch.PLANT_STRESS, "hempdustry:plant_stress");
        MinecraftServer server = context.getLevel().getServer();
        for (Switch on : Switch.values()) {
            GameRules.Key<GameRules.BooleanValue> rule = on.rule();
            context.assertTrue(rule.getId().equals(ids.get(on)), on + "'s game rule is " + rule.getId() + ", not " + ids.get(on));
            context.assertTrue(server.getGameRules().getBoolean(rule), rule.getId() + " is not on by default in a new world");
            GameRules.Category category = Line.read(rule, "category");
            context.assertTrue(category == ModGameRules.CATEGORY,
                    rule.getId() + " sits under " + category + ", not " + ModGameRules.CATEGORY);
            context.assertTrue(rule.getDescriptionId().equals("gamerule." + rule.getId()),
                    rule.getId() + " names itself by " + rule.getDescriptionId());
            withRule(context, rule, true, () -> {
                gamerule(context, rule.getId() + " false");
                context.assertFalse(server.getGameRules().getBoolean(rule), "/gamerule " + rule.getId() + " false did not take");
                context.assertFalse(on.on(context.getLevel()), "/gamerule " + rule.getId() + " false left " + on + " on");
            });
        }
        context.succeed();
    }

    /**
     * A switch is on only where the config key and the world's rule both leave it on: the rule turned off turns it off
     * with the key on, and the key turned off wins over a rule left on. With no world in hand the running server's
     * rules are read, which are the world's.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theConfigAndTheGameRuleBothDecide(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        for (Switch on : Switch.values()) {
            for (boolean config : ImmutableList.of(true, false)) {
                for (boolean rule : ImmutableList.of(true, false)) {
                    String json = "{ \"" + on.configKey().replace(".", "\": { \"") + "\": " + config + " } }";
                    ConfigGameTest.withConfig(json, () -> withRule(context, on.rule(), rule, () -> {
                        boolean want = config && rule;
                        if (on.configOn() != config) {
                            findings.put(on + " config " + config, "the test's config file read as " + on.configOn());
                        }
                        if (on.on(world) != want || on.on() != want) {
                            findings.put(on + " config " + config + " rule " + rule, "reads " + on.on(world)
                                    + " in the world and " + on.on() + " with no world, not " + want);
                        }
                        String offBy = want ? null : config ? on.rule().getId() : on.configKey();
                        if (!want && !on.offBy().equals(offBy)) {
                            findings.put(on + " config " + config + " rule " + rule, "says it is off by " + on.offBy());
                        }
                    }));
                }
            }
        }
        context.assertTrue(HempdustryConfig.get().effects().enabled(), "the config was not put back");
        Sweep.report(context, "The config and the game rule both decide", findings, ImmutableMap.of());
        context.succeed();
    }

    /**
     * Runs {@code body} with {@code rule} at {@code value} on the test server's worlds, and puts the rule back as it
     * was whatever happens: game rules are the server's, and a later test must find them at their defaults.
     */
    static void withRule(GameTestHelper context, GameRules.Key<GameRules.BooleanValue> rule, boolean value, Runnable body) {
        MinecraftServer server = context.getLevel().getServer();
        boolean was = server.getGameRules().getBoolean(rule);
        try {
            server.getGameRules().getRule(rule).set(value, server);
            body.run();
        } finally {
            server.getGameRules().getRule(rule).set(was, server);
        }
    }

    private static void gamerule(GameTestHelper context, String arguments) {
        MinecraftServer server = context.getLevel().getServer();
        try {
            server.getCommands().getDispatcher().execute("gamerule " + arguments,
                    server.createCommandSourceStack().withSuppressedOutput());
        } catch (CommandSyntaxException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("/gamerule " + arguments + " was refused: " + e.getMessage());
        }
    }
}
