package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import net.minecraft.util.StringRepresentable;

public enum CurtainFlapStyle implements StringRepresentable {
    OPAQUE("false", "standard", false, Profile.STANDARD),
    CLEAR("true", "translucent", true, Profile.LIGHT),
    AMBER("amber", "amber", true, Profile.LIGHT),
    BLUE("blue", "blue", true, Profile.REINFORCED),
    WARNING("warning", "warning", true, Profile.LIGHT),
    RIBBED("ribbed", "ribbed", true, Profile.REINFORCED),
    HEAVY_RUBBER("heavy_rubber", "heavy_rubber", false, Profile.HEAVY),
    FROSTED("frosted", "frosted", true, Profile.REINFORCED),
    HAZARD("hazard", "hazard", false, Profile.STANDARD);

    private static final CurtainFlapStyle[] STYLES = values();

    static CurtainFlapStyle byPackedId(int id) {
        return id > 0 && id <= STYLES.length ? STYLES[id - 1] : null;
    }

    private final String stateName;
    private final String itemName;
    private final boolean translucent;
    private final Profile profile;

    CurtainFlapStyle(String stateName, String itemName, boolean translucent, Profile profile) {
        this.stateName = stateName;
        this.itemName = itemName;
        this.translucent = translucent;
        this.profile = profile;
    }

    @Override
    public String getSerializedName() {
        return stateName;
    }

    public String itemName() {
        return itemName;
    }

    public boolean translucent() {
        return translucent;
    }

    public Profile profile() { return profile; }

    public static CurtainFlapStyle fromItem(String value) {
        for (var style : values()) {
            if (style.itemName.equals(value)) return style;
        }
        return OPAQUE;
    }

    public enum Profile {
        STANDARD(1, 1, 1, 30, 1, .14, 1),
        LIGHT(1.08f, 1.12f, 1.2f, 32, 1.08f, .135, 1),
        REINFORCED(.94f, .9f, .9f, 28, .93f, .155, .9f),
        HEAVY(.62f, .5f, .43f, 19, .74f, .22, .48f);

        final float entity, item, airflow, limit, rate, rebound;
        final float[] decay = new float[32];

        Profile(float entity, float item, float airflow, float limit, float rate, double damping, float rebound) {
            this.entity = entity;
            this.item = item;
            this.airflow = airflow;
            this.limit = limit;
            this.rate = rate;
            this.rebound = rebound;
            var flap = net.createmod.catnip.animation.LerpedFloat.linear().startWithValue(1)
                    .chase(0, damping, net.createmod.catnip.animation.LerpedFloat.Chaser.EXP);
            for (int i = 0; i < decay.length - 1; i++) {
                decay[i] = flap.getValue();
                flap.tickChaser();
            }
        }
    }
}
