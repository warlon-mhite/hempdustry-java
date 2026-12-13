package com.warlonmhite.hempdustry.fabric;

import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** {@link ChemotypeIngredient} as Fabric API's custom ingredient ({@code "fabric:type": "hempdustry:chemotype"}). */
public record FabricChemotypeIngredient(ChemotypeIngredient rule) implements CustomIngredient {

    public static final CustomIngredientSerializer<FabricChemotypeIngredient> SERIALIZER = new CustomIngredientSerializer<>() {
        @Override
        public ResourceLocation getIdentifier() {
            return ChemotypeIngredient.ID;
        }

        @Override
        public FabricChemotypeIngredient read(JsonObject json) {
            return new FabricChemotypeIngredient(ChemotypeIngredient.read(json));
        }

        @Override
        public void write(JsonObject json, FabricChemotypeIngredient ingredient) {
            ingredient.rule.write(json);
        }

        @Override
        public FabricChemotypeIngredient read(FriendlyByteBuf buf) {
            return new FabricChemotypeIngredient(ChemotypeIngredient.read(buf));
        }

        @Override
        public void write(FriendlyByteBuf buf, FabricChemotypeIngredient ingredient) {
            ingredient.rule.write(buf);
        }
    };

    @Override
    public boolean test(ItemStack stack) {
        return rule.test(stack);
    }

    @Override
    public List<ItemStack> getMatchingStacks() {
        return rule.stacks();
    }

    @Override
    public boolean requiresTesting() {
        return true;
    }

    @Override
    public CustomIngredientSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
