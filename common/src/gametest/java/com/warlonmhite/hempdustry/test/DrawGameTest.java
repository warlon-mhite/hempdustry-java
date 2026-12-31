package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.DeviceType;
import com.warlonmhite.hempdustry.item.custom.Draw;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import com.google.common.collect.ImmutableMap;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.core.Registry;

/**
 * Every smokeable is drawn, not clicked: the hit lands at the end of the hold, and letting go spends
 * nothing. The spliff draws 16 ticks, the pipe 24, the bong 30 and the vaporizer 32.
 *
 * <p>Two quiet failures. A draw that hit on the click as well as at the end would be two hits for
 * one — the generous direction nobody reports. A release that still spent a charge (or a spliff)
 * would make the cancel a trap that looks like lag. Walking at eating's pace while drawing asks
 * nothing of the item on this game: the client slows every item in use alike, so there is no
 * per-item setting to hold here.
 */
public final class DrawGameTest {

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everySmokeableIsDrawnNotClicked(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<Item, Integer> draws = ImmutableMap.of(
                ModItems.SPLIFF, Draw.SPLIFF_TICKS,
                ModItems.devices().get(DeviceType.PIPE), 24,
                ModItems.devices().get(DeviceType.BONG), 30,
                ModItems.devices().get(DeviceType.VAPORIZER), 32);
        for (Map.Entry<Item, Integer> draw : draws.entrySet()) {
            Item item = draw.getKey();
            String name = Registry.ITEM.getKey(item).toString();
            // A fresh player each: a finished draw starts the cooldown every smokeable shares.
            ServerPlayer player = Players.survival(context);
            ItemStack stack = packed(world, item);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);

            player.gameMode.useItem(player, world, stack, InteractionHand.MAIN_HAND);
            context.assertTrue(player.isUsingItem(), "clicking a packed " + name + " did not start a draw");
            Line.equal(context, player.getUseItemRemainingTicks(), draw.getValue(), name + "'s draw in ticks");
            context.assertTrue(player.getUseItem().getUseAnimation() == UseAnim.NONE,
                    name + " hands vanilla a use animation: the draw's pose is the mod's own");
            context.assertTrue(unspent(player, stack), "the click alone took a hit from " + name);

            player.releaseUsingItem();
            context.assertTrue(unspent(player, stack), "letting go of " + name + " early spent it");
            context.assertTrue(!player.getCooldowns().isOnCooldown(item), "letting go of " + name + " early started a cooldown");

            Players.smoke(player, InteractionHand.MAIN_HAND);
            ItemStack after = player.getItemInHand(InteractionHand.MAIN_HAND);
            if (item == ModItems.SPLIFF) {
                Line.equal(context, after.getCount(), 1, "spliffs left after one finished draw of two");
            } else {
                Line.equal(context, ModComponents.CHARGES.getOrDefault(after, 0), charges(item) - 1,
                        name + "'s charges after one finished draw");
            }
            context.assertTrue(player.getCooldowns().isOnCooldown(item), "a finished draw of " + name + " started no cooldown");
            context.assertTrue(!player.isUsingItem(), "the player still draws " + name + " after the hit");
        }
        context.succeed();
    }

    private static boolean unspent(ServerPlayer player, ItemStack stack) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        return held.getItem() == ModItems.SPLIFF
                ? held.getCount() == 2
                : ModComponents.CHARGES.getOrDefault(held, 0) == charges(held.getItem()) && held.getDamageValue() == 0;
    }

    private static int charges(Item item) {
        for (DeviceType device : DeviceType.values()) {
            if (ModItems.devices().get(device) == item) {
                return device.builtInBowl().hits();
            }
        }
        return 0;
    }

    /** Two of a spliff, so one smoked leaves one to read; a full bowl of a device. */
    private static ItemStack packed(ServerLevel world, Item item) {
        ItemStack stack = new ItemStack(item, item == ModItems.SPLIFF ? 2 : 1);
        ModComponents.SMOKE_CONTENTS.set(stack, SmokeContents.of(DataRegistries.of(world)
                .lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(ModStrains.INDICA), 1));
        if (item != ModItems.SPLIFF) {
            ModComponents.CHARGES.set(stack, charges(item));
        }
        return stack;
    }
}
