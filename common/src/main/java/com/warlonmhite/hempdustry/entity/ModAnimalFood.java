package com.warlonmhite.hempdustry.entity;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.item.ModItems;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import com.google.common.collect.ImmutableList;

/**
 * Hemp seed as bird feed: a parrot tames on it and a chicken follows it and breeds on it, as on every
 * seed of vanilla's. (Hemp seed is the classic caged-bird and coarse-fishing feed, chènevis.) The
 * newer lines join {@code #minecraft:parrot_food} and {@code #minecraft:chicken_food}; on 1.16.5 each
 * animal keeps its food in a field of its own, opened by the access widener and transformer, and the
 * seeds join both here. (1.16.5 has no goats: they came with 1.17.)
 *
 * <p>Warped Kush's seeds feed a strider the same way: the newer lines add them to
 * {@code #minecraft:strider_food}, which the strider's tempting items include; here both of its
 * ingredients take them.
 *
 * <p>Run once, after the items are registered and before any world loads: a chicken's tempt goal
 * takes the food it is born with. Forge's convention for it is its common setup, on the main thread.
 */
public final class ModAnimalFood {
    private ModAnimalFood() {
    }

    public static void register() {
        Hempdustry.LOGGER.info("Feeding hemp seeds to the birds for " + Hempdustry.MOD_ID);
        Parrot.TAME_FOOD.addAll(ModItems.hempSeeds());
        Chicken.FOOD_ITEMS = with(Chicken.FOOD_ITEMS, ModItems.hempSeeds());
        Strider.FOOD_ITEMS = with(Strider.FOOD_ITEMS, ImmutableList.of(ModItems.WARPED_KUSH_SEEDS));
        Strider.TEMPT_ITEMS = with(Strider.TEMPT_ITEMS, ImmutableList.of(ModItems.WARPED_KUSH_SEEDS));
    }

    /** {@code food} and {@code extra} as one ingredient. */
    private static Ingredient with(Ingredient food, List<Item> extra) {
        return Ingredient.of(Stream.concat(Arrays.stream(food.getItems()), extra.stream().map(ItemStack::new))
                .filter(stack -> !stack.isEmpty())
                .distinct());
    }
}
