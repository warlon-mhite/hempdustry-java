package com.warlonmhite.hempdustry.test;

import net.minecraft.network.chat.TranslatableComponent;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.balance.GrowClimate;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.compat.NoteCard;
import com.warlonmhite.hempdustry.compat.ViewerRecipes;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.item.custom.SmokeContents;
import com.warlonmhite.hempdustry.recipe.PackingRecipe;
import com.warlonmhite.hempdustry.recipe.StashJarUpgradeRecipe;
import com.warlonmhite.hempdustry.strain.Strain;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import com.warlonmhite.hempdustry.test.framework.GameTest;
import com.warlonmhite.hempdustry.test.framework.GameTestHelper;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.registry.DataRegistries;
import net.minecraft.network.chat.TextComponent;

/**
 * What a recipe viewer shows as packing is what the crafting grid does.
 *
 * <p>The packing rows are drawn from stacks the viewer model builds, not from the recipe, so
 * nothing else ties the two together: a moon rock drawn without its load, or a glass the bong slot
 * offers that the recipe would refuse, is a page that lies with every gate green. This packs every
 * row through the real {@link PackingRecipe}, once for each stack every slot offers.
 */
public final class ViewerGameTest {

    /**
     * A pack that removes packing or the Stash Jar's upgrade takes its rows out of the viewers. Both are
     * special recipes listing no ingredients, so their rows are drawn from the strains and the jars, and
     * without this they would go on showing a craft nothing makes. Each is taken out of the server's own
     * crafting recipes in turn; the other's rows stay.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void aRemovedSpecialRecipeTakesItsRows(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        List<CraftingRecipe> crafting = ImmutableList.copyOf(world.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING));
        context.assertFalse(ViewerRecipes.packing(DataRegistries.of(world), crafting).isEmpty(),
                "the viewers are shown no packing rows with every recipe in place");
        context.assertFalse(ViewerRecipes.stashJarUpgrades(DataRegistries.of(world), crafting).isEmpty(),
                "the viewers are shown no Stash Jar upgrades with every recipe in place");

        List<CraftingRecipe> noPacking = crafting.stream()
                .filter(recipe -> !(recipe instanceof PackingRecipe)).collect(Collectors.toList());
        context.assertTrue(noPacking.size() < crafting.size(), "the server holds no packing recipe, so this proves nothing");
        context.assertTrue(ViewerRecipes.packing(DataRegistries.of(world), noPacking).isEmpty(),
                "a pack removed hempdustry:packing and the viewers still show its rows");
        context.assertFalse(ViewerRecipes.stashJarUpgrades(DataRegistries.of(world), noPacking).isEmpty(),
                "removing packing took the Stash Jar's upgrades out too");

        List<CraftingRecipe> noUpgrade = crafting.stream()
                .filter(recipe -> !(recipe instanceof StashJarUpgradeRecipe)).collect(Collectors.toList());
        context.assertTrue(noUpgrade.size() < crafting.size(), "the server holds no Stash Jar upgrade, so this proves nothing");
        context.assertTrue(ViewerRecipes.stashJarUpgrades(DataRegistries.of(world), noUpgrade).isEmpty(),
                "a pack removed hempdustry:stash_jar_upgrade and the viewers still show its rows");
        context.assertFalse(ViewerRecipes.packing(DataRegistries.of(world), noUpgrade).isEmpty(),
                "removing the Stash Jar's upgrade took the packing rows out too");
        context.succeed();
    }

    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public void everyPackingRowIsARealCraft(GameTestHelper context) {
        ServerLevel world = context.getLevel();
        PackingRecipe packing = new PackingRecipe(new ResourceLocation("hempdustry", "packing"));
        List<ViewerRecipes.Packing> rows = ViewerRecipes.packing(world.getRecipeManager(), DataRegistries.of(world));
        context.assertFalse(rows.isEmpty(), "the viewers are shown no packing rows at all");

        int moonRockRows = 0;
        for (ViewerRecipes.Packing row : rows) {
            String id = row.id().toString();
            for (int slot = 0; slot < row.inputs().size(); slot++) {
                for (ItemStack offered : row.inputs().get(slot)) {
                    List<ItemStack> grid = new ArrayList<>();
                    for (int i = 0; i < 9; i++) {
                        grid.add(i >= row.inputs().size() ? ItemStack.EMPTY
                                : i == slot ? offered.copy() : row.inputs().get(i).get(0).copy());
                    }
                    CraftingInput input = CraftingInput.of(3, 3, grid);
                    context.assertTrue(packing.matches(input, world),
                            id + " is refused by the real recipe with " + offered.getHoverName().getString());
                    ItemStack packed = packing.assemble(input);
                    Line.equal(context, ModComponents.SMOKE_CONTENTS.get(row.output()),
                            ModComponents.SMOKE_CONTENTS.get(packed),
                            id + " shows a different load from the one it crafts");
                    Line.equal(context, ModComponents.CHARGES.get(row.output()), ModComponents.CHARGES.get(packed),
                            id + " shows a different bowl from the one it crafts");
                    if (slot == 0) {
                        context.assertTrue(packed.getItem() == offered.getItem(),
                                id + " packs " + offered.getHoverName().getString() + " into another item");
                    }
                }
            }
            if (row.inputs().stream().anyMatch(stacks -> stacks.get(0).getItem() == ModItems.MOON_ROCK)) {
                moonRockRows++;
            }
        }

        // One row per plant strain per coat: the coat is half of what a moon rock carries.
        long plants = Strain.all(DataRegistries.of(world)).stream()
                .filter(strain -> strain.value().wildFlower().isPresent()).count();
        Line.equal(context, (int) plants * 3, moonRockRows, "moon rock rows, one per plant and coat");
        context.assertTrue(rows.stream().anyMatch(row -> row.inputs().get(0).size() == ModItems.bongs().size()),
                "no bong row offers every glass");
        context.assertTrue(ModComponents.SMOKE_CONTENTS.getOrDefault(rows.get(0).output(), SmokeContents.EMPTY)
                        .entries().get(0).strain().value().wildFlower().isPresent(),
                "the packing rows open on a strain that never grew on a plant");
        context.succeed();
    }

    /**
     * Every viewer page's notes fit the room its category has for them. Both viewers size a category once, for
     * every page in it, so a note past the room is drawn over the next page: the resin line on the sifting,
     * wash and rubbing pages did that until their room was counted here.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyViewerNoteFitsItsPage(GameTestHelper context) {
        Map<ResourceLocation, List<ViewerRecipes.Entry>> pages = pages(context.getLevel());
        List<String> over = new ArrayList<>();
        int seen = 0;
        for (Map.Entry<ResourceLocation, List<ViewerRecipes.Entry>> page : pages.entrySet()) {
            int room = ViewerRecipes.noteLines(page.getKey());
            for (ViewerRecipes.Entry entry : page.getValue()) {
                seen++;
                if (entry.notes().size() > room) {
                    over.add(entry.id() + ": " + entry.notes().size() + " lines, room for " + room);
                }
            }
        }
        context.assertTrue(seen >= 20, "only " + seen + " viewer rows to measure");
        context.assertTrue(over.isEmpty(), "viewer notes past their page's room: " + over);
        context.succeed();
    }

    /**
     * In every locale, every viewer note breaks into lines a card inside REI's narrowest panel can hold, with no word
     * lost, moved or cut, and no number left at a line's end. REI sizes its panel from the middle of the open categories' widths, so a card as wide as its
     * longest note hung out of it, and the item list covered the end of the sentence. A letter is counted as 6 wide,
     * the widest a common letter of the game's font is.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void everyNoteFitsAPanelInEveryLocale(GameTestHelper context) {
        int room = NoteCard.MAX_WIDTH - 10;
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        int broken = 0;
        for (Map.Entry<String, java.nio.file.Path> file : Sweep.modFiles().entrySet()) {
            if (!file.getKey().startsWith("assets/hempdustry/lang/")) {
                continue;
            }
            String locale = file.getKey().substring(file.getKey().lastIndexOf('/') + 1);
            JsonObject lang = Sweep.json(file.getValue()).getAsJsonObject();
            for (List<ViewerRecipes.Entry> entries : pages(context.getLevel()).values()) {
                for (ViewerRecipes.Entry entry : entries) {
                    for (Component note : entry.notes()) {
                        // a locale still being translated falls back to English in the game
                        if (!lang.has(((TranslatableComponent) note).getKey())) {
                            continue;
                        }
                        String text = page(lang, note);
                        List<String> lines = NoteCard.wrap(new TextComponent(text), room, line -> line.length() * 6)
                                .stream().map(Component::getString).collect(Collectors.toList());
                        checked++;
                        broken += lines.size() > 1 ? 1 : 0;
                        if (lines.stream().anyMatch(line -> line.length() * 6 > room)) {
                            findings.put(locale + " " + entry.id(), "a line wider than the card: " + lines);
                        }
                        if (lines.subList(0, lines.size() - 1).stream().anyMatch(line -> line.matches(".* [0-9–]+"))) {
                            findings.put(locale + " " + entry.id(), "a number parted from the word it counts: " + lines);
                        }
                        if (!String.join(" ", lines).equals(text)) {
                            findings.put(locale + " " + entry.id(), "\"" + text + "\" became " + lines);
                        }
                    }
                }
            }
        }
        context.assertTrue(broken > 0, "no note was long enough to break, so this proves nothing");
        Sweep.atLeast(context, "viewer notes in the locales", checked, 200);
        Sweep.report(context, "Every viewer note fits a card inside REI's narrowest panel", findings, ImmutableMap.of());
        context.succeed();
    }

    /** Every category's rows, as the viewers are handed them. */
    private static Map<ResourceLocation, List<ViewerRecipes.Entry>> pages(ServerLevel world) {
        return ImmutableMap.<ResourceLocation, List<ViewerRecipes.Entry>>builder()
                .put(ViewerRecipes.DECARBOXYLATING, ViewerRecipes.decarboxylating(world.getRecipeManager(), DataRegistries.of(world)))
                .put(ViewerRecipes.INFUSING, ViewerRecipes.infusing(world.getRecipeManager()))
                .put(ViewerRecipes.PRESSING, ViewerRecipes.pressing(world.getRecipeManager()))
                .put(ViewerRecipes.CAULDRON, ViewerRecipes.cauldron())
                .put(ViewerRecipes.SIFTING, ViewerRecipes.sifting(world.getRecipeManager(), DataRegistries.of(world)))
                .put(ViewerRecipes.ICE_O_LATOR, ViewerRecipes.iceOLator(world.getRecipeManager(), DataRegistries.of(world)))
                .put(ViewerRecipes.WORLD, ViewerRecipes.world(DataRegistries.of(world)))
                .build();
    }

    /**
     * The Grow Fan's and the Dehumidifier's information pages take their reach from the grow climate: at the shipped
     * climate every English page reads as it was written with the numbers in it ("9 blocks ahead, 5 wide, down to 3
     * below", "9×9 and 2 blocks up and down"), and at a climate a pack moved (a fan 12 ahead, side 3, 4 below; a
     * Dehumidifier of reach 5, 1 below and 3 above) the pages say 12, 7 and 4, and 11×11 and 3. Every locale carrying
     * the two pages is formatted with the moved numbers and must show each one, with no placeholder left over.
     */
    @GameTest(template = HempdustryGameTests.EMPTY, timeoutTicks = 200)
    public static void theClimatePagesReadTheClimate(GameTestHelper context) {
        GrowClimate shipped = GrowClimate.of(DataRegistries.of(context.getLevel()));
        Map<String, JsonObject> locales = new TreeMap<>();
        for (Map.Entry<String, java.nio.file.Path> file : Sweep.modFiles().entrySet()) {
            if (file.getKey().startsWith("assets/hempdustry/lang/")) {
                locales.put(file.getKey().substring(file.getKey().lastIndexOf('/') + 1).replace(".json", ""),
                        Sweep.json(file.getValue()).getAsJsonObject());
            }
        }
        JsonObject english = locales.get("en_us");
        Map<Item, Component> pages = ViewerRecipes.info(DataRegistries.of(context.getLevel()));
        String fan = page(english, pages.get(ModBlocks.GROW_FAN.asItem()));
        String drier = page(english, pages.get(ModBlocks.DEHUMIDIFIER.asItem()));
        context.assertTrue(fan.contains("in front of it: 9 blocks ahead, 5 wide, down to 3 below."),
                "the Grow Fan's page at the shipped climate reads: " + fan);
        context.assertTrue(drier.contains("around it, 9×9 and 2 blocks up and down:"),
                "the Dehumidifier's page at the shipped climate reads: " + drier);

        GrowClimate moved = new GrowClimate(shipped.onsetOneIn(), shipped.spreadOneIn(), shipped.air(), shipped.humidity(),
                shipped.biome(), shipped.wetReach(), shipped.trimmed(), new GrowClimate.Fan(12, 3, 4, 1),
                new GrowClimate.Drier(5, 1, 3, shipped.dehumidifier().dries(), shipped.dehumidifier().stepsPerLevel()),
                shipped.uvcLamp(), shipped.stress(), shipped.boneMealFailsOneIn());
        Map<Item, Component> movedPages = ViewerRecipes.info(moved);
        Map<String, String> findings = new TreeMap<>();
        int checked = 0;
        for (Map.Entry<String, JsonObject> locale : locales.entrySet()) {
            for (Map.Entry<Item, List<String>> want : ImmutableMap.<Item, List<String>>of(ModBlocks.GROW_FAN.asItem(), ImmutableList.of("12", "7", "4"),
                    ModBlocks.DEHUMIDIFIER.asItem(), ImmutableList.of("11×11", "3")).entrySet()) {
                Component page = movedPages.get(want.getKey());
                String key = ((TranslatableComponent) page).getKey();
                if (!locale.getValue().has(key)) continue;
                checked++;
                String text = page(locale.getValue(), page);
                if (text.contains("%") || !want.getValue().stream().allMatch(text::contains)) {
                    findings.put(locale.getKey() + " " + key, text);
                }
            }
        }
        Sweep.atLeast(context, "climate pages in the locales", checked, 16);
        Sweep.report(context, "Every climate page shows the moved climate's numbers", findings, ImmutableMap.of());
        context.succeed();
    }

    /** {@code page} as {@code lang} formats it, the way the game fills a translation's arguments. */
    private static String page(JsonObject lang, Component page) {
        TranslatableComponent contents = (TranslatableComponent) page;
        return String.format(Locale.ROOT, lang.get(contents.getKey()).getAsString(), contents.getArgs());
    }
}
