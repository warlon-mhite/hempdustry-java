package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.item.custom.CannabutterItem;
import com.warlonmhite.hempdustry.item.custom.EdibleBlockItem;
import com.warlonmhite.hempdustry.item.custom.EdibleItem;
import com.warlonmhite.hempdustry.item.custom.StampedBlockItem;
import com.warlonmhite.hempdustry.item.custom.StrainPlantItem;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import com.warlonmhite.hempdustry.item.custom.StampedItem;
import com.mojang.authlib.GameProfile;
import com.warlonmhite.hempdustry.block.ItemInteractionResult;
import com.warlonmhite.hempdustry.block.ItemUse;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestAssertException;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * What the newer lines' game tests take from the game and 1.16.5's do not have, written
 * out with the same meaning, so a test reads the same on every line.
 */
final class Line {

    private Line() {
    }

    /** {@code GameTestHelper#assertValueEqual} from 1.20.5 on, in 1.21.1's order: the actual value first. */
    static void equal(GameTestHelper context, Object actual, Object expected, String name) {
        if (!Objects.equals(actual, expected)) {
            throw new GameTestAssertException("Expected " + name + " to be " + expected + ", but was " + actual);
        }
    }

    /**
     * {@code BlockState#useItemOn} from 1.20.5 on: the block's answer to a click with {@code stack}, before
     * the click falls to the block. A block of the mod answers it itself ({@link ItemUse}). A vanilla
     * block answers it in its one {@code use} before 1.20.5, with the stack in the hand -- a cauldron's
     * washes, which 1.20.5 moved to the item half, among them. (1.16.5 has no {@code CONSUME_PARTIAL}.)
     */
    static ItemInteractionResult useItemOn(BlockState state, ItemStack stack, Level level, Player player,
                                           InteractionHand hand, BlockHitResult hit) {
        if (state.getBlock() instanceof ItemUse block) {
            return block.useItemOn(stack, state, level, hit.getBlockPos(), player, hand, hit);
        }
        ItemStack held = player.getItemInHand(hand);
        player.setItemInHand(hand, stack);
        try {
            return switch (state.use(level, player, hand, hit)) {
                case SUCCESS -> ItemInteractionResult.SUCCESS;
                case CONSUME -> ItemInteractionResult.CONSUME;
                case FAIL -> ItemInteractionResult.FAIL;
                case PASS -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            };
        } finally {
            if (player.getItemInHand(hand) == stack) {
                player.setItemInHand(hand, held);
            }
        }
    }

    /** {@code GameTestHelper#makeMockPlayer(GameType)} from 1.20.5 on: a plain player in that game mode. */
    static Player mockPlayer(GameTestHelper context, GameType mode) {
        return new Player(context.getLevel(), context.absolutePos(net.minecraft.core.BlockPos.ZERO), 0.0F,
                new GameProfile(UUID.randomUUID(), "test-mock-player")) {
            @Override
            public boolean isSpectator() {
                return mode == GameType.SPECTATOR;
            }

            @Override
            public boolean isCreative() {
                return mode == GameType.CREATIVE;
            }
        };
    }

    /** {@code GameTestHelper#getEntities(EntityType)} from 1.20.5 on: every one in the test's 8×8×8 room. */
    static <T extends net.minecraft.world.entity.Entity> java.util.List<T> entities(GameTestHelper context,
                                                                                 net.minecraft.world.entity.EntityType<T> type) {
        return context.getEntities(type, new net.minecraft.core.BlockPos(4, 4, 4), 8.0);
    }

    /** {@code AABB#encapsulatingFullBlocks} from 1.20.5 on: the box holding both blocks whole. */
    static net.minecraft.world.phys.AABB box(net.minecraft.core.BlockPos from, net.minecraft.core.BlockPos to) {
        return new net.minecraft.world.phys.AABB(Math.min(from.getX(), to.getX()), Math.min(from.getY(), to.getY()),
                Math.min(from.getZ(), to.getZ()), Math.max(from.getX(), to.getX()) + 1,
                Math.max(from.getY(), to.getY()) + 1, Math.max(from.getZ(), to.getZ()) + 1);
    }

    /**
     * {@code ItemCooldowns#removeCooldown}, which 1.16.5 keeps on the client only, so a dedicated server
     * has no such method. A cooldown of no ticks is how its server ends one: {@code isOnCooldown}
     * answers false at once, the next tick drops the entry, and the client's packet handler reads a
     * zero duration as "removed".
     */
    static void clearCooldown(Player player, net.minecraft.world.item.Item item) {
        player.getCooldowns().addCooldown(item, 0);
    }

    /**
     * {@code GoalSelector#getAvailableGoals} from 1.17 on: every goal in {@code mob}'s {@code goalSelector} or
     * {@code targetSelector}. 1.16.5 keeps the list to itself, so it is read the same way as the selector.
     */
    @SuppressWarnings("unchecked")
    static java.util.List<net.minecraft.world.entity.ai.goal.WrappedGoal> wrappedGoals(net.minecraft.world.entity.Mob mob,
                                                                                       String selector) {
        try {
            java.lang.reflect.Field field = net.minecraft.world.entity.Mob.class.getDeclaredField(selector);
            field.setAccessible(true);
            java.lang.reflect.Field goals = net.minecraft.world.entity.ai.goal.GoalSelector.class.getDeclaredField("availableGoals");
            goals.setAccessible(true);
            return new java.util.ArrayList<>((java.util.Set<net.minecraft.world.entity.ai.goal.WrappedGoal>) goals.get(field.get(mob)));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** {@link #wrappedGoals}, each goal without its priority. */
    static java.util.List<net.minecraft.world.entity.ai.goal.Goal> goals(net.minecraft.world.entity.Mob mob, String selector) {
        return wrappedGoals(mob, selector).stream().map(net.minecraft.world.entity.ai.goal.WrappedGoal::getGoal)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * {@code Entity#discard} from 1.17 on: out of the world at once. A 1.16.5 entity only removed stays in the
     * world, found by every search, until the world next ticks its entities; between two ticks, where the tests
     * run, the world can take it out itself.
     */
    static void discard(net.minecraft.world.entity.Entity entity) {
        entity.remove();
        ((net.minecraft.server.level.ServerLevel) entity.level).despawn(entity);
    }

    /**
     * {@code Entity#setPos(Vec3)} from 1.17 on. A 1.16.5 entity set down elsewhere is found by a search only once
     * its world has ticked it into the chunk it now stands in; the newer lines file it at once, so it is filed here.
     */
    static void setPos(net.minecraft.world.entity.Entity entity, net.minecraft.world.phys.Vec3 pos) {
        entity.setPos(pos.x, pos.y, pos.z);
        if (entity.inChunk) {
            ((net.minecraft.server.level.ServerLevel) entity.level).updateChunkPos(entity);
        }
    }

    /**
     * {@code LootTable#getRandomItems(LootParams, long)} from 1.20 on: one roll with a random of that seed, or with
     * the world's own for a seed of zero. On 1.16.5 the random is part of the context, so the context is made here.
     */
    static java.util.List<ItemStack> roll(net.minecraft.world.level.storage.loot.LootTable table,
                                          net.minecraft.world.level.storage.loot.LootContext.Builder params,
                                          net.minecraft.world.level.storage.loot.parameters.LootContextParamSet set, long seed) {
        return table.getRandomItems((seed == 0L ? params : params.withRandom(new java.util.Random(seed))).create(set));
    }

    /**
     * {@code ItemStack#getTooltipLines} for an item of ours: its name in its rarity's colour, then the lines its
     * class adds. 1.16.5 strips that method, and vanilla's own {@code appendHoverText}, from a dedicated server, and
     * leaves ours; so ours is called as what it is. The call it makes up to vanilla's, which adds no line to an item
     * of ours, finds nothing there, and is the one part left out.
     */
    static java.util.List<net.minecraft.network.chat.Component> tooltip(GameTestHelper context, ItemStack stack) {
        java.util.List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
        lines.add(new net.minecraft.network.chat.TextComponent("").append(stack.getHoverName()).withStyle(stack.getRarity().color));
        Level level = context.getLevel();
        try {
            if (stack.getItem() instanceof StrainPlantItem.Buds buds) {
                buds.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof StrainPlantItem.Seeds seeds) {
                seeds.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof StampedItem stamped) {
                stamped.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof StampedItem.Pattern leaf) {
                leaf.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof StashJarItem jar) {
                jar.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof StampedBlockItem block) {
                block.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof EdibleItem edible) {
                edible.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof EdibleBlockItem cake) {
                cake.appendHoverText(stack, level, lines, null);
            } else if (stack.getItem() instanceof CannabutterItem butter) {
                butter.appendHoverText(stack, level, lines, null);
            } else {
                throw new IllegalArgumentException("no tooltip of ours to ask " + stack);
            }
        } catch (NoSuchMethodError vanillas) {
            if (!String.valueOf(vanillas.getMessage()).contains("appendHoverText")) {
                throw vanillas;
            }
        }
        return lines;
    }

    /**
     * A value a 1.16.5 class shows only its client: the getter is stripped from a dedicated server, the field behind
     * it is on both sides, and is read here.
     */
    @SuppressWarnings("unchecked")
    static <T> T read(Object from, String field) {
        try {
            return (T) field(from.getClass(), field).get(from);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(from.getClass() + " no longer keeps its " + field + " where the tests read it", e);
        }
    }

    /** The same the other way: a setter only the client has, written to the field behind it. */
    static void write(Object into, String field, Object value) {
        try {
            field(into.getClass(), field).set(into, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(into.getClass() + " no longer keeps its " + field + " where the tests write it", e);
        }
    }

    private static java.lang.reflect.Field field(Class<?> owner, String name) throws NoSuchFieldException {
        for (Class<?> type = owner; type != null; type = type.getSuperclass()) {
            for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }
        throw new NoSuchFieldException(owner + " has no field " + name);
    }

    /** {@code JsonObject#keySet}, which the Gson 1.16.5 ships does not have yet. */
    static java.util.Set<String> keys(com.google.gson.JsonObject object) {
        java.util.Set<String> keys = new java.util.LinkedHashSet<>();
        object.entrySet().forEach(entry -> keys.add(entry.getKey()));
        return keys;
    }

    /** {@code JsonObject#deepCopy}, which the Gson 1.16.5 ships keeps to itself. */
    static com.google.gson.JsonObject copy(com.google.gson.JsonObject object) {
        return new com.google.gson.JsonParser().parse(object.toString()).getAsJsonObject();
    }

    /** A random whose every draw is the lowest: a chance always lands, an index is always the first. */
    static java.util.Random lowest() {
        return new java.util.Random(0L) {
            @Override
            protected int next(int bits) {
                return 0;
            }
        };
    }

    /**
     * {@code FoodData#setSaturation}, which 1.16.5 keeps on the client only, so a dedicated server has no
     * such method: the saturation goes in through the food data's own save, the rest of it unchanged.
     */
    static void setSaturation(Player player, float saturation) {
        net.minecraft.nbt.CompoundTag food = new net.minecraft.nbt.CompoundTag();
        player.getFoodData().addAdditionalSaveData(food);
        food.putFloat("foodSaturationLevel", saturation);
        player.getFoodData().readAdditionalSaveData(food);
    }

    /**
     * {@code BlockEntity#load} with a hand-written save, as the newer lines read one. A 1.16.5 block
     * entity takes its position from the save it loads ({@code x}, {@code y}, {@code z}), so a save
     * without them would move it to the world's origin; they are filled in from where it stands.
     */
    static void load(net.minecraft.world.level.block.entity.BlockEntity entity, net.minecraft.nbt.CompoundTag save) {
        net.minecraft.nbt.CompoundTag placed = save.copy();
        placed.putInt("x", entity.getBlockPos().getX());
        placed.putInt("y", entity.getBlockPos().getY());
        placed.putInt("z", entity.getBlockPos().getZ());
        entity.load(entity.getBlockState(), placed);
    }
}
