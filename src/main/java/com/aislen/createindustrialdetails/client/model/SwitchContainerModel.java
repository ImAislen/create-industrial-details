package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.switches.SwitchContainerBlock;
import com.aislen.createindustrialdetails.content.block.switches.SwitchContainerBlockEntity;
import com.aislen.createindustrialdetails.content.block.switches.SwitchMount;
import com.aislen.createindustrialdetails.content.block.switches.SwitchType;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import com.aislen.createindustrialdetails.registry.ModItems;
import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID, value = Dist.CLIENT)
public final class SwitchContainerModel extends BakedModelWrapper<BakedModel> {
    private final Map<SwitchContainerBlockEntity.Visual, List<BakedQuad>> mountedQuads;

    private SwitchContainerModel(BakedModel original, Map<SwitchContainerBlockEntity.Visual, List<BakedQuad>> mountedQuads) {
        super(original);
        this.mountedQuads = mountedQuads;
    }

    SwitchContainerModel withBody(BakedModel body) {
        return new SwitchContainerModel(body, mountedQuads);
    }

    SwitchContainerModel(BakedModel original, SwitchMount mount, Map<ModelResourceLocation, BakedModel> models) {
        this(original, new HashMap<>());
        RandomSource random = RandomSource.create(0);
        for (var type : SwitchType.values()) {
            for (int variant = 0; variant < type.modelVariants().size(); variant++) {
                BakedModel model = models.get(modelLocation(type, type.modelVariants().get(variant)));
                var quads = model.getQuads(null, null, random);
                var tintable = type == SwitchType.PUSH_BUTTON
                        ? models.get(dyedModelLocation(type.modelVariants().get(variant))).getQuads(null, null, random)
                        : List.<BakedQuad>of();
                for (int slot = 0; slot < SwitchMount.SLOT_COUNT; slot++) {
                    for (int turn = 0; turn < mount.rotationCount(type); turn++) {
                        bakeSlot(mount, type, variant, slot, turn, quads, tintable);
                    }
                }
            }
        }
    }

    private void bakeSlot(SwitchMount mount, SwitchType type, int variant, int slot, int turn,
                          List<BakedQuad> quads, List<BakedQuad> tintable) {
        var transform = transform(mount, slot, turn);
        mountedQuads.put(new SwitchContainerBlockEntity.Visual(slot, type, variant, turn, DyeColor.GREEN),
                transformQuads(quads, transform));
        if (tintable.isEmpty()) return;
        var transformed = transformQuads(tintable, transform);
        for (DyeColor color : DyeColor.values()) {
            if (color == DyeColor.GREEN) continue;
            // Only the cap quads get a dye tint index. Every colour reuses the cabinet quads and vertex positions.
            var dyed = transformed.stream().map(quad -> quad.isTinted()
                    ? new BakedQuad(quad.getVertices(), color.getId(), quad.getDirection(), quad.getSprite(),
                            quad.isShade(), quad.hasAmbientOcclusion()) : quad).toList();
            mountedQuads.put(new SwitchContainerBlockEntity.Visual(slot, type, variant, turn, color), dyed);
        }
    }

    private static List<BakedQuad> transformQuads(List<BakedQuad> quads, Matrix4f transform) {
        var moveQuad = QuadTransformers.applying(new Transformation(transform));
        var transformed = new ArrayList<BakedQuad>(quads.size());
        for (var quad : quads) {
            var copy = new BakedQuad(quad.getVertices().clone(), quad.getTintIndex(),
                    Direction.rotate(transform, quad.getDirection()), quad.getSprite(), quad.isShade(),
                    quad.hasAmbientOcclusion());
            moveQuad.processInPlace(copy);
            transformed.add(copy);
        }
        return List.copyOf(transformed);
    }

    private static Matrix4f transform(SwitchMount mount, int slot, int turn) {
        Vec3 offset = mount.transform(slot, turn, 0, 0, 0);
        Vec3 x = mount.transform(slot, turn, 1, 0, 0).subtract(offset);
        Vec3 y = mount.transform(slot, turn, 0, 1, 0).subtract(offset);
        Vec3 z = mount.transform(slot, turn, 0, 0, 1).subtract(offset);
        return new Matrix4f(
                (float) x.x, (float) x.y, (float) x.z, 0,
                (float) y.x, (float) y.y, (float) y.z, 0,
                (float) z.x, (float) z.y, (float) z.z, 0,
                (float) offset.x, (float) offset.y, (float) offset.z, 1);
    }

    private static ModelResourceLocation modelLocation(SwitchType type, String variant) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
                "block/switches/mounted_" + type.id() + "_" + variant));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        for (var type : SwitchType.values()) {
            for (String variant : type.modelVariants()) event.register(modelLocation(type, variant));
        }
        for (String variant : SwitchType.PUSH_BUTTON.modelVariants()) event.register(dyedModelLocation(variant));
    }

    private static ModelResourceLocation dyedModelLocation(String variant) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
                "block/switches/dyed_push_button_" + variant));
    }

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> DyeColor.byId(tintIndex).getTextureDiffuseColor(),
                ModBlocks.SWITCH_CONTAINER.get(), ModBlocks.CONTROL_CONSOLE.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> stack.getOrDefault(ModDataComponents.PUSH_BUTTON_COLOR.get(), DyeColor.GREEN)
                .getTextureDiffuseColor(), ModItems.PUSH_BUTTON.get());
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
        var body = super.getQuads(state, side, random, data, type);
        var visuals = data.get(SwitchContainerBlockEntity.VISUALS);
        if (side != null || visuals == null || visuals.isEmpty()) return body;
        if (body.isEmpty() && visuals.size() == 1) return mountedQuads.get(visuals.getFirst());
        var quads = new ArrayList<>(body);
        for (var visual : visuals) quads.addAll(mountedQuads.get(visual));
        return quads;
    }

    @SubscribeEvent
    public static void highlightSwitch(RenderHighlightEvent.Block event) {
        var level = Minecraft.getInstance().level;
        var hit = event.getTarget();
        var pos = hit.getBlockPos();
        if (level == null || !(level.getBlockState(pos).getBlock() instanceof SwitchContainerBlock)
                || !(level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container)) return;

        var shape = container.selection(hit);
        if (shape.isEmpty()) return;
        event.setCanceled(true);
        var pose = event.getPoseStack().last();
        var lines = event.getMultiBufferSource().getBuffer(RenderType.lines());
        Vec3 offset = Vec3.atLowerCornerOf(pos).subtract(event.getCamera().getPosition());
        shape.forAllEdges((x0, y0, z0, x1, y1, z1) -> {
            Vec3 normal = new Vec3(x1 - x0, y1 - y0, z1 - z0).normalize();
            lines.addVertex(pose, (float) (x0 + offset.x), (float) (y0 + offset.y), (float) (z0 + offset.z))
                    .setColor(0, 0, 0, 102).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
            lines.addVertex(pose, (float) (x1 + offset.x), (float) (y1 + offset.y), (float) (z1 + offset.z))
                    .setColor(0, 0, 0, 102).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        });
    }
}
