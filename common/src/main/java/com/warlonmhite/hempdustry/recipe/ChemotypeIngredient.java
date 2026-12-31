package com.warlonmhite.hempdustry.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Chemotype;
import com.warlonmhite.hempdustry.strain.internal.Chemotypes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import com.google.common.collect.ImmutableList;
import java.util.stream.Collectors;
import com.github.bsideup.jabel.Desugar;
import net.minecraft.core.Registry;

/**
 * An ingredient that takes its items only of one chemotype: a CBD leaf, and never a THC one.
 *
 * <p>A furnace recipe writes its result, and a machine of another mod may copy that written result
 * rather than assemble it (Mekanism's smelter, Create's fan, Thermal's furnace, a cooking mod's oven).
 * One recipe for every leaf could only write one chemotype, so a CBD leaf came out THC scorched hemp in
 * those. With one recipe per chemotype, each taking only its own and writing its own, every machine that
 * tests the ingredient and copies the result is right without knowing anything about the mod.
 *
 * <p>The chemotype is the stack's stamp, and no stamp is THC-dominant, which no ingredient that asks for a tag
 * could say. A bud carries none, since its strain decides it and an ingredient has no registries to ask the strain;
 * each bud has a furnace recipe of its own anyway. The items it shows are stamped with the chemotype, so a recipe
 * viewer's tooltip names it.
 *
 * <p>Each loader keeps its own kind of custom ingredient, registered under {@link #ID}; this record is
 * the rule they share ({@link com.warlonmhite.hempdustry.platform.Platform#chemotypeIngredient}). The
 * mod's furnace recipes name it with a {@code chemotype} field of their own serializer; a recipe for another
 * mod's machine writes it with both loaders' keys, Forge's {@code type} and Fabric API's {@code fabric:type}, and a
 * datapack may do the same.
 */
@Desugar
public record ChemotypeIngredient(List<Item> items, Chemotype chemotype) {

    public static final ResourceLocation ID = new ResourceLocation(Hempdustry.MOD_ID, "chemotype");

    public ChemotypeIngredient {
        items = ImmutableList.copyOf(items);
        if (items.isEmpty()) {
            throw new IllegalArgumentException("a chemotype ingredient names no item");
        }
    }

    /** {@code {"items": ["…"], "chemotype": "…"}}, beside the loader's own key. */
    public static ChemotypeIngredient read(JsonObject json) {
        List<Item> items = new ArrayList<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(json, "items")) {
            String id = GsonHelper.convertToString(element, "item");
            ResourceLocation key = ResourceLocation.tryParse(id);
            items.add(Optional.ofNullable(key).flatMap(Registry.ITEM::getOptional)
                    .orElseThrow(() -> new JsonSyntaxException("Unknown item '" + id + "'")));
        }
        if (items.isEmpty()) {
            throw new JsonSyntaxException("items is empty: a chemotype ingredient names at least one");
        }
        return new ChemotypeIngredient(items, chemotype(json));
    }

    /** The {@code chemotype} field of {@code json}, one of the five names. */
    static Chemotype chemotype(JsonObject json) {
        String name = GsonHelper.getAsString(json, "chemotype");
        return Arrays.stream(Chemotype.values()).filter(value -> value.getSerializedName().equals(name)).findFirst()
                .orElseThrow(() -> new JsonSyntaxException("Unknown chemotype '" + name + "'"));
    }

    public void write(JsonObject json) {
        JsonArray names = new JsonArray();
        for (Item item : items) {
            names.add(Registry.ITEM.getKey(item).toString());
        }
        json.add("items", names);
        json.addProperty("chemotype", chemotype.getSerializedName());
    }

    public static ChemotypeIngredient read(FriendlyByteBuf buf) {
        List<Item> items = new ArrayList<>();
        for (int left = buf.readVarInt(); left > 0; left--) {
            items.add(Registry.ITEM.byId(buf.readVarInt()));
        }
        return new ChemotypeIngredient(items, buf.readEnum(Chemotype.class));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(items.size());
        for (Item item : items) {
            buf.writeVarInt(Registry.ITEM.getId(item));
        }
        buf.writeEnum(chemotype);
    }

    /**
     * {@code base}'s items, taken only of {@code chemotype}. Read once, so {@code base} names its items one
     * by one: a tag is not bound yet while recipes load.
     */
    public static Ingredient of(Ingredient base, Chemotype chemotype) {
        return new ChemotypeIngredient(Arrays.stream(base.getItems()).map(ItemStack::getItem).distinct().collect(Collectors.toList()),
                chemotype).toIngredient();
    }

    /** The rule inside {@code ingredient}, when it is one of these. */
    public static Optional<ChemotypeIngredient> in(Ingredient ingredient) {
        return Services.PLATFORM.chemotypeIngredientOf(ingredient);
    }

    public boolean test(ItemStack stack) {
        return stack != null && !stack.isEmpty() && items.contains(stack.getItem()) && Chemotype.of(stack) == chemotype;
    }

    /** Each item as it is taken: stamped with the chemotype, which THC-dominant never writes. */
    public List<ItemStack> stacks() {
        return items.stream().map(item -> Chemotypes.stamp(new ItemStack(item), chemotype)).collect(Collectors.toList());
    }

    /** The loader's ingredient that holds this rule. */
    public Ingredient toIngredient() {
        return Services.PLATFORM.chemotypeIngredient(this);
    }
}
