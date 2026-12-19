package com.warlonmhite.hempdustry.compat.botanypots;

import com.google.gson.JsonObject;
import com.warlonmhite.hempdustry.Hempdustry;
import net.darkhax.botanypots.data.recipes.crop.BasicCrop;
import net.darkhax.botanypots.data.recipes.crop.BasicCropSerializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * A strain in a Botany Pot: Botany Pots' own crop, read from the same fields, under a serializer of ours
 * ({@code hempdustry:potted_crop}). To a pot, to its hopper and to a recipe viewer it is one of the pot's crops.
 *
 * <p>The name keeps it out of what is done to {@code botanypots:crop} files in bulk. A modpack's script may walk
 * those and rebuild each for another machine from the item ids alone (All the Mods 9 does, for its greenhouse), and a
 * bud's tier is in its {@code nbt}: rebuilt without it a bud reads Dank, better than the Mids a pot gives.
 *
 * <p>This class names Botany Pots' own and is loaded only beside it.
 */
public final class PottedCrop extends BasicCrop {
    public static final ResourceLocation ID = new ResourceLocation(Hempdustry.MOD_ID, "potted_crop");

    private static final RecipeSerializer<PottedCrop> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public PottedCrop fromJson(ResourceLocation id, JsonObject json) {
            return new PottedCrop(BasicCropSerializer.SERIALIZER.fromJson(id, json));
        }

        @Override
        public PottedCrop fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new PottedCrop(BasicCropSerializer.SERIALIZER.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, PottedCrop crop) {
            BasicCropSerializer.SERIALIZER.toNetwork(buf, crop);
        }
    };

    private PottedCrop(BasicCrop crop) {
        super(crop.getId(), crop.getSeed(), crop.getSoilCategories(), crop.getGrowthTicks(), crop.getResults(),
                crop.getDisplayStates(), crop.getLightLevel());
    }

    /** Called with the mod's own recipes when Botany Pots is loaded. */
    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, ID, SERIALIZER);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
