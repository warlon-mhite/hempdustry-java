package com.warlonmhite.hempdustry.neoforge;

import com.warlonmhite.hempdustry.recipe.ChemotypeIngredient;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/** {@link ChemotypeIngredient} as NeoForge's custom ingredient ({@code "neoforge:ingredient_type": "hempdustry:chemotype"}). */
public record NeoForgeChemotypeIngredient(ChemotypeIngredient rule) implements ICustomIngredient {

    public static final IngredientType<NeoForgeChemotypeIngredient> TYPE = new IngredientType<>(
            ChemotypeIngredient.MAP_CODEC.xmap(NeoForgeChemotypeIngredient::new, NeoForgeChemotypeIngredient::rule),
            ChemotypeIngredient.STREAM_CODEC.map(NeoForgeChemotypeIngredient::new, NeoForgeChemotypeIngredient::rule));

    @Override
    public boolean test(ItemStack stack) {
        return rule.test(stack);
    }

    @Override
    public Stream<Holder<Item>> items() {
        return rule.itemHolders();
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return TYPE;
    }

    @Override
    public SlotDisplay display() {
        return rule.display();
    }
}
