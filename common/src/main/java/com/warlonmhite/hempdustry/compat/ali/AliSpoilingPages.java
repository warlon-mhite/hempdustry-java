package com.warlonmhite.hempdustry.compat.ali;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry;
import com.yanny.aci.api.NumberExpr;
import com.yanny.aci.tooltip.TooltipBuilder;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.api.LootModel;
import com.yanny.ali.api.Prob;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.entries.EntryGroup;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * A ripe plant's page in Advanced Loot Info: its buds and the Schwag some of them spoil into, with the odds per Fortune
 * level, where ALI alone could not read {@code hempdustry:spoiling}. Built on the table model ALI brought in 3.0, so
 * only {@link HempdustryAliPlugin} loads it, and only when that model is there.
 *
 * <p>ALI builds its pages on the server from a model of each table, and draws them with its own text. The spoiling
 * entry becomes both of what it hands out, side by side: its child once as the buds that stay buds, and once as the
 * Schwag. Each is ALI's own reading of the child (its item, its count with Fortune's bonus, its conditions), with one
 * step added after the child's functions, where the game spoils: {@link Spoils}. That step changes the count, and on
 * the Schwag's side the item. Of N buds each spoiling with odds p, the Schwag is Binomial(N, p) and the buds that stay
 * are Binomial(N, 1 − p); a one-item roll takes one bud away at its odds. Each is exact for a table using one rule, as
 * every table of the mod does; an entry with both draws them as if apart. The odds read the
 * Fortune level the way ALI reads vanilla's {@code table_bonus}, so its table per level lines up with the bonus buds'.
 *
 * <p>No string of ours is new: the step's line on an item is the one the recipe viewers' page already says.
 */
final class AliSpoilingPages {

    private AliSpoilingPages() {
    }

    static void register(IServerRegistry registry) {
        registry.registerEntryExpander(SpoilingEntry.class, AliSpoilingPages::expand);
        registry.registerCountModifier(Spoils.class, (utils, step, count, conditions) -> step.count(count));
        registry.registerItemStackModifier(Spoils.class, (utils, step, stack) -> step.item(stack));
        registry.registerFunctionTooltip(Spoils.class, (utils, step) -> step.tooltip());
    }

    private static LootModel expand(IServerUtils utils, SpoilingEntry entry, List<LootItemFunction> functions,
                                    List<LootItemCondition> conditions) {
        List<LootItemCondition> all = Stream.concat(conditions.stream(), entry.ownConditions().stream()).toList();
        Prob guard = Prob.and(entry.ownConditions().stream().map(condition -> utils.getConditionProbability(utils, condition)).toList());
        List<LootModel> sides = new ArrayList<>();
        for (boolean spoiled : new boolean[] {false, true}) {
            Spoils step = new Spoils(entry, spoiled);
            LootModel side = utils.expandEntry(utils, entry.child(), Stream.concat(Stream.of(step), functions.stream()).toList(), all);
            sides.add(step.guard(side));
        }
        // ALI's own "all of" box, taken from its reading of an empty group: the factory draws whatever children it is given.
        LootModel group = utils.expandEntry(utils, EntryGroup.list().build(), List.of(), List.of());
        if (!(group instanceof LootModel.Composite composite)) {
            return sides.get(0);
        }
        return new LootModel.Composite(LootModel.Mode.ALL, guard, sides, composite.factory());
    }

    /**
     * The spoiling roll as one step on what the child gives: the buds left ({@code spoiled} false) or the Schwag
     * ({@code spoiled} true). Only ever handed to ALI's model; the game never runs it.
     */
    record Spoils(SpoilingEntry entry, boolean spoiled) implements LootItemFunction {
        // Never registered and never written: ALI asks a step's type only to name it in a log line.
        private static final LootItemFunctionType TYPE = new LootItemFunctionType(new Serializer<Spoils>() {
            @Override
            public void serialize(JsonObject json, Spoils step, JsonSerializationContext context) {
                throw new UnsupportedOperationException("a viewer's step, never written");
            }

            @Override
            public Spoils deserialize(JsonObject json, JsonDeserializationContext context) {
                throw new UnsupportedOperationException("a viewer's step, never read");
            }
        });

        @Override
        public LootItemFunctionType getType() {
            return TYPE;
        }

        @Override
        public ItemStack apply(ItemStack stack, LootContext context) {
            return stack;
        }

        NumberExpr count(NumberExpr count) {
            NumberExpr one = odds(entry.oneItemChances());
            NumberExpr each = odds(entry.eachItemChances());
            if (each != null) {
                // One item first, then each of the rest: the Schwag is the one plus its share of the rest.
                NumberExpr rest = one == null ? count : NumberExpr.sub(count, NumberExpr.binomial(NumberExpr.constant(1), one));
                NumberExpr spoil = NumberExpr.binomial(rest, each);
                NumberExpr keep = NumberExpr.binomial(rest, NumberExpr.sub(NumberExpr.constant(1), each));
                if (one != null) {
                    spoil = NumberExpr.add(spoil, NumberExpr.binomial(NumberExpr.constant(1), one));
                }
                return spoiled ? spoil : keep;
            }
            if (one != null) {
                return spoiled ? NumberExpr.constant(1) : NumberExpr.sub(count, NumberExpr.binomial(NumberExpr.constant(1), one));
            }
            return spoiled ? NumberExpr.constant(0) : count;
        }

        /** A Schwag that only a one-item roll makes comes at that roll's odds; the rest come with the child. */
        LootModel guard(LootModel side) {
            NumberExpr one = odds(entry.oneItemChances());
            if (!spoiled || one == null || odds(entry.eachItemChances()) != null || !(side instanceof LootModel.Leaf leaf)) {
                return side;
            }
            return new LootModel.Leaf(Prob.and(List.of(leaf.guard(), Prob.chance(one))), leaf.weight(), leaf.multiplicity(),
                    leaf.item(), leaf.count(), leaf.factory());
        }

        ItemStack item(ItemStack stack) {
            return spoiled ? new ItemStack(entry.into(), Math.max(1, stack.getCount())) : stack;
        }

        TooltipBuilder tooltip() {
            if (!spoiled) {
                return TooltipBuilder.empty();
            }
            return TooltipBuilder.array(lines -> {
                if (odds(entry.eachItemChances()) != null) {
                    lines.add(TooltipBuilder.keyOnly("hempdustry.category.world.schwag"));
                }
                if (entry.enchantment().isPresent()) {
                    lines.add(TooltipBuilder.keyOnly("hempdustry.category.world.schwag.fortune"));
                }
            });
        }

        /** The odds per level of the entry's enchantment, as ALI reads {@code table_bonus}; null for none. */
        private NumberExpr odds(List<Float> chances) {
            if (chances.isEmpty() || chances.stream().allMatch(chance -> chance == 0.0F)) {
                return null;
            }
            if (entry.enchantment().isEmpty() || chances.size() == 1) {
                return NumberExpr.constant(chances.get(0));
            }
            Enchantment enchantment = entry.enchantment().get();
            NumberExpr level = NumberExpr.level(String.valueOf(BuiltInRegistries.ENCHANTMENT.getKey(enchantment)),
                    enchantment.getMaxLevel());
            return NumberExpr.lookup(level, chances.stream().map(chance -> NumberExpr.constant(chance)).toList(), null);
        }
    }
}
