package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.registry.DataRegistries;
import com.google.common.collect.ImmutableList;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.EdibleEffects;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import net.minecraft.core.BlockPos;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The addon events reach another mod's listener, on the loader's own bus, with what they say they
 * carry: a hit asks first and can be refused, then lands; an edible tells at the swallow; a batch
 * tells when it is collected. They are what other mods compile against -- Fabric's
 * {@code HempdustryEvents}, Forge's and NeoForge's classes in {@code com.warlonmhite.hempdustry.api} -- so each
 * jar is held to them, through a listener the loader's {@link TestPlatform} registers.
 */
public final class AddonEventGameTest {
    private static final BlockPos TUB = new BlockPos(1, 1, 1);

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void theAddonEventsReachAListener(GameTestHelper context) {
        TestPlatform.AddonProbe probe = TestPlatform.INSTANCE.addonProbe();
        ServerPlayer player = Players.survival(context);
        // Everything here happens inside this one call, so no other test's events land in between.
        probe.take();

        ItemStack pipe = packedPipe(context);
        SmokeContents contents = ModComponents.SMOKE_CONTENTS.get(pipe);
        smoke(context, player, pipe);
        List<TestPlatform.Heard> hit = probe.take();
        Line.equal(context, names(hit), ImmutableList.of("ALLOW_SMOKE", "AFTER_SMOKE"), "the events of one hit");
        for (TestPlatform.Heard event : hit) {
            List<Object> payload = event.payload();
            context.assertTrue(payload.get(0) == player && contents.equals(payload.get(1)) && payload.get(2) == pipe,
                    event.event() + " carried " + payload + " rather than the smoker, the pipe's load and the pipe");
        }

        // A listener refuses: nothing after the question, and nothing spent.
        player.removeAllEffects();
        Line.clearCooldown(player, ModItems.WOODEN_PIPE);
        ItemStack refused = packedPipe(context);
        probe.refuseHits(true);
        try {
            smoke(context, player, refused);
        } finally {
            probe.refuseHits(false);
        }
        Line.equal(context, names(probe.take()), ImmutableList.of("ALLOW_SMOKE"), "the events of a refused hit");
        Line.equal(context, ModComponents.CHARGES.get(refused), 4, "the charges a refused pipe kept");
        context.assertTrue(player.getActiveEffects().isEmpty(), "a refused hit gave " + player.getActiveEffects());

        EdibleEffects.consume(player, 2, Quality.CLEAN);
        List<TestPlatform.Heard> eaten = probe.take();
        Line.equal(context, names(eaten), ImmutableList.of("AFTER_EAT"), "the events of an edible");
        Line.equal(context, eaten.get(0).payload(), ImmutableList.<Object>of(player, 2, Quality.CLEAN), "what AFTER_EAT carried");
        // A CBD-only edible has no THC tier, and the event's tier is 1..4: nothing fires.
        EdibleEffects.consume(player, 0, 2, Quality.CLEAN);
        Line.equal(context, names(probe.take()), ImmutableList.of(), "the events of a CBD-only edible");

        InfuserBlockEntity infuser = InfuserBreakGameTest.place(context, TUB, InfuserBlockEntity.minTime());
        infuser.onPreviewTaken();
        List<TestPlatform.Heard> collected = probe.take();
        Line.equal(context, names(collected), ImmutableList.of("AFTER_INFUSE"), "the events of a collected batch");
        List<Object> batch = collected.get(0).payload();
        context.assertTrue(batch.get(0) == context.getLevel() && context.absolutePos(TUB).equals(batch.get(1))
                        && batch.get(2) instanceof Integer strength && strength > 0 && batch.get(3) instanceof Quality,
                "AFTER_INFUSE carried " + batch + " rather than the tub's level, its position, a strength and a grade");
        // Its strength is the hemp that went in, whatever its chemotype: 24 CBD hemp is 24, not 0.
        InfuserBreakGameTest.place(context, TUB, "{Progress:" + InfuserBlockEntity.minTime()
                + ",HaveMilk:1b,BatchUnwashed:24,BatchUnwashedChemotypes:{cbd_dominant:24}}").onPreviewTaken();
        List<TestPlatform.Heard> cbd = probe.take();
        Line.equal(context, names(cbd), ImmutableList.of("AFTER_INFUSE"), "the events of a collected CBD batch");
        Line.equal(context, cbd.get(0).payload().get(2), 24, "the strength AFTER_INFUSE gave 24 CBD hemp");
        context.succeed();
    }

    private static ItemStack packedPipe(GameTestHelper context) {
        ItemStack pipe = new ItemStack(ModItems.WOODEN_PIPE);
        ModComponents.SMOKE_CONTENTS.set(pipe, SmokeContents.of(DataRegistries.of(context.getLevel())
                .lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(ModStrains.INDICA), 1));
        ModComponents.CHARGES.set(pipe, 4);
        return pipe;
    }

    private static void smoke(GameTestHelper context, ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(context.getLevel(), player, InteractionHand.MAIN_HAND);
        Players.finishDraw(player);
    }

    private static List<String> names(List<TestPlatform.Heard> heard) {
        return heard.stream().map(TestPlatform.Heard::event).collect(java.util.stream.Collectors.toList());
    }
}
