package com.warlonmhite.hempdustry.fabric.client;

import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.client.render.GlowingParts;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fabric's half of {@link GlowingParts}: the baked models of its blocks are wrapped, and every quad drawn with one of
 * its textures goes out through Fabric's renderer API with its block light raised to the level it glows at, as the
 * later versions' {@code light_emission} and Forge's {@code block_light} do: the renderer takes the brighter of
 * the quad's light and the world's, the sky's stays the world's, and the face keeps its shading and ambient
 * occlusion. An emissive material would draw it full-bright instead, brighter than either. The other quads are drawn
 * as they were.
 */
public final class GlowingModels {
    private static final Direction[] FACES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
            Direction.WEST, Direction.EAST, null};

    private GlowingModels() {
    }

    public static void register() {
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            // A block state's model is named by a ModelResourceLocation; the item's is its "inventory" variant.
            if (model == null || !(context.id() instanceof ModelResourceLocation top) || !top.getNamespace().equals(Hempdustry.MOD_ID)
                    || !GlowingParts.BLOCKS.contains(top.getPath()) || "inventory".equals(top.getVariant())) {
                return model;
            }
            return new Glowing(model);
        }));
    }

    /** The block light {@code quad} glows at, 0 for none. */
    static int level(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.getSprite();
        if (!GlowingParts.TEXTURES.contains(sprite.contents().name())) {
            return 0;
        }
        int[] vertices = quad.getVertices();
        int stride = vertices.length / 4;
        float top = 16.0F;
        for (int i = 0; i < 4; i++) {
            float v = Float.intBitsToFloat(vertices[i * stride + 5]);
            top = Math.min(top, (v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * 16.0F);
        }
        return GlowingParts.level(sprite.contents().name(), top);
    }

    private static final class Glowing extends ForwardingBakedModel {
        private RenderMaterial plain;

        Glowing(BakedModel model) {
            this.wrapped = model;
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitBlockQuads(BlockAndTintGetter world, BlockState state, BlockPos pos, Supplier<RandomSource> random,
                                   RenderContext context) {
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            if (renderer == null) {
                super.emitBlockQuads(world, state, pos, random, context);
                return;
            }
            if (plain == null) {
                plain = renderer.materialFinder().find();
            }
            QuadEmitter emitter = context.getEmitter();
            for (Direction face : FACES) {
                List<BakedQuad> quads = wrapped.getQuads(state, face, random.get());
                for (BakedQuad quad : quads) {
                    emitter.fromVanilla(quad, plain, face);
                    int level = level(quad);
                    if (level > 0) {
                        int light = LightTexture.pack(level, 0);
                        for (int i = 0; i < 4; i++) {
                            emitter.lightmap(i, light);
                        }
                    }
                    emitter.emit();
                }
            }
        }
    }
}
