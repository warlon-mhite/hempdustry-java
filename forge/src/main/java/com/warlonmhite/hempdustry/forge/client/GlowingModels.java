package com.warlonmhite.hempdustry.forge.client;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.client.render.GlowingParts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.IModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's half of {@link GlowingParts}: the baked models of its blocks are wrapped, and every quad drawn with one of
 * its textures carries the block light it glows at in its own vertices. Forge draws the brighter of a quad's own
 * light and the world's, so the part shows in the dark and the rest of the model is shaded as it was.
 */
final class GlowingModels {
    /** Where a vertex keeps its light, in ints: after its position (3), its colour (1) and its texture (2). */
    private static final int LIGHT = 6;
    private static final int TEXTURE_V = 5;

    private GlowingModels() {
    }

    static void wrap(Map<ResourceLocation, BakedModel> models) {
        models.replaceAll((id, model) -> id instanceof ModelResourceLocation && id.getNamespace().equals(Hempdustry.MOD_ID)
                && GlowingParts.BLOCKS.contains(id.getPath())
                && !"inventory".equals(((ModelResourceLocation) id).getVariant()) ? new Glowing(model) : model);
    }

    private static BakedQuad lit(BakedQuad quad) {
        // Forge's getter, which goes by its runtime name in every mapping
        TextureAtlasSprite sprite = quad.func_187508_a();
        if (!GlowingParts.TEXTURES.contains(sprite.getName())) {
            return quad;
        }
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        float top = 16.0F;
        for (int i = 0; i < 4; i++) {
            float v = Float.intBitsToFloat(vertices[i * stride + TEXTURE_V]);
            top = Math.min(top, (v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * 16.0F);
        }
        int light = LightTexture.pack(GlowingParts.level(sprite.getName(), top), 0);
        for (int i = 0; i < 4; i++) {
            vertices[i * stride + LIGHT] = light;
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), sprite, quad.isShade());
    }

    private static final class Glowing extends BakedModelWrapper<BakedModel> {
        /** Each quad once lit: a model hands out the same quads every time it is asked. */
        private final Map<BakedQuad, BakedQuad> lit = new ConcurrentHashMap<>();

        Glowing(BakedModel model) {
            super(model);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, Random random) {
            return lit(super.getQuads(state, side, random));
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull Random random,
                                                 @NotNull IModelData data) {
            return lit(super.getQuads(state, side, random, data));
        }

        private List<BakedQuad> lit(List<BakedQuad> quads) {
            List<BakedQuad> out = new ArrayList<>(quads.size());
            for (BakedQuad quad : quads) {
                out.add(lit.computeIfAbsent(quad, GlowingModels::lit));
            }
            return out;
        }
    }
}
