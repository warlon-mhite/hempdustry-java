package com.warlonmhite.hempdustry.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSyntaxException;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import com.warlonmhite.hempdustry.Hempdustry;
import java.util.ArrayList;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import com.warlonmhite.hempdustry.registry.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import com.google.common.collect.ImmutableList;
import java.util.Random;
import com.warlonmhite.hempdustry.registry.DataRegistries;

public class ModLootEntryTypes {

    public static final LootPoolEntryType SPOILING = Registry.register(Registry.LOOT_POOL_ENTRY_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "spoiling"), new LootPoolEntryType(new SpoilingEntry.Serializer()));

    /** {@code hempdustry:set_chemotype}: a dropped leaf, schwag or hash takes its source's chemotype. */
    public static final LootItemFunctionType SET_CHEMOTYPE = Registry.register(Registry.LOOT_FUNCTION_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "set_chemotype"), new LootItemFunctionType(new SetChemotypeFunction.Serializer()));

    /** {@code hempdustry:set_potency}: a harvested bud takes its plant's band, a leaf its high mark. */
    public static final LootItemFunctionType SET_POTENCY = Registry.register(Registry.LOOT_FUNCTION_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "set_potency"), new LootItemFunctionType(new SetPotencyFunction.Serializer()));

    public static final LootItemFunctionType SET_TIER = Registry.register(Registry.LOOT_FUNCTION_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "set_tier"), new LootItemFunctionType(new SetTierFunction.Serializer()));

    /** {@code hempdustry:set_resin}: a harvested bud takes its plant's resin step. */
    public static final LootItemFunctionType SET_RESIN = Registry.register(Registry.LOOT_FUNCTION_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "set_resin"), new LootItemFunctionType(new SetResinFunction.Serializer()));

    /** {@code hempdustry:roll_genetics}: a bud found as loot rolls a grown bud's band, tier and resin from its strain. */
    public static final LootItemFunctionType ROLL_GENETICS = Registry.register(Registry.LOOT_FUNCTION_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "roll_genetics"), new LootItemFunctionType(new RollGeneticsFunction.Serializer()));

    /** {@code hempdustry:ventilated}: a ripe plant that grew in a Grow Fan's wind; its table pays it a stem more. */
    public static final LootItemConditionType VENTILATED = Registry.register(Registry.LOOT_CONDITION_TYPE,
            new ResourceLocation(Hempdustry.MOD_ID, "ventilated"), new LootItemConditionType(new VentilatedCondition.Serializer()));

    public static void registerLootEntryTypes() {
        Hempdustry.LOGGER.info("Registering Loot Entry Types for " + Hempdustry.MOD_ID);
    }

    /**
     * Some of what another entry drops comes out as a different, worse item instead — a ripe
     * plant's buds turning to schwag. <b>A conversion, never an extra drop</b>: what comes out adds
     * up to exactly what the wrapped entry made, so a spoiled bud is a bud lost.
     *
     * <pre>
     * { "type": "hempdustry:spoiling",
     *   "child": { ...any entry, with its own conditions and functions... },
     *   "into": "hempdustry:schwag",
     *   "enchantment": "minecraft:fortune",
     *   "one_item_chances":  [0.02, 0, 0, 0],
     *   "each_item_chances": [0.25, 0.2, 0.15, 0.1] }
     * </pre>
     *
     * <p>Two odds, both per level of {@code enchantment} on the tool, read exactly as vanilla's
     * {@code table_bonus} condition reads its {@code chances} (the last entry covers every higher
     * level; an absent enchantment or tool is level 0; an empty list is never):
     * <ul>
     *   <li>{@code one_item_chances} — rolled once: one item converts. The poisonous potato's rule,
     *       a small chance per harvest of one bad item.</li>
     *   <li>{@code each_item_chances} — rolled for every item that is left, each on its own.</li>
     * </ul>
     *
     * <p>The item is converted <b>after</b> the child's functions, so Fortune's bonus buds can spoil
     * like the rest. Its own conditions and the child's both decide whether it fires. <b>Inside an
     * {@code alternatives} chain, put the conditions on this entry, not on the child</b>: vanilla's
     * validation reads only the conditions of the chain's own children, so a spoiling entry with none
     * of its own reports every later alternative as "Unreachable entry!" at each load — the drops
     * are right either way, and the log fills with warnings.
     *
     * <p><b>It takes exactly one draw from the loot random each time it fires, whatever it decides</b>,
     * and rolls on a random seeded from that. So everything rolled after it in the table comes out the
     * same whether or not anything spoiled, and two plants harvested on the same seed differ only in
     * what they are — the property every matched-seed harvest test leans on.
     */
    public static final class SpoilingEntry extends LootPoolEntryContainer {
        private final LootPoolEntryContainer child;
        private final Item into;
        private final Optional<Enchantment> enchantment;
        private final List<Float> oneItemChances;
        private final List<Float> eachItemChances;

        private SpoilingEntry(LootPoolEntryContainer child, Item into, Optional<Enchantment> enchantment,
                              List<Float> oneItemChances, List<Float> eachItemChances,
                              LootItemCondition[] conditions) {
            super(conditions);
            this.child = child;
            this.into = into;
            this.enchantment = enchantment;
            this.oneItemChances = ImmutableList.copyOf(oneItemChances);
            this.eachItemChances = ImmutableList.copyOf(eachItemChances);
        }

        // Read by a loot viewer that draws what the entry gives (compat/ali); nothing in the mod needs them.

        /** The entry whose items spoil. */
        public LootPoolEntryContainer child() {
            return child;
        }

        /** What a spoiled item becomes. */
        public Item into() {
            return into;
        }

        /** The enchantment whose level picks the odds, if any; without one the odds are level 0's. */
        public Optional<Enchantment> enchantment() {
            return enchantment;
        }

        /** The odds that one item spoils, per level. */
        public List<Float> oneItemChances() {
            return oneItemChances;
        }

        /** The odds that each item left spoils, per level. */
        public List<Float> eachItemChances() {
            return eachItemChances;
        }

        /** This entry's own conditions, beside the child's. */
        public List<LootItemCondition> ownConditions() {
            return ImmutableList.copyOf(conditions);
        }

        @Override
        public LootPoolEntryType getType() {
            return SPOILING;
        }

        @Override
        public void validate(ValidationContext reporter) {
            super.validate(reporter);
            child.validate(reporter.forChild(".child"));
        }

        @Override
        public boolean expand(LootContext context, Consumer<LootPoolEntry> choiceConsumer) {
            if (!canRun(context)) {
                return false;
            }
            return child.expand(context, choice -> choiceConsumer.accept(new LootPoolEntry() {
                @Override
                public int getWeight(float luck) {
                    return choice.getWeight(luck);
                }

                @Override
                public void createItemStack(Consumer<ItemStack> lootConsumer, LootContext lootContext) {
                    Random random = new Random(lootContext.getRandom().nextLong());
                    int level = level(lootContext);
                    choice.createItemStack(stack -> spoil(stack, random, level, lootContext, lootConsumer), lootContext);
                }
            }));
        }

        private void spoil(ItemStack stack, Random random, int level, LootContext context,
                           Consumer<ItemStack> lootConsumer) {
            int spoiled = 0;
            if (stack.getCount() > 0 && random.nextFloat() < chance(oneItemChances, level)) {
                spoiled = 1;
            }
            float each = chance(eachItemChances, level);
            if (each > 0.0F) {
                for (int i = spoiled; i < stack.getCount(); i++) {
                    if (random.nextFloat() < each) {
                        spoiled++;
                    }
                }
            }
            if (spoiled > 0) {
                // Spoiled bud is still its plant's matter: schwag from a CBD plant is CBD schwag.
                lootConsumer.accept(Chemotypes.stamp(new ItemStack(into, spoiled),
                        Chemotype.ofMatter(stack, DataRegistries.of(context.getLevel()))));
                stack.shrink(spoiled);
            }
            if (!stack.isEmpty()) {
                lootConsumer.accept(stack);
            }
        }

        private int level(LootContext context) {
            ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
            return enchantment.isPresent() && tool != null ? EnchantmentHelper.getItemEnchantmentLevel(enchantment.get(), tool) : 0;
        }

        private static float chance(List<Float> chances, int level) {
            return chances.isEmpty() ? 0.0F : chances.get(Math.min(level, chances.size() - 1));
        }

        /** The entry's JSON, as the comment above shows it; 1.16.5 reads loot through Gson, not codecs. */
        public static final class Serializer extends LootPoolEntryContainer.Serializer<SpoilingEntry> {
            @Override
            public void serializeCustom(JsonObject json, SpoilingEntry entry, JsonSerializationContext context) {
                json.add("child", context.serialize(entry.child));
                json.addProperty("into", Registry.ITEM.getKey(entry.into).toString());
                entry.enchantment.ifPresent(enchantment ->
                        json.addProperty("enchantment", String.valueOf(Registry.ENCHANTMENT.getKey(enchantment))));
                writeChances(json, "one_item_chances", entry.oneItemChances);
                writeChances(json, "each_item_chances", entry.eachItemChances);
            }

            @Override
            public SpoilingEntry deserializeCustom(JsonObject json, JsonDeserializationContext context,
                                                   LootItemCondition[] conditions) {
                LootPoolEntryContainer child = GsonHelper.getAsObject(json, "child", context, LootPoolEntryContainer.class);
                ResourceLocation intoId = new ResourceLocation(GsonHelper.getAsString(json, "into"));
                Item into = Registry.ITEM.getOptional(intoId)
                        .orElseThrow(() -> new JsonSyntaxException("Unknown item '" + intoId + "'"));
                Optional<Enchantment> enchantment = Optional.empty();
                if (json.has("enchantment")) {
                    ResourceLocation id = new ResourceLocation(GsonHelper.getAsString(json, "enchantment"));
                    enchantment = Optional.of(Registry.ENCHANTMENT.getOptional(id)
                            .orElseThrow(() -> new JsonSyntaxException("Unknown enchantment '" + id + "'")));
                }
                return new SpoilingEntry(child, into, enchantment, readChances(json, "one_item_chances"),
                        readChances(json, "each_item_chances"), conditions);
            }

            private static void writeChances(JsonObject json, String field, List<Float> chances) {
                if (chances.isEmpty()) {
                    return;
                }
                JsonArray array = new JsonArray();
                chances.forEach(array::add);
                json.add(field, array);
            }

            private static List<Float> readChances(JsonObject json, String field) {
                if (!json.has(field)) {
                    return ImmutableList.of();
                }
                List<Float> chances = new ArrayList<>();
                for (JsonElement element : GsonHelper.getAsJsonArray(json, field)) {
                    float chance = GsonHelper.convertToFloat(element, field);
                    if (chance < 0.0F || chance > 1.0F) {
                        throw new JsonSyntaxException(field + ": " + chance + " is outside [0, 1]");
                    }
                    chances.add(chance);
                }
                return chances;
            }
        }

        public static com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry.Builder builder(LootPoolEntryContainer.Builder<?> child, Item into) {
            return new com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry.Builder(child, into);
        }

        public static final class Builder extends LootPoolEntryContainer.Builder<com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry.Builder> {
            private final LootPoolEntryContainer.Builder<?> child;
            private final Item into;
            private Optional<Enchantment> enchantment = Optional.empty();
            private List<Float> oneItemChances = ImmutableList.of();
            private List<Float> eachItemChances = ImmutableList.of();

            private Builder(LootPoolEntryContainer.Builder<?> child, Item into) {
                this.child = child;
                this.into = into;
            }

            public com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry.Builder enchantment(Enchantment enchantment) {
                this.enchantment = Optional.of(enchantment);
                return this;
            }

            public com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry.Builder oneItem(Float... chances) {
                this.oneItemChances = ImmutableList.copyOf(chances);
                return this;
            }

            public com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry.Builder eachItem(Float... chances) {
                this.eachItemChances = ImmutableList.copyOf(chances);
                return this;
            }

            @Override
            protected com.warlonmhite.hempdustry.loot.ModLootEntryTypes.SpoilingEntry.Builder getThis() {
                return this;
            }

            @Override
            public LootPoolEntryContainer build() {
                return new SpoilingEntry(child.build(), into, enchantment, oneItemChances, eachItemChances,
                        getConditions());
            }
        }
    }
}
