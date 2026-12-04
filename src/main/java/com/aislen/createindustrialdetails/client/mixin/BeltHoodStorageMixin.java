package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoodAccess;
import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.aislen.createindustrialdetails.content.block.conveyor.HoodMaterial;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeltBlockEntity.class)
abstract class BeltHoodStorageMixin implements BeltHoodAccess {
    @Unique private HoodMaterial cid$hoodMaterial;
    @Unique private int cid$hoodHeight;

    @Override
    public HoodMaterial cidHoodMaterial() { return cid$hoodMaterial; }

    @Override
    public int cidHoodHeight() { return cid$hoodHeight; }

    @Override
    public void cidSetHood(HoodMaterial material, int height) {
        cid$hoodHeight = material == null ? 0 : Math.clamp(height, 0, 2);
        cid$hoodMaterial = cid$hoodHeight == 0 ? null : material;
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void cid$saveHood(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if (cid$hoodHeight == 0) return;
        tag.putString("CIDHoodMaterial", cid$hoodMaterial.name());
        tag.putByte("CIDHoodHeight", (byte) cid$hoodHeight);
    }

    @Inject(method = "read", at = @At("RETURN"))
    private void cid$loadHood(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        int before = cid$hoodHeight;
        var previous = cid$hoodMaterial;
        String id = tag.getString("CIDHoodMaterial");
        HoodMaterial material = null;
        for (var candidate : HoodMaterial.values()) {
            if (candidate.name().equals(id)) material = candidate;
        }
        cidSetHood(material, tag.getByte("CIDHoodHeight"));
        if (clientPacket && (before != cid$hoodHeight || previous != cid$hoodMaterial)) {
            BeltHoods.refresh((BeltBlockEntity) (Object) this);
        }
    }
}
