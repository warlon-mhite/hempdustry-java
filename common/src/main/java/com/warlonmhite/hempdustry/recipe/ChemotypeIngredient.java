package com.warlonmhite.hempdustry.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.component.ModComponents;
import com.warlonmhite.hempdustry.platform.Services;
import com.warlonmhite.hempdustry.strain.Chemotype;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * An ingredient that takes its items only of one chemotype: a CBD leaf, and never a THC one.
 *
 * <p>A furnace recipe writes its result, and a machine of another mod may copy that written result
 * rather than assemble it (Mekanism's smelter, Create's fan, Thermal's furnace, a cooking mod's oven).
 * One recipe for every leaf could only write one chemotype, so a CBD leaf came out THC scorched hemp in
 * those. With one recipe per chemotype, each taking only its own and writing its own, every machine that
 * tests the ingredient and copies the result is right without knowing anything about the mod.
 *
 * <p>The chemotype is the stack's stamp, and no stamp is THC-dominant. A bud carries none, since its
 * strain decides it and an ingredient has no registries to ask the strain; each bud has a furnace recipe
 * of its own anyway. The items it shows are stamped with the chemotype, so a recipe viewer's tooltip
 * names it.
 *
 * <p>Each loader keeps its own kind of custom ingredient, registered under {@link #ID}; this record is
 * the rule they share ({@link com.warlonmhite.hempdustry.platform.Platform#chemotypeIngredient}). The
 * mod's recipes name it with a {@code chemotype} field of their own serializer, so one file loads on
 * both loaders; a datapack may also write it the loader's way.
 */
public record ChemotypeIngredient(List<Item> items, Chemotype chemotype) {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "chemotype");

    public static final MapCodec<ChemotypeIngredient> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().listOf(1, Integer.MAX_VALUE).fieldOf("items").forGetter(ChemotypeIngredient::items),
            Chemotype.CODEC.fieldOf("chemotype").forGetter(ChemotypeIngredient::chemotype)
    ).apply(instance, ChemotypeIngredient::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChemotypeIngredient> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list()), ChemotypeIngredient::items,
            Chemotype.PACKET_CODEC, ChemotypeIngredient::chemotype,
            ChemotypeIngredient::new);

    /**
     * {@code base}'s items, taken only of {@code chemotype}. Read once, so {@code base} names its items one
     * by one: a tag is not bound yet while recipes load.
     */
    public static Ingredient of(Ingredient base, Chemotype chemotype) {
        return new ChemotypeIngredient(Arrays.stream(base.getItems()).map(ItemStack::getItem).distinct().toList(),
                chemotype).toIngredient();
    }

    /** The rule inside {@code ingredient}, when it is one of these. */
    public static Optional<ChemotypeIngredient> in(Ingredient ingredient) {
        return Services.PLATFORM.chemotypeIngredientOf(ingredient);
    }

    public boolean test(ItemStack stack) {
        return !stack.isEmpty() && items.contains(stack.getItem()) && Chemotype.of(stack) == chemotype;
    }

    /** Each item as it is taken: stamped with the chemotype, which THC-dominant never writes. */
    public List<ItemStack> stacks() {
        return items.stream().map(item -> {
            ItemStack stack = new ItemStack(item);
            if (chemotype != Chemotype.THC_DOMINANT) {
                stack.set(ModComponents.CHEMOTYPE, chemotype);
            }
            return stack;
        }).toList();
    }

    /** The loader's ingredient that holds this rule. */
    public Ingredient toIngredient() {
        return Services.PLATFORM.chemotypeIngredient(this);
    }
}
