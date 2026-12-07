package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainArrangement;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.CompositeModel;

import java.util.IdentityHashMap;

final class WeightedCurtainItemModel extends BakedModelWrapper<BakedModel> {
    private final ItemOverrides overrides;

    private WeightedCurtainItemModel(BakedModel original, BakedModel[] weights) {
        super(original);
        var composites = new IdentityHashMap<BakedModel, BakedModel[]>();
        overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                var resolved = original.getOverrides().resolve(original, stack, level, entity, seed);
                if (resolved == null) resolved = original;
                if (!StripCurtainItem.weighted(stack)) return resolved;
                int arrangement = StripCurtainItem.arrangement(stack).ordinal();
                var variants = composites.computeIfAbsent(resolved, ignored -> new BakedModel[weights.length]);
                if (variants[arrangement] == null) {
                    var builder = CompositeModel.Baked.builder(resolved.useAmbientOcclusion(), resolved.isGui3d(),
                            resolved.usesBlockLight(), resolved.getParticleIcon(), ItemOverrides.EMPTY, resolved.getTransforms());
                    builder.addLayer(weights[arrangement]);
                    builder.addLayer(resolved);
                    variants[arrangement] = builder.build();
                }
                return variants[arrangement];
            }
        };
    }

    @Override
    public ItemOverrides getOverrides() { return overrides; }

    private static ModelResourceLocation weights(CurtainArrangement arrangement) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
                "item/industrial_strip_curtain_variants/weights_" + arrangement.id()));
    }

    static void register(ModelEvent.RegisterAdditional event) {
        for (var arrangement : CurtainArrangement.values()) event.register(weights(arrangement));
    }

    static void bake(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var weights = new BakedModel[CurtainArrangement.values().length];
        for (var arrangement : CurtainArrangement.values()) weights[arrangement.ordinal()] = models.get(weights(arrangement));
        var item = ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, "industrial_strip_curtain"));
        models.computeIfPresent(item, (key, original) -> new WeightedCurtainItemModel(original, weights));
    }
}
