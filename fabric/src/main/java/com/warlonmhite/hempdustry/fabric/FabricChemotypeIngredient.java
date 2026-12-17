package com.warlonmhite.hempdustry.fabric;

import com.mojang.serialization.MapCodec;
import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** {@link ChemotypeIngredient} as Fabric API's custom ingredient ({@code "fabric:type": "hempdustry:chemotype"}). */
public record FabricChemotypeIngredient(ChemotypeIngredient rule) implements CustomIngredient {

    public static final CustomIngredientSerializer<FabricChemotypeIngredient> SERIALIZER = new CustomIngredientSerializer<>() {
        private final MapCodec<FabricChemotypeIngredient> codec =
                ChemotypeIngredient.MAP_CODEC.xmap(FabricChemotypeIngredient::new, FabricChemotypeIngredient::rule);
        private final StreamCodec<RegistryFriendlyByteBuf, FabricChemotypeIngredient> streamCodec =
                ChemotypeIngredient.STREAM_CODEC.map(FabricChemotypeIngredient::new, FabricChemotypeIngredient::rule);

        @Override
        public Identifier getIdentifier() {
            return ChemotypeIngredient.ID;
        }

        @Override
        public MapCodec<FabricChemotypeIngredient> getCodec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FabricChemotypeIngredient> getPacketCodec() {
            return streamCodec;
        }
    };

    @Override
    public boolean test(ItemStack stack) {
        return rule.test(stack);
    }

    @Override
    public Stream<Holder<Item>> getMatchingItems() {
        return rule.itemHolders();
    }

    @Override
    public boolean requiresTesting() {
        return true;
    }

    @Override
    public CustomIngredientSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public SlotDisplay toDisplay() {
        return rule.display();
    }
}
