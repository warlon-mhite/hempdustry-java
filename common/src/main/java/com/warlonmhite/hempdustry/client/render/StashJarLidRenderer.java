package com.warlonmhite.hempdustry.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.warlonmhite.hempdustry.Hempdustry;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.stash.StashNose;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.platform.client.ClientServices;
import com.warlonmhite.hempdustry.util.Christmas;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import org.joml.Quaternionf;

/**
 * A Stash Jar's lid, drawn apart from the jar so it can lift when a hand opens the jar, the way a chest's
 * lid is drawn by its renderer. At rest it sits exactly where the jar model used to bake it.
 *
 * <p>Opened, it pops up, tips toward the player who opened it, hangs while the smell gets out and drops back
 * with a little bounce. How far and how long follows the jar's nose: an epic jar's lid flies highest and hangs
 * longest, a soft one barely lifts, a rotten one rattles as if the jar did not want to be opened. Putting buds
 * in lifts it briefly.
 *
 * <p>The lids are block models ({@code block/stash_jar_lid}, {@code block/diamond_stash_jar_lid},
 * {@code block/netherite_stash_jar_lid}) that no block state names, so the loader's model loading adds them by
 * id ({@link #LIDS}, registered from {@code HempdustryClient}), as it does the Hemp Press's moving parts. They
 * are drawn as vanilla draws a lone block model outside the world's mesh ({@code renderSingleBlock}): the baked
 * model through the block model renderer, on the entity sheet for blocks, so the lid takes the same light as
 * anything else drawn in the world.
 *
 * <p>At Christmas by the player's own clock ({@link Christmas}), as vanilla's {@code ChestRenderer} wraps its chests,
 * every jar wears a ribbon: bands down its sides ({@code block/stash_jar_ribbon}) and over its lid with a bow on top
 * ({@code block/stash_jar_ribbon_lid}), which lifts with the lid. Only drawn: the jar's block and data are the same
 * all year.
 */
public class StashJarLidRenderer implements BlockEntityRenderer<StashJarBlockEntity> {
    private static final ResourceLocation PLAIN = lid("stash_jar_lid");
    private static final ResourceLocation DIAMOND = lid("diamond_stash_jar_lid");
    private static final ResourceLocation NETHERITE = lid("netherite_stash_jar_lid");
    private static final ResourceLocation RIBBON = lid("stash_jar_ribbon");
    private static final ResourceLocation RIBBON_LID = lid("stash_jar_ribbon_lid");
    /** The models this draws, for the model loader to bake. */
    public static final List<ResourceLocation> LIDS = List.of(PLAIN, DIAMOND, NETHERITE, RIBBON, RIBBON_LID);
    /** The lid's centre, in the block: what it turns about. */
    private static final float PIVOT_Y = 11.75F / 16.0F;

    public StashJarLidRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation lid(String model) {
        return ResourceLocation.fromNamespaceAndPath(Hempdustry.MOD_ID, "block/" + model);
    }

    private static ResourceLocation lidOf(Block jar) {
        if (jar == ModBlocks.NETHERITE_STASH_JAR) {
            return NETHERITE;
        }
        return jar == ModBlocks.DIAMOND_STASH_JAR ? DIAMOND : PLAIN;
    }

    @Override
    public void render(StashJarBlockEntity jar, float partialTick, PoseStack matrices, MultiBufferSource buffers,
                       int light, int overlay) {
        BakedModel model = ClientServices.CLIENT.extraModel(lidOf(jar.getBlockState().getBlock()));
        if (model == null) {
            return;
        }
        int event = jar.lidMotion();
        Motion motion = Motion.of(event & 7);
        Direction toward = Direction.from2DDataValue(event >> 3);
        float t = jar.lidTicks(partialTick);
        float up = motion.up(t);
        float lift = up * motion.rise / 16.0F;
        float tip = up * motion.tip * Mth.DEG_TO_RAD;
        float rock = motion.rattles && t >= 0 && t < motion.length()
                ? Mth.sin(t * 2.8F) * 7.0F * Mth.DEG_TO_RAD * Math.min(1.0F, up * 2.0F) : 0.0F;

        ModelBlockRenderer blocks = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        VertexConsumer cutout = buffers.getBuffer(Sheets.cutoutBlockSheet());
        BakedModel ribbon = Christmas.today() ? ClientServices.CLIENT.extraModel(RIBBON) : null;
        BakedModel ribbonLid = ribbon != null ? ClientServices.CLIENT.extraModel(RIBBON_LID) : null;
        if (ribbon != null) {
            blocks.renderModel(matrices.last(), cutout, null, ribbon, 1.0F, 1.0F, 1.0F, light, overlay);
        }

        matrices.pushPose();
        matrices.translate(0.0F, lift, 0.0F);
        if (tip != 0.0F || rock != 0.0F) {
            // Turning about the axis level with the lid and square to the opener lifts the edge on their side.
            float nx = toward.getStepX();
            float nz = toward.getStepZ();
            Quaternionf turn = new Quaternionf().rotateAxis(tip, -nz, 0.0F, nx).rotateAxis(rock, nx, 0.0F, nz);
            matrices.rotateAround(turn, 0.5F, PIVOT_Y, 0.5F);
        }
        blocks.renderModel(matrices.last(), cutout, null, model, 1.0F, 1.0F, 1.0F, light, overlay);
        if (ribbonLid != null) {
            blocks.renderModel(matrices.last(), cutout, null, ribbonLid, 1.0F, 1.0F, 1.0F, light, overlay);
        }
        matrices.popPose();
    }

    @Override
    public int getViewDistance() {
        // The jar's body is a block model, drawn as far as the chunks are; a lid drawn only to the 64 blocks a block
        // entity renderer takes by default (BlockEntityRenderer#getViewDistance) left lidless jars past it. A chest
        // vanishes whole at 64: its renderer draws all of it.
        Minecraft client = Minecraft.getInstance();
        return Math.max(64, client.options.getEffectiveRenderDistance() * 16);
    }

    /**
     * How a lid moves for one opening: rises {@code rise} pixels and tips {@code tip} degrees over 3 ticks,
     * hangs {@code hang} ticks, drops back over 3 and bounces once over 4.
     */
    record Motion(float rise, float tip, int hang, boolean rattles) {
        private static final int RISE = 3;
        private static final int DROP = 3;
        private static final int BOUNCE = 4;

        static Motion of(int motion) {
            if (motion == StashJarBlockEntity.INSERTED) {
                return new Motion(1.6F, 8.0F, 1, false);
            }
            StashNose nose = StashNose.values()[Math.floorMod(motion, StashNose.values().length)];
            return switch (nose) {
                case EPIC -> new Motion(4.5F, 24.0F, 9, false);
                case STRONG -> new Motion(3.4F, 18.0F, 6, false);
                case DECENT -> new Motion(2.8F, 14.0F, 4, false);
                case SOFT -> new Motion(2.2F, 10.0F, 3, false);
                case STALE -> new Motion(1.6F, 6.0F, 2, false);
                case ROTTEN -> new Motion(1.8F, 5.0F, 8, true);
            };
        }

        int length() {
            return RISE + hang + DROP + BOUNCE;
        }

        /** 0 at rest, 1 fully up, at {@code t} ticks since the jar was opened. */
        float up(float t) {
            if (t < 0.0F || t >= length()) {
                return 0.0F;
            }
            if (t < RISE) {
                float x = t / RISE;
                return 1.0F - (1.0F - x) * (1.0F - x);
            }
            if (t < RISE + hang) {
                // A breath while it hangs, back to 1 when it drops.
                return 1.0F + 0.06F * Mth.sin((t - RISE) / hang * Mth.TWO_PI);
            }
            if (t < RISE + hang + DROP) {
                float x = (t - RISE - hang) / DROP;
                return 1.0F - x * x;
            }
            float x = (t - RISE - hang - DROP) / BOUNCE;
            return 0.16F * Mth.sin(x * Mth.PI) * (1.0F - x);
        }
    }
}
