package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainStripGeometry;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainRailStyle;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.SlidingRailAssembly;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.SectionPos;
import net.minecraft.client.renderer.LightTexture;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;

import java.util.function.Consumer;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.STRIPS;

final class StripCurtainVisual extends AbstractBlockEntityVisual<StripCurtainBlockEntity> implements SimpleDynamicVisual {
    private final TransformedInstance[] strips = new TransformedInstance[STRIPS];
    private final float[] lastAngles = new float[STRIPS];
    private final int[] lastLengths = new int[STRIPS];
    private final CurtainStripGeometry.Span[] lastSpans = new CurtainStripGeometry.Span[STRIPS];
    private final Matrix4f transform = new Matrix4f();
    private TransformedInstance[] carriers;
    private TransformedInstance[] weights;
    private TransformedInstance indicator;
    private BlockState lastState;
    private int light;
    private final PartialModel[] lastModels = new PartialModel[STRIPS];

    StripCurtainVisual(VisualizationContext context, StripCurtainBlockEntity curtain, float partialTick) {
        super(context, curtain, partialTick);
        updateStrips(partialTick, true);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        updateStrips(context.partialTick(), false);
    }

    @Override
    public void update(float partialTick) {
        updateStrips(partialTick, true);
    }

    private void updateStrips(float partialTick, boolean force) {
        var state = blockEntity.getBlockState();
        if (state != lastState) {
            lastState = state;
            force = true;
            if (lightSections != null) refreshLightSections(lightSections);
            updateLight(partialTick);
        }
        if (blockEntity.weighted() && weights == null) {
            weights = new TransformedInstance[STRIPS];
            force = true;
        } else if (!blockEntity.weighted() && weights != null) {
            for (var weight : weights) if (weight != null) weight.delete();
            weights = null;
        }
        if (state.getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SENSOR && blockEntity.sensorActive()) {
            if (indicator == null || force) {
                if (indicator == null) indicator = instancerProvider().instancer(InstanceTypes.TRANSFORMED,
                        Models.partial(StripCurtainRenderer.SENSOR_INDICATOR)).createInstance();
                StripCurtainRenderer.sensorTransform(transform, state)
                        .translateLocal(visualPos.getX(), visualPos.getY(), visualPos.getZ());
                indicator.setTransform(transform).light(LightTexture.FULL_BRIGHT).setChanged();
            }
        } else if (indicator != null) {
            indicator.delete();
            indicator = null;
        }
        if (state.getValue(IndustrialStripCurtainBlock.RAIL_STYLE) == CurtainRailStyle.SLIDING && carriers == null)
            carriers = new TransformedInstance[STRIPS];
        else if (state.getValue(IndustrialStripCurtainBlock.RAIL_STYLE) != CurtainRailStyle.SLIDING && carriers != null) {
            for (var carrier : carriers) if (carrier != null) carrier.delete();
            carriers = null;
        }
        for (int i = 0; i < strips.length; i++) {
            if (!blockEntity.hasStrip(i)) {
                if (strips[i] != null) {
                    strips[i].delete();
                    strips[i] = null;
                    lastModels[i] = null;
                }
                if (carriers != null && carriers[i] != null) {
                    carriers[i].delete();
                    carriers[i] = null;
                }
                if (weights != null && weights[i] != null) {
                    weights[i].delete();
                    weights[i] = null;
                }
                continue;
            }
            int length = blockEntity.stripLength(i);
            var part = StripCurtainRenderer.partial(blockEntity.flapStyle(i), blockEntity.warningStrip(i), i, length);
            boolean newPart = part != lastModels[i];
            if (newPart) {
                var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(part));
                if (strips[i] == null) {
                    strips[i] = instancer.createInstance();
                    strips[i].light(light);
                } else instancer.stealInstance(strips[i]);
                lastModels[i] = part;
            }
            float angle = blockEntity.stripAngle(i, partialTick);
            var span = blockEntity.visualSpan(i, partialTick);
            if (!force && !newPart && angle == lastAngles[i] && length == lastLengths[i] && span.equals(lastSpans[i])) continue;
            lastAngles[i] = angle;
            lastLengths[i] = length;
            lastSpans[i] = span;
            StripCurtainRenderer.stripTransform(transform, state, span, length, angle)
                    .translateLocal(visualPos.getX(), visualPos.getY(), visualPos.getZ());
            strips[i].setTransform(transform).setChanged();
            if (weights != null) {
                if (weights[i] == null) {
                    weights[i] = instancerProvider().instancer(InstanceTypes.TRANSFORMED,
                            Models.partial(StripCurtainRenderer.WEIGHT)).createInstance();
                    weights[i].light(light);
                }
                StripCurtainRenderer.weightTransform(transform, state, span, length, angle)
                        .translateLocal(visualPos.getX(), visualPos.getY(), visualPos.getZ());
                weights[i].setTransform(transform).setChanged();
            }
            if (carriers != null) {
                if (carriers[i] == null) {
                    carriers[i] = instancerProvider().instancer(InstanceTypes.TRANSFORMED,
                            Models.partial(StripCurtainRenderer.CARRIER)).createInstance();
                    carriers[i].light(light);
                }
                StripCurtainRenderer.carrierTransform(transform, state, span)
                        .translateLocal(visualPos.getX(), visualPos.getY(), visualPos.getZ());
                carriers[i].setTransform(transform).setChanged();
            }
        }
    }

    @Override
    public boolean isVisible(FrustumIntersection frustum) {
        int height = IndustrialStripCurtainBlock.height(blockEntity.getBlockState());
        int width = blockEntity.assemblyWidth();
        var along = SlidingRailAssembly.positive(blockEntity);
        float offset = (width - 1) * .5f - blockEntity.assemblyIndex();
        return frustum.testSphere(visualPos.getX() + .5f + along.getStepX() * offset,
                visualPos.getY() + 1 - height * .5f,
                visualPos.getZ() + .5f + along.getStepZ() * offset, height * .8f + .8f + (width - 1) * .5f);
    }

    @Override
    public void setSectionCollector(SectionCollector collector) {
        super.setSectionCollector(collector);
        refreshLightSections(collector);
    }

    private void refreshLightSections(SectionCollector collector) {
        int height = IndustrialStripCurtainBlock.height(blockEntity.getBlockState());
        long upper = SectionPos.asLong(pos);
        long lower = SectionPos.asLong(pos.below(Math.max(0, height - 1)));
        collector.sections(upper == lower ? LongSet.of(upper) : LongSet.of(upper, lower));
    }

    @Override
    public void updateLight(float partialTick) {
        light = StripCurtainRenderer.combinedLight(blockEntity, computePackedLight());
        for (var strip : strips) if (strip != null) strip.light(light).setChanged();
        if (carriers != null) for (var carrier : carriers) if (carrier != null) carrier.light(light).setChanged();
        if (weights != null) for (var weight : weights) if (weight != null) weight.light(light).setChanged();
    }

    @Override
    protected void _delete() {
        if (indicator != null) indicator.delete();
        for (var strip : strips) if (strip != null) strip.delete();
        if (carriers != null) for (var carrier : carriers) if (carrier != null) carrier.delete();
        if (weights != null) for (var weight : weights) if (weight != null) weight.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (var strip : strips) if (strip != null) consumer.accept(strip);
        if (carriers != null) for (var carrier : carriers) if (carrier != null) consumer.accept(carrier);
        if (weights != null) for (var weight : weights) if (weight != null) consumer.accept(weight);
    }
}
