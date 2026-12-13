package com.warlonmhite.hempdustry.forge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import org.jetbrains.annotations.Nullable;

/** {@link ChemotypeIngredient} as Forge's custom ingredient ({@code "type": "hempdustry:chemotype"}). */
public final class ForgeChemotypeIngredient extends AbstractIngredient {

    public static final IIngredientSerializer<ForgeChemotypeIngredient> SERIALIZER = new IIngredientSerializer<>() {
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
        super(rule.stacks().stream().map(ItemValue::new));
        this.rule = rule;
    }

    public ChemotypeIngredient rule() {
        return rule;
    }

    @Override
    public boolean test(@Nullable ItemStack stack) {
        return rule.test(stack);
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
