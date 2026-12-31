package com.warlonmhite.hempdustry.forge;

import java.util.Collection;
import java.util.Collections;
import net.minecraft.core.Registry;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import org.jetbrains.annotations.Nullable;

/** {@link ChemotypeIngredient} as Forge's custom ingredient ({@code "type": "hempdustry:chemotype"}). */
public final class ForgeChemotypeIngredient extends Ingredient {

    public static final IIngredientSerializer<ForgeChemotypeIngredient> SERIALIZER = new IIngredientSerializer<ForgeChemotypeIngredient>() {
        @Override
        public ForgeChemotypeIngredient parse(FriendlyByteBuf buf) {
            return new ForgeChemotypeIngredient(ChemotypeIngredient.read(buf));
        }

        @Override
        public ForgeChemotypeIngredient parse(JsonObject json) {
            return new ForgeChemotypeIngredient(ChemotypeIngredient.read(json));
        }

        @Override
        public void write(FriendlyByteBuf buf, ForgeChemotypeIngredient ingredient) {
            ingredient.rule.write(buf);
        }
    };

    private final ChemotypeIngredient rule;

    public ForgeChemotypeIngredient(ChemotypeIngredient rule) {
        super(rule.stacks().stream().map(SingleItem::new));
        this.rule = rule;
    }

    public ChemotypeIngredient rule() {
        return rule;
    }

    @Override
    public boolean test(@Nullable ItemStack stack) {
        return rule.test(stack);
    }

    /** One stack of the rule's, as vanilla's own single-item value, whose constructor vanilla keeps to itself. */
    private static final class SingleItem implements Value {
        private final ItemStack stack;

        SingleItem(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public Collection<ItemStack> getItems() {
            return Collections.singleton(stack);
        }

        @Override
        public JsonObject serialize() {
            JsonObject json = new JsonObject();
            json.addProperty("item", Registry.ITEM.getKey(stack.getItem()).toString());
            return json;
        }
    }

    /** Not told by the item alone, so a shapeless grid tests every stack instead of counting items. */
    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IIngredientSerializer<ForgeChemotypeIngredient> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", ChemotypeIngredient.ID.toString());
        rule.write(json);
        return json;
    }
}
