package com.warlonmhite.hempdustry.test;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.warlonmhite.hempdustry.component.StackRegistries;
import com.mojang.serialization.Lifecycle;
import com.warlonmhite.hempdustry.item.ModItemGroups;
import com.warlonmhite.hempdustry.loot.ModLootTableModifiers;
import com.warlonmhite.hempdustry.platform.Events;
import com.warlonmhite.hempdustry.strain.ModStrains;
import com.warlonmhite.hempdustry.strain.Strain;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import com.warlonmhite.hempdustry.registry.Holder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import com.warlonmhite.hempdustry.registry.HolderLookup;
import net.minecraft.core.Registry;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import com.warlonmhite.hempdustry.registry.DataRegistries;

/**
 * A datapack strain that reuses another strain's items must not break the creative tab.
 *
 * <p>The tab adds one seeds, buds and flower stack per strain, and the newer lines' vanilla throws on
 * a second identical stack ("Accidentally adding the same item stack twice"). Before 2.0.3 a strain
 * pointing at Purple Kush's items therefore crashed every creative client on pressing E, and took the
 * whole tab out of JEI. 1.16.5's tab does not throw, but it would list the buds twice, and the mod's
 * one fill is the same code on every line. The tab is common code, so a headless server can build it:
 * here it is built against the world's strains plus a copy of Purple Kush under another id, exactly
 * what such a pack adds.
 *
 * <p>And the buds still pack as Purple Kush. A dynamic registry has no defined order, so a lookup
 * that took whichever strain came first could pack them as the copy on one world load and as Purple
 * Kush on the next; the copy is listed first here so that lookup fails.
 *
 * <p>And a copy of Dud Weed beside it: the shipwreck's sport seeds are one loot pool per seed item, named by the
 * item, so two strains on one seed item must add that pool once.
 */
public final class DatapackStrainGameTest {

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aStrainReusingItemsKeepsTheTabWhole(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        HolderLookup.Provider real = DataRegistries.of(world);
        HolderLookup.RegistryLookup<Strain> loaded = real.lookupOrThrow(Strain.REGISTRY_KEY);
        Strain purpleKush = loaded.getOrThrow(ModStrains.INDICA).value();

        // Purple Kush's own definition through the codec a datapack goes through, under another id and
        // translation key (which keeps the record unequal to Purple Kush's); the items are the same.
        JsonObject json = Strain.CODEC.encodeStart(JsonOps.INSTANCE, purpleKush).getOrThrow(false, error -> { }).getAsJsonObject();
        json.addProperty("translation_key", "strain.hempdustry-gametest.copy");
        List<Holder.Reference<Strain>> strains = new ArrayList<>();
        strains.add(new Holder.Reference<>(ResourceKey.create(Strain.REGISTRY_KEY, new ResourceLocation("hempdustry-gametest", "copy")),
                Strain.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(false, error -> { })));
        JsonObject dud = Strain.CODEC.encodeStart(JsonOps.INSTANCE, loaded.getOrThrow(ModStrains.DUD_WEED).value())
                .getOrThrow(false, error -> { }).getAsJsonObject();
        dud.addProperty("translation_key", "strain.hempdustry-gametest.dud_copy");
        strains.add(new Holder.Reference<>(ResourceKey.create(Strain.REGISTRY_KEY, new ResourceLocation("hempdustry-gametest", "dud_copy")),
                Strain.CODEC.parse(JsonOps.INSTANCE, dud).getOrThrow(false, error -> { })));
        // Then the real strains, after the copy: a lookup that takes whichever comes first finds the copy.
        strains.addAll(loaded.listElements().collect(Collectors.toList()));

        HolderLookup.Provider withCopy = Lookups.with(real, Strain.REGISTRY_KEY, strains);

        // What a creative client does on opening the tab, with the lookup the tab is built from; on
        // the newer lines the duplicate throws from in here.
        List<List<ItemStack>> tab = new ArrayList<>();
        StackRegistries.with(withCopy, () -> tab.add(CreativeTab.tab()));

        long buds = tab.get(0).stream()
                .filter(stack -> stack.getItem() == purpleKush.buds())
                .count();
        Line.equal(context, buds, 1L, "the stacks of Purple Kush's buds in the tab");

        // And packing those buds packs Purple Kush, the strain they belong to, not the copy.
        context.assertTrue(Strain.fromBuds(withCopy, purpleKush.buds()).map(entry -> entry.is(ModStrains.INDICA)).orElse(false),
                "Purple Kush's buds pack as " + Strain.fromBuds(withCopy, purpleKush.buds()).map(entry -> entry.key().toString()).orElse("nothing"));

        // The shipwreck's pools under both copies: each name once, Dud Weed's seeds among them.
        List<String> pools = new ArrayList<>();
        ModLootTableModifiers.modify(BuiltInLootTables.SHIPWRECK_SUPPLY, true, withCopy, new Events.LootTableEditor() {
            @Override
            public void addPool(String name, LootPool.Builder pool) {
                pools.add(name);
            }

            @Override
            public void addToEveryPool(LootPoolEntryContainer.Builder<?> entry) {
            }
        });
        context.assertTrue(pools.contains("sport_seeds/hempdustry/dud_weed_seeds") && pools.size() == new HashSet<>(pools).size(),
                "the shipwreck's pools with a strain on Dud Weed's seeds: " + pools);
        context.succeed();
    }
}
