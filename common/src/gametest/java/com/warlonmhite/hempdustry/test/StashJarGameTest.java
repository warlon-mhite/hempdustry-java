package com.warlonmhite.hempdustry.test;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import java.util.function.Consumer;
import net.minecraft.network.chat.TranslatableComponent;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.strain.internal.Strains;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.strain.internal.Bands;
import com.warlonmhite.hempdustry.strain.internal.Tiers;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.stash.StashFill;
import com.warlonmhite.hempdustry.block.custom.stash.StashJarBlock;
import com.warlonmhite.hempdustry.block.custom.stash.StashPieces;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import com.warlonmhite.hempdustry.platform.ItemTransfer;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.recipe.StashJarUpgradeRecipe;
import com.warlonmhite.hempdustry.strain.BudTier;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.PotencyBand;
import com.warlonmhite.hempdustry.strain.Strain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import com.warlonmhite.hempdustry.item.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.util.Random;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.util.NbtTypes;
import com.warlonmhite.hempdustry.util.Stacks;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.core.Registry;

/**
 * The Stash Jar: a bag for buds that stands as a block and drops itself whole. What no sweep states:
 * how much each jar holds and in what order it gives things back, what it refuses, the upgrade that
 * keeps the stash, every way a placed jar comes back as an item, the comparator, hoppers both ways, the
 * fill levels and how the pieces are shared out.
 */
public final class StashJarGameTest {
    private static final Map<Block, Integer> CAPACITY = ImmutableMap.of(
            ModBlocks.STASH_JAR, 128, ModBlocks.GILDED_STASH_JAR, 256, ModBlocks.DIAMOND_STASH_JAR, 512,
            ModBlocks.NETHERITE_STASH_JAR, 1024);

    /**
     * Each jar holds its slots of 64 in items, one strain filling all of them or one kind a slot each,
     * one entry per kind, does not stack, and gives the last kind in back first.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarHoldsItsCapacityLastInFirstOut(GameTestHelper context) {
        // Seventeen kinds, one more than the Netherite jar's slots: every bud, schwag of two chemotypes, and
        // four stacks kept exact by a name.
        List<ItemStack> kinds = new ArrayList<>();
        for (Item bud : ImmutableList.of(ModItems.INDICA_BUDS, ModItems.SATIVA_BUDS, ModItems.SCHWAG, ModItems.BELDIA_BUDS,
                ModItems.WARPED_KUSH_BUDS, ModItems.RUDERALIS_BUDS, ModItems.CRIMSON_BUDS, ModItems.ENDER_HAZE_BUDS,
                ModItems.CHERRY_WINE_BUDS, ModItems.WHITE_WIDOW_BUDS, ModItems.DUD_WEED_BUDS,
                ModItems.MAUI_WOWIE_BUDS)) {
            kinds.add(new ItemStack(bud));
        }
        kinds.add(Chemotypes.stamp(new ItemStack(ModItems.SCHWAG), Chemotype.CBD_DOMINANT));
        for (String name : ImmutableList.of("Ma's", "Pa's", "Nan's", "Gran's")) {
            ItemStack named = new ItemStack(ModItems.INDICA_BUDS);
            named.setHoverName(new TextComponent(name));
            kinds.add(named);
        }
        for (Map.Entry<Block, Integer> jar : CAPACITY.entrySet()) {
            Item item = jar.getKey().asItem();
            int capacity = jar.getValue();
            int slots = capacity / StashContents.SLOT;
            context.assertTrue(item instanceof StashJarItem held && held.capacity() == capacity,
                    item + " does not hold " + capacity);
            context.assertTrue(new ItemStack(item).getMaxStackSize() == 1, item + " stacks");
            // One strain fills every slot.
            StashContents.Mutable one = StashContents.EMPTY.mutable();
            int in = one.insert(new ItemStack(ModItems.INDICA_BUDS, capacity + 10), capacity);
            context.assertTrue(in == capacity && one.toImmutable().size() == 1,
                    item + " took " + in + " Purple Kush, not its " + capacity);
            // One kind a slot: as many kinds as slots, and not one more.
            StashContents.Mutable mixed = StashContents.EMPTY.mutable();
            for (int i = 0; i < slots; i++) {
                context.assertTrue(mixed.insert(Stacks.copyWithCount(kinds.get(i), 64), capacity) == 64,
                        item + " refused its kind number " + (i + 1) + " of " + slots);
            }
            context.assertTrue(mixed.count() == capacity && mixed.insert(kinds.get(slots).copy(), capacity) == 0,
                    "a full " + item + " took one more kind");
            context.assertTrue(mixed.insert(new ItemStack(ModItems.INDICA_BUDS), capacity) == 0,
                    "a full " + item + " took one more bud");
            context.assertTrue(mixed.toImmutable().size() == slots, item + " kept " + mixed.toImmutable().size()
                    + " entries for " + slots + " kinds");
        }
        StashContents.Mutable order = StashContents.EMPTY.mutable();
        order.insert(new ItemStack(ModItems.INDICA_BUDS, 5), 512);
        order.insert(new ItemStack(ModItems.SCHWAG, 3), 512);
        order.insert(new ItemStack(ModItems.SATIVA_BUDS, 2), 512);
        // A kind already inside joins its entry, which comes to the front.
        order.insert(new ItemStack(ModItems.SCHWAG, 1), 512);
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack next = order.removeOne(); !next.isEmpty(); next = order.removeOne()) {
            out.add(next);
        }
        context.assertTrue(out.size() == 3 && out.get(0).getItem() == ModItems.SCHWAG && out.get(0).getCount() == 4
                        && out.get(1).getItem() == ModItems.SATIVA_BUDS && out.get(2).getItem() == ModItems.INDICA_BUDS,
                "the jar gave back " + out + ", not the last stack in first");
        context.succeed();
    }

    /**
     * Room is counted in slots of 64: a lone bud holds a slot, a strain fills its own slot before asking
     * for another, a schwag chemotype and a stack kept exact each take slots of their own, and once every
     * slot holds something a new kind is refused by hand and by hopper, which goes on to its next slot.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarCountsItsRoomInSlots(GameTestHelper context) {
        int stashJar = 2 * StashContents.SLOT;
        StashContents.Mutable lone = StashContents.EMPTY.mutable();
        lone.insert(new ItemStack(ModItems.INDICA_BUDS, 1), stashJar);
        lone.insert(new ItemStack(ModItems.SATIVA_BUDS, 1), stashJar);
        context.assertTrue(lone.insert(new ItemStack(ModItems.SCHWAG, 1), stashJar) == 0,
                "a Stash Jar holding one bud each of two strains took a third kind");
        context.assertTrue(lone.room(new ItemStack(ModItems.INDICA_BUDS), stashJar) == 63,
                "a strain holding one slot with one bud has room for " + lone.room(new ItemStack(ModItems.INDICA_BUDS), stashJar));
        context.assertTrue(lone.insert(new ItemStack(ModItems.INDICA_BUDS, 64), stashJar) == 63 && lone.count() == 65,
                "a strain did not fill its own slot, and only that");
        context.assertTrue(lone.toImmutable().freeSlots(stashJar) == 0 && lone.toImmutable().usedSlots() == 2,
                "64 Purple Kush and 1 Lemon Haze fill " + lone.toImmutable().usedSlots() + " slots");

        StashContents.Mutable schwag = StashContents.EMPTY.mutable();
        schwag.insert(new ItemStack(ModItems.SCHWAG, 1), stashJar);
        schwag.insert(Chemotypes.stamp(new ItemStack(ModItems.SCHWAG, 1), Chemotype.CBD_DOMINANT), stashJar);
        context.assertTrue(schwag.toImmutable().size() == 2 && schwag.insert(new ItemStack(ModItems.INDICA_BUDS), stashJar) == 0,
                "schwag of two chemotypes did not take a slot each");

        ItemStack named = new ItemStack(ModItems.INDICA_BUDS, 3);
        named.setHoverName(new TextComponent("Grandpa's"));
        StashContents.Mutable exact = StashContents.EMPTY.mutable();
        exact.insert(named, stashJar);
        exact.insert(new ItemStack(ModItems.INDICA_BUDS, 3), stashJar);
        context.assertTrue(exact.toImmutable().size() == 2 && exact.insert(new ItemStack(ModItems.SATIVA_BUDS), stashJar) == 0,
                "a stack kept exact did not take a slot of its own");

        // A hopper holding a third kind first and a strain already inside second moves the second.
        ServerLevel level = context.getLevel();
        BlockPos jarPos = place(context, new BlockPos(2, 2, 2), ModBlocks.STASH_JAR,
                stash(ModItems.INDICA_BUDS, 1, ModItems.SATIVA_BUDS, 1));
        // A pipe or a storage network reads the same: no room for a new kind, however few items are in (each strain's
        // own room is told on its own stack: 63 each here).
        long room = TestPlatform.INSTANCE.emptyRoom(level, context.absolutePos(jarPos), Direction.UP);
        context.assertTrue(room == 0, "a pipe reads room for " + room + " of a new kind in a jar with no free slot");
        BlockPos halfPos = place(context, new BlockPos(5, 2, 5), ModBlocks.GILDED_STASH_JAR, stash(ModItems.INDICA_BUDS, 1));
        long half = TestPlatform.INSTANCE.emptyRoom(level, context.absolutePos(halfPos), Direction.UP);
        context.assertTrue(half == 3 * StashContents.SLOT,
                "a pipe reads room for " + half + " of a new kind in a four-slot jar with one slot taken");
        context.setBlock(jarPos.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(context.absolutePos(jarPos.above()));
        hopper.setItem(0, new ItemStack(ModItems.SCHWAG, 2));
        hopper.setItem(1, new ItemStack(ModItems.SATIVA_BUDS, 2));
        context.runAfterDelay(40, () -> {
            StashContents in = ((StashJarBlockEntity) level.getBlockEntity(context.absolutePos(jarPos))).contents();
            context.assertTrue(in.count() == 4 && in.size() == 2, "a hopper above a jar with no free slot left " + in);
            context.assertTrue(hopper.getItem(0).getItem() == ModItems.SCHWAG && hopper.getItem(0).getCount() == 2,
                    "a hopper put a third kind into a two-slot jar, or lost it: " + hopper.getItem(0));
            context.succeed();
        });
    }

    /** Only the tag goes in: every bud of a plant and schwag, never a leaf, a stick, a shulker box or another jar. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarTakesOnlyBudsAndSchwag(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        for (var key : ModStrains.BUILT_IN) {
            Strain strain = DataRegistries.of(level).lookupOrThrow(Strain.REGISTRY_KEY).getOrThrow(key).value();
            boolean bud = strain.wildFlower().isPresent();
            context.assertTrue(StashContents.storable(new ItemStack(strain.buds())) == bud,
                    strain.buds() + (bud ? " is a bud and the jar refuses it" : " is no bud and the jar takes it"));
        }
        context.assertTrue(StashContents.storable(new ItemStack(ModItems.SCHWAG)), "the jar refuses schwag");
        for (Item refused : ImmutableList.of(Items.STICK, ModItems.HEMP_LEAF, Items.SHULKER_BOX,
                ModBlocks.STASH_JAR.asItem(), ModBlocks.DIAMOND_STASH_JAR.asItem())) {
            StashContents.Mutable stash = StashContents.EMPTY.mutable();
            context.assertTrue(stash.insert(new ItemStack(refused), 64) == 0 && stash.isEmpty(),
                    "a Stash Jar took " + refused);
        }
        context.succeed();
    }

    /** A ring of gold around a jar makes a Gilded one, diamonds around that a Diamond one, the stash and name kept; nothing else does. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theUpgradeKeepsTheStash(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        ItemStack jar = new ItemStack(ModBlocks.STASH_JAR);
        ModComponents.STASH_CONTENTS.set(jar, stash(ModItems.INDICA_BUDS, 40, ModItems.SCHWAG, 9));
        jar.setHoverName(new TextComponent("Grandma's"));
        ItemStack gilded = craft(context, ring(Items.GOLD_INGOT, jar));
        context.assertTrue(gilded.getItem() == ModBlocks.GILDED_STASH_JAR.asItem(), "eight gold round a Stash Jar made " + gilded);
        context.assertTrue(Objects.equals(gilded.getTag(), jar.getTag()),
                "the Gilded jar came out as " + gilded.getTag() + ", not with " + jar.getTag());
        ItemStack diamond = craft(context, ring(Items.DIAMOND, gilded));
        context.assertTrue(diamond.getItem() == ModBlocks.DIAMOND_STASH_JAR.asItem()
                        && StashJarItem.contentsOf(diamond).equals(StashJarItem.contentsOf(jar)),
                "eight diamonds round a Gilded jar made " + diamond);
        // The chain only, and only a full ring.
        context.assertTrue(craft(context, ring(Items.DIAMOND, jar)).isEmpty(), "diamonds round a plain Stash Jar made something");
        context.assertTrue(craft(context, ring(Items.GOLD_INGOT, gilded)).isEmpty(), "gold round a Gilded jar made something");
        List<ItemStack> gap = ring(Items.GOLD_INGOT, jar);
        gap.set(0, Items.IRON_INGOT.getDefaultInstance());
        context.assertTrue(craft(context, gap).isEmpty(), "seven gold and an iron ingot made something");

        // Then the smithing table, as diamond gear goes: the stash and the name come along.
        ItemStack netherite = smith(context, diamond, Items.NETHERITE_INGOT);
        context.assertTrue(netherite.getItem() == ModBlocks.NETHERITE_STASH_JAR.asItem()
                        && netherite.getTag().equals(diamond.getTag()),
                "a Diamond jar smithed with netherite made " + netherite + " " + netherite.getTag());
        context.assertTrue(smith(context, gilded, Items.NETHERITE_INGOT).isEmpty(), "a Gilded jar took netherite");
        context.assertTrue(smith(context, diamond, Items.DIAMOND).isEmpty(), "a Diamond jar smithed with a diamond made something");
        // Its item survives fire and lava as netherite gear does; the others burn.
        ItemEntity dropped = new ItemEntity(level, 0, 0, 0, netherite);
        context.assertTrue(dropped.fireImmune(), "a dropped Netherite Stash Jar burns");
        context.assertTrue(!new ItemEntity(level, 0, 0, 0, diamond).fireImmune(), "a dropped Diamond Stash Jar is fireproof");
        context.succeed();
    }

    private static ItemStack smith(GameTestHelper context, ItemStack base, Item addition) {
        ServerLevel level = context.getLevel();
        SimpleContainer input = new SimpleContainer(base.copy(), new ItemStack(addition));
        return level.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level)
                .map(holder -> holder.assemble(input))
                .orElse(ItemStack.EMPTY);
    }

    /**
     * A stash read from data holds no more than the largest jar, whatever wrote it, and never fails as a whole: a
     * count past any jar is cut to 1,024 in 16 slots, so a jar burnt lets out 16 stacks and not millions, and its
     * sums stay inside an int; an entry that cannot be read and a jar inside a jar are left out and the rest kept
     * (dirt too: the tag decides what goes in, not what a jar keeps); a creative client's packet is held the same way;
     * and a small jar holding more than it has room for takes nothing more. Each cut says so, once.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aStashReadFromDataHoldsNoMoreThanAJar(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        for (Block jar : ModBlocks.STASH_JARS) {
            context.assertTrue(((StashJarBlock) jar).capacity() <= StashContents.LARGEST,
                    jar + " holds more than the largest jar a stash is held to");
        }
        String kush = Registry.ITEM.getKey(ModItems.INDICA_BUDS).toString();
        StashContents[] huge = new StashContents[1];
        List<String> said = LogLines.warnings(() -> huge[0] = parse(context, "[{\"item\":{\"id\":\"" + kush
                + "\",\"Count\":1},\"count\":2147483647}]"));
        context.assertTrue(huge[0].count() == StashContents.LARGEST && huge[0].usedSlots() == StashContents.MOST_SLOTS,
                "a stash written with 2147483647 buds reads " + huge[0].count() + " in " + huge[0].usedSlots() + " slots");
        List<ItemStack> parts = huge[0].parts();
        context.assertTrue(parts.stream().allMatch(part -> BudTier.of(part) == BudTier.DANK && PotencyBand.of(part) == PotencyBand.MID),
                "the buds of a stash cut from 2147483647 came out as " + describe(parts) + ", not all Dank and Mid");
        context.assertTrue(said.size() == 1 && said.get(0).startsWith("A Stash Jar was read with some of it left out"),
                "cutting it said " + said);

        ItemStack burnt = new ItemStack(ModBlocks.NETHERITE_STASH_JAR.asItem());
        StashJarItem.setContents(burnt, huge[0]);
        BlockPos at = context.absolutePos(new BlockPos(4, 2, 4));
        StashJarItem.spill(new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, burnt));
        List<ItemEntity> out = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1), entity -> true);
        context.assertTrue(out.size() == StashContents.MOST_SLOTS, "a jar holding the most a stash can burnt into "
                + out.size() + " stacks, not " + StashContents.MOST_SLOTS);
        out.forEach(Line::discard);

        String jar = Registry.ITEM.getKey(ModBlocks.STASH_JAR.asItem()).toString();
        StashContents mixed = parse(context, "[{\"item\":{\"id\":\"" + kush + "\",\"Count\":1},\"count\":5},"
                + "{\"item\":{\"id\":\"nomod:gone\",\"Count\":1},\"count\":3},"
                + "{\"item\":{\"id\":\"" + jar + "\",\"Count\":1},\"count\":1},"
                + "{\"item\":{\"id\":\"minecraft:dirt\",\"Count\":1},\"count\":2}]");
        context.assertTrue(mixed.size() == 2 && mixed.count() == 7 && mixed.entries().get(0).icon().getItem() == ModItems.INDICA_BUDS
                        && mixed.entries().get(mixed.size() - 1).icon().getItem() == Items.DIRT,
                "a stash of 5 buds, a removed mod's item, a jar and 2 dirt reads " + mixed);

        // A creative client sends a whole stack, its tag included, and the stash in it is read through the same codec.
        ItemStack written = new ItemStack(ModBlocks.STASH_JAR.asItem());
        written.getOrCreateTag().put(ModComponents.STASH_CONTENTS.key(), JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE,
                new JsonParser().parse("[{\"item\":{\"id\":\"" + kush + "\",\"Count\":1},\"count\":100000}]")));
        net.minecraft.network.FriendlyByteBuf buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        buffer.writeItem(written);
        StashContents sent = StashJarItem.contentsOf(buffer.readItem());
        buffer.release();
        context.assertTrue(sent.count() == StashContents.LARGEST, "a packet of 100000 buds arrives as " + sent.count());

        // 1,000 buds: 16 slots, the last with room for 24 more. A small jar holding them takes nothing; the largest the 24.
        StashContents over = parse(context, "[{\"item\":{\"id\":\"" + kush + "\",\"Count\":1},\"count\":1000}]");
        StashContents.Mutable small = over.mutable();
        context.assertTrue(small.room(new ItemStack(ModItems.INDICA_BUDS), CAPACITY.get(ModBlocks.STASH_JAR)) == 0
                        && small.insert(new ItemStack(ModItems.INDICA_BUDS, 5), CAPACITY.get(ModBlocks.STASH_JAR)) == 0,
                "a Stash Jar holding 1000 buds took more");
        context.assertTrue(over.mutable().room(new ItemStack(ModItems.INDICA_BUDS), StashContents.LARGEST) == 24,
                "a Netherite jar holding 1000 buds has room for " + over.mutable().room(new ItemStack(ModItems.INDICA_BUDS), StashContents.LARGEST));

        // A placed jar reads its stash the same way: an entry it cannot read (the newest here, the Lemon Haze, as if
        // its item came from a removed mod) is left out, said once, and the Purple Kush stays.
        BlockPos placed = context.absolutePos(place(context, new BlockPos(2, 2, 2), ModBlocks.STASH_JAR,
                stash(ModItems.INDICA_BUDS, 5, ModItems.SATIVA_BUDS, 3)));
        BlockEntity before = level.getBlockEntity(placed);
        CompoundTag saved = before.save(new CompoundTag());
        CompoundTag gone = new CompoundTag();
        gone.putString("id", "nomod:gone");
        saved.getList("contents", NbtTypes.COMPOUND).getCompound(0).put("item", gone);
        StashContents[] kept = new StashContents[1];
        List<String> lost = LogLines.warnings(() -> kept[0] = ((StashJarBlockEntity) BlockEntity.loadStatic(
                before.getBlockState(), saved)).contents());
        context.assertTrue(kept[0].size() == 1 && kept[0].count() == 5 && kept[0].entries().get(0).icon().getItem() == ModItems.INDICA_BUDS,
                "a placed jar with one entry it cannot read kept " + kept[0] + ", not its 5 Purple Kush");
        context.assertTrue(lost.size() == 1 && lost.get(0).startsWith("A Stash Jar was read with some of it left out"),
                "reading it said " + lost);
        context.succeed();
    }

    /**
     * A storage network that asks a jar slot by slot, as Forge's {@code insertItemStacked} does when it simulates a
     * move, is told the room the real move finds, not that room once per stack of the kind: a Stash Jar holding 98
     * buds (two stacks, room for 30) left 4 of 64 in a simulation and 34 for real, so a network sent buds it then had
     * nowhere to put. A jar with no room left lists no empty slot, so a hopper sees it full.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarTellsANetworkTheRoomItFinds(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        BlockPos at = context.absolutePos(place(context, new BlockPos(2, 2, 2), ModBlocks.STASH_JAR, stash(ModItems.INDICA_BUDS, 98)));
        ItemStack same = Stacks.copyWithCount(((StashJarBlockEntity) level.getBlockEntity(at)).contents().parts().get(0), 64);
        int[] left = TestPlatform.INSTANCE.insertStacked(level, at, Direction.UP, same);
        context.assertTrue(left[0] == 34 && left[1] == 34, "64 buds into a Stash Jar holding 98 left " + left[0]
                + " in a simulation and " + left[1] + " for real, not 34 and 34");
        int empty = TestPlatform.INSTANCE.emptySlots(level, at, Direction.UP);
        context.assertTrue(empty == 0, "a full Stash Jar lists " + empty + " empty slots");

        // Buds of a kind inside, but not the same stack (another tier), still find the room of a jar with every slot taken.
        BlockPos other = context.absolutePos(place(context, new BlockPos(5, 2, 5), ModBlocks.STASH_JAR, stash(ModItems.INDICA_BUDS, 98)));
        ItemStack epic = Tiers.stamp(new ItemStack(ModItems.INDICA_BUDS, 64), BudTier.EPIC);
        int[] epicLeft = TestPlatform.INSTANCE.insertStacked(level, other, Direction.UP, epic);
        context.assertTrue(epicLeft[0] == 34 && epicLeft[1] == 34, "64 Epic buds into a Stash Jar holding 98 left "
                + epicLeft[0] + " in a simulation and " + epicLeft[1] + " for real, not 34 and 34");
        context.succeed();
    }

    private static StashContents parse(GameTestHelper context, String json) {
        return StashContents.CODEC.parse(JsonOps.INSTANCE,
                new JsonParser().parse(json)).getOrThrow(false, error -> { });
    }

    /** By hand, by explosion and by piston a jar drops itself with everything inside; creative keeps the shulker box's rule. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarAlwaysDropsItselfWhole(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        StashContents stash = stash(ModItems.SATIVA_BUDS, 30, ModItems.INDICA_BUDS, 3);
        ServerPlayer player = Players.survival(context);

        BlockPos byHand = place(context, new BlockPos(1, 2, 1), ModBlocks.STASH_JAR, stash);
        Players.breakAs(context, player, byHand);
        expectJar(context, byHand, ModBlocks.STASH_JAR, stash, "broken by hand");

        BlockPos blown = place(context, new BlockPos(6, 2, 6), ModBlocks.GILDED_STASH_JAR, stash);
        BlockPos at = context.absolutePos(blown);
        // Small, so it breaks the jar and none of the others: glass resists nothing.
        level.explode(null, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 1.0F, Explosion.BlockInteraction.DESTROY);
        expectJar(context, blown, ModBlocks.GILDED_STASH_JAR, stash, "blown up");

        BlockPos pushed = place(context, new BlockPos(6, 2, 1), ModBlocks.DIAMOND_STASH_JAR, stash);
        context.setBlock(new BlockPos(5, 2, 1), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        context.setBlock(new BlockPos(5, 3, 1), Blocks.REDSTONE_BLOCK);

        ServerPlayer creative = Players.survival(context);
        creative.setGameMode(GameType.CREATIVE);
        BlockPos full = place(context, new BlockPos(3, 2, 3), ModBlocks.STASH_JAR, stash);
        Players.breakAs(context, creative, full);
        BlockPos empty = place(context, new BlockPos(3, 2, 6), ModBlocks.STASH_JAR, StashContents.EMPTY);
        Players.breakAs(context, creative, empty);

        context.runAfterDelay(10, () -> {
            // The piston's head stands where the jar stood.
            context.assertTrue(!(level.getBlockState(context.absolutePos(pushed)).getBlock() instanceof StashJarBlock),
                    "the piston did not pop the jar");
            expectJar(context, pushed, ModBlocks.DIAMOND_STASH_JAR, stash, "popped by a piston");
            expectJar(context, full, ModBlocks.STASH_JAR, stash, "broken in creative");
            context.assertTrue(drops(context, empty).stream().noneMatch(stack -> stack.getItem() == ModBlocks.STASH_JAR.asItem()),
                    "an empty jar broken in creative dropped itself");
            context.succeed();
        });
    }

    /**
     * A jar set down by a player takes the item's stash and anvil name, and gives both back when broken:
     * on this version the block hands them over ({@code setPlacedBy}) and the loot table copies them
     * back ({@code copy_name}, {@code copy_nbt}), as a shulker box does. An empty jar drops plain.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aPlacedJarKeepsItsStashAndName(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        ServerPlayer player = Players.survival(context);
        StashContents stash = stash(ModItems.INDICA_BUDS, 20, ModItems.SCHWAG, 2);
        ItemStack named = new ItemStack(ModBlocks.GILDED_STASH_JAR);
        ModComponents.STASH_CONTENTS.set(named, stash);
        named.setHoverName(new TextComponent("Grandma's"));
        BlockPos floor = new BlockPos(1, 1, 1);
        context.setBlock(floor, Blocks.STONE);
        Players.click(context, player, floor, named);
        BlockPos jarPos = floor.above();
        StashJarBlockEntity jar = (StashJarBlockEntity) level.getBlockEntity(context.absolutePos(jarPos));
        context.assertTrue(jar.contents().equals(stash) && level.getBlockState(context.absolutePos(jarPos))
                        .getValue(StashFill.PROPERTY) == StashFill.LOW,
                "a jar set down holds " + jar.contents() + ", not the item's " + stash);
        Players.breakAs(context, player, jarPos);

        BlockPos emptyFloor = new BlockPos(5, 1, 5);
        context.setBlock(emptyFloor, Blocks.STONE);
        Players.click(context, player, emptyFloor, new ItemStack(ModBlocks.STASH_JAR));
        Players.breakAs(context, player, emptyFloor.above());
        context.runAfterDelay(5, () -> {
            List<ItemStack> dropped = drops(context, jarPos);
            context.assertTrue(dropped.size() == 1 && dropped.get(0).getItem() == ModBlocks.GILDED_STASH_JAR.asItem()
                            && StashJarItem.contentsOf(dropped.get(0)).equals(stash)
                            && dropped.get(0).getHoverName().getString().equals("Grandma's"),
                    "a named jar broken dropped " + dropped + (dropped.isEmpty() ? "" : " " + dropped.get(0).getTag()));
            List<ItemStack> plain = drops(context, emptyFloor.above());
            context.assertTrue(plain.size() == 1 && plain.get(0).getItem() == ModBlocks.STASH_JAR.asItem() && !plain.get(0).hasTag(),
                    "an empty jar broken dropped " + plain + (plain.isEmpty() ? "" : " " + plain.get(0).getTag()));
            context.succeed();
        });
    }


    /**
     * A jar set down in water keeps the water, as a lantern does: the jar is waterlogged, stays so when its fill
     * level changes, and leaves the water behind when it is broken, dropping itself whole. Set down in air it is dry.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarSetInWaterKeepsIt(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        ServerPlayer player = Players.survival(context);
        BlockPos wetFloor = new BlockPos(1, 1, 1);
        BlockPos dryFloor = new BlockPos(4, 1, 1);
        context.setBlock(wetFloor, Blocks.STONE);
        context.setBlock(dryFloor, Blocks.STONE);
        context.setBlock(wetFloor.above(), Blocks.WATER);
        Players.click(context, player, wetFloor, new ItemStack(ModBlocks.STASH_JAR));
        Players.click(context, player, dryFloor, new ItemStack(ModBlocks.STASH_JAR));
        BlockPos wet = wetFloor.above();
        BlockPos dry = dryFloor.above();

        BlockState wetState = level.getBlockState(context.absolutePos(wet));
        context.assertTrue(wetState.is(ModBlocks.STASH_JAR), "no jar was placed in the water: " + wetState);
        context.assertTrue(wetState.getValue(BlockStateProperties.WATERLOGGED), "a jar placed in water is not waterlogged");
        context.assertTrue(wetState.getFluidState().getType() == Fluids.WATER, "a waterlogged jar holds no water");
        BlockState dryState = level.getBlockState(context.absolutePos(dry));
        context.assertTrue(dryState.is(ModBlocks.STASH_JAR) && !dryState.getValue(BlockStateProperties.WATERLOGGED),
                "a jar placed in air is not a dry jar: " + dryState);

        Players.click(context, player, wet, new ItemStack(ModItems.INDICA_BUDS, 40));
        BlockState filled = level.getBlockState(context.absolutePos(wet));
        context.assertTrue(filled.getValue(StashFill.PROPERTY) != StashFill.EMPTY, "the buds did not go into the wet jar");
        context.assertTrue(filled.getValue(BlockStateProperties.WATERLOGGED), "the jar lost its water when its fill level changed");

        Players.breakAs(context, player, wet);
        context.assertTrue(level.getBlockState(context.absolutePos(wet)).is(Blocks.WATER),
                "breaking a waterlogged jar did not leave its water: " + level.getBlockState(context.absolutePos(wet)));
        expectJar(context, wet, ModBlocks.STASH_JAR, stash(ModItems.INDICA_BUDS, 40), "broken in water");
        context.succeed();
    }
    /** A comparator reads 0 from an empty jar, at least 1 with one item, 15 when full: the shulker box's reading. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theComparatorReadsHowFullTheJarIs(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        for (Map.Entry<Block, Integer> jar : CAPACITY.entrySet()) {
            int cap = jar.getValue();
            BlockPos pos = context.absolutePos(place(context, new BlockPos(3, 2, 3), jar.getKey(), StashContents.EMPTY));
            int[][] expected = {{0, 0}, {1, 1}, {cap / 2, 8}, {cap - 1, 14}, {cap, 15}};
            for (int[] reading : expected) {
                StashJarBlockEntity entity = (StashJarBlockEntity) level.getBlockEntity(pos);
                entity.setContents(StashContents.EMPTY);
                if (reading[0] > 0) {
                    entity.setContents(stash(ModItems.INDICA_BUDS, reading[0]));
                }
                int signal = level.getBlockState(pos).getAnalogOutputSignal(level, pos);
                context.assertTrue(signal == reading[1], jar.getKey() + " with " + reading[0] + " items reads " + signal
                        + ", not " + reading[1]);
            }
        }
        context.succeed();
    }

    /** A hopper above fills a jar with what the tag takes and nothing else; one below empties it, the last stack in first; a pipe finds it. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void hoppersFillAndEmptyAJar(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        BlockPos filled = place(context, new BlockPos(1, 2, 1), ModBlocks.STASH_JAR, StashContents.EMPTY);
        context.setBlock(filled.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity above = (HopperBlockEntity) level.getBlockEntity(context.absolutePos(filled.above()));
        above.setItem(0, new ItemStack(Items.STICK));
        above.setItem(1, new ItemStack(ModItems.INDICA_BUDS, 2));

        // Placed by a player sneaking onto the hopper's rim, as a player would.
        BlockPos emptied = new BlockPos(5, 3, 5);
        context.setBlock(emptied.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        ServerPlayer placer = Players.survival(context);
        placer.setShiftKeyDown(true);
        Players.click(context, placer, emptied.below(), new ItemStack(ModBlocks.STASH_JAR));
        context.assertTrue(level.getBlockEntity(context.absolutePos(emptied)) instanceof StashJarBlockEntity,
                "a Stash Jar could not be placed on a hopper");
        StashJarBlockEntity source = (StashJarBlockEntity) level.getBlockEntity(context.absolutePos(emptied));
        source.setContents(stash(ModItems.INDICA_BUDS, 1));
        source.insert(new ItemStack(ModItems.SCHWAG, 1));

        BlockPos piped = place(context, new BlockPos(1, 2, 5), ModBlocks.STASH_JAR, StashContents.EMPTY);
        BlockPos pipedAt = context.absolutePos(piped);
        context.assertTrue(Services.TRANSFER.insertWhole(level, pipedAt, Direction.UP, new ItemStack(ModItems.SATIVA_BUDS, 3))
                == ItemTransfer.Result.MOVED, "the loader's transfer API put no buds into a jar");
        context.assertTrue(Services.TRANSFER.insertWhole(level, pipedAt, Direction.UP, new ItemStack(Items.STICK))
                != ItemTransfer.Result.MOVED, "the loader's transfer API put a stick into a jar");

        context.runAfterDelay(40, () -> {
            StashContents in = ((StashJarBlockEntity) level.getBlockEntity(context.absolutePos(filled))).contents();
            context.assertTrue(in.count() == 2 && in.entries().get(0).item().getItem() == ModItems.INDICA_BUDS,
                    "a hopper above filled the jar with " + in);
            context.assertTrue(above.getItem(0).getItem() == Items.STICK, "a hopper above put its stick in the jar");
            HopperBlockEntity below = (HopperBlockEntity) level.getBlockEntity(context.absolutePos(emptied.below()));
            context.assertTrue(below.getItem(0).getItem() == ModItems.SCHWAG,
                    "a hopper below took " + below.getItem(0) + " first, not the last stack put in (schwag)");
            context.assertTrue(((StashJarBlockEntity) level.getBlockEntity(pipedAt)).contents().count() == 3,
                    "the buds a pipe put in are not in the jar");
            context.succeed();
        });
    }

    /**
     * A storage network that looks a jar up twice inside one transaction and gives up leaves the jar as
     * it was: every lookup answers the jar's one handler, so there is one snapshot to roll back to. Both
     * in the root transaction and in a nested one that commits into it.
     *
     * <p>On 1.16.5 no storage moves items in a transaction: a move a network gives up through Forge 36's item
     * handlers is one it only simulated, so both lookups simulate.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 100)
    public static void twoLookupsOfAJarRollBackAsOne(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        boolean[] nesting = {false, true};
        for (int i = 0; i < nesting.length; i++) {
            String how = nesting[i] ? " (nested)" : " (one transaction)";
            BlockPos at = context.absolutePos(place(context, new BlockPos(1 + 2 * i, 2, 1), ModBlocks.STASH_JAR,
                    stash(ModItems.INDICA_BUDS, 2)));
            int[] took = TestPlatform.INSTANCE.insertThroughTwoLookupsAndAbort(level, at, Direction.UP,
                    new ItemStack(ModItems.SATIVA_BUDS, 3), new ItemStack(ModItems.INDICA_BUDS, 1), nesting[i]);
            context.assertTrue(took[0] == 3 && took[1] == 1, "the two lookups took " + Arrays.toString(took) + how
                    + ", not 3 and 1");
            StashJarBlockEntity jar = (StashJarBlockEntity) level.getBlockEntity(at);
            List<ItemStack> parts = jar.contents().parts();
            context.assertTrue(jar.contents().count() == 2 && parts.size() == 1 && parts.get(0).getItem() == ModItems.INDICA_BUDS,
                    "after the rollback" + how + " the jar holds " + parts + ", not the 2 Purple Kush buds it had");
        }
        context.succeed();
    }

    /** A jar shows empty, low up to a third, mid up to two thirds, full above; one item is low; the placed block follows its stash. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theFillLevelFollowsTheStash(GameTestHelper context) {
        for (int cap : CAPACITY.values()) {
            int third = cap / 3;
            int twoThirds = cap * 2 / 3;
            int[][] cases = {{0, 0}, {1, 1}, {third, 1}, {third + 1, 2}, {twoThirds, 2}, {twoThirds + 1, 3}, {cap, 3}};
            for (int[] c : cases) {
                StashFill fill = StashFill.of(c[0], cap);
                context.assertTrue(fill.ordinal() == c[1], c[0] + " of " + cap + " reads " + fill);
            }
        }
        ServerLevel level = context.getLevel();
        BlockPos pos = context.absolutePos(place(context, new BlockPos(3, 2, 3), ModBlocks.STASH_JAR, StashContents.EMPTY));
        StashJarBlockEntity jar = (StashJarBlockEntity) level.getBlockEntity(pos);
        jar.insert(new ItemStack(ModItems.INDICA_BUDS, 44));
        context.assertTrue(level.getBlockState(pos).getValue(StashFill.PROPERTY) == StashFill.MID,
                "44 buds in a Stash Jar stand as " + level.getBlockState(pos).getValue(StashFill.PROPERTY));
        jar.removeLast();
        context.assertTrue(level.getBlockState(pos).getValue(StashFill.PROPERTY) == StashFill.EMPTY,
                "an emptied jar still stands as " + level.getBlockState(pos).getValue(StashFill.PROPERTY));
        context.succeed();
    }

    /** The pieces go by each strain's share, largest remainder: 60 / 40 of five is 3 / 2; a strain's bands count together; bud-green bodies, strain-coloured pistils; schwag is brown. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void thePiecesShareTheStrains(GameTestHelper context) {
        context.assertTrue(Arrays.equals(StashPieces.share(new int[] {60, 40}, 5), new int[] {3, 2}),
                "60 / 40 of five pieces is " + Arrays.toString(StashPieces.share(new int[] {60, 40}, 5)));
        context.assertTrue(Arrays.equals(StashPieces.share(new int[] {10, 10, 10}, 5), new int[] {2, 2, 1}),
                "three equal shares of five pieces are " + Arrays.toString(StashPieces.share(new int[] {10, 10, 10}, 5)));
        ServerLevel level = context.getLevel();
        var strains = DataRegistries.of(level).lookupOrThrow(Strain.REGISTRY_KEY);
        // With no jar_color of their own, the built-in strains' pistils take their strain colour.
        int purple = strains.getOrThrow(ModStrains.INDICA).value().color();
        int lemon = strains.getOrThrow(ModStrains.SATIVA).value().color();
        // A strain's high-band buds and its plain ones are one share.
        ItemStack high = new ItemStack(ModItems.INDICA_BUDS, 10);
        ModComponents.POTENCY_BAND.set(high, PotencyBand.HIGH);
        StashContents.Mutable mix = StashContents.EMPTY.mutable();
        mix.insert(new ItemStack(ModItems.INDICA_BUDS, 20), Integer.MAX_VALUE);
        mix.insert(new ItemStack(ModItems.SATIVA_BUDS, 20), Integer.MAX_VALUE);
        mix.insert(high, Integer.MAX_VALUE);
        StashPieces.Colours colours = mix.toImmutable().pieceColours(64, DataRegistries.of(level));
        context.assertTrue(Arrays.equals(colours.pistils(), new int[] {purple, purple, purple, lemon, lemon}),
                "30 Purple Kush and 20 Lemon Haze show pistils " + hex(colours.pistils()));
        int green = StashPieces.BUD_GREEN;
        context.assertTrue(Arrays.equals(colours.bodies(), new int[] {green, green, green, green, green}),
                "the bud pieces' bodies are " + hex(colours.bodies()) + ", not all bud green");
        StashPieces.Colours schwag = stash(ModItems.SCHWAG, 1).pieceColours(64, DataRegistries.of(level));
        context.assertTrue(Arrays.equals(schwag.bodies(), new int[] {StashPieces.SCHWAG_COLOUR})
                        && Arrays.equals(schwag.pistils(), new int[] {StashPieces.SCHWAG_COLOUR}),
                "one schwag shows a body " + hex(schwag.bodies()) + " and pistils " + hex(schwag.pistils()));
        context.assertTrue(StashContents.EMPTY.pieceColours(64, DataRegistries.of(level)).count() == 0, "an empty jar shows pieces");
        context.succeed();
    }

    /** A strain file without {@code jar_color} still loads, its pistils its own colour; one with it keeps it. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aStrainsJarColourIsOptional(GameTestHelper context) {
        String plain = "{\"translation_key\":\"x\",\"color\":1,\"buds\":\"minecraft:wheat\"}";
        Strain without = Strain.CODEC.parse(JsonOps.INSTANCE, new JsonParser().parse(plain)).getOrThrow(false, error -> { });
        context.assertTrue(!without.traits().jarColour().isPresent() && Strains.jarColour(without) == 1,
                "a strain file without jar_color (color 1) reads " + Strains.jarColour(without));
        Strain with = Strain.CODEC.parse(JsonOps.INSTANCE,
                new JsonParser().parse(plain.replace("}", ",\"jar_color\":4660}"))).getOrThrow(false, error -> { });
        context.assertTrue(Strains.jarColour(with) == 4660, "jar_color 4660 reads " + Strains.jarColour(with));
        context.succeed();
    }

    /** Clicks: a storable stack goes in as far as it fits, an empty hand takes the last stack out, anything else is its own use. */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aPlacedJarTakesClicksNotMenus(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        ServerPlayer player = Players.survival(context);
        BlockPos floor = new BlockPos(3, 1, 3);
        context.setBlock(floor, Blocks.STONE);
        Players.click(context, player, floor, new ItemStack(ModBlocks.STASH_JAR));
        BlockPos jarPos = floor.above();
        context.assertTrue(level.getBlockState(context.absolutePos(jarPos)).getBlock() instanceof StashJarBlock,
                "a Stash Jar did not stand on the floor");
        StashJarBlockEntity jar = (StashJarBlockEntity) level.getBlockEntity(context.absolutePos(jarPos));

        jar.setContents(stash(ModItems.SATIVA_BUDS, 124));
        Players.click(context, player, jarPos, new ItemStack(ModItems.SATIVA_BUDS, 10));
        context.assertTrue(jar.contents().count() == 128 && player.getMainHandItem().getCount() == 6,
                "ten buds clicked into a jar with room for four left " + jar.contents().count() + " inside and "
                        + player.getMainHandItem().getCount() + " in hand");
        jar.setContents(stash(ModItems.SATIVA_BUDS, 60));
        Players.click(context, player, jarPos, new ItemStack(ModItems.INDICA_BUDS, 10));
        Players.click(context, player, jarPos, new ItemStack(ModItems.SCHWAG, 10));
        context.assertTrue(jar.contents().count() == 70 && player.getMainHandItem().getCount() == 10,
                "a third kind clicked into a two-slot jar left " + jar.contents().count() + " inside and "
                        + player.getMainHandItem().getCount() + " in hand");
        jar.setContents(stash(ModItems.SATIVA_BUDS, 124, ModItems.INDICA_BUDS, 4));

        Players.click(context, player, jarPos, new ItemStack(Items.STICK));
        context.assertTrue(jar.contents().count() == 128 && player.getMainHandItem().getItem() == Items.STICK,
                "a click holding a stick took something out of the jar");
        Players.click(context, player, jarPos, new ItemStack(Items.DIRT));
        context.assertTrue(level.getBlockState(context.absolutePos(jarPos.above())).is(Blocks.DIRT),
                "a click holding dirt on a jar did not place the dirt");

        Players.click(context, player, jarPos, ItemStack.EMPTY);
        context.assertTrue(player.getMainHandItem().getItem() == ModItems.INDICA_BUDS && player.getMainHandItem().getCount() == 4,
                "an empty hand took " + player.getMainHandItem() + " out, not the four buds put in last");

        // In the inventory: a stack clicked onto the jar goes in, a right-click with nothing carried takes it back out.
        ItemStack held = new ItemStack(ModBlocks.GILDED_STASH_JAR);
        Slot slot = new Slot(player.inventory, 9, 0, 0);
        slot.set(held);
        ItemStack[] carried = {new ItemStack(ModItems.SCHWAG, 7)};
        Consumer<ItemStack> cursor = stack -> carried[0] = stack;
        ((StashJarItem) held.getItem()).overrideOtherStackedOnMe(held, carried[0], slot, ClickAction.PRIMARY, player, cursor);
        context.assertTrue(StashJarItem.contentsOf(held).count() == 7 && carried[0].isEmpty(),
                "seven schwag clicked onto a jar in the inventory left " + StashJarItem.contentsOf(held).count() + " inside");
        ((StashJarItem) held.getItem()).overrideOtherStackedOnMe(held, ItemStack.EMPTY, slot, ClickAction.SECONDARY, player, cursor);
        context.assertTrue(carried[0].getItem() == ModItems.SCHWAG && carried[0].getCount() == 7 && StashJarItem.contentsOf(held).isEmpty(),
                "a right-click on a jar in the inventory took " + carried[0] + " out");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        context.succeed();
    }

    /**
     * A jar is placed only on a top face that holds a lantern or a rail (a hopper's rim does, a bottom
     * slab and air do not), and then needs nothing: taking the block below leaves it standing, stash and all.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarStandsWhereItWasPut(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        ServerPlayer player = Players.survival(context);
        player.setShiftKeyDown(true);
        Map<String, BlockState> floors = ImmutableMap.of(
                "stone", Blocks.STONE.defaultBlockState(),
                "a hopper", Blocks.HOPPER.defaultBlockState(),
                "a fence", Blocks.OAK_FENCE.defaultBlockState(),
                "a bottom slab", Blocks.STONE_SLAB.defaultBlockState(),
                "farmland", Blocks.FARMLAND.defaultBlockState());
        Map<String, Boolean> expected = ImmutableMap.of("stone", true, "a hopper", true, "a fence", true,
                "a bottom slab", false, "farmland", false);
        int x = 0;
        for (Map.Entry<String, BlockState> floor : floors.entrySet()) {
            BlockPos below = new BlockPos(x, 1, 1);
            x += 1;
            context.setBlock(below, floor.getValue());
            Players.click(context, player, below, new ItemStack(ModBlocks.STASH_JAR));
            boolean placed = level.getBlockState(context.absolutePos(below.above())).getBlock() instanceof StashJarBlock;
            context.assertTrue(placed == expected.get(floor.getKey()),
                    placed ? "a Stash Jar was placed on " + floor.getKey() : "a Stash Jar could not be placed on " + floor.getKey());
        }
        // Once placed, it needs nothing: the floor going leaves it where it stood, stash and all.
        StashContents stash = stash(ModItems.INDICA_BUDS, 12);
        BlockPos standing = place(context, new BlockPos(1, 2, 5), ModBlocks.GILDED_STASH_JAR, stash);
        context.setBlock(standing.below(), Blocks.AIR);
        context.runAfterDelay(5, () -> {
            context.assertTrue(level.getBlockState(context.absolutePos(standing)).is(ModBlocks.GILDED_STASH_JAR),
                    "a jar left without its floor did not stay");
            context.assertTrue(((StashJarBlockEntity) level.getBlockEntity(context.absolutePos(standing))).contents().equals(stash),
                    "a jar left without its floor lost its stash");
            context.assertTrue(drops(context, standing).isEmpty(), "a jar left without its floor dropped something");
            context.succeed();
        });
    }

    /**
     * What a jar carries and to whom: to a client only the
     * pieces' colours and the count, never the stash; a scroll choice never rides on the stack; and a stack
     * taken out that finds no room goes back whole, whatever the tag says.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarTravelsLight(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        ServerPlayer player = Players.survival(context);
        BlockPos pos = place(context, new BlockPos(3, 2, 3), ModBlocks.STASH_JAR, stash(ModItems.INDICA_BUDS, 30));
        StashJarBlockEntity jar = (StashJarBlockEntity) level.getBlockEntity(context.absolutePos(pos));
        var update = jar.getUpdateTag();
        context.assertTrue(!update.contains("contents") && (update.contains("count") ? update.getInt("count") : -1) == 30
                        && (update.contains("piece_bodies") ? update.getIntArray("piece_bodies").length : -1) == jar.pieceColours().count(),
                "a jar's update for the client is " + update + ", not its pieces and count alone");

        // A scroll choice never rides on a stack here: the value lives in the tag, which keeps no choice,
        // so a carried jar is the same with or without one, and placed it gives the newest stack first.
        ItemStack chosen = new ItemStack(ModBlocks.STASH_JAR);
        ModComponents.STASH_CONTENTS.set(chosen, stash(ModItems.INDICA_BUDS, 5, ModItems.SATIVA_BUDS, 3));
        var before = chosen.getTag().copy();
        StashJarItem.toggleSelected(chosen, 1);
        context.assertTrue(StashJarItem.contentsOf(chosen).selected() == StashContents.NONE && chosen.getTag().equals(before),
                "a scroll choice was kept on the stack: " + chosen.getTag());
        BlockPos floor = new BlockPos(6, 1, 6);
        context.setBlock(floor, Blocks.STONE);
        Players.click(context, player, floor, chosen);
        StashJarBlockEntity placed = (StashJarBlockEntity) level.getBlockEntity(context.absolutePos(floor.above()));
        ItemStack out = placed.removeLast();
        context.assertTrue(out.getItem() == ModItems.SATIVA_BUDS, "a jar set down gave " + out + ", not the newest stack");

        // Taken out onto a slot that refuses it, the stack goes back in, even if the tag no longer takes it.
        ItemStack held = new ItemStack(ModBlocks.STASH_JAR);
        ModComponents.STASH_CONTENTS.set(held, stash(ModItems.INDICA_BUDS, 9));
        Slot refusing = new Slot(player.inventory, 10, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        };
        refusing.set(ItemStack.EMPTY);
        ((StashJarItem) held.getItem()).overrideStackedOnOther(held, refusing, ClickAction.SECONDARY, player);
        context.assertTrue(StashJarItem.contentsOf(held).count() == 9 && refusing.getItem().isEmpty(),
                "a stack taken out onto a refusing slot left " + StashJarItem.contentsOf(held).count() + " in the jar");
        StashContents.Mutable back = StashContents.EMPTY.mutable();
        back.putBack(new ItemStack(Items.STICK, 3));
        context.assertTrue(back.count() == 3, "a stack put back was filtered by the tag");

        // From a stack's tag, as a creative client can write it (this version sends a stash in the tag):
        // an entry of no buds, or fewer, is left out as a save leaves it out; one of two comes through.
        for (int count : new int[]{0, -3, 2}) {
            net.minecraft.nbt.CompoundTag entry = new net.minecraft.nbt.CompoundTag();
            entry.put("item", new ItemStack(ModItems.INDICA_BUDS).save(new net.minecraft.nbt.CompoundTag()));
            entry.putInt("count", count);
            entry.putInt("tier_sum", count);
            entry.putInt("band_sum", 0);
            entry.putInt("resin_sum", 0);
            net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
            list.add(entry);
            ItemStack sent = new ItemStack(ModBlocks.STASH_JAR);
            sent.getOrCreateTag().put(ModComponents.STASH_CONTENTS.key(), list);
            StashContents read = ModComponents.STASH_CONTENTS.get(sent);
            context.assertTrue(read != null && read.count() == Math.max(count, 0) && read.size() == (count < 1 ? 0 : 1),
                    "an entry of " + count + " buds from a stack's tag read " + read);
        }
        context.succeed();
    }

    /**
     * A jar on the cursor, clicked in the player's own menu as a client's packet clicks it: onto a slot of buds it
     * takes them in and stays on the cursor; a right-click onto an empty slot sets the last kind in back down there;
     * and a left click onto an empty slot sets the jar down whole. Vanilla 1.16.5 asks neither stack of a click, so
     * all of it goes through the mod's own hook in the menu. Every click answers the slot as it stood before it,
     * which is what a client that made the same click expects.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aCarriedJarTakesAndGivesInAMenu(GameTestHelper context) {
        ServerPlayer player = Players.survival(context);
        AbstractContainerMenu menu = player.inventoryMenu;
        // The inventory menu's slots 9 to 35 are the player's own 9 to 35.
        player.inventory.setItem(9, new ItemStack(ModItems.INDICA_BUDS, 40));
        player.inventory.setItem(10, new ItemStack(ModItems.SCHWAG, 7));
        player.inventory.setItem(11, new ItemStack(Items.STICK, 3));
        player.inventory.setCarried(new ItemStack(ModBlocks.GILDED_STASH_JAR));

        ItemStack answer = menu.clicked(9, 0, ClickType.PICKUP, player);
        expectCarried(context, player, stash(ModItems.INDICA_BUDS, 40), "a jar clicked onto 40 buds");
        context.assertTrue(player.inventory.getItem(9).isEmpty(), "a jar clicked onto 40 buds left " + player.inventory.getItem(9));
        context.assertTrue(ItemStack.matches(answer, new ItemStack(ModItems.INDICA_BUDS, 40)),
                "a click on a slot of 40 buds answered " + answer);
        menu.clicked(10, 0, ClickType.PICKUP, player);
        StashContents both = stash(ModItems.INDICA_BUDS, 40, ModItems.SCHWAG, 7);
        expectCarried(context, player, both, "a jar clicked onto 7 schwag as well");
        menu.clicked(11, 0, ClickType.PICKUP, player);
        expectCarried(context, player, both, "a jar clicked onto a stick");
        context.assertTrue(player.inventory.getItem(11).getItem() == Items.STICK && player.inventory.getItem(11).getCount() == 3,
                "a jar clicked onto three sticks left " + player.inventory.getItem(11));

        menu.clicked(12, 1, ClickType.PICKUP, player);
        expectCarried(context, player, stash(ModItems.INDICA_BUDS, 40), "a jar right-clicked onto an empty slot");
        context.assertTrue(ItemStack.matches(player.inventory.getItem(12), new ItemStack(ModItems.SCHWAG, 7)),
                "a jar right-clicked onto an empty slot put down " + player.inventory.getItem(12) + ", not the 7 schwag put in last");

        menu.clicked(13, 0, ClickType.PICKUP, player);
        context.assertTrue(player.inventory.getCarried().isEmpty()
                        && player.inventory.getItem(13).getItem() == ModBlocks.GILDED_STASH_JAR.asItem()
                        && StashJarItem.contentsOf(player.inventory.getItem(13)).equals(stash(ModItems.INDICA_BUDS, 40)),
                "a jar clicked onto an empty slot was not set down whole: " + player.inventory.getItem(13));
        context.succeed();
    }

    /**
     * A jar in a slot, clicked in the player's own menu: buds on the cursor go in as far as they fit and the rest
     * stay on it, anything else is refused and stays on it whole, an empty hand's right click takes the last kind in
     * back out, and its left click picks the jar up as it does any item.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarInASlotTakesAndGivesInAMenu(GameTestHelper context) {
        ServerPlayer player = Players.survival(context);
        AbstractContainerMenu menu = player.inventoryMenu;
        ItemStack jar = new ItemStack(ModBlocks.STASH_JAR);
        StashJarItem.setContents(jar, stash(ModItems.SATIVA_BUDS, 100));
        player.inventory.setItem(9, jar);

        player.inventory.setCarried(new ItemStack(ModItems.SATIVA_BUDS, 40));
        menu.clicked(9, 0, ClickType.PICKUP, player);
        context.assertTrue(StashJarItem.contentsOf(player.inventory.getItem(9)).count() == 128
                        && ItemStack.matches(player.inventory.getCarried(), new ItemStack(ModItems.SATIVA_BUDS, 12)),
                "40 buds clicked onto a jar with room for 28 left " + StashJarItem.contentsOf(player.inventory.getItem(9)).count()
                        + " inside and " + player.inventory.getCarried() + " on the cursor");

        StashJarItem.setContents(player.inventory.getItem(9), stash(ModItems.SATIVA_BUDS, 30, ModItems.INDICA_BUDS, 5));
        player.inventory.setCarried(ItemStack.EMPTY);
        menu.clicked(9, 1, ClickType.PICKUP, player);
        context.assertTrue(ItemStack.matches(player.inventory.getCarried(), new ItemStack(ModItems.INDICA_BUDS, 5))
                        && StashJarItem.contentsOf(player.inventory.getItem(9)).equals(stash(ModItems.SATIVA_BUDS, 30)),
                "an empty hand's right click took " + player.inventory.getCarried() + " and left "
                        + StashJarItem.contentsOf(player.inventory.getItem(9)));

        player.inventory.setCarried(ItemStack.EMPTY);
        menu.clicked(9, 0, ClickType.PICKUP, player);
        context.assertTrue(player.inventory.getItem(9).isEmpty(), "an empty hand's left click left the jar in its slot");
        expectCarried(context, player, stash(ModItems.SATIVA_BUDS, 30), "a jar picked up by an empty hand");

        player.inventory.setItem(9, player.inventory.getCarried());
        player.inventory.setCarried(new ItemStack(Items.STICK));
        menu.clicked(9, 0, ClickType.PICKUP, player);
        context.assertTrue(StashJarItem.contentsOf(player.inventory.getItem(9)).equals(stash(ModItems.SATIVA_BUDS, 30))
                        && player.inventory.getCarried().getItem() == Items.STICK && player.inventory.getCarried().getCount() == 1,
                "a stick clicked onto a jar left " + player.inventory.getItem(9) + " in the slot and "
                        + player.inventory.getCarried() + " on the cursor");
        context.succeed();
    }

    /**
     * The jar answers a plain click and nothing else. While a drag is under way a click only ends the drag, as vanilla
     * has it; a drag of buds goes past the jar in its way; a number key swaps the jar as it is; and on a slot that
     * gives but never takes back (a furnace's output) the jar takes the whole stack or none of it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void onlyAPlainClickOpensAJarInAMenu(GameTestHelper context) {
        ServerPlayer player = Players.survival(context);
        AbstractContainerMenu menu = player.inventoryMenu;
        StashContents ten = stash(ModItems.SATIVA_BUDS, 10);
        ItemStack jar = new ItemStack(ModBlocks.STASH_JAR);
        StashJarItem.setContents(jar, ten);

        player.inventory.setItem(9, jar.copy());
        player.inventory.setCarried(new ItemStack(ModItems.SATIVA_BUDS, 8));
        menu.clicked(-999, quickcraft(0, 0), ClickType.QUICK_CRAFT, player);
        menu.clicked(9, 0, ClickType.PICKUP, player);
        context.assertTrue(StashJarItem.contentsOf(player.inventory.getItem(9)).equals(ten)
                        && player.inventory.getCarried().getCount() == 8,
                "a click in the middle of a drag put buds in the jar: " + player.inventory.getItem(9).getTag());

        menu.clicked(-999, quickcraft(0, 0), ClickType.QUICK_CRAFT, player);
        for (int slot = 9; slot <= 11; slot++) {
            menu.clicked(slot, quickcraft(1, 0), ClickType.QUICK_CRAFT, player);
        }
        menu.clicked(-999, quickcraft(2, 0), ClickType.QUICK_CRAFT, player);
        context.assertTrue(StashJarItem.contentsOf(player.inventory.getItem(9)).equals(ten)
                        && player.inventory.getItem(10).getCount() == 4 && player.inventory.getItem(11).getCount() == 4
                        && player.inventory.getCarried().isEmpty(),
                "8 buds dragged over a jar and two empty slots left " + player.inventory.getItem(9).getTag() + ", "
                        + player.inventory.getItem(10) + ", " + player.inventory.getItem(11) + " and "
                        + player.inventory.getCarried() + " on the cursor");

        player.inventory.setItem(0, new ItemStack(ModItems.SATIVA_BUDS, 5));
        menu.clicked(9, 0, ClickType.SWAP, player);
        context.assertTrue(StashJarItem.contentsOf(player.inventory.getItem(0)).equals(ten)
                        && ItemStack.matches(player.inventory.getItem(9), new ItemStack(ModItems.SATIVA_BUDS, 5)),
                "a number key over a jar left " + player.inventory.getItem(0) + " in the hotbar and " + player.inventory.getItem(9));

        // What the server answers to a click on a jar is the jar before it, which is what the client that made it sends.
        ItemStack before = player.inventory.getItem(0).copy();
        player.inventory.setCarried(new ItemStack(ModItems.SATIVA_BUDS, 3));
        ItemStack answer = menu.clicked(36, 0, ClickType.PICKUP, player);
        context.assertTrue(ItemStack.matches(answer, before) && StashJarItem.contentsOf(player.inventory.getItem(0)).count() == 13,
                "a click on a jar of 10 buds answered " + answer.getTag() + " and left " + player.inventory.getItem(0).getTag());

        SimpleContainer output = new SimpleContainer(1);
        Slot givesOnly = new Slot(output, 0, 0, 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        };
        output.setItem(0, new ItemStack(ModItems.SATIVA_BUDS, 30));
        ItemStack held = new ItemStack(ModBlocks.STASH_JAR);
        StashJarItem.setContents(held, stash(ModItems.SATIVA_BUDS, 100));
        ((StashJarItem) held.getItem()).overrideStackedOnOther(held, givesOnly, ClickAction.PRIMARY, player);
        context.assertTrue(output.getItem(0).getCount() == 30 && StashJarItem.contentsOf(held).count() == 100,
                "a jar with room for 28 took part of an output's 30 buds: " + output.getItem(0));
        StashJarItem.setContents(held, stash(ModItems.SATIVA_BUDS, 90));
        ((StashJarItem) held.getItem()).overrideStackedOnOther(held, givesOnly, ClickAction.PRIMARY, player);
        context.assertTrue(output.getItem(0).isEmpty() && StashJarItem.contentsOf(held).count() == 120,
                "a jar with room for an output's 30 buds left " + output.getItem(0));
        context.succeed();
    }

    /** A drag's packet: its stage (0 starts it, 1 adds a slot, 2 ends it) and its kind (0 shares the stack out). */
    private static int quickcraft(int stage, int kind) {
        return stage & 3 | (kind & 3) << 2;
    }

    private static void expectCarried(GameTestHelper context, ServerPlayer player, StashContents stash, String how) {
        ItemStack carried = player.inventory.getCarried();
        context.assertTrue(carried.getItem() instanceof StashJarItem && carried.getCount() == 1
                        && StashJarItem.contentsOf(carried).equals(stash),
                how + " left " + carried + " on the cursor holding " + StashJarItem.contentsOf(carried) + ", not " + stash);
    }

    /**
     * A jar goes into no shulker box: not from the cursor, not by a shift-click, not by hopper. A stash inside a
     * stash would carry thousands of buds in one slot. Vanilla 1.16.5 refuses only its own box and asks no item, so
     * the refusal is the mod's, on the slot and on the box's faces. Buds, the control, go in by all three.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aShulkerBoxTakesNoJar(GameTestHelper context) {
        ServerLevel level = context.getLevel();
        BlockPos boxPos = new BlockPos(3, 1, 3);
        context.setBlock(boxPos, Blocks.SHULKER_BOX);
        ServerPlayer player = Players.survival(context);
        Line.setPos(player, Vec3.atCenterOf(context.absolutePos(boxPos)).add(0.0, 0.0, -1.5));
        Players.click(context, player, boxPos, ItemStack.EMPTY);
        AbstractContainerMenu menu = player.containerMenu;
        context.assertTrue(menu instanceof ShulkerBoxMenu, "test setup: clicking the shulker box opened " + menu);

        // The box's 27 slots come first, then the player's 27 and their hotbar's 9.
        ItemStack jar = new ItemStack(ModBlocks.NETHERITE_STASH_JAR);
        StashJarItem.setContents(jar, stash(ModItems.INDICA_BUDS, 40));
        player.inventory.setCarried(jar.copy());
        menu.clicked(0, 0, ClickType.PICKUP, player);
        context.assertTrue(menu.getSlot(0).getItem().isEmpty(), "a Stash Jar was put into a shulker box by hand");
        expectCarried(context, player, stash(ModItems.INDICA_BUDS, 40), "a jar clicked onto a shulker box's slot");
        player.inventory.setCarried(new ItemStack(ModItems.INDICA_BUDS, 2));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        context.assertTrue(menu.getSlot(0).getItem().getCount() == 2, "buds could not be put into a shulker box by hand");

        player.inventory.setItem(9, jar.copy());
        player.inventory.setItem(10, new ItemStack(ModItems.SATIVA_BUDS, 3));
        menu.clicked(27, 0, ClickType.QUICK_MOVE, player);
        menu.clicked(28, 0, ClickType.QUICK_MOVE, player);
        ShulkerBoxBlockEntity box = (ShulkerBoxBlockEntity) level.getBlockEntity(context.absolutePos(boxPos));
        context.assertTrue(box.countItem(jar.getItem()) == 0, "a Stash Jar was shift-clicked into a shulker box");
        context.assertTrue(box.countItem(ModItems.SATIVA_BUDS) == 3, "buds could not be shift-clicked into a shulker box");
        player.closeContainer();

        for (Direction side : Direction.values()) {
            context.assertTrue(!box.canPlaceItemThroughFace(5, jar, side) && box.canPlaceItemThroughFace(5, new ItemStack(ModItems.SCHWAG), side),
                    "a shulker box's " + side + " face takes a Stash Jar, or no longer takes schwag");
        }
        context.setBlock(boxPos.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(context.absolutePos(boxPos.above()));
        hopper.setItem(0, jar.copy());
        hopper.setItem(1, new ItemStack(ModItems.SCHWAG, 2));
        context.runAfterDelay(40, () -> {
            context.assertTrue(hopper.getItem(0).getItem() == jar.getItem() && box.countItem(jar.getItem()) == 0,
                    "a hopper put a Stash Jar into a shulker box");
            context.assertTrue(box.countItem(ModItems.SCHWAG) == 2, "a hopper put " + box.countItem(ModItems.SCHWAG)
                    + " of 2 schwag into a shulker box");
            context.succeed();
        });
    }

    /**
     * A dropped jar destroyed as an item spills its buds, as a broken shulker box's do on the newer lines: 1.16.5
     * tells no item that its entity is gone, so the mod listens for it. Lava takes a Stash Jar and leaves its stash
     * lying there, whole; a jar only hurt, or picked up, spills nothing; and lava leaves a Netherite jar alone.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aDestroyedJarSpillsItsBuds(GameTestHelper context) {
        StashContents stash = stash(ModItems.INDICA_BUDS, 70, ModItems.SCHWAG, 9);
        BlockPos at = new BlockPos(3, 2, 3);
        ItemEntity burning = dropped(context, at, ModBlocks.DIAMOND_STASH_JAR, stash);
        burning.hurt(DamageSource.LAVA, 1.0F);
        context.assertTrue(burning.isAlive() && drops(context, at).size() == 1, "a jar only hurt spilled " + drops(context, at));
        burning.hurt(DamageSource.LAVA, 10.0F);
        context.assertTrue(!burning.isAlive(), "test setup: lava did not destroy the jar");
        List<ItemStack> spilled = drops(context, at);
        int kush = spilled.stream().filter(stack -> stack.getItem() == ModItems.INDICA_BUDS).mapToInt(ItemStack::getCount).sum();
        int schwag = spilled.stream().filter(stack -> stack.getItem() == ModItems.SCHWAG).mapToInt(ItemStack::getCount).sum();
        context.assertTrue(kush == 70 && schwag == 9 && spilled.stream().allMatch(stack -> StashContents.storable(stack)
                        && stack.getCount() <= stack.getMaxStackSize()),
                "a jar of 70 buds and 9 schwag burnt into " + spilled);

        BlockPos proofAt = new BlockPos(6, 2, 6);
        ItemEntity proof = dropped(context, proofAt, ModBlocks.NETHERITE_STASH_JAR, stash);
        proof.hurt(DamageSource.LAVA, 100.0F);
        context.assertTrue(proof.isAlive() && drops(context, proofAt).size() == 1, "lava destroyed a Netherite Stash Jar");
        Line.discard(proof);
        context.assertTrue(drops(context, proofAt).isEmpty(), "a jar taken out of the world, not destroyed, spilled "
                + drops(context, proofAt));
        context.succeed();
    }

    private static ItemEntity dropped(GameTestHelper context, BlockPos pos, Block jar, StashContents stash) {
        ItemEntity entity = context.spawnItem(jar.asItem(), pos);
        StashJarItem.setContents(entity.getItem(), stash);
        return entity;
    }

    /**
     * What a jar holds is told in words, as this version's shulker box tells its contents: a line for each kind in
     * it, the last in first, with how many, then how full it is; an empty one says what it takes, and one with every
     * slot begun and room left says that only what is inside still fits.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarsTooltipTellsItsStash(GameTestHelper context) {
        ItemStack jar = new ItemStack(ModBlocks.STASH_JAR);
        Line.equal(context, tooltipKeys(context, jar), ImmutableList.of("item.hempdustry.stash_jar.empty.description",
                "item.hempdustry.stash_jar.fullness[0, 128]"), "an empty jar's tooltip");
        StashJarItem.setContents(jar, stash(ModItems.SCHWAG, 20));
        Line.equal(context, tooltipKeys(context, jar), ImmutableList.of(StashJarItem.entryLine(
                        StashJarItem.contentsOf(jar).entries().get(0)).getString(), "item.hempdustry.stash_jar.fullness[20, 128]"),
                "a jar of 20 schwag's tooltip");
        StashJarItem.setContents(jar, stash(ModItems.INDICA_BUDS, 5, ModItems.SCHWAG, 20));
        List<StashContents.Entry> entries = StashJarItem.contentsOf(jar).entries();
        Line.equal(context, tooltipKeys(context, jar), ImmutableList.of(StashJarItem.entryLine(entries.get(0)).getString(),
                        StashJarItem.entryLine(entries.get(1)).getString(), "item.hempdustry.stash_jar.no_free_slot[]",
                        "item.hempdustry.stash_jar.fullness[25, 128]"),
                "a two-slot jar of two kinds' tooltip");
        context.assertTrue(entries.get(0).icon().getItem() == ModItems.SCHWAG, "the first line is not the last kind in");
        context.succeed();
    }

    /** The lines under {@code jar}'s name: a line of the jar's own as its key and arguments, an entry's as it reads. */
    private static List<String> tooltipKeys(GameTestHelper context, ItemStack jar) {
        return Line.tooltip(context, jar).stream().skip(1).map(line -> {
            if (line instanceof TranslatableComponent own && (own.getKey().endsWith(".fullness") || own.getKey().endsWith(".no_free_slot"))) {
                return own.getKey() + Arrays.toString(own.getArgs());
            }
            return line instanceof TranslatableComponent own && own.getKey().endsWith(".empty.description") ? own.getKey() : line.getString();
        }).collect(Collectors.toList());
    }

    /**
     * A jar stacks to one, but a storage mod's stack upgrade can hold several in one slot: such a stack
     * takes no click, either way round, so no stash is ever written onto two jars at once.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aStackOfJarsTakesNoClicks(GameTestHelper context) {
        ServerPlayer player = Players.survival(context);
        ItemStack jars = new ItemStack(ModBlocks.STASH_JAR, 2);
        Slot slot = stackingPastSize();
        slot.set(jars);
        ItemStack[] carried = {new ItemStack(ModItems.INDICA_BUDS, 64)};
        Consumer<ItemStack> cursor = stack -> carried[0] = stack;
        boolean took = ((StashJarItem) jars.getItem()).overrideOtherStackedOnMe(jars, carried[0], slot, ClickAction.PRIMARY, player, cursor);
        context.assertTrue(!took && StashJarItem.contentsOf(jars).isEmpty() && jars.getCount() == 2
                        && carried[0].getCount() == 64,
                "64 buds clicked onto a stack of two jars left " + StashJarItem.contentsOf(jars).count()
                        + " in each and " + carried[0].getCount() + " carried");

        ModComponents.STASH_CONTENTS.set(jars, stash(ModItems.INDICA_BUDS, 30));
        took = ((StashJarItem) jars.getItem()).overrideOtherStackedOnMe(jars, ItemStack.EMPTY, slot, ClickAction.SECONDARY, player, cursor);
        context.assertTrue(!took && StashJarItem.contentsOf(jars).count() == 30 && carried[0].getCount() == 64,
                "a right-click on a stack of two jars took " + (30 - StashJarItem.contentsOf(jars).count()) + " out");

        // The stack carried onto a slot of buds, and onto an empty slot.
        Slot buds = stackingPastSize();
        buds.set(new ItemStack(ModItems.SATIVA_BUDS, 10));
        took = ((StashJarItem) jars.getItem()).overrideStackedOnOther(jars, buds, ClickAction.PRIMARY, player);
        context.assertTrue(!took && buds.getItem().getCount() == 10 && StashJarItem.contentsOf(jars).count() == 30,
                "a stack of two jars carried onto ten buds took " + (10 - buds.getItem().getCount()));
        Slot empty = stackingPastSize();
        took = ((StashJarItem) jars.getItem()).overrideStackedOnOther(jars, empty, ClickAction.SECONDARY, player);
        context.assertTrue(!took && empty.getItem().isEmpty() && StashJarItem.contentsOf(jars).count() == 30,
                "a stack of two jars right-clicked onto an empty slot put " + empty.getItem() + " there");
        context.succeed();
    }

    /** One slot that holds any item 64 to a stack, its own size or not, as a storage mod's stack upgrade does. */
    private static Slot stackingPastSize() {
        return new Slot(new net.minecraft.world.SimpleContainer(1), 0, 0, 0) {
            @Override
            public int getMaxStackSize(ItemStack stack) {
                return 64;
            }
        };
    }

    /**
     * The jar blends each strain: tier and band are levelled exactly, nothing made or lost,
     * never past the inputs, order-free, no gain from taking out and putting back, best out first, and
     * the tooltip names what comes out; a chemotype never blends, nor a stack carrying anything else.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void aJarBlendsEachStrainHonestly(GameTestHelper context) {
        // The spec's table.
        expectLevelled(context, ImmutableList.of(bud(32, BudTier.DANK, PotencyBand.MID), bud(32, BudTier.TOP_SHELF, PotencyBand.MID)),
                ImmutableList.of(bud(32, BudTier.TOP_SHELF, PotencyBand.MID), bud(32, BudTier.DANK, PotencyBand.MID)));
        expectLevelled(context, ImmutableList.of(bud(10, BudTier.MIDS, PotencyBand.MID), bud(1, BudTier.EPIC, PotencyBand.MID)),
                ImmutableList.of(bud(3, BudTier.DANK, PotencyBand.MID), bud(8, BudTier.MIDS, PotencyBand.MID)));
        expectLevelled(context, ImmutableList.of(bud(32, BudTier.MIDS, PotencyBand.MID), bud(32, BudTier.EPIC, PotencyBand.MID)),
                ImmutableList.of(bud(32, BudTier.TOP_SHELF, PotencyBand.MID), bud(32, BudTier.DANK, PotencyBand.MID)));
        expectLevelled(context, ImmutableList.of(bud(20, BudTier.DANK, PotencyBand.LOW), bud(20, BudTier.DANK, PotencyBand.HIGH)),
                ImmutableList.of(bud(40, BudTier.DANK, PotencyBand.MID)));
        // Both axes at once, the best tier paired with the best band: three stacks at most.
        expectLevelled(context, ImmutableList.of(bud(3, BudTier.EPIC, PotencyBand.EXTRA_HIGH), bud(7, BudTier.MIDS, PotencyBand.LOW)),
                ImmutableList.of(bud(9, BudTier.DANK, PotencyBand.MID), bud(1, BudTier.MIDS, PotencyBand.LOW)));
        expectLevelled(context, ImmutableList.of(bud(1, BudTier.EPIC, PotencyBand.EXTRA_HIGH), bud(1, BudTier.TOP_SHELF, PotencyBand.MID),
                        bud(2, BudTier.MIDS, PotencyBand.MID)),
                ImmutableList.of(bud(1, BudTier.TOP_SHELF, PotencyBand.HIGH), bud(1, BudTier.DANK, PotencyBand.HIGH), bud(2, BudTier.DANK, PotencyBand.MID)));
        // A bud made before tiers and bands reads Dank and Mid.
        expectLevelled(context, ImmutableList.of(new ItemStack(ModItems.INDICA_BUDS, 10), bud(10, BudTier.EPIC, PotencyBand.MID)),
                ImmutableList.of(bud(20, BudTier.TOP_SHELF, PotencyBand.MID)));

        // Order-free, and never past the inputs.
        List<ItemStack> mix = ImmutableList.of(bud(5, BudTier.EPIC, PotencyBand.HIGH), bud(9, BudTier.MIDS, PotencyBand.LOW),
                bud(4, BudTier.TOP_SHELF, PotencyBand.EXTRA_HIGH), bud(13, BudTier.DANK, PotencyBand.MID), new ItemStack(ModItems.INDICA_BUDS, 6));
        StashContents forward = blend(mix);
        List<ItemStack> backward = new ArrayList<>(mix);
        java.util.Collections.reverse(backward);
        List<ItemStack> shuffled = new ArrayList<>(mix);
        java.util.Collections.shuffle(shuffled, new java.util.Random(4242));
        context.assertTrue(forward.equals(blend(backward)) && forward.equals(blend(shuffled)),
                "one strain's buds blend to " + forward + " in one order and " + blend(backward) + " in another");
        for (ItemStack part : forward.parts()) {
            context.assertTrue(BudTier.of(part).rank() <= BudTier.EPIC.rank() && BudTier.of(part).rank() >= BudTier.MIDS.rank()
                            && PotencyBand.of(part).offset() <= PotencyBand.EXTRA_HIGH.offset(),
                    "a blend gave " + part + ", past what went in");
        }
        // Nothing made or lost: the tier steps and band steps out are the ones in (the oven bakes by band).
        context.assertTrue(rankSum(forward.parts()) == rankSum(mix) && offsetSum(forward.parts()) == offsetSum(mix),
                "the blend's steps out " + rankSum(forward.parts()) + "/" + offsetSum(forward.parts())
                        + " are not the steps in " + rankSum(mix) + "/" + offsetSum(mix));

        // Best out first, by hand and by pipe alike, and taking out then putting back changes nothing.
        StashContents.Mutable byHand = forward.mutable();
        ItemStack first = byHand.removeOne();
        context.assertTrue(Stacks.isSameItemSameTags(first, forward.parts().get(0))
                        && first.getCount() == forward.parts().get(0).getCount(),
                "an empty hand took " + first + ", not the best stack " + forward.parts().get(0));
        List<ItemStack> byPipe = forward.mutable().extract(stack -> true, first.getCount());
        context.assertTrue(byPipe.size() == 1 && ItemStack.matches(byPipe.get(0), first),
                "a pipe took " + byPipe + " where a hand took " + first);
        StashContents.Mutable loop = forward.mutable();
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack next = loop.removeOne(); !next.isEmpty(); next = loop.removeOne()) {
            out.add(next);
        }
        for (ItemStack back : out) {
            loop.insert(back, Integer.MAX_VALUE);
        }
        context.assertTrue(loop.toImmutable().equals(forward), "taking a blend out and putting it back made " + loop.toImmutable()
                + " of " + forward);

        // A chemotype never blends: schwag is one entry per chemotype; strains never blend with each other.
        StashContents.Mutable schwag = StashContents.EMPTY.mutable();
        schwag.insert(new ItemStack(ModItems.SCHWAG, 5), 256);
        schwag.insert(Chemotypes.stamp(new ItemStack(ModItems.SCHWAG, 5), Chemotype.CBD_DOMINANT), 256);
        schwag.insert(new ItemStack(ModItems.SATIVA_BUDS, 5), 256);
        schwag.insert(new ItemStack(ModItems.INDICA_BUDS, 5), 256);
        context.assertTrue(schwag.toImmutable().size() == 4, "THC and CBD schwag and two strains made "
                + schwag.toImmutable().size() + " entries, not four");
        // Anything else on a stack keeps it exact.
        ItemStack named = bud(4, BudTier.EPIC, PotencyBand.MID);
        named.setHoverName(new TextComponent("Grandma's"));
        StashContents.Mutable exact = StashContents.EMPTY.mutable();
        exact.insert(named.copy(), Integer.MAX_VALUE);
        exact.insert(bud(4, BudTier.MIDS, PotencyBand.MID), Integer.MAX_VALUE);
        exact.insert(named.copy(), Integer.MAX_VALUE);
        ItemStack namedMids = bud(4, BudTier.MIDS, PotencyBand.MID);
        namedMids.setHoverName(new TextComponent("Grandma's"));
        exact.insert(namedMids.copy(), Integer.MAX_VALUE);
        StashContents kept = exact.toImmutable();
        ItemStack namedOut = kept.entries().get(1).parts().get(0);
        ItemStack namedMidsOut = kept.entries().get(0).parts().get(0);
        context.assertTrue(kept.size() == 3 && namedOut.getCount() == 8 && Stacks.isSameItemSameTags(namedOut, named)
                        && ItemStack.matches(namedMidsOut, namedMids),
                "named Epic and Mids stacks blended into " + kept);

        // The tooltip line names exactly what comes out: Purple Kush ×11: 3 Dank, 8 Mids.
        StashContents.Entry eleven = blend(ImmutableList.of(bud(10, BudTier.MIDS, PotencyBand.MID), bud(1, BudTier.EPIC, PotencyBand.MID))).entries().get(0);
        Component line = StashJarItem.entryLine(eleven);
        Object[] args = ((TranslatableComponent) line).getArgs();
        List<String> parts = ((Component) args[2]).getSiblings().stream()
                .filter(part -> part instanceof TranslatableComponent)
                .map(part -> {
                    Object[] a = ((TranslatableComponent) part).getArgs();
                    return a[0] + " " + ((TranslatableComponent) ((Component) a[1])).getKey();
                }).collect(Collectors.toList());
        context.assertTrue(args[1].equals(11) && parts.equals(ImmutableList.of("3 hempdustry.tier.dank", "8 hempdustry.tier.mids")),
                "the tooltip says ×" + args[1] + " " + parts + " for 3 Dank and 8 Mids");
        // Schwag names no chemotype, only its count.
        StashContents.Entry cbd = schwag.toImmutable().entries().get(2);
        Component schwagLine = StashJarItem.entryLine(cbd);
        context.assertTrue(((TranslatableComponent) schwagLine).getKey()
                        .equals("item.hempdustry.stash_jar.entry_plain"),
                "a CBD schwag entry's tooltip line is " + schwagLine + ", not its name and count alone");
        context.succeed();
    }

    private static ItemStack bud(int count, BudTier tier, PotencyBand band) {
        return Bands.stamp(Tiers.stamp(new ItemStack(ModItems.INDICA_BUDS, count), tier), band);
    }

    private static StashContents blend(List<ItemStack> stacks) {
        StashContents.Mutable stash = StashContents.EMPTY.mutable();
        for (ItemStack stack : stacks) {
            stash.insert(stack.copy(), Integer.MAX_VALUE);
        }
        return stash.toImmutable();
    }

    private static void expectLevelled(GameTestHelper context, List<ItemStack> in, List<ItemStack> expected) {
        StashContents stash = blend(in);
        List<ItemStack> parts = stash.parts();
        boolean same = stash.size() == 1 && parts.size() == expected.size();
        for (int i = 0; same && i < parts.size(); i++) {
            same = ItemStack.matches(parts.get(i), expected.get(i));
        }
        context.assertTrue(same, describe(in) + " blended to " + describe(parts) + ", not " + describe(expected));
    }

    private static int rankSum(List<ItemStack> stacks) {
        return stacks.stream().mapToInt(stack -> stack.getCount() * BudTier.of(stack).rank()).sum();
    }

    private static int offsetSum(List<ItemStack> stacks) {
        return stacks.stream().mapToInt(stack -> stack.getCount() * PotencyBand.of(stack).offset()).sum();
    }

    private static String describe(List<ItemStack> stacks) {
        return stacks.stream().map(stack -> stack.getCount() + " " + BudTier.of(stack) + "/" + PotencyBand.of(stack)).collect(Collectors.toList()).toString();
    }

    private static StashContents stash(Object... kindsAndCounts) {
        StashContents.Mutable stash = StashContents.EMPTY.mutable();
        for (int i = 0; i < kindsAndCounts.length; i += 2) {
            stash.insert(new ItemStack((Item) kindsAndCounts[i], (Integer) kindsAndCounts[i + 1]), Integer.MAX_VALUE);
        }
        return stash.toImmutable();
    }

    /** A jar standing at {@code pos} on stone, holding {@code stash}; returns {@code pos}. */
    private static BlockPos place(GameTestHelper context, BlockPos pos, Block jar, StashContents stash) {
        context.setBlock(pos.below(), Blocks.STONE);
        context.setBlock(pos, jar.defaultBlockState());
        ((StashJarBlockEntity) context.getLevel().getBlockEntity(context.absolutePos(pos))).setContents(stash);
        return pos;
    }

    private static List<ItemStack> ring(Item material, ItemStack jar) {
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            grid.add(i == 4 ? jar.copy() : new ItemStack(material));
        }
        return grid;
    }

    /** What the game's own crafting gives for that grid, through the recipe manager, or empty. */
    private static ItemStack craft(GameTestHelper context, List<ItemStack> grid) {
        ServerLevel level = context.getLevel();
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .filter(recipe -> recipe instanceof StashJarUpgradeRecipe)
                .map(recipe -> recipe.assemble(input))
                .orElse(ItemStack.EMPTY);
    }

    private static List<ItemStack> drops(GameTestHelper context, BlockPos pos) {
        List<ItemStack> found = new ArrayList<>();
        for (ItemEntity drop : context.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(context.absolutePos(pos)).inflate(0.75), Entity::isAlive)) {
            found.add(drop.getItem());
        }
        return found;
    }

    private static void expectJar(GameTestHelper context, BlockPos pos, Block jar, StashContents stash, String how) {
        List<ItemStack> dropped = drops(context, pos);
        context.assertTrue(dropped.stream().anyMatch(stack -> stack.getItem() == jar.asItem()
                        && StashJarItem.contentsOf(stack).equals(stash)),
                "a jar " + how + " dropped " + dropped + ", not itself with its stash");
        context.assertTrue(dropped.stream().noneMatch(stack -> StashContents.storable(stack)),
                "a jar " + how + " spilled its stash");
    }

    private static String hex(int[] colours) {
        StringBuilder out = new StringBuilder("[");
        for (int colour : colours) {
            out.append(String.format(" #%06X", colour));
        }
        return out.append(" ]").toString();
    }
}
