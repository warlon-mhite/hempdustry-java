package com.warlonmhite.hempdustry.test;

import java.lang.reflect.Field;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.tags.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Runs a test body with one tag's members changed for the length of the call, and puts them back afterwards.
 * A tag is datapack data, bound once when the data loads: the mod reads each of its tags through one named tag,
 * which 1.16.5 points at the members the data gave it, so a test that needs a mob, a block or an item out of a
 * tag the mod ships with it, or in one it does not, points that named tag at other members itself. The body runs
 * inside one call, so no other test ever sees the change.
 */
final class Tagged {
    private Tagged() {
    }

    /** {@code body} with {@code type} out of {@code tag}. */
    static void without(EntityType<?> type, Tag.Named<EntityType<?>> tag, Runnable body) {
        with(tag, members -> members.remove(type), body);
    }

    /** {@code body} with {@code type} in {@code tag}. */
    static void within(EntityType<?> type, Tag.Named<EntityType<?>> tag, Runnable body) {
        with(tag, members -> members.add(type), body);
    }

    /** {@code body} with {@code block} in {@code tag}. */
    static void within(Block block, Tag.Named<Block> tag, Runnable body) {
        with(tag, members -> members.add(block), body);
    }

    /** {@code body} with {@code item} in {@code tag}. */
    static void within(Item item, Tag.Named<Item> tag, Runnable body) {
        with(tag, members -> members.add(item), body);
    }

    private static <T> void with(Tag.Named<T> tag, Consumer<Set<T>> change, Runnable body) {
        Set<T> after = new LinkedHashSet<>(tag.getValues());
        change.accept(after);
        try {
            Field bound = boundTag(tag.getClass());
            Object before = bound.get(tag);
            bound.set(tag, Tag.fromSet(after));
            try {
                body.run();
            } finally {
                bound.set(tag, before);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("could not change the members of " + tag.getName(), e);
        }
    }

    /** Where vanilla's named tag ({@code StaticTagHelper.Wrapper}) keeps the members it was last bound to. */
    private static Field boundTag(Class<?> named) throws NoSuchFieldException {
        for (Class<?> type = named; type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals("tag")) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }
        throw new NoSuchFieldException(named + " keeps no bound tag");
    }
}
