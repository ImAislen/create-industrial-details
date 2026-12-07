package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import net.minecraft.util.StringRepresentable;

public enum CurtainRailStyle implements StringRepresentable {
    INDUSTRIAL("false", "industrial"),
    GALVANIZED("true", "galvanized"),
    SLIDING("sliding", "sliding"),
    SENSOR("sensor", "sensor");

    private final String stateName;
    private final String id;

    CurtainRailStyle(String stateName, String id) {
        this.stateName = stateName;
        this.id = id;
    }

    @Override
    public String getSerializedName() { return stateName; }

    public String id() { return id; }

    static CurtainRailStyle fromId(String id) {
        for (var rail : values()) if (rail.id.equals(id)) return rail;
        return INDUSTRIAL;
    }
}
