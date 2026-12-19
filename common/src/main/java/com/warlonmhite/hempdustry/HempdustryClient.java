package com.warlonmhite.hempdustry;

import com.warlonmhite.hempdustry.balance.Genetics;
import com.warlonmhite.hempdustry.config.ShownConfig;
import com.warlonmhite.hempdustry.client.anim.BodyPoses;
import com.warlonmhite.hempdustry.client.anim.Gestures;
import com.warlonmhite.hempdustry.client.anim.Style;
import com.warlonmhite.hempdustry.client.anim.compat.ModelFeatures;
import com.warlonmhite.hempdustry.client.anim.compat.NotEnoughAnimations;
import com.warlonmhite.hempdustry.network.PlayerGesture;
import com.warlonmhite.hempdustry.block.ModCrops;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import com.warlonmhite.hempdustry.block.custom.stash.StashPieces;
import com.warlonmhite.hempdustry.item.custom.StashJarItem;
import com.warlonmhite.hempdustry.client.item.StashPieceTintSource;
import com.warlonmhite.hempdustry.client.item.StashFillProperty;
import com.warlonmhite.hempdustry.client.StashJarTooltip;
import com.warlonmhite.hempdustry.block.entity.custom.StashJarBlockEntity;
import com.warlonmhite.hempdustry.block.ModBlocks;
import com.warlonmhite.hempdustry.block.custom.GrowLight;
import com.warlonmhite.hempdustry.client.render.FlipFlopsModel;
import com.warlonmhite.hempdustry.item.ModItemProperties;
import com.warlonmhite.hempdustry.item.ModItems;
import com.warlonmhite.hempdustry.client.item.StrainModelIndexProperty;
import com.warlonmhite.hempdustry.client.item.StrainTintSource;
import com.warlonmhite.hempdustry.config.ClientConfig;

import com.warlonmhite.hempdustry.client.UpdateChecker;
import com.warlonmhite.hempdustry.client.particle.AromaParticle;
import com.warlonmhite.hempdustry.client.particle.FanPuffParticle;
import com.warlonmhite.hempdustry.client.particle.TerpeneParticles;
import com.warlonmhite.hempdustry.client.particle.TerpenePuffParticle;
import com.warlonmhite.hempdustry.client.particle.VapourParticle;
import com.warlonmhite.hempdustry.client.sound.DrawSoundInstance;
import com.warlonmhite.hempdustry.item.custom.Draw;
import com.warlonmhite.hempdustry.block.entity.ModBlockEntities;
import com.warlonmhite.hempdustry.client.render.HempBoatEntityRenderer;
import com.warlonmhite.hempdustry.client.render.HempBedBlockEntityRenderer;
import com.warlonmhite.hempdustry.client.render.HempPressBlockEntityRenderer;
import com.warlonmhite.hempdustry.client.render.StashJarLidRenderer;
import com.warlonmhite.hempdustry.client.render.ModEntityModelLayers;
import com.warlonmhite.hempdustry.entity.ModEntities;
import com.warlonmhite.hempdustry.particle.ModParticles;
import com.warlonmhite.hempdustry.platform.client.ClientRegistration;
import com.warlonmhite.hempdustry.platform.client.ClientServices;
import com.warlonmhite.hempdustry.screen.ModScreenHandlers;
import com.warlonmhite.hempdustry.screen.custom.DecarboxylatorScreen;
import com.warlonmhite.hempdustry.screen.custom.HempPressScreen;
import com.warlonmhite.hempdustry.screen.custom.InfuserScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

public class HempdustryClient {
    /** How much further out the drawer's own wisp is set in first person, along the line of sight to the ember. */
    private static final double FIRST_PERSON_WISP_DEPTH = 4.0;

    /** Everything the client registers, in order; each loader's client entry point calls it once. */
    public static void init() {
        ClientRegistration client = ClientServices.CLIENT;
        // The game's own preferences first: the update check right below reads them.
        ClientConfig.load();
        UpdateChecker.init();

        client.blockLayer(ModBlocks.HEMP_PLANKS_DOOR, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.HEMP_PLANKS_TRAPDOOR, ChunkSectionLayer.CUTOUT);


        // Vanilla's leaves texture, holes and all — solid would fill them in with black.
        client.blockLayer(ModBlocks.HEMP_LEAVES, ChunkSectionLayer.CUTOUT);

        client.blockLayer(ModBlocks.INDICA_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.INDICA_FLOWER, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.POTTED_INDICA_FLOWER, ChunkSectionLayer.CUTOUT);

        // Stained glass is drawn at partial alpha, so the placed bongs need the translucent pass.
        ModBlocks.DEVICE_BLOCKS.values().forEach(bong -> client.blockLayer(bong, ChunkSectionLayer.TRANSLUCENT));

        client.blockLayer(ModBlocks.SATIVA_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.SATIVA_FLOWER, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.POTTED_SATIVA_FLOWER, ChunkSectionLayer.CUTOUT);

        client.blockLayer(ModBlocks.BELDIA_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.INDUSTRIAL_HEMP_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.DITCHWEED, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.POTTED_DITCHWEED, ChunkSectionLayer.CUTOUT);
        // Untinted on purpose: the Nether's grass colour is the desert's olive, and it keeps no light record.
        client.blockLayer(ModBlocks.WARPED_KUSH_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.RUDERALIS_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.CRIMSON_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.ENDER_HAZE_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.CHERRY_WINE_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.CHERRY_WINE_FLOWER, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.POTTED_CHERRY_WINE_FLOWER, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.WHITE_WIDOW_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.WHITE_WIDOW_FLOWER, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.POTTED_WHITE_WIDOW_FLOWER, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.DUD_WEED_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.ECHO_OG_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.MAUI_WOWIE_CROP, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.MAUI_WOWIE_FLOWER, ChunkSectionLayer.CUTOUT);
        // The Stash Jars' glass is clear between its streaks.
        client.blockLayer(ModBlocks.STASH_JAR, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.GILDED_STASH_JAR, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.DIAMOND_STASH_JAR, ChunkSectionLayer.CUTOUT);
        client.blockLayer(ModBlocks.NETHERITE_STASH_JAR, ChunkSectionLayer.CUTOUT);
        // The chains the Grow Lamp hangs from are see-through between the links.
        client.blockLayer(ModBlocks.GROW_LAMP, ChunkSectionLayer.CUTOUT);
        // The compost crumbs over the pot's soil are drawn with see-through pixels.
        client.blockLayer(ModBlocks.GROW_POT, ChunkSectionLayer.CUTOUT);

        client.modelLayer(ModEntityModelLayers.HEMP_BOAT,
                BoatModel::createBoatModel);
        client.modelLayer(ModEntityModelLayers.HEMP_CHEST_BOAT,
                BoatModel::createChestBoatModel);
        client.entityRenderer(ModEntities.HEMP_BOAT, ctx -> new HempBoatEntityRenderer(ctx, false));
        client.entityRenderer(ModEntities.HEMP_CHEST_BOAT, ctx -> new HempBoatEntityRenderer(ctx, true));

        // Flip-flops are drawn by a model of their own rather than as boots (the beanie needs no
        // code: vanilla draws a head item with no equipment model as its item model).
        client.modelLayer(ModEntityModelLayers.FLIP_FLOPS, FlipFlopsModel::createLayer);

        client.menuScreen(ModScreenHandlers.DECARBOXYLATOR, DecarboxylatorScreen::new);
        client.menuScreen(ModScreenHandlers.INFUSER, InfuserScreen::new);
        client.menuScreen(ModScreenHandlers.HEMP_PRESS, HempPressScreen::new);

        client.particleProvider(ModParticles.AROMA, AromaParticle.Factory::new);
        client.particleProvider(ModParticles.TERPENE_AROMA, AromaParticle.TerpeneFactory::new);
        client.particleProvider(ModParticles.TERPENE_SMOKE, TerpeneParticles.Smoke::new);
        client.particleProvider(ModParticles.VAPOUR, VapourParticle.Provider::new);
        client.particleProvider(ModParticles.TERPENE_VAPOUR, VapourParticle.TintedProvider::new);
        client.particleProvider(ModParticles.TERPENE_PUFF, TerpenePuffParticle.Provider::new);
        client.particleProvider(ModParticles.FAN_PUFF, FanPuffParticle.Provider::new);

        // The press's platen and capstan move, so a renderer draws them rather than the block model.
        client.blockEntityRenderer(ModBlockEntities.HEMP_PRESS, HempPressBlockEntityRenderer::new);
        // A bed has no block model: its block entity draws it, like every vanilla bed.
        client.blockEntityRenderer(ModBlockEntities.HEMP_BED, HempBedBlockEntityRenderer::new);
        // A Stash Jar's lid lifts when a hand opens the jar, so a renderer draws it rather than the block model.
        client.blockEntityRenderer(ModBlockEntities.STASH_JAR, StashJarLidRenderer::new);

        registerItemModelHooks(client);
        registerBlockColors(client);
        registerStashJarTints(client);

        // A draw's sound is played here, per client, so it can stop when the drawer lets go.
        Draw.sound = (drawer, sound) -> Minecraft.getInstance().getSoundManager()
                .play(new DrawSoundInstance(drawer, sound));
        // The drawer's own wisp: off the ember they see, in first person where the item is drawn in
        // their view, otherwise where everyone else sees it. Half a block from the eyes a smoke puff
        // would fill a quarter of the screen, so in first person it is set further out along the same
        // line of sight: on the ember on screen, a quarter the size.
        Draw.ownWisp = (drawer, litEnd) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (drawer == minecraft.player && minecraft.level != null) {
                boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
                Vec3 at = litEnd.at(drawer, firstPerson);
                double depth = firstPerson ? FIRST_PERSON_WISP_DEPTH : 1.0;
                Vec3 eyes = drawer.getEyePosition();
                at = eyes.add(at.subtract(eyes).scale(depth));
                minecraft.level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0.0, 0.005 * depth, 0.0);
            }
        };

        registerPlayerAnimations(client);
        // What a server sent of its config holds for that server only.
        client.onLeaveWorld(ShownConfig::forget);
        // A rule reached with no world in hand reads the genetics of the world this client is in, as its server
        // synced them, and only on the client's own thread: the integrated server's are read on that server's.
        Genetics.clientRegistries = () -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (!minecraft.isSameThread()) {
                return null;
            }
            ClientLevel level = minecraft.level;
            return level == null ? null : level.registryAccess();
        };
    }

    /**
     * The player animations: a draw, a cough, a sniff at a jar (no footbag on this game to kick). The poses
     * themselves are drawn by the model and first-person mixins ({@code BodyPoses},
     * {@code FirstPersonDraw}); this hooks in the moments that start them and the two animation mods
     * whose style they take.
     */
    private static void registerPlayerAnimations(ClientRegistration client) {
        client.onJoinWorld(() -> {
            Gestures.clear();
            BodyPoses.clear();
            // At the first join rather than at start-up: on NeoForge this client starts before Not
            // Enough Animations has made the instance its API registers with.
            if (!animationModsHooked) {
                animationModsHooked = true;
                // Each mod's own build may lack what this one calls: its style is then left off, not the game.
                if (Style.notEnoughAnimations()) {
                    try {
                        NotEnoughAnimations.register();
                    } catch (LinkageError | RuntimeException e) {
                        Style.notEnoughAnimationsFailed(e);
                    }
                }
                if (Style.modelFeatures()) {
                    try {
                        ModelFeatures.register();
                    } catch (LinkageError | RuntimeException e) {
                        Style.modelFeaturesFailed(e);
                    }
                }
            }
        });
    }

    private static boolean animationModsHooked;

    /** Neutral white: multiplied into a texel it changes nothing, which is what "no tint" means. */
    private static final int NO_TINT = 0xFFFFFF;
    /** Where a lamp-grown plant's tint is pulled: a deeper, bluer green. */
    private static final int LAMP_GROWN_TINT = 0x3C7A56;

    /**
     * Pulls the living plants part-way towards the grass colour of the biome they stand in, so a
     * field of hemp stops fighting the ground it grows out of.
     *
     * <h2>Why part-way, and not vanilla's tint</h2>
     *
     * Grass, ferns and sugar cane hand vanilla's grass colour straight through, but they are drawn
     * as near-greyscale art <em>meant</em> to be coloured by the biome. Ours are not: the two
     * strains are told apart by their greens — Purple Kush's muted grey-green
     * ({@code #435949}, {@code #4F7460}) against Lemon Haze's bright lime ({@code #549154},
     * {@code #6BB269}) — and a full tint multiplies both down onto the same biome colour, erasing
     * the difference. Blending the tint towards white instead keeps each strain's own hue and only
     * nudges it: at the default 0.35, a sativa leaf reads {@code #478340} in plains and
     * {@code #40863D} in a jungle, and the gold pistils stay gold ({@code #C9891F} / {@code #B68C1D})
     * rather than turning olive.
     *
     * <p>The tint is applied by the <em>model</em>, not here: only faces carrying
     * {@code "tintindex": 0} ask, which is why the crop stage models parent
     * {@code hempdustry:block/tinted_crop} and the flowers are datagen'd {@code TintType.TINTED}.
     * The bud, seed and flower <b>items</b> are untouched — their models declare no tint index, so
     * an item in a hand or a slot looks exactly as drawn, with no biome to ask about anyway.
     *
     * <p>Break and step particles follow this automatically — {@code TerrainParticle} multiplies
     * itself by {@code BlockColors.getColor(state, world, pos, 0)} — <b>but they are coloured with
     * the broken state, not the world's</b>: by then {@code pos} may hold air on this client. So a
     * provider here reads the plant off {@code state} and asks the world for nothing but its biome.
     *
     * <p>Returning ARGB is deliberate but, unlike the item tint above, the alpha byte is
     * <em>ignored</em> here — {@code ModelBlockRenderer} reads only the three colour bytes off a
     * block tint. {@link ARGB#srgbLerp} is used for the blend all the same, so the value
     * that leaves this method is a well-formed colour rather than one that only works by luck.
     */
    private static void registerBlockColors(ClientRegistration client) {
        Set<Block> drawnInItsOwnColours = ModCrops.ALL.stream().filter(crop -> crop.tint() == ModCrops.Tint.LIGHT_ONLY)
                .map(ModCrops.Crop::crop).collect(Collectors.toUnmodifiableSet());
        client.blockColor((state, view, pos, tintIndex) -> {
            // view/pos are null when a block is coloured outside a world — an inventory render. No
            // biome exists there, so the honest answer is the art as drawn.
            if (tintIndex != 0 || view == null || pos == null) {
                return NO_TINT;
            }
            return biomeTint(BiomeColors.getAverageGrassColor(view, pos));
        }, biomeTinted());
        // The crops take the same biome tint, then show the light they grew under: a lamp-grown
        // plant a shade deeper. A STRESSED plant is not tinted at all — it has textures of its own,
        // because a tint is a multiply and a multiply cannot bleach Purple Kush's dark flowers; the
        // blockstate picks those, and a second yellow cue on top would only muddy them.
        // Every segment carries a copy of the record, so this reads the state it was handed and never
        // the world: that is also the broken state a break particle is coloured with.
        client.blockColor((state, view, pos, tintIndex) -> {
            if (tintIndex != 0 || view == null || pos == null) {
                return NO_TINT;
            }
            // Beldía is drawn in its own colours, so it skips the biome and keeps only the light
            // cue: a desert's grass colour is a dry olive that would turn a sand-grown plant to straw
            // (and a potted one would change colour with the room it stands in). White Widow too: a
            // multiply cannot make white out of grey in a green biome, so its colour is baked in, as
            // vanilla's pale oak leaves' is. Maui Wowie too: it grows under the sea, where the land's grass
            // colour means nothing, and its pale aqua is drawn in.
            int tint = drawnInItsOwnColours.contains(state.getBlock())
                    ? NO_TINT : biomeTint(BiomeColors.getAverageGrassColor(view, pos));
            GrowLight light = state.getValue(GrowLight.PROPERTY);
            return light.artificial() && light != GrowLight.STRESSED
                    ? ARGB.srgbLerp(0.25F, tint, LAMP_GROWN_TINT) : tint;
        }, ModCrops.ALL.stream().filter(crop -> crop.tint() == ModCrops.Tint.BIOME_AND_LIGHT
                || crop.tint() == ModCrops.Tint.LIGHT_ONLY).map(ModCrops.Crop::crop).toArray(Block[]::new));

        // A packed bong set down shows its load on tint index 1. A block tint can ask the world and
        // not the stack, so it is one dried-bud green whatever the strain; the strain's own colour
        // is the hand's, where the item definition has the stack to read.
        client.blockColor((state, view, pos, tintIndex) ->
                        tintIndex == 1 ? PLACED_LOAD : NO_TINT,
                ModBlocks.DEVICE_BLOCKS.values().toArray(Block[]::new));
    }

    /**
     * What takes the biome's grass colour and nothing else: the wild plants of the crops tinted by their
     * biome, standing and potted, and the crops with no light record for the crops' source to read
     * (Ruderalis), which take the biome like the wild plants they are kin to.
     */
    private static Block[] biomeTinted() {
        List<Block> blocks = new ArrayList<>();
        ModCrops.ALL.stream().filter(crop -> crop.tint() == ModCrops.Tint.BIOME_AND_LIGHT)
                .flatMap(crop -> crop.wild().stream()).forEach(wild -> {
                    blocks.add(wild.flower());
                    wild.potted().ifPresent(blocks::add);
                });
        ModCrops.ALL.stream().filter(crop -> crop.tint() == ModCrops.Tint.BIOME_ONLY).map(ModCrops.Crop::crop)
                .forEach(blocks::add);
        return blocks.toArray(Block[]::new);
    }

    private static final int PLACED_LOAD = 0x6F8F3A;

    /**
     * A placed Stash Jar's stash pieces: tint indices 0 to 4 are the five pieces' bodies (bud green, or
     * schwag's brown), 5 to 9 their pistils, in the colour of the strain each piece is a share of. Read from the jar's block entity when the chunk section is built (the section's
     * copy of it, so a section compiled off the main thread reads a settled value); the jar rebuilds
     * its section whenever its contents change, so nothing is drawn per frame. Only the block entity
     * is asked, and only through {@code instanceof}: a break particle, coloured after the block went,
     * finds none there and takes the default bud green.
     */
    private static void registerStashJarTints(ClientRegistration client) {
        client.blockColor((state, view, pos, tintIndex) -> {
            if (tintIndex < 0 || tintIndex >= 10) {
                return NO_TINT;
            }
            int index = tintIndex % 5;
            boolean pistils = tintIndex >= 5;
            if (view != null && pos != null && view.getBlockEntity(pos) instanceof StashJarBlockEntity jar) {
                StashPieces.Colours colours = jar.pieceColours();
                if (index < colours.count()) {
                    return ARGB.opaque(pistils ? colours.pistils()[index] : colours.bodies()[index]);
                }
            }
            return ARGB.opaque(pistils ? StashPieces.PLAIN_PISTILS : StashPieces.BUD_GREEN);
        }, ModBlocks.STASH_JAR, ModBlocks.GILDED_STASH_JAR, ModBlocks.DIAMOND_STASH_JAR, ModBlocks.NETHERITE_STASH_JAR);
    }

    /**
     * {@code grassColor} blended towards white by {@code 1 - client.biomeTintStrength}.
     *
     * <p>Strength {@code 0} therefore returns pure white — a multiply by 1.0, so the config's "off"
     * costs a lerp and nothing else, and no branch is needed to honour it.
     */
    private static int biomeTint(int grassColor) {
        return ARGB.srgbLerp(
                (float) ClientConfig.get().biomeTintStrength(),
                NO_TINT,
                grassColor);
    }

    /**
     * The two hooks the smoking gear's client item definitions name.
     *
     * <p>Since 1.21.4 an item's look is data — {@code assets/hempdustry/items/*.json} — and code's
     * job is only to make the pieces those files reference exist: a numeric property they can
     * dispatch on, and a tint source they can list. Everything the old
     * {@code ModelPredicateProviderRegistry} pair did is now expressed there instead, which is why
     * this mod no longer needs an accessor mixin to reach a private map.
     *
     * <p>{@code hempdustry:packed} is gone with no replacement needed: vanilla's own
     * {@code minecraft:has_component} answers "is anything loaded" exactly.
     */
    private static void registerItemModelHooks(ClientRegistration client) {
        client.rangeSelectProperty(ModItemProperties.STRAIN, StrainModelIndexProperty.CODEC);
        client.itemTintSource(ModItemProperties.STRAIN_TINT, StrainTintSource.CODEC);
        client.rangeSelectProperty(ModItemProperties.STASH_FILL, StashFillProperty.CODEC);
        client.itemTintSource(ModItemProperties.STASH_PIECE, StashPieceTintSource.CODEC);
        client.tooltipComponent(StashJarItem.StashTooltip.class, StashJarTooltip::new);
    }
}
