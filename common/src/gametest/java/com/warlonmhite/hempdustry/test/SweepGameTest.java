package com.warlonmhite.hempdustry.test;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.recipe.StashJarUpgradeRecipe;
import com.warlonmhite.hempdustry.client.render.GlowingParts;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.balance.EdibleBundle;
import com.warlonmhite.hempdustry.block.custom.HempGrowth;
import com.warlonmhite.hempdustry.block.entity.custom.InfuserBlockEntity;
import com.warlonmhite.hempdustry.compat.ViewerRecipes;
import com.warlonmhite.hempdustry.config.EffectPolicy;
import com.warlonmhite.hempdustry.config.HempdustryConfig;
import com.warlonmhite.hempdustry.component.StashContents;
import com.warlonmhite.hempdustry.item.ModItemGroups;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import com.warlonmhite.hempdustry.item.custom.EdibleEffects;
import com.warlonmhite.hempdustry.item.custom.Quality;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.platform.ItemTransfer;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import com.warlonmhite.hempdustry.recipe.CrafterRecipes;
import com.warlonmhite.hempdustry.recipe.DecarboxylatingRecipe;
import com.warlonmhite.hempdustry.recipe.InfusingRecipe;
import com.warlonmhite.hempdustry.recipe.PatternInputs;
import com.warlonmhite.hempdustry.recipe.PackingRecipe;
import com.warlonmhite.hempdustry.recipe.BreakingRecipe;
import com.warlonmhite.hempdustry.recipe.MixingRecipe;
import com.warlonmhite.hempdustry.recipe.PressingRecipe;
import com.warlonmhite.hempdustry.recipe.SiftingRecipe;
import com.warlonmhite.hempdustry.recipe.Stamping;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.util.ModTags;

import io.netty.buffer.Unpooled;

import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rules every piece of content must keep, checked across the whole registry.
 *
 * <p>Nearly every other test here was written after its own bug and checks the one thing that broke.
 * That stops the bug coming back, and says nothing about the next machine, tag or sound. These walk
 * the registries instead, so new content is held to the rule the day it registers — each rule is one
 * a shipped bug broke, named in its javadoc. What a sweep may not hold to its rule is listed beside
 * it with the reason ({@link Sweep#report}).
 */
public final class SweepGameTest {

    /** Where the block sweeps put each block, one at a time. */
    private static final BlockPos AT = new BlockPos(1, 1, 1);

    /** Where the state sweep works, clear of the test's own structure block. */
    private static final BlockPos FUZZ_AT = new BlockPos(4, 1, 4);

    /** How many of an ingredient's items the recipe sweeps try, so a wide tag does not run away. */
    private static final int CHOICES = 32;

    /**
     * Every recipe of ours is the only recipe its ingredients make — by hand, only one of two recipes
     * that take the same grid is ever made, and which one flips when any recipe is added.
     *
     * <p>{@code hempdustry:stick_from_planks} made six sticks from two hemp planks in the recipe book
     * and four by hand, on every line, until 2026-09-19; {@code recipe_collisions.py} compares tags as
     * opaque names and cannot see a special recipe at all. This asks the game: every recipe's own
     * ingredients, each choice of every tag tried, against every loaded recipe of its type, vanilla's
     * included. An ingredient nothing can satisfy is a finding too.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void noTwoRecipesTakeTheSameIngredients(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        List<Sample> samples = samples(world, true, findings);
        Map<RecipeType<?>, List<RecipeHolder<?>>> byType = new HashMap<>();
        for (RecipeHolder<?> entry : world.getServer().getRecipeManager().getRecipes()) {
            byType.computeIfAbsent(entry.value().getType(), type -> new ArrayList<>()).add(entry);
        }

        for (Sample sample : samples) {
            RecipeType<?> type = sample.recipe().value().getType();
            // A stonecutter offers every recipe its input fits, by design.
            if (type == RecipeType.STONECUTTING) continue;
            boolean itself = false;
            List<String> others = new ArrayList<>();
            for (RecipeHolder<?> candidate : byType.get(type)) {
                if (matches(candidate.value(), sample.input(), world)) {
                    if (candidate == sample.recipe()) itself = true;
                    else others.add(candidate.id().toString());
                }
            }
            String id = sample.recipe().id().toString();
            if (!itself) {
                findings.putIfAbsent(id, "does not match its own ingredients: " + sample.describe());
            } else if (!others.isEmpty()) {
                findings.putIfAbsent(id, sample.describe() + " also makes " + others);
            }
        }
        Sweep.atLeast(context, "recipe inputs", samples.size(), 200);
        Sweep.report(context, "Every recipe of ours is the only one its ingredients make", findings, Map.of());
        context.succeed();
    }

    /**
     * No recipe of ours makes anything different when a slot holds more than one item — a craft takes
     * one from every occupied slot, whatever the stack size.
     *
     * <p>{@code PackingRecipe} summed {@code getCount()}: three buds stacked in one slot packed a
     * level III bowl for one bud, and a Crafter could repeat it for ever (2.0.0 to 2.0.2).
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void noRecipeReadsAStackSize(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Sample sample : samples(world, false, new HashMap<>())) {
            RecipeInput stacked = stacked(sample.input());
            if (stacked == null) continue;
            checked++;
            Recipe<?> recipe = sample.recipe().value();
            String id = sample.recipe().id().toString();
            if (!matches(recipe, stacked, world)) {
                findings.putIfAbsent(id, "refuses " + sample.describe() + " once a slot holds two");
                continue;
            }
            ItemStack one = craft(recipe, sample.input(), world);
            ItemStack two = craft(recipe, stacked, world);
            if (!ItemStack.matches(one, two)) {
                findings.putIfAbsent(id, "makes " + describe(one) + " from " + sample.describe()
                        + " but " + describe(two) + " when a slot holds two");
            } else if (recipe instanceof CraftingRecipe crafting && !sameStacks(
                    crafting.getRemainingItems((CraftingInput) sample.input()),
                    crafting.getRemainingItems((CraftingInput) stacked))) {
                findings.putIfAbsent(id, "hands back different leftovers when a slot holds two");
            }
        }
        Sweep.atLeast(context, "recipes with a stackable ingredient", checked, 100);
        Sweep.report(context, "No recipe of ours reads a stack size", findings, Map.of());
        context.succeed();
    }

    /**
     * Every block of ours that holds items drops all of them when it is broken.
     *
     * <p>Since 1.21.5 a block entity is gone before its block's {@code affectNeighborsAfterRemoval} runs, so
     * every machine that spilled from the block found nothing: a broken simmering Infuser lost its batch for
     * the whole 1.21.11 line, until 2.0.3. A diamond named after its slot goes in every slot, and
     * every one must come out.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyContainerSpillsWhenBroken(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(AT);
        Map<String, String> findings = new TreeMap<>();
        int containers = 0;
        for (Block block : blocksWithEntities()) {
            world.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (!(world.getBlockEntity(pos) instanceof Container inventory)) {
                world.removeBlock(pos, false);
                take(world, pos);
                continue;
            }
            containers++;
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack marker = new ItemStack(Items.DIAMOND);
                marker.set(DataComponents.CUSTOM_NAME, Component.literal("slot " + slot));
                inventory.setItem(slot, marker);
            }
            world.destroyBlock(pos, true);
            List<ItemStack> dropped = take(world, pos);
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                Component name = Component.literal("slot " + slot);
                if (dropped.stream().noneMatch(drop -> drop.is(Items.DIAMOND) && name.equals(drop.get(DataComponents.CUSTOM_NAME)))) {
                    findings.put(BuiltInRegistries.BLOCK.getKey(block) + " slot " + slot, "broken, it did not drop what was in this slot");
                }
            }
        }
        Sweep.atLeast(context, "blocks that hold items", containers, 3);
        Sweep.report(context, "Every block of ours that holds items drops them when broken", findings, Map.of(
                "hempdustry:infuser slot 3", "the output slot only ever holds a preview of the batch, which is "
                        + "not an item yet; a broken tub hands back the batch's hemp instead (discardPreview)"));
        context.succeed();
    }

    /**
     * Every block of ours that holds items answers a pipe: the loader's item-transfer API finds a
     * storage there. A hopper reads a container directly, but a pipe, a storage network's interface or
     * an item duct asks that API alone, and NeoForge's answers for vanilla's containers only unless a
     * mod lists its own, so without the list no pipe would see a single machine. Asked from above, with
     * one stick: a machine that refuses sticks still has a storage there.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyContainerAnswersPipes(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(AT);
        Map<String, String> findings = new TreeMap<>();
        int containers = 0;
        for (Block block : blocksWithEntities()) {
            world.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (world.getBlockEntity(pos) instanceof Container) {
                containers++;
                if (Services.TRANSFER.insertWhole(world, pos, Direction.UP, new ItemStack(Items.STICK))
                        == ItemTransfer.Result.NO_STORAGE) {
                    findings.put(BuiltInRegistries.BLOCK.getKey(block).toString(),
                            "holds items, but the loader's item-transfer API finds no storage there");
                }
            }
            world.removeBlock(pos, false);
            take(world, pos);
        }
        Sweep.atLeast(context, "blocks that hold items", containers, 3);
        Sweep.report(context, "Every block of ours that holds items answers a pipe", findings, Map.of());
        context.succeed();
    }

    /**
     * Every block state of ours draws its model, unless a renderer of its own draws it.
     *
     * <p>Up to 1.21.1 {@code BaseEntityBlock#getRenderShape} answers {@code INVISIBLE}, because most
     * of vanilla's block entities draw themselves. A block of ours that extends it for a block entity
     * that draws nothing is never drawn at all: its model loads, its outline shows, and the world
     * shows no block. That is how a standing bong went unseen -- every model check passes, since the
     * model is fine; only the shape says the game will not draw it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockDrawsItsModel(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int states = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!Sweep.ours(BuiltInRegistries.BLOCK.getKey(block))) {
                continue;
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                states++;
                RenderShape shape = state.getRenderShape();
                if (shape != RenderShape.MODEL) {
                    findings.putIfAbsent(BuiltInRegistries.BLOCK.getKey(block).toString(), "renders as " + shape + " in " + state);
                }
            }
        }
        Sweep.atLeast(context, "block states", states, 500);
        Sweep.report(context, "Every block of ours draws its model", findings, Map.of(
                "hempdustry:hemp_bed", "a bed is drawn by its block entity renderer, as vanilla's beds are",
                "hempdustry:hemp_planks_sign", "a sign is drawn by vanilla's sign renderer",
                "hempdustry:hemp_planks_wall_sign", "a sign is drawn by vanilla's sign renderer",
                "hempdustry:hemp_planks_hanging_sign", "a hanging sign is drawn by vanilla's sign renderer",
                "hempdustry:hemp_planks_wall_hanging_sign", "a hanging sign is drawn by vanilla's sign renderer"));
        context.succeed();
    }

    /**
     * Every block entity of ours reads back exactly what it wrote, and a container of ours keeps the
     * name an anvil gave it — on its screen, through a save, and in the block it drops.
     *
     * <p>A field written and never read comes back empty from every save: the machine reloads without
     * it and nothing is logged. The name is {@code a_named_machine_keeps_its_name} held to every
     * container rather than to the Decarboxylator alone.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockEntitySurvivesASave(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        RegistryAccess registries = world.registryAccess();
        BlockPos pos = context.absolutePos(AT);
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Block block : blocksWithEntities()) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            BlockState state = block.defaultBlockState();
            world.setBlock(pos, state, Block.UPDATE_CLIENTS);
            BlockEntity entity = world.getBlockEntity(pos);
            if (entity == null) {
                findings.put(id, "placed, it has no block entity");
                continue;
            }
            checked++;
            if (entity instanceof Container inventory) {
                for (int slot = 0; slot < inventory.getContainerSize(); slot++) inventory.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
            }
            ItemStack named = new ItemStack(block.asItem());
            if (!named.isEmpty()) {
                named.set(DataComponents.CUSTOM_NAME, Component.literal("Swept"));
                entity.applyComponentsFromItemStack(named);
            }
            CompoundTag saved = entity.saveWithFullMetadata(registries);
            BlockEntity loaded = BlockEntity.loadStatic(pos, state, saved, registries);
            if (loaded == null) {
                findings.put(id, "does not load from its own save: " + saved);
            } else if (!saved.equals(loaded.saveWithFullMetadata(registries))) {
                findings.put(id, "saved " + saved + " and, loaded, saves " + loaded.saveWithFullMetadata(registries));
            } else if (entity instanceof Container && Sweep.ours(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()))
                    && Block.getDrops(state, world, pos, loaded).stream().noneMatch(
                            drop -> drop.is(block.asItem()) && Component.literal("Swept").equals(drop.get(DataComponents.CUSTOM_NAME)))) {
                findings.put(id, "loses its anvil name through a save and a break");
            }
            world.removeBlock(pos, false);
            take(world, pos);
        }
        Sweep.atLeast(context, "blocks with a block entity", checked, 5);
        Sweep.report(context, "Every block entity of ours survives a save and a load", findings, Map.of());
        context.succeed();
    }

    /**
     * Every stack the creative tab and our recipes build comes back identical from a save (NBT), a
     * datapack or command (JSON) and the network; and every entry of our dynamic registries from its
     * codec.
     *
     * <p>A data component whose codec cannot read what it wrote does worse than lose itself: the
     * components of a stack decode as one map, so one bad value takes the whole stack, and a chest
     * reloads with the slot empty and nothing logged.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyStackSurvivesASaveAndTheWire(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        RegistryAccess registries = world.registryAccess();
        List<ItemStack> stacks = everyStack(world);

        Map<String, String> findings = new TreeMap<>();
        DynamicOps<Tag> nbt = registries.createSerializationContext(NbtOps.INSTANCE);
        DynamicOps<JsonElement> json = registries.createSerializationContext(JsonOps.INSTANCE);
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            String nbtProblem = roundTrip(ItemStack.CODEC, nbt, stack, ItemStack::matches);
            String jsonProblem = roundTrip(ItemStack.CODEC, json, stack, ItemStack::matches);
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
            ItemStack.STREAM_CODEC.encode(buffer, stack);
            ItemStack sent = ItemStack.STREAM_CODEC.decode(buffer);
            buffer.release();
            if (nbtProblem != null) findings.putIfAbsent(id, describe(stack) + " in a save: " + nbtProblem);
            else if (jsonProblem != null) findings.putIfAbsent(id, describe(stack) + " as JSON: " + jsonProblem);
            else if (!ItemStack.matches(stack, sent)) findings.putIfAbsent(id, describe(stack) + " arrives as " + describe(sent));
        }

        // Every dynamic registry with the codec its files are read with (Fabric's list: vanilla's never
        // holds a mod's), then every synced one with the codec it is sent to a client with.
        int dynamic = 0;
        for (List<RegistryDataLoader.RegistryData<?>> list : List.of(TestPlatform.INSTANCE.dynamicRegistries(), RegistryDataLoader.SYNCHRONIZED_REGISTRIES)) {
            for (RegistryDataLoader.RegistryData<?> entry : list) {
                if (Sweep.ours(entry.key().location())) dynamic += roundTripRegistry(entry, registries, json, findings);
            }
        }
        Sweep.atLeast(context, "stacks", stacks.size(), 150);
        Sweep.atLeast(context, "entries of our dynamic registries", dynamic, 5);
        Sweep.report(context, "Every stack and registry entry of ours reads back what it wrote", findings, Map.of());
        context.succeed();
    }

    /** Every stack the creative tab shows (and its search tab) and every recipe of ours makes from its samples. */
    private static List<ItemStack> everyStack(ServerLevel world) {
        ModItemGroups.HEMPDUSTRY_ITEMS_GROUP.buildContents(new CreativeModeTab.ItemDisplayParameters(
                world.enabledFeatures(), true, world.registryAccess()));
        List<ItemStack> stacks = new ArrayList<>(ModItemGroups.HEMPDUSTRY_ITEMS_GROUP.getDisplayItems());
        stacks.addAll(ModItemGroups.HEMPDUSTRY_ITEMS_GROUP.getSearchTabDisplayItems());
        for (Sample sample : samples(world, false, new HashMap<>())) {
            stacks.add(craft(sample.recipe().value(), sample.input(), world));
        }
        return stacks;
    }

    /** The number the count sweep writes into each place a save holds a whole number, one place at a time. */
    private static final int INFLATED = 100_000;

    /** The most stacks anything of ours may let out at once: a double chest's. */
    private static final int MOST_STACKS = 54;

    /**
     * No item or block of ours lets out more than a double chest's worth of stacks when it is destroyed or broken,
     * whatever number its saved data holds. Every whole number in every component of ours, on every stack the tab
     * and the recipes make, and in every block entity's save, is written as 100,000 in turn, read back, and the item
     * burnt (its {@code onDestroyed}) or the block broken.
     *
     * <p>A Stash Jar took any count from a save or from a creative client's packet: written with 640,000 buds it let
     * out 10,000 item entities when it burnt, and the server fell seconds behind. The class is a count read from
     * data that sizes a spill, so each such number must be held by its codec or its reader, as the jar's now is to
     * the largest jar. A vanilla item stack's own count is left alone (vanilla holds it to 99), and so are a block's
     * position and its vanilla container slots. The tab's containers are empty, so a filled one of each is added.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyCountReadFromDataIsBounded(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        RegistryAccess registries = world.registryAccess();
        DynamicOps<Tag> nbt = registries.createSerializationContext(NbtOps.INSTANCE);
        BlockPos pos = context.absolutePos(AT);
        Map<String, String> findings = new TreeMap<>();
        List<ItemStack> stacks = everyStack(world);
        for (ItemStack stack : List.copyOf(stacks)) {
            if (stack.getItem() instanceof StashJarItem jar && StashJarItem.contentsOf(stack).isEmpty()) {
                StashContents.Mutable filled = StashContents.EMPTY.mutable();
                for (ItemStack kind : stacks) {
                    if (StashContents.storable(kind)) filled.insert(kind.copyWithCount(1), jar.capacity());
                }
                ItemStack full = stack.copy();
                StashJarItem.setContents(full, filled.toImmutable());
                stacks.add(full);
            }
        }

        int places = 0;
        Map<Item, ItemStack> richest = new HashMap<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            int ours = 0;
            for (TypedDataComponent<?> component : stack.getComponents()) {
                ResourceLocation type = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type());
                if (type == null || !Sweep.ours(type) || component.type().codec() == null) continue;
                ours++;
                Tag written = component.encodeValue(nbt).result().orElse(null);
                if (written == null) continue;
                for (Map.Entry<String, Tag> inflation : inflations(written, Set.of())) {
                    ItemStack read = withParsed(stack, component.type(), nbt, inflation.getValue());
                    if (read == null) continue; // the codec refuses the number: bounded
                    places++;
                    ItemEntity burning = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, read);
                    read.getItem().onDestroyed(burning);
                    int out = take(world, pos).size();
                    if (out > MOST_STACKS) {
                        findings.putIfAbsent(id + " " + type + inflation.getKey(), "with " + INFLATED + " there, it lets out "
                                + out + " stacks when it burns");
                    }
                }
            }
            int mine = ours;
            richest.merge(stack.getItem(), stack, (kept, next) -> mine > countOurs(kept) ? next : kept);
        }

        int blocks = 0;
        for (Block block : blocksWithEntities()) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            BlockState state = block.defaultBlockState();
            world.setBlock(pos, state, Block.UPDATE_CLIENTS);
            BlockEntity entity = world.getBlockEntity(pos);
            if (entity != null) {
                ItemStack sample = richest.get(block.asItem());
                if (sample != null) entity.applyComponentsFromItemStack(sample);
                CompoundTag saved = entity.saveWithFullMetadata(registries);
                blocks++;
                for (Map.Entry<String, Tag> inflation : inflations(saved, Set.of("x", "y", "z", "Items"))) {
                    places++;
                    world.removeBlock(pos, false);
                    take(world, pos);
                    world.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    BlockEntity loaded = BlockEntity.loadStatic(pos, state, (CompoundTag) inflation.getValue(), registries);
                    if (loaded != null) world.setBlockEntity(loaded);
                    world.destroyBlock(pos, true);
                    int out = take(world, pos).size();
                    if (out > MOST_STACKS) {
                        findings.putIfAbsent(id + inflation.getKey(), "with " + INFLATED + " there, it lets out " + out
                                + " stacks when broken");
                    }
                }
            }
            world.removeBlock(pos, false);
            take(world, pos);
        }
        Sweep.atLeast(context, "blocks with a block entity", blocks, 5);
        Sweep.atLeast(context, "saved numbers written large", places, 50);
        Sweep.report(context, "Every count read from data is bounded", findings, Map.of());
        context.succeed();
    }

    private static int countOurs(ItemStack stack) {
        int ours = 0;
        for (TypedDataComponent<?> component : stack.getComponents()) {
            ResourceLocation type = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type());
            if (type != null && Sweep.ours(type)) ours++;
        }
        return ours;
    }

    /** {@code stack} with {@code type} read from {@code tag}, or null when its codec refuses it. */
    private static <T> ItemStack withParsed(ItemStack stack, DataComponentType<T> type, DynamicOps<Tag> ops, Tag tag) {
        return type.codecOrThrow().parse(ops, tag).result().map(value -> {
            ItemStack copy = stack.copy();
            copy.set(type, value);
            return copy;
        }).orElse(null);
    }

    /**
     * A copy of {@code root} for each whole number in it (an int or a long, not an array), with that one number
     * written as {@link #INFLATED}, keyed by its path. Keys in {@code skip} are passed over, and so is a vanilla item
     * stack's own count (a compound with an {@code id} beside it).
     */
    private static List<Map.Entry<String, Tag>> inflations(Tag root, Set<String> skip) {
        List<Map.Entry<String, Tag>> out = new ArrayList<>();
        inflations(root, root, new ArrayList<>(), skip, out);
        return out;
    }

    private static void inflations(Tag root, Tag here, List<Object> path, Set<String> skip, List<Map.Entry<String, Tag>> out) {
        if (here instanceof IntTag || here instanceof LongTag) {
            Tag large = here instanceof IntTag ? IntTag.valueOf(INFLATED) : LongTag.valueOf(INFLATED);
            if (path.isEmpty()) {
                out.add(Map.entry("", large));
                return;
            }
            Tag copy = root.copy();
            Tag parent = copy;
            for (int i = 0; i + 1 < path.size(); i++) {
                parent = path.get(i) instanceof String key ? ((CompoundTag) parent).get(key) : ((ListTag) parent).get((Integer) path.get(i));
            }
            if (path.getLast() instanceof String key) ((CompoundTag) parent).put(key, large);
            else ((ListTag) parent).set((Integer) path.getLast(), large);
            out.add(Map.entry(" " + path, copy));
        } else if (here instanceof CompoundTag compound) {
            for (String key : compound.getAllKeys()) {
                if (skip.contains(key) || key.equals("count") && compound.contains("id")) continue;
                path.add(key);
                inflations(root, compound.get(key), path, skip, out);
                path.removeLast();
            }
        } else if (here instanceof ListTag list) {
            for (int i = 0; i < list.size(); i++) {
                path.add(i);
                inflations(root, list.get(i), path, skip, out);
                path.removeLast();
            }
        }
    }

    /**
     * Every recipe of ours that another mod's machine can copy makes what its file writes, whatever
     * chemotype goes in; a grid recipe whose result is made from its inputs is kept out of Create's
     * machines instead.
     *
     * <p>A machine of another mod often reads a recipe's written result rather than assembling it:
     * Mekanism's smelter, Create's fan, its mixer and its press all did, in All the Mods 10. The one
     * {@code scorched_hemp} recipe for every leaf wrote a plain result, so a CBD or Dud Weed leaf came out
     * THC scorched hemp there, and the stamped grid recipes (the blocks of nine, hash bars, moon rocks)
     * lost their chemotype, tier and band the same way, until 2.2.0. So every furnace recipe of ours must
     * write the very stack it makes, for every chemotype of every input it takes (one recipe per
     * chemotype, by {@link ChemotypeIngredient}), and every grid recipe whose result differs from its
     * written one must have its serializer in {@code #create:automation_ignore}. Each input is tried
     * as each chemotype too, since an unstamped leaf alone would pass a recipe that turns CBD into THC.
     * Special recipes write no result, and the mod's own machine types run only in the mod's machines.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyWrittenResultIsWhatTheRecipeMakes(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        TagKey<RecipeSerializer<?>> ignored = TagKey.create(Registries.RECIPE_SERIALIZER,
                ResourceLocation.fromNamespaceAndPath("create", "automation_ignore"));
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Sample sample : samples(world, true, new HashMap<>())) {
            Recipe<?> recipe = sample.recipe().value();
            boolean grid = recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe;
            if (!grid && !(recipe instanceof AbstractCookingRecipe)) continue;
            String id = sample.recipe().id().toString();
            ItemStack written = recipe.getResultItem(world.registryAccess());
            boolean leftAlone = BuiltInRegistries.RECIPE_SERIALIZER.wrapAsHolder(recipe.getSerializer()).is(ignored);
            for (RecipeInput input : asEveryChemotype(sample.input())) {
                if (!matches(recipe, input, world)) continue;
                checked++;
                ItemStack made = craft(recipe, input, world);
                if (ItemStack.matches(made, written) || (grid && leftAlone)) continue;
                findings.putIfAbsent(id, "makes " + describe(made) + " from " + chemotypes(input) + " but writes "
                        + describe(written) + (grid ? ", and Create's machines are not told to leave its serializer alone"
                        : ": a machine that copies the written result makes the wrong one"));
            }
        }
        Sweep.atLeast(context, "recipe inputs tried as every chemotype", checked, 300);
        Sweep.report(context, "Every recipe another mod can copy makes what it writes", findings, Map.of());
        context.succeed();
    }

    /**
     * A storage network's crafting pattern in fuzzy mode takes, for each slot, the plain items of the recipe's
     * ingredient, and gives the result it was recorded with. Wherever the components of a recipe's inputs
     * change what it makes, the pattern must keep those slots to the recorded stacks ({@link PatternInputs}),
     * or nine plain THC leaves come out as a CBD Block of Hemp Leaves. Every recipe input is tried as every
     * chemotype; a slot not kept is taken as its plain item, and that grid must make what the recording made.
     * A recipe of another mod is left as fuzzy as the network makes it.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aFuzzyPatternKeepsTheComponentsARecipeReads(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Sample sample : samples(world, true, new HashMap<>())) {
            if (!(sample.recipe().value() instanceof CraftingRecipe recipe)) continue;
            for (RecipeInput input : asEveryChemotype(sample.input())) {
                if (!(input instanceof CraftingInput grid) || !matches(recipe, grid, world)) continue;
                List<ItemStack> taken = new ArrayList<>();
                for (ItemStack stack : grid.items()) {
                    taken.add(stack.isEmpty() || PatternInputs.keepsTheRecordedStack(recipe, stack)
                            ? stack : new ItemStack(stack.getItem(), stack.getCount()));
                }
                CraftingInput fuzzy = CraftingInput.of(grid.width(), grid.height(), taken);
                checked++;
                ItemStack recorded = craft(recipe, grid, world);
                if (!matches(recipe, fuzzy, world)) {
                    findings.putIfAbsent(sample.recipe().id().toString(), "a fuzzy pattern recorded with "
                            + chemotypes(grid) + " takes " + chemotypes(fuzzy) + ", which the recipe refuses, and still gives "
                            + describe(recorded));
                } else if (!ItemStack.matches(craft(recipe, fuzzy, world), recorded)) {
                    findings.putIfAbsent(sample.recipe().id().toString(), "a fuzzy pattern recorded with "
                            + chemotypes(grid) + " takes " + chemotypes(fuzzy) + " and gives " + describe(recorded)
                            + ", where the recipe makes " + describe(craft(recipe, fuzzy, world)));
                }
            }
        }
        Recipe<?> chest = world.getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("chest"))
                .orElseThrow().value();
        ItemStack stamped = Stamping.apply(new ItemStack(ModItems.HEMP_LEAF), Chemotype.CBD_DOMINANT);
        context.assertFalse(PatternInputs.keepsTheRecordedStack(chest, stamped),
                "a pattern of vanilla's chest recipe is kept to a stack's components");
        Sweep.atLeast(context, "recipe inputs tried as a fuzzy pattern", checked, 300);
        Sweep.report(context, "Every fuzzy pattern of ours makes what its inputs make", findings, Map.of());
        context.succeed();
    }

    /**
     * Create asks {@code #create:automation_ignore} for its mixer, its press and its Mechanical Crafter alike. The
     * mixer and press copy a written result, so every craft of ours that makes what its inputs carry is in that
     * tag; the crafter assembles the grid it holds, so every crafting recipe of ours in it is let through to the
     * crafter ({@link CrafterRecipes}), and no recipe of another mod is.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void theMechanicalCrafterMakesTheCraftsCreateIsToldToLeave(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        TagKey<RecipeSerializer<?>> ignored = TagKey.create(Registries.RECIPE_SERIALIZER,
                ResourceLocation.fromNamespaceAndPath("create", "automation_ignore"));
        Map<String, String> findings = new TreeMap<>();
        int ours = 0;
        for (RecipeHolder<CraftingRecipe> holder : world.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            boolean leftAlone = BuiltInRegistries.RECIPE_SERIALIZER.wrapAsHolder(recipe.getSerializer()).is(ignored);
            if (holder.id().getNamespace().equals(Hempdustry.MOD_ID)) {
                if (!leftAlone) continue;
                ours++;
                if (!CrafterRecipes.letThrough(recipe)) {
                    findings.put(holder.id().toString(), "Create's machines leave it alone, and so does the crafter");
                }
            } else if (CrafterRecipes.letThrough(recipe)) {
                findings.put(holder.id().toString(), "another mod's recipe is let through to the crafter");
            }
        }
        Sweep.atLeast(context, "crafts of ours Create's machines leave alone", ours, 60);
        Sweep.report(context, "The Mechanical Crafter makes every craft of ours Create's mixer and press leave",
                findings, Map.of());
        context.succeed();
    }

    /**
     * {@code input}, then once more for each chemotype with every piece of stamped matter in it stamped
     * that way: a craft takes one chemotype of stamped matter, so they change together.
     */
    private static List<RecipeInput> asEveryChemotype(RecipeInput input) {
        List<RecipeInput> all = new ArrayList<>(List.of(input));
        for (Chemotype chemotype : Chemotype.values()) {
            if (input instanceof SingleRecipeInput single) {
                if (Stamping.stampOf(single.item()).isPresent()) {
                    all.add(new SingleRecipeInput(Stamping.apply(single.item().copy(), chemotype)));
                }
            } else if (input instanceof CraftingInput grid) {
                List<ItemStack> stamped = new ArrayList<>();
                boolean any = false;
                for (ItemStack stack : grid.items()) {
                    boolean matter = Stamping.stampOf(stack).isPresent();
                    any |= matter;
                    stamped.add(matter ? Stamping.apply(stack.copy(), chemotype) : stack);
                }
                if (any) all.add(CraftingInput.of(grid.width(), grid.height(), stamped));
            }
        }
        return all;
    }

    /** The items of {@code input}, each with its chemotype when it has one. */
    private static String chemotypes(RecipeInput input) {
        List<String> items = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            items.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
                    + Stamping.stampOf(stack).map(chemotype -> " (" + chemotype + ")").orElse(""));
        }
        return items.toString();
    }

    /**
     * Every tag the mod names in code has something in it, and so does every repair material.
     *
     * <p>The 1.21.11 port named {@code #hempdustry:hemp_armor_repair} as the outfit's repair material
     * and no provider ever wrote it, so no anvil repaired the outfit and nothing logged, until
     * 2.0.3. A tag the code asks about and nobody fills behaves exactly like a feature that is off.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyTagWeNameHasSomethingInIt(GameTestHelper context) {
        RegistryAccess registries = context.getLevel().registryAccess();
        Map<String, String> findings = new TreeMap<>();
        int tags = 0;
        for (Class<?> holder : ModTags.class.getDeclaredClasses()) {
            for (Field field : holder.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) || !TagKey.class.isAssignableFrom(field.getType())) continue;
                TagKey<?> tag = tagIn(field);
                tags++;
                if (size(registries, tag) == 0) {
                    findings.put("#" + tag.location(), "ModTags." + holder.getSimpleName() + "." + field.getName() + " resolves to nothing");
                }
            }
        }
        // On this version a repair material is the armour or tool material's Ingredient, and an
        // Ingredient over a tag nobody filled shows a barrier ("Empty Tag") in place of anything.
        for (Item item : BuiltInRegistries.ITEM) {
            Ingredient repair = item instanceof ArmorItem armor ? armor.getMaterial().value().repairIngredient().get()
                    : item instanceof TieredItem tool ? tool.getTier().getRepairIngredient() : null;
            if (Sweep.ours(BuiltInRegistries.ITEM.getKey(item)) && repair != null
                    && Arrays.stream(repair.getItems()).allMatch(stack -> stack.isEmpty() || stack.is(Items.BARRIER))) {
                findings.put(BuiltInRegistries.ITEM.getKey(item).toString(), "repairs with an ingredient that holds nothing");
            }
        }
        Sweep.atLeast(context, "tags in ModTags", tags, 20);
        Sweep.report(context, "Every tag the mod names has something in it", findings, Map.of(
                // Wild White Widow's home is the pale garden, which is newer than this version: until it
                // has a home here, its tag names the pale garden alone, as optional, and holds nothing.
                "#hempdustry:white_widow_gen", "names only the pale garden, which 1.21.1 lacks",
                "#hempdustry:ditchweed_wide_river_gen", "names only Climate Rivers' rivers, optionally: empty without it",
                "#hempdustry:mildew_resistant", "empty on purpose: which named strain resists mildew is folklore, "
                        + "so no crop of ours claims it; the tag is for a datapack or an addon crop"));
        context.succeed();
    }

    /**
     * Every item of ours that can be enchanted takes some enchantment, and every one that wears out
     * takes Unbreaking and Mending.
     *
     * <p>The Redstone Vaporizer had an enchantability of 5 and was in no {@code #enchantable/*} tag,
     * so Unbreaking and Mending refused it: an enchantable item no enchantment accepts.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyEnchantableItemTakesAnEnchantment(GameTestHelper context) {
        HolderLookup.RegistryLookup<Enchantment> enchantments = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Enchantment unbreaking = enchantments.getOrThrow(Enchantments.UNBREAKING).value();
        Enchantment mending = enchantments.getOrThrow(Enchantments.MENDING).value();
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            ItemStack stack = new ItemStack(item);
            if (!Sweep.ours(id) || item.getEnchantmentValue() <= 0) continue;
            checked++;
            if (stack.isDamageableItem() && !(unbreaking.canEnchant(stack) && mending.canEnchant(stack))) {
                findings.put(id.toString(), "wears out, but Unbreaking "
                        + (unbreaking.canEnchant(stack) ? "takes" : "refuses") + " it and Mending "
                        + (mending.canEnchant(stack) ? "takes" : "refuses") + " it");
            } else if (enchantments.listElements().noneMatch(enchantment -> enchantment.value().canEnchant(stack))) {
                findings.put(id.toString(), "is enchantable, and no enchantment accepts it");
            }
        }
        Sweep.atLeast(context, "enchantable items", checked, 10);
        Sweep.report(context, "Every enchantable item of ours takes an enchantment", findings, Map.of());
        context.succeed();
    }

    /**
     * Every building piece of ours is as hard and as blast-proof as vanilla's: a stair, slab, wall or
     * fence as the block it is cut from, a door, trapdoor or gate as oak's, and a button or pressure
     * plate breaks as fast as oak's and pops off when a piston pushes it.
     *
     * <p>The plank and brick sets' smaller pieces were all hardness 2 and blast resistance 2, where
     * the Block of Hemp Bricks resists 10 and the planks 3: a creeper took a brick wall's stairs and
     * left the wall behind them.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBuildingPieceHoldsLikeVanillas(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Sweep.ours(id)) continue;
            Block like = null;
            if (block instanceof StairBlock || block instanceof SlabBlock || block instanceof WallBlock
                    || block instanceof FenceBlock) {
                String base = id.getPath().replaceAll("_(stairs|slab|wall|fence)$", "");
                for (String path : List.of(base, base + "_block")) {
                    ResourceLocation candidate = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path);
                    if (BuiltInRegistries.BLOCK.containsKey(candidate)) like = BuiltInRegistries.BLOCK.get(candidate);
                }
                if (like == null) findings.put(id.toString(), "no block it is cut from");
            } else if (block instanceof DoorBlock) {
                like = Blocks.OAK_DOOR;
            } else if (block instanceof TrapDoorBlock) {
                like = Blocks.OAK_TRAPDOOR;
            } else if (block instanceof FenceGateBlock) {
                like = Blocks.OAK_FENCE_GATE;
            } else if (block instanceof ButtonBlock) {
                like = Blocks.OAK_BUTTON;
            } else if (block instanceof PressurePlateBlock) {
                like = Blocks.OAK_PRESSURE_PLATE;
            }
            if (like == null) continue;
            checked++;
            if (block.defaultDestroyTime() != like.defaultDestroyTime()
                    || block.getExplosionResistance() != like.getExplosionResistance()) {
                findings.put(id.toString(), "hardness " + block.defaultDestroyTime() + ", blast resistance "
                        + block.getExplosionResistance() + "; " + BuiltInRegistries.BLOCK.getKey(like) + " has "
                        + like.defaultDestroyTime() + ", " + like.getExplosionResistance());
            } else if (block.defaultBlockState().getPistonPushReaction() != like.defaultBlockState().getPistonPushReaction()) {
                findings.put(id.toString(), "a piston " + block.defaultBlockState().getPistonPushReaction() + "s it; "
                        + BuiltInRegistries.BLOCK.getKey(like) + " it " + like.defaultBlockState().getPistonPushReaction() + "s");
            }
        }
        Sweep.atLeast(context, "building pieces", checked, 12);
        Sweep.report(context, "Every building piece of ours holds like vanilla's", findings, Map.of());
        context.succeed();
    }

    /**
     * Every building piece of ours is in the tags vanilla puts its own kind in: the umbrella tag
     * ({@code #stairs}, {@code #buttons}, ...) for all of them, and the wooden one as well for the
     * plank set's, on the block and on the item.
     *
     * <p>The hemp plank stairs, button and pressure plate were in no wooden tag and the brick stairs
     * and slab in no tag at all, so anything keyed on them -- another mod's "any wooden stairs", a
     * recipe-book group -- skipped them.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBuildingPieceIsTaggedLikeVanillas(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Sweep.ours(id) || block.asItem() == Items.AIR) continue;
            boolean wooden = id.getPath().startsWith("hemp_planks_");
            List<TagKey<Block>> blockTags = new ArrayList<>();
            List<TagKey<Item>> itemTags = new ArrayList<>();
            if (block instanceof StairBlock) {
                blockTags.add(wooden ? BlockTags.WOODEN_STAIRS : BlockTags.STAIRS);
                itemTags.add(wooden ? ItemTags.WOODEN_STAIRS : ItemTags.STAIRS);
            } else if (block instanceof SlabBlock) {
                blockTags.add(wooden ? BlockTags.WOODEN_SLABS : BlockTags.SLABS);
                itemTags.add(wooden ? ItemTags.WOODEN_SLABS : ItemTags.SLABS);
            } else if (block instanceof WallBlock) {
                blockTags.add(BlockTags.WALLS);
                itemTags.add(ItemTags.WALLS);
            } else if (block instanceof FenceBlock) {
                blockTags.add(BlockTags.WOODEN_FENCES);
                itemTags.add(ItemTags.WOODEN_FENCES);
            } else if (block instanceof FenceGateBlock) {
                blockTags.add(BlockTags.FENCE_GATES);
                itemTags.add(ItemTags.FENCE_GATES);
            } else if (block instanceof DoorBlock) {
                blockTags.add(BlockTags.WOODEN_DOORS);
                itemTags.add(ItemTags.WOODEN_DOORS);
            } else if (block instanceof TrapDoorBlock) {
                blockTags.add(BlockTags.WOODEN_TRAPDOORS);
                itemTags.add(ItemTags.WOODEN_TRAPDOORS);
            } else if (block instanceof ButtonBlock) {
                blockTags.add(BlockTags.WOODEN_BUTTONS);
                itemTags.add(ItemTags.WOODEN_BUTTONS);
            } else if (block instanceof PressurePlateBlock) {
                blockTags.add(BlockTags.WOODEN_PRESSURE_PLATES);
                itemTags.add(ItemTags.WOODEN_PRESSURE_PLATES);
            } else {
                continue;
            }
            checked++;
            for (TagKey<Block> tag : blockTags) {
                if (!block.defaultBlockState().is(tag)) findings.put(id + " block", "not in #" + tag.location());
            }
            for (TagKey<Item> tag : itemTags) {
                if (!new ItemStack(block).is(tag)) findings.put(id + " item", "not in #" + tag.location());
            }
        }
        Sweep.atLeast(context, "building pieces", checked, 12);
        Sweep.report(context, "Every building piece of ours is tagged like vanilla's", findings, Map.of());
        context.succeed();
    }

    /**
     * No loot of ours decays in an explosion twice. A table that applies {@code explosion_decay} to everything it drops
     * already decays each entry once; a pool or an entry inside it that decays as well survives an explosion of radius
     * r at (1/r)^2 instead of 1/r. The fan's extra stem did, in every crop's table.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void noLootOfOursDecaysTwice(GameTestHelper context) {
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Map.Entry<String, java.nio.file.Path> file : Sweep.modFiles().entrySet()) {
            if (!file.getKey().matches("data/hempdustry/loot_table/.+\\.json")) {
                continue;
            }
            com.google.gson.JsonObject table;
            try {
                table = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(file.getValue())).getAsJsonObject();
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            }
            if (!decays(table)) {
                continue;
            }
            checked++;
            if (table.has("pools")) {
                for (com.google.gson.JsonElement pool : table.getAsJsonArray("pools")) {
                    if (decaysInside(pool)) {
                        findings.put(file.getKey(), "the table decays, and a pool or an entry in it decays again");
                    }
                }
            }
        }
        Sweep.atLeast(context, "loot tables that decay", checked, 11);
        Sweep.report(context, "No loot of ours decays twice", findings, Map.of());
        context.succeed();
    }

    /** Whether {@code node}'s own functions (one, or a list) hold an explosion decay. */
    private static boolean decays(com.google.gson.JsonObject node) {
        com.google.gson.JsonElement functions = node.get("functions");
        if (functions == null) {
            return false;
        }
        Iterable<com.google.gson.JsonElement> all = functions.isJsonArray() ? functions.getAsJsonArray() : List.of(functions);
        for (com.google.gson.JsonElement one : all) {
            if (one.isJsonObject() && "minecraft:explosion_decay".equals(
                    one.getAsJsonObject().has("function") ? one.getAsJsonObject().get("function").getAsString() : null)) {
                return true;
            }
        }
        return false;
    }

    /** Whether anything nested in {@code node} (its entries, their children, every function on the way) decays. */
    private static boolean decaysInside(com.google.gson.JsonElement node) {
        if (node.isJsonArray()) {
            for (com.google.gson.JsonElement each : node.getAsJsonArray()) {
                if (decaysInside(each)) {
                    return true;
                }
            }
            return false;
        }
        if (!node.isJsonObject()) {
            return false;
        }
        com.google.gson.JsonObject object = node.getAsJsonObject();
        if (decays(object)) {
            return true;
        }
        for (Map.Entry<String, com.google.gson.JsonElement> value : object.entrySet()) {
            if (decaysInside(value.getValue())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Every sound of ours is mono, every file {@code sounds.json} names is there, every sound file is
     * named, and every sound event the mod registers has an entry.
     *
     * <p>Minecraft spatializes mono sounds only: {@code bonghit.ogg} and {@code smoking.ogg} were
     * stereo, so every player in range heard each hit at full volume as if it were their own, until
     * 2.0.3. The channel count is read from the Ogg Vorbis identification header.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everySoundIsMonoAndOnDisk(GameTestHelper context) {
        Map<String, java.nio.file.Path> files = Sweep.modFiles();
        String prefix = "assets/hempdustry/sounds/";
        JsonObject sounds = Sweep.json(files.get("assets/hempdustry/sounds.json")).getAsJsonObject();
        Map<String, String> findings = new TreeMap<>();
        Map<String, Boolean> named = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> event : sounds.entrySet()) {
            for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                JsonObject spec = sound.isJsonObject() ? sound.getAsJsonObject() : null;
                if (spec != null && "event".equals(spec.has("type") ? spec.get("type").getAsString() : "file")) continue;
                ResourceLocation file = ResourceLocation.parse(spec != null ? spec.get("name").getAsString() : sound.getAsString());
                if (Sweep.ours(file)) named.put(prefix + file.getPath() + ".ogg", true);
            }
        }
        for (String file : named.keySet()) {
            if (!files.containsKey(file)) {
                findings.put(file, "sounds.json names it and it is not there");
                continue;
            }
            int channels = channels(Sweep.bytes(files.get(file)));
            if (channels != 1) findings.put(file, "has " + channels + " channels, so it has no position");
        }
        for (String file : files.keySet()) {
            if (file.startsWith(prefix) && file.endsWith(".ogg") && !named.containsKey(file)) {
                findings.put(file, "is shipped and no sound event plays it");
            }
        }
        for (ResourceLocation event : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (Sweep.ours(event) && !sounds.has(event.getPath())) {
                findings.put(event.toString(), "is registered and sounds.json has no entry for it, so it plays nothing");
            }
        }
        Sweep.atLeast(context, "sound files", named.size(), 5);
        Sweep.report(context, "Every sound of ours is mono and on disk", findings, Map.of());
        context.succeed();
    }

    /**
     * Every state of every block of ours survives what the world does to a block — a random tick, a
     * scheduled tick, a neighbour update, its shapes, its comparator, pick-block, its loot by hand,
     * with a pickaxe and with shears — and a break, without throwing.
     *
     * <p>An exception in a block's tick takes the server down with it, and one in its loot, shape or
     * pick-block code reaches a player the first time they meet that state. The crops alone have
     * hundreds of states, most of which no test of their own ever builds.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyBlockStateSurvivesATickAndABreak(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        BlockPos pos = context.absolutePos(FUZZ_AT);
        RandomSource random = RandomSource.create(20261008L);
        List<ItemStack> tools = List.of(ItemStack.EMPTY, new ItemStack(Items.NETHERITE_PICKAXE), new ItemStack(Items.SHEARS));
        Map<String, String> findings = new TreeMap<>();
        int states = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Sweep.ours(id)) continue;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                states++;
                try {
                    world.setBlock(pos, state, Block.UPDATE_CLIENTS);
                    if (world.getBlockState(pos).isRandomlyTicking()) world.getBlockState(pos).randomTick(world, pos, random);
                    world.getBlockState(pos).tick(world, pos, random);
                    world.getBlockState(pos).handleNeighborChanged(world, pos, Blocks.STONE, null, false);
                    BlockState now = world.getBlockState(pos);
                    now.getShape(world, pos);
                    now.getCollisionShape(world, pos);
                    if (now.hasAnalogOutputSignal()) now.getAnalogOutputSignal(world, pos);
                    now.getBlock().getCloneItemStack(world, pos, now);
                    for (ItemStack tool : tools) Block.getDrops(now, world, pos, world.getBlockEntity(pos), null, tool);
                    world.destroyBlock(pos, true);
                } catch (RuntimeException | LinkageError | AssertionError e) {
                    findings.putIfAbsent(id.toString(), state + " threw " + e);
                } finally {
                    for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 3, 1))) {
                        world.setBlock(near, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                    }
                    take(world, pos);
                }
            }
        }
        Sweep.atLeast(context, "block states", states, 500);
        Sweep.report(context, "Every state of every block of ours survives a tick and a break", findings, Map.of());
        context.succeed();
    }

    /**
     * Every config setting at the bottom of its range, every multiplier a hair above zero, and every
     * setting at the top of its range still give numbers that make sense — effects that last, odds
     * that are odds, machine times in order — and a setting turned down never makes anything
     * stronger than the default does.
     *
     * <p>A {@code greenOutChanceMultiplier} just above 0 made the odds so long that, narrowed to an
     * int, they wrapped negative, and {@code max(1, …)} turned that into a green-out on every hit
     * (until 2.0.3). "At least one" was true of the broken number too, so the test asks which way it
     * moved.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyConfigExtremeKeepsTheNumbersSane(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        JsonObject defaults = HempdustryConfig.CODEC.encodeStart(JsonOps.INSTANCE, HempdustryConfig.DEFAULT)
                .getOrThrow().getAsJsonObject();
        Numbers normal = Numbers.now(world);
        Map<String, String> findings = new TreeMap<>();
        for (Extreme extreme : Extreme.values()) {
            ConfigGameTest.withConfig(extreme.over(defaults).toString(), () -> {
                Numbers at = Numbers.now(world);
                String where = "every setting " + extreme.description;
                for (MobEffectInstance effect : at.effects()) {
                    if (effect.getDuration() < 1 || effect.getAmplifier() < 0 || effect.getAmplifier() > 255) {
                        findings.putIfAbsent(where, effect + " is not an effect a player can have");
                    }
                }
                boolean down = extreme != Extreme.TOP;
                checkWay(findings, where, "a 900-tick effect's length", normal.duration(), at.duration(), down);
                checkWay(findings, where, "a 100-tick cooldown", normal.cooldown(), at.cooldown(), down);
                checkWay(findings, where, "a crop's growth odds", normal.growth(), at.growth(), down);
                checkWay(findings, where, "an edible's onset", normal.onset(), at.onset(), down);
                // Green-out odds are one-in-n: turned down, n grows (or 0, never); turned up, n shrinks.
                boolean longer = at.greenOutOneIn() == 0 || at.greenOutOneIn() >= normal.greenOutOneIn();
                if (down != longer || at.greenOutOneIn() < 0) {
                    findings.putIfAbsent(where + " green-out", "one-in-" + normal.greenOutOneIn() + " became one-in-" + at.greenOutOneIn());
                }
                if (at.infuserMin() < 1 || at.infuserFull() <= at.infuserMin()) {
                    findings.putIfAbsent(where + " infuser", "the batch's times are " + at.infuserMin() + " and " + at.infuserFull());
                }
            });
        }
        Sweep.atLeast(context, "effects measured", normal.effects().size(), 50);
        Sweep.report(context, "Every config extreme keeps the numbers sane", findings, Map.of());
        context.succeed();
    }

    /**
     * Rules the mod is built on, written down beside the code, held as checks.
     * <ul>
     *   <li><b>Heat activates; raw plant does nothing.</b> No raw bud, leaf or seed can be eaten or
     *   drunk at all: every edible goes through the Decarboxylator.</li>
     *   <li><b>A {@code Feature.FLOWER} patch is a bone-meal recipe</b> — bone-mealed grass grows any
     *   flower feature of its biome, so a wild plant placed by one was free seeds wherever it spawned.</li>
     *   <li><b>No two-block plant may be held by an enderman</b>: lifting one half orphans the other,
     *   which pops off and rolls the loot.</li>
     *   <li><b>No boolean property of ours defaults to true</b>: one left out of
     *   {@code registerDefaultState} does, and two days of seeds were planted pre-trimmed that way.</li>
     * </ul>
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void theWrittenRulesHold(GameTestHelper context) {
        RegistryAccess registries = context.getLevel().registryAccess();
        Map<String, String> findings = new TreeMap<>();
        for (TagKey<Item> raw : List.of(ModTags.Conventional.HEMP_CROPS, ModTags.Items.HEMP_SEEDS)) {
            for (Holder<Item> item : registries.lookupOrThrow(Registries.ITEM).getOrThrow(raw)) {
                ItemStack rawStack = new ItemStack(item);
                if (rawStack.has(DataComponents.FOOD) || rawStack.getUseAnimation() == UseAnim.EAT
                        || rawStack.getUseAnimation() == UseAnim.DRINK) {
                    findings.put("heat activates: " + item.getRegisteredName(), "is raw plant and can be eaten or drunk");
                }
            }
        }
        registries.registryOrThrow(Registries.CONFIGURED_FEATURE).entrySet().forEach(entry -> {
            if (Sweep.ours(entry.getKey().location())
                    && entry.getValue().getFeatures().anyMatch(feature -> feature.feature() == Feature.FLOWER)) {
                findings.put("flower feature: " + entry.getKey().location(), "is or holds a Feature.FLOWER — use RANDOM_PATCH");
            }
        });
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Sweep.ours(id)) continue;
            BlockState state = block.defaultBlockState();
            boolean twoHigh = state.getProperties().stream().anyMatch(property -> property.getName().equals("half")
                    || property.getName().equals("segment"));
            if (twoHigh && state.is(BlockTags.ENDERMAN_HOLDABLE)) {
                findings.put("enderman: " + id, "is a plant of more than one block, in #minecraft:enderman_holdable");
            }
            for (Property<?> property : state.getProperties()) {
                if (property instanceof BooleanProperty flag && state.getValue(flag)) {
                    findings.put("default false: " + id + " " + flag.getName(), "defaults to true");
                }
            }
        }
        Sweep.report(context, "The rules written down beside the code hold", findings, Map.of(
                "default false: hempdustry:hemp_bricks_wall up", "vanilla's WallBlock: a wall on its own stands as a post"));
        context.succeed();
    }

    /**
     * Every item of ours can be had in survival, starting from nothing a player did not find: what
     * chests, mobs, fishing, brushing and vanilla's own blocks drop (with what we add to them), and
     * what worldgen places; then anything a recipe makes from what can be had, and anything one of
     * our blocks drops once its item can be had and placed. A block dropping itself is no source, so
     * a block whose recipe is gone is a finding. What only code hands out is listed with the code.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyItemCanBeHadInSurvival(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        DynamicOps<JsonElement> json = world.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        Map<String, String> byCode = Map.of(
                "hempdustry:retted_hemp_stem", "a water cauldron rets hemp stems (ModCauldronBehaviors)",
                "hempdustry:washed_decarboxylated_hemp", "a water cauldron washes decarboxylated hemp (ModCauldronBehaviors)",
                "hempdustry:charas", "shears rubbing a ripe plant drop it (Defoliation)",
                "hempdustry:hempcrete_block", "hempcrete powder hardens into it in water (CustomConcreteBlock)");
        Set<String> had = new HashSet<>(byCode.keySet());
        Map<Block, Set<String>> ourBlockDrops = new HashMap<>();
        ReloadableServerRegistries.Holder lootTables = world.getServer().reloadableRegistries();
        for (ResourceLocation id : lootTables.getKeys(Registries.LOOT_TABLE)) {
            LootTable table = lootTables.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            Set<String> drops = ids(LootTable.DIRECT_CODEC.encodeStart(json, table).getOrThrow().toString());
            Block block = Sweep.ours(id) && id.getPath().startsWith("blocks/")
                    ? BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath().substring(7))).orElse(null)
                    : null;
            if (block == null) had.addAll(drops);
            else ourBlockDrops.put(block, drops);
        }
        // A block worldgen places can be broken where it stands.
        world.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).entrySet().forEach(feature -> {
            if (!Sweep.ours(feature.getKey().location())) return;
            for (String placed : ids(ConfiguredFeature.DIRECT_CODEC.encodeStart(json, feature.getValue()).getOrThrow().toString())) {
                BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(placed)).map(ourBlockDrops::get).ifPresent(had::addAll);
            }
        });
        List<Sample> samples = samples(world, true, new HashMap<>());
        for (boolean grew = true; grew; ) {
            grew = false;
            for (Map.Entry<Block, Set<String>> block : ourBlockDrops.entrySet()) {
                if (had.contains(BuiltInRegistries.ITEM.getKey(block.getKey().asItem()).toString())) grew |= had.addAll(block.getValue());
            }
            for (Sample sample : samples) {
                boolean supplied = true;
                for (int i = 0; i < sample.input().size(); i++) {
                    ResourceLocation needed = BuiltInRegistries.ITEM.getKey(sample.input().getItem(i).getItem());
                    supplied &= sample.input().getItem(i).isEmpty() || !Sweep.ours(needed) || had.contains(needed.toString());
                }
                if (supplied) {
                    grew |= had.add(BuiltInRegistries.ITEM.getKey(craft(sample.recipe().value(), sample.input(), world).getItem()).toString());
                    if (sample.recipe().value() instanceof BreakingRecipe breaking) {
                        for (ItemStack result : breaking.results()) {
                            grew |= had.add(BuiltInRegistries.ITEM.getKey(result.getItem()).toString());
                        }
                    }
                }
            }
        }
        Map<String, String> findings = new TreeMap<>();
        int items = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!Sweep.ours(id)) continue;
            items++;
            if (!had.contains(id.toString()) || byCode.containsKey(id.toString())) {
                findings.put(id.toString(), "nothing a player can find or make leads to it");
            }
        }
        Sweep.atLeast(context, "items", items, 100);
        Sweep.report(context, "Every item of ours can be had in survival", findings, byCode);
        context.succeed();
    }

    /** Every id of ours named anywhere in {@code text}. */
    private static Set<String> ids(String text) {
        Set<String> found = new HashSet<>();
        Matcher named = Pattern.compile("hempdustry:[a-z0-9_/.]+").matcher(text);
        while (named.find()) found.add(named.group());
        return found;
    }

    // ----- recipes -----

    private record Sample(RecipeHolder<?> recipe, RecipeInput input) {
        String describe() {
            List<String> items = new ArrayList<>();
            for (int i = 0; i < input.size(); i++) {
                if (!input.getItem(i).isEmpty()) items.add(BuiltInRegistries.ITEM.getKey(input.getItem(i).getItem()).toString());
            }
            return items.toString();
        }
    }

    /**
     * An input every recipe of ours accepts, built from its own ingredients — with {@code everyChoice},
     * one more for each other item a slot's ingredient takes. A recipe the sweep cannot build an input
     * for is a finding, so a new kind of recipe fails here until the sweep is taught it.
     */
    private static List<Sample> samples(ServerLevel world, boolean everyChoice, Map<String, String> findings) {
        List<Sample> samples = new ArrayList<>();
        for (RecipeHolder<?> entry : world.getServer().getRecipeManager().getRecipes()) {
            ResourceLocation id = entry.id();
            if (!Sweep.ours(id)) continue;
            Recipe<?> recipe = entry.value();
            List<List<ItemStack>> slots = new ArrayList<>();
            if (recipe instanceof ShapedRecipe shaped) {
                for (Ingredient ingredient : shaped.getIngredients()) {
                    slots.add(ingredient.isEmpty() ? List.of(ItemStack.EMPTY) : choices(ingredient));
                }
                grids(entry, shaped.getWidth(), shaped.getHeight(), slots, everyChoice, samples, findings);
            } else if (recipe instanceof ShapelessRecipe shapeless) {
                for (Ingredient ingredient : shapeless.getIngredients()) slots.add(choices(ingredient));
                grids(entry, 3, 3, slots, everyChoice, samples, findings);
            } else if (recipe instanceof PackingRecipe) {
                // A special recipe lists no ingredients; the rows the recipe viewers draw are every load it packs.
                for (ViewerRecipes.Packing row : ViewerRecipes.packing(world.getRecipeManager(), world.registryAccess())) {
                    grids(entry, 3, 3, new ArrayList<>(row.inputs()), everyChoice, samples, findings);
                }
            } else if (recipe instanceof StashJarUpgradeRecipe) {
                // Special too: the viewers' rows are each step, a jar in a ring of eight.
                for (ViewerRecipes.Upgrade row : ViewerRecipes.stashJarUpgrades(world.getRecipeManager(), world.registryAccess())) {
                    grids(entry, 3, 3, new ArrayList<>(row.inputs()), everyChoice, samples, findings);
                }
            } else if (recipe instanceof SmithingRecipe smithing) {
                // Template, base and addition, each slot's first choice, and with everyChoice one input per
                // other item a slot takes. This version's smithing recipe names its slots only by a test.
                List<List<ItemStack>> parts = List.of(takes(smithing::isTemplateIngredient),
                        takes(smithing::isBaseIngredient), takes(smithing::isAdditionIngredient));
                if (parts.stream().anyMatch(List::isEmpty)) {
                    findings.putIfAbsent(id.toString(), "has an ingredient nothing satisfies");
                    continue;
                }
                samples.add(new Sample(entry, new SmithingRecipeInput(parts.get(0).getFirst(), parts.get(1).getFirst(),
                        parts.get(2).getFirst())));
                for (int i = 0; everyChoice && i < 3; i++) {
                    for (ItemStack other : parts.get(i).subList(1, parts.get(i).size())) {
                        ItemStack[] three = {parts.get(0).getFirst(), parts.get(1).getFirst(), parts.get(2).getFirst()};
                        three[i] = other;
                        samples.add(new Sample(entry, new SmithingRecipeInput(three[0], three[1], three[2])));
                    }
                }
            } else if (recipe instanceof AbstractCookingRecipe || recipe instanceof SingleItemRecipe
                    || recipe instanceof DecarboxylatingRecipe || recipe instanceof PressingRecipe
                    || recipe instanceof InfusingRecipe || recipe instanceof SiftingRecipe
                    || recipe instanceof BreakingRecipe || recipe instanceof MixingRecipe) {
                for (Ingredient ingredient : recipe.getIngredients()) {
                    List<ItemStack> choices = choices(ingredient);
                    if (choices.isEmpty()) findings.putIfAbsent(id.toString(), "has an ingredient nothing satisfies");
                    for (ItemStack choice : everyChoice ? choices : choices.subList(0, Math.min(1, choices.size()))) {
                        samples.add(new Sample(entry, new SingleRecipeInput(choice)));
                    }
                    if (!everyChoice) break;
                }
            } else {
                findings.put(id.toString(), recipe.getClass().getSimpleName()
                        + " is a kind of recipe the sweep cannot build an input for: teach samples() its shape");
            }
        }
        return samples;
    }

    private static List<ItemStack> choices(Ingredient ingredient) {
        // A chemotype ingredient takes its items only stamped with its chemotype.
        Optional<ChemotypeIngredient> chemotype = ChemotypeIngredient.in(ingredient);
        if (chemotype.isPresent()) {
            return chemotype.get().stacks().stream().limit(CHOICES).map(ItemStack::copy).toList();
        }
        // An Ingredient over a tag nobody filled shows a barrier ("Empty Tag"), which is no choice.
        return Arrays.stream(ingredient.getItems()).filter(stack -> !stack.is(Items.BARRIER))
                .limit(CHOICES).map(stack -> new ItemStack(stack.getItem())).toList();
    }

    /** Every item a smithing slot's test takes, or the empty slot when it takes no item and nothing. */
    private static List<ItemStack> takes(Predicate<ItemStack> slot) {
        List<ItemStack> out = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (!stack.isEmpty() && slot.test(stack) && out.size() < CHOICES) out.add(stack);
        }
        if (out.isEmpty() && slot.test(ItemStack.EMPTY)) out.add(ItemStack.EMPTY);
        return out;
    }

    /** The grid made of each slot's first choice, and with {@code everyChoice} a grid per other choice. */
    private static void grids(RecipeHolder<?> entry, int width, int height, List<List<ItemStack>> slots,
                              boolean everyChoice, List<Sample> into, Map<String, String> findings) {
        while (slots.size() < width * height) slots.add(List.of(ItemStack.EMPTY));
        List<ItemStack> first = new ArrayList<>();
        for (List<ItemStack> slot : slots) {
            if (slot.isEmpty()) {
                findings.putIfAbsent(entry.id().toString(), "has an ingredient nothing satisfies");
                return;
            }
            first.add(slot.getFirst());
        }
        into.add(new Sample(entry, CraftingInput.of(width, height, first)));
        if (!everyChoice) return;
        for (int i = 0; i < slots.size(); i++) {
            for (ItemStack other : slots.get(i).subList(1, slots.get(i).size())) {
                List<ItemStack> grid = new ArrayList<>(first);
                grid.set(i, other);
                into.add(new Sample(entry, CraftingInput.of(width, height, grid)));
            }
        }
    }

    /** The same input with every stackable item doubled, or null if nothing in it stacks. */
    private static RecipeInput stacked(RecipeInput input) {
        if (input instanceof SingleRecipeInput single) {
            return single.item().getMaxStackSize() > 1 ? new SingleRecipeInput(single.item().copyWithCount(2)) : null;
        }
        if (input instanceof SmithingRecipeInput smithing) {
            ItemStack[] three = {smithing.template(), smithing.base(), smithing.addition()};
            boolean any = false;
            for (int i = 0; i < 3; i++) {
                if (!three[i].isEmpty() && three[i].getMaxStackSize() > 1) {
                    three[i] = three[i].copyWithCount(2);
                    any = true;
                }
            }
            return any ? new SmithingRecipeInput(three[0], three[1], three[2]) : null;
        }
        CraftingInput grid = (CraftingInput) input;
        boolean any = false;
        List<ItemStack> doubled = new ArrayList<>();
        for (ItemStack stack : grid.items()) {
            boolean grows = !stack.isEmpty() && stack.getMaxStackSize() > 1;
            any |= grows;
            doubled.add(grows ? stack.copyWithCount(2) : stack);
        }
        return any ? CraftingInput.of(grid.width(), grid.height(), doubled) : null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean matches(Recipe<?> recipe, RecipeInput input, ServerLevel world) {
        return ((Recipe) recipe).matches(input, world);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ItemStack craft(Recipe<?> recipe, RecipeInput input, ServerLevel world) {
        return ((Recipe) recipe).assemble(input, world.registryAccess());
    }

    private static boolean sameStacks(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (!ItemStack.matches(a.get(i), b.get(i))) return false;
        return true;
    }

    // ----- config -----

    /** Where {@link #everyConfigExtremeKeepsTheNumbersSane} puts every setting. */
    private enum Extreme {
        // The sentinels are what the log gate in build.gradle lets through as a clamp warning.
        BOTTOM("at the bottom of its range", -1_000_000_000, -1.0E9),
        HAIR("a hair above zero", null, 1.0E-9),
        TOP("at the top of its range", 1_000_000_000, 1.0E9);

        private final String description;
        private final Integer whole;
        private final double fraction;

        Extreme(String description, Integer whole, double fraction) {
            this.description = description;
            this.whole = whole;
            this.fraction = fraction;
        }

        /** The default config with every number replaced; whole-number settings keep theirs at {@link #HAIR}. */
        JsonElement over(JsonElement json) {
            if (json.isJsonObject()) {
                JsonObject out = new JsonObject();
                json.getAsJsonObject().entrySet().forEach(e -> out.add(e.getKey(), over(e.getValue())));
                return out;
            }
            if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isNumber()) return json;
            if (json.getAsNumber() instanceof Integer) return whole == null ? json : new JsonPrimitive(whole);
            return new JsonPrimitive(fraction);
        }
    }

    /** The numbers the settings feed, read from the config the game is running. */
    private record Numbers(List<MobEffectInstance> effects, int duration, int cooldown, double growth,
                           int onset, int greenOutOneIn, int infuserMin, int infuserFull) {
        static Numbers now(ServerLevel world) {
            List<MobEffectInstance> effects = new ArrayList<>();
            java.util.Random random = new java.util.Random(20261008L);
            for (Holder.Reference<Strain> strain : Strain.all(world.registryAccess())) {
                for (int dose = 1; dose <= 3; dose++) {
                    SmokeContents load = SmokeContents.of(strain, dose);
                    effects.addAll(EffectPolicy.filter(load.effects(900, false, random), load.buffBonus()));
                }
            }
            for (int tier = 1; tier <= EdibleEffects.MAX_TIER; tier++) {
                for (Quality quality : Quality.values()) {
                    EdibleEffects.bundle(EdibleBundle.BUILT_IN, tier, quality, 0).forEach(dose -> effects.add(dose.effect()));
                }
            }
            return new Numbers(effects, EffectPolicy.duration(900), EffectPolicy.cooldown(100),
                    HempGrowth.chance(25.0F, 3.0F, HempdustryConfig.get().world().cropGrowthMultiplier()),
                    EffectPolicy.onset(600, 200, 1200), EffectPolicy.greenOutChanceOneIn(20),
                    InfuserBlockEntity.minTime(), InfuserBlockEntity.fullTime());
        }
    }

    /** A setting turned down may weaken what it feeds, or leave it; never strengthen it — and up, the reverse. */
    private static void checkWay(Map<String, String> findings, String where, String what, double normal, double at, boolean down) {
        if (at < 0 || (down ? at > normal : at < normal)) {
            findings.putIfAbsent(where + " " + what, "was " + normal + " at the defaults and is " + at);
        }
    }

    // ----- blocks -----

    /** Every block of ours whose default state has a block entity, the ones that reuse vanilla's included. */
    private static List<Block> blocksWithEntities() {
        List<Block> blocks = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (Sweep.ours(BuiltInRegistries.BLOCK.getKey(block)) && block.defaultBlockState().hasBlockEntity()) blocks.add(block);
        }
        return blocks;
    }

    /** Every stack lying on the ground around {@code pos}, picked up so the next block starts clean. */
    private static List<ItemStack> take(ServerLevel world, BlockPos pos) {
        List<ItemStack> found = new ArrayList<>();
        for (ItemEntity drop : world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3), entity -> true)) {
            found.add(drop.getItem());
            drop.discard();
        }
        return found;
    }

    // ----- codecs -----

    /** What is wrong with {@code value} after an encode and a decode through {@code codec}, or null. */
    private static <T, F> String roundTrip(Codec<T> codec, DynamicOps<F> ops, T value, java.util.function.BiPredicate<T, T> same) {
        DataResult<F> encoded = codec.encodeStart(ops, value);
        if (encoded.isError()) return "does not encode: " + encoded.error().orElseThrow().message();
        DataResult<T> decoded = codec.parse(ops, encoded.getOrThrow());
        if (decoded.isError()) return "does not decode what it wrote: " + decoded.error().orElseThrow().message();
        return same.test(value, decoded.getOrThrow()) ? null : "comes back different: " + encoded.getOrThrow();
    }

    /** Round-trips every entry of one of our dynamic registries through its codec; returns how many. */
    private static <T> int roundTripRegistry(RegistryDataLoader.RegistryData<T> entry, RegistryAccess registries,
                                             DynamicOps<JsonElement> json, Map<String, String> findings) {
        Registry<T> registry = registries.registryOrThrow(entry.key());
        Codec<T> codec = entry.elementCodec();
        for (Map.Entry<ResourceKey<T>, T> element : registry.entrySet()) {
            // Compared as what they encode to: an entry need not have a value-based equals.
            DataResult<JsonElement> first = codec.encodeStart(json, element.getValue());
            String problem = first.isError() ? "does not encode: " + first.error().orElseThrow().message()
                    : codec.parse(json, first.getOrThrow()).flatMap(back -> codec.encodeStart(json, back))
                    .mapOrElse(again -> again.equals(first.getOrThrow()) ? null : "comes back as " + again,
                            error -> "does not decode what it wrote: " + error.message());
            if (problem != null) findings.put(element.getKey().location() + " (" + entry.key().location() + ")", problem);
        }
        return registry.entrySet().size();
    }

    private static TagKey<?> tagIn(Field field) {
        try {
            field.setAccessible(true);
            return (TagKey<?>) field.get(null);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static <T> int size(RegistryAccess registries, TagKey<T> tag) {
        return registries.registryOrThrow(tag.registry()).getTag(tag).map(list -> list.size()).orElse(0);
    }

    private static String describe(ItemStack stack) {
        return stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem()) + stack.getComponentsPatch();
    }

    /** The channel count in an Ogg Vorbis file's identification header, or -1 if there is none. */
    private static int channels(byte[] ogg) {
        for (int i = 0; i + 11 < ogg.length && i < 512; i++) {
            if (ogg[i] == 1 && ogg[i + 1] == 'v' && ogg[i + 2] == 'o' && ogg[i + 3] == 'r' && ogg[i + 4] == 'b'
                    && ogg[i + 5] == 'i' && ogg[i + 6] == 's') {
                return ogg[i + 11];
            }
        }
        return -1;
    }

    /**
     * Every model element of ours that glows carries its level for both loaders: {@code light_emission}, which this
     * Minecraft does not read, beside NeoForge's {@code neoforge_data} {@code block_light}/{@code sky_light} at the
     * same level, and a texture Fabric's glowing models know ({@link GlowingParts#TEXTURES}). A glowing element whose
     * texture is not listed is drawn dark on Fabric only, which no test of the server sees.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyGlowingPartGlowsOnBothLoaders(GameTestHelper context) {
        String dir = "assets/hempdustry/models/block/";
        Map<String, JsonObject> models = new TreeMap<>();
        Sweep.modFiles().forEach((path, file) -> {
            if (path.startsWith(dir) && path.endsWith(".json")) {
                models.put("hempdustry:block/" + path.substring(dir.length(), path.length() - 5), Sweep.json(file).getAsJsonObject());
            }
        });
        Map<String, String> findings = new TreeMap<>();
        java.util.Set<net.minecraft.resources.ResourceLocation> seen = new java.util.HashSet<>();
        int glowing = 0;
        for (Map.Entry<String, JsonObject> model : models.entrySet()) {
            JsonObject json = model.getValue();
            if (!json.has("elements")) continue;
            int index = 0;
            for (JsonElement element : json.getAsJsonArray("elements")) {
                JsonObject e = element.getAsJsonObject();
                String where = model.getKey() + " element " + index++;
                int level = e.has("light_emission") ? e.get("light_emission").getAsInt() : 0;
                JsonObject neo = e.has("neoforge_data") ? e.getAsJsonObject("neoforge_data") : new JsonObject();
                int block = neo.has("block_light") ? neo.get("block_light").getAsInt() : 0;
                int sky = neo.has("sky_light") ? neo.get("sky_light").getAsInt() : 0;
                if (block != level || sky != level) {
                    findings.put(where, "light_emission " + level + " but neoforge_data block " + block + ", sky " + sky);
                }
                if (level > 0) glowing++;
                for (Map.Entry<String, JsonElement> face : e.getAsJsonObject("faces").entrySet()) {
                    String texture = face.getValue().getAsJsonObject().get("texture").getAsString();
                    List<String> resolved = resolve(models, model.getKey(), texture);
                    if (resolved.isEmpty() && level > 0) findings.put(where + " " + face.getKey(), texture + " names no texture");
                    float top = topRow(e, face.getKey(), face.getValue().getAsJsonObject());
                    for (String id : resolved) {
                        net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(id);
                        if (level > 0) seen.add(rl);
                        int fabric = GlowingParts.level(rl, top);
                        if (fabric != level) {
                            findings.put(where + " " + face.getKey(), id + " glows at " + level + " on NeoForge and at "
                                    + fabric + " on Fabric");
                        }
                    }
                }
            }
        }
        for (net.minecraft.resources.ResourceLocation listed : GlowingParts.TEXTURES) {
            if (!seen.contains(listed)) findings.put(listed.toString(), "listed as glowing, and no glowing element draws it");
        }
        Sweep.atLeast(context, "glowing elements", glowing, 11);
        Sweep.report(context, "Every glowing part glows on both loaders", findings, Map.of());
        context.succeed();
    }

    /**
     * The topmost texel row a model face reads: its {@code uv}, or the one the game gives a face without (the element's
     * bounds on that face's plane, rows counted down from its top).
     */
    private static float topRow(JsonObject element, String direction, JsonObject face) {
        if (face.has("uv")) {
            JsonArray uv = face.getAsJsonArray("uv");
            return Math.min(uv.get(1).getAsFloat(), uv.get(3).getAsFloat());
        }
        JsonArray from = element.getAsJsonArray("from");
        JsonArray to = element.getAsJsonArray("to");
        return switch (direction) {
            case "up" -> from.get(2).getAsFloat();
            case "down" -> 16.0F - to.get(2).getAsFloat();
            default -> 16.0F - to.get(1).getAsFloat();
        };
    }

    /**
     * What {@code texture} names in {@code model}: one id when the model or a parent defines it, else one per child
     * model (any depth) that does, as a parent such as {@code crop_glow} leaves its texture to its children.
     */
    private static List<String> resolve(Map<String, JsonObject> models, String model, String texture) {
        String found = lookUp(models, model, texture, 0);
        if (found != null) return List.of(found);
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, JsonObject> child : models.entrySet()) {
            JsonObject json = child.getValue();
            if (json.has("parent") && model.equals(qualified(json.get("parent").getAsString()))) {
                out.addAll(resolve(models, child.getKey(), texture));
            }
        }
        return out;
    }

    /** {@code texture} followed through {@code #} references in {@code model} and its parents, or null. */
    private static String lookUp(Map<String, JsonObject> models, String model, String texture, int depth) {
        if (!texture.startsWith("#")) return qualified(texture);
        if (depth > 16) return null;
        String key = texture.substring(1);
        for (String at = model; at != null; ) {
            JsonObject json = models.get(at);
            if (json == null) return null;
            if (json.has("textures") && json.getAsJsonObject("textures").has(key)) {
                return lookUp(models, model, json.getAsJsonObject("textures").get(key).getAsString(), depth + 1);
            }
            at = json.has("parent") ? qualified(json.get("parent").getAsString()) : null;
        }
        return null;
    }

    private static String qualified(String id) {
        return id.contains(":") ? id : "minecraft:" + id;
    }
}
