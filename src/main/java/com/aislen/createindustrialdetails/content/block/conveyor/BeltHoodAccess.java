package com.aislen.createindustrialdetails.content.block.conveyor;

public interface BeltHoodAccess {
    HoodMaterial cidHoodMaterial();
    int cidHoodHeight();
    void cidSetHood(HoodMaterial material, int height);
}
