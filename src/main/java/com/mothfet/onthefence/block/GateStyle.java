package com.mothfet.onthefence.block;

import net.minecraft.util.StringRepresentable;

public enum GateStyle implements StringRepresentable {
    SWING("swing"),
    DOUBLE("double");

    private final String name;
    GateStyle(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
