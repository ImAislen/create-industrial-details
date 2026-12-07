package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainFlapStyle;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainStripGeometry;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainRailStyle;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.SlidingRailAssembly;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.minecraft.client.resources.model.ModelResourceLocation;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.STRIPS;

final class StripCurtainRenderer implements BlockEntityRenderer<StripCurtainBlockEntity> {
    private static final float HINGE = 15 / 16f;
    static final PartialModel STRIP = strip("strip");
    static final PartialModel TRANSLUCENT_STRIP = strip("strip_translucent");
    private static final PartialModel AMBER_STRIP = strip("strip_amber");
    private static final PartialModel BLUE_STRIP = strip("strip_blue");
    private static final PartialModel WARNING_EDGE = strip("strip_warning");
    private static final PartialModel RIBBED_STRIP = strip("strip_ribbed");
    private static final PartialModel HEAVY_STRIP = strip("strip_heavy_rubber");
    private static final PartialModel FROSTED_STRIP = strip("strip_frosted");
    static final PartialModel CARRIER = strip("sliding_carrier");
    static final PartialModel WEIGHT = strip("strip_weight");
    static final PartialModel SENSOR_INDICATOR = strip("sensor_indicator");
    private static final PartialModel[][] HAZARD_STRIPS = new PartialModel[STRIPS][IndustrialStripCurtainBlock.MAX_HEIGHT];

    static {
        for (int i = 0; i < STRIPS; i++) {
            for (int length = 1; length <= IndustrialStripCurtainBlock.MAX_HEIGHT; length++)
                HAZARD_STRIPS[i][length - 1] = strip("hazard/strip_" + i + "_" + length);
        }
    }

    private static PartialModel strip(String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(
                CreateIndustrialDetails.MOD_ID, "block/industrial_steel/curtain/" + path));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (var partial : new PartialModel[]{STRIP, TRANSLUCENT_STRIP, AMBER_STRIP, BLUE_STRIP, WARNING_EDGE,
                RIBBED_STRIP, HEAVY_STRIP, FROSTED_STRIP, CARRIER, WEIGHT, SENSOR_INDICATOR})
            event.register(ModelResourceLocation.standalone(partial.modelLocation()));
        for (var row : HAZARD_STRIPS)
            for (var partial : row) event.register(ModelResourceLocation.standalone(partial.modelLocation()));
    }
    private final Matrix4f transform = new Matrix4f();

    StripCurtainRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(StripCurtainBlockEntity curtain, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (VisualizationManager.supportsVisualization(curtain.getLevel())) return;
        var state = curtain.getBlockState();
        if (state.getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SENSOR && curtain.sensorActive())
            renderIndicator(state, pose, buffers, overlay);
        if (curtain.strips() == 0) return;
        boolean sliding = state.getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SLIDING;
        light = combinedLight(curtain, light);
        for (int i = 0; i < STRIPS; i++) {
            if (!curtain.hasStrip(i)) continue;
            var style = curtain.flapStyle(i);
            var layer = style.translucent() ? RenderType.translucent() : RenderType.solid();
            int length = curtain.stripLength(i);
            var strip = CachedBuffers.partial(partial(style, curtain.warningStrip(i), i, length), state);
            var span = curtain.visualSpan(i, partialTick);
            float angle = curtain.stripAngle(i, partialTick);
            if (sliding) {
                pose.pushPose();
                pose.mulPose(carrierTransform(transform, state, span));
                CachedBuffers.partial(CARRIER, state).light(light).overlay(overlay).renderInto(pose, buffers.getBuffer(RenderType.solid()));
                pose.popPose();
            }
            pose.pushPose();
            pose.mulPose(stripTransform(transform, state, span, length, angle));
            strip.light(light).overlay(overlay).renderInto(pose, buffers.getBuffer(layer));
            pose.popPose();
            if (curtain.weighted()) {
                pose.pushPose();
                pose.mulPose(weightTransform(transform, state, span, length, angle));
                CachedBuffers.partial(WEIGHT, state).light(light).overlay(overlay).renderInto(pose, buffers.getBuffer(RenderType.solid()));
                pose.popPose();
            }
        }
    }

    private void renderIndicator(BlockState state, PoseStack pose, MultiBufferSource buffers, int overlay) {
        pose.pushPose();
        pose.mulPose(sensorTransform(transform, state));
        CachedBuffers.partial(SENSOR_INDICATOR, state).light(LightTexture.FULL_BRIGHT).overlay(overlay)
                .renderInto(pose, buffers.getBuffer(RenderType.solid()));
        pose.popPose();
    }

    static Matrix4f sensorTransform(Matrix4f transform, BlockState state) {
        int pixel = Math.min(14, IndustrialStripCurtainBlock.offset(state));
        transform.identity();
        if (IndustrialStripCurtainBlock.axis(state) == Direction.Axis.X)
            transform.translate(1, 0, 0).rotateY(-Mth.HALF_PI).translate(0, 0, (14 - pixel) / 16f);
        else transform.translate(0, 0, pixel / 16f);
        return transform;
    }

    @Override
    public boolean shouldRenderOffScreen(StripCurtainBlockEntity curtain) {
        return curtain.assemblyWidth() > 1;
    }

    @Override
    public AABB getRenderBoundingBox(StripCurtainBlockEntity curtain) {
        int height = IndustrialStripCurtainBlock.height(curtain.getBlockState());
        double swing = Math.min(1.8, .55 * height + .25);
        var along = SlidingRailAssembly.positive(curtain);
        var first = curtain.getBlockPos().relative(along.getOpposite(), curtain.assemblyIndex());
        var last = first.relative(along, curtain.assemblyWidth() - 1);
        return new AABB(first).minmax(new AABB(last)).expandTowards(0, 1 - height, 0).inflate(swing, 0, swing);
    }

    static PartialModel partial(CurtainFlapStyle style, boolean edge, int strip, int length) {
        return switch (style) {
            case OPAQUE -> STRIP;
            case CLEAR -> TRANSLUCENT_STRIP;
            case AMBER -> AMBER_STRIP;
            case BLUE -> BLUE_STRIP;
            case WARNING -> edge ? WARNING_EDGE : TRANSLUCENT_STRIP;
            case RIBBED -> RIBBED_STRIP;
            case HEAVY_RUBBER -> HEAVY_STRIP;
            case FROSTED -> FROSTED_STRIP;
            case HAZARD -> HAZARD_STRIPS[strip][length - 1];
        };
    }

    static Matrix4f stripTransform(Matrix4f matrix, BlockState state, CurtainStripGeometry.Span span, int length, float angle) {
        return carrierTransform(matrix, state, span).translate(0, HINGE, 0)
                .rotateX(angle * Mth.DEG_TO_RAD)
                .scale((float) ((span.max() - span.min()) / CurtainStripGeometry.STANDARD_WIDTH),
                        (length - 1 + HINGE) / (1 + HINGE),
                        (float) (span.halfThickness() / CurtainStripGeometry.HALF_THICKNESS))
                .translate(-.125f, -HINGE, 0);
    }

    static Matrix4f carrierTransform(Matrix4f matrix, BlockState state, CurtainStripGeometry.Span span) {
        matrix.identity();
        if (IndustrialStripCurtainBlock.axis(state) == Direction.Axis.X) matrix.translate(0, 0, 1).rotateY(Mth.HALF_PI);
        double plane = CurtainStripGeometry.stripPlane(IndustrialStripCurtainBlock.plane(state), span);
        return matrix.translate((float) span.center(), 0, (float) plane);
    }

    static Matrix4f weightTransform(Matrix4f matrix, BlockState state, CurtainStripGeometry.Span span, int length, float angle) {
        return carrierTransform(matrix, state, span).translate(0, HINGE, 0)
                .rotateX(angle * Mth.DEG_TO_RAD).translate(0, 1 - length - HINGE, 0)
                .scale((float) ((span.max() - span.min()) / CurtainStripGeometry.STANDARD_WIDTH), 1,
                        (float) (span.halfThickness() / CurtainStripGeometry.HALF_THICKNESS))
                .translate(-.125f, 0, 0);
    }

    static int combinedLight(StripCurtainBlockEntity curtain, int upper) {
        int height = IndustrialStripCurtainBlock.height(curtain.getBlockState());
        if (curtain.getLevel() == null || height <= 1) return upper;
        int lower = LevelRenderer.getLightColor(curtain.getLevel(), curtain.getBlockPos().below(height - 1));
        return LightTexture.pack(Math.max(LightTexture.block(upper), LightTexture.block(lower)),
                Math.max(LightTexture.sky(upper), LightTexture.sky(lower)));
    }
}
