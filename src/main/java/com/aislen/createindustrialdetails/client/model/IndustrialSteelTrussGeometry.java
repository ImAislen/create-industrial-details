package com.aislen.createindustrialdetails.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.util.GsonHelper;
import net.neoforged.neoforge.client.RenderTypeGroup;
import net.neoforged.neoforge.client.model.IModelBuilder;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.geometry.UnbakedGeometryHelper;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

final class IndustrialSteelTrussGeometry implements IUnbakedGeometry<IndustrialSteelTrussGeometry> {
    private final List<Member> members;

    private IndustrialSteelTrussGeometry(List<Member> members) {
        this.members = List.copyOf(members);
    }

    static IndustrialSteelTrussGeometry read(JsonObject model, JsonDeserializationContext context) {
        List<Member> members = new ArrayList<>();
        for (var entry : GsonHelper.getAsJsonArray(model, "truss_elements")) {
            JsonObject element = entry.getAsJsonObject().deepCopy();
            String name = GsonHelper.getAsString(element, "name");
            var rotation = element.remove("rotation");
            Matrix4f transform = rotation == null ? new Matrix4f() : rotation(rotation.getAsJsonObject());
            members.add(new Member(context.deserialize(element, BlockElement.class), transform, braceFace(name)));
        }
        return new IndustrialSteelTrussGeometry(members);
    }

    private static Direction braceFace(String name) {
        if (!name.contains(" Beam ")) return null;
        return switch (name.substring(0, name.indexOf(' '))) {
            case "Top" -> Direction.UP;
            case "Bottom" -> Direction.DOWN;
            case "North" -> Direction.NORTH;
            case "South" -> Direction.SOUTH;
            case "East" -> Direction.EAST;
            case "West" -> Direction.WEST;
            default -> throw new JsonParseException("Unknown truss brace: " + name);
        };
    }

    private static Matrix4f rotation(JsonObject rotation) {
        var origin = rotation.getAsJsonArray("origin");
        float x = origin.get(0).getAsFloat() / 16;
        float y = origin.get(1).getAsFloat() / 16;
        float z = origin.get(2).getAsFloat() / 16;
        Matrix4f transform = new Matrix4f().translation(x, y, z);
        if (rotation.has("axis")) {
            float angle = radians(GsonHelper.getAsFloat(rotation, "angle"));
            switch (GsonHelper.getAsString(rotation, "axis")) {
                case "x" -> transform.rotateX(angle);
                case "y" -> transform.rotateY(angle);
                case "z" -> transform.rotateZ(angle);
                default -> throw new JsonParseException("Unknown truss rotation axis");
            }
        } else {
            transform.rotateZYX(radians(GsonHelper.getAsFloat(rotation, "z")),
                    radians(GsonHelper.getAsFloat(rotation, "y")), radians(GsonHelper.getAsFloat(rotation, "x")));
        }
        return transform.translate(-x, -y, -z);
    }

    private static float radians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                          Function<Material, TextureAtlasSprite> sprites, ModelState modelState, ItemOverrides overrides) {
        var base = IModelBuilder.of(context.useAmbientOcclusion(), context.useBlockLight(), context.isGui3d(),
                context.getTransforms(), overrides, sprites.apply(context.getMaterial("particle")), RenderTypeGroup.EMPTY);
        var braces = new ArrayList<List<BakedQuad>>();
        for (Direction face : Direction.values()) braces.add(new ArrayList<>());
        var framework = new ArrayList<TrussFrameworkSurface>();

        for (Member member : members) {
            var transformer = QuadTransformers.applying(new Transformation(member.transform));
            var faces = new ArrayList<BakedQuad>();
            member.element.faces.forEach((face, elementFace) -> {
                var sprite = sprites.apply(context.getMaterial(elementFace.texture()));
                var quad = UnbakedGeometryHelper.bakeElementFace(member.element, elementFace, sprite, face, BlockModelRotation.X0_Y0);
                transformer.processInPlace(quad);
                Vector3f normal = member.transform.transformDirection(new Vector3f(face.getStepX(), face.getStepY(), face.getStepZ()));
                var transformedFace = Direction.getNearest(normal.x, normal.y, normal.z);
                faces.add(new BakedQuad(quad.getVertices(), quad.getTintIndex(), transformedFace, sprite,
                        quad.isShade(), quad.hasAmbientOcclusion()));
            });
            if (member.brace == null) {
                TrussFrameworkSurface.bake(framework, faces);
            } else {
                braces.get(member.brace.ordinal()).addAll(faces);
            }
        }
        var mesh = IndustrialSteelTrussModel.mesh(framework, braces, 0, IndustrialSteelTrussModel.ALL_BRACES, 0);
        mesh.quads(null).forEach(base::addUnculledFace);
        for (Direction face : Direction.values()) mesh.quads(face).forEach(base::addUnculledFace);
        return new IndustrialSteelTrussModel(base.build(), framework, braces);
    }

    private record Member(BlockElement element, Matrix4f transform, Direction brace) {}
}
