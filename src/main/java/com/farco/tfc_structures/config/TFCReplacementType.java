package com.farco.tfc_structures.config;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum TFCReplacementType implements StringRepresentable {
    STONE,
    BRICK,
    WOOD,
    SOIL,
    SAND,
    ORE,
    SKIP;

    public static final Codec<TFCReplacementType> CODEC = StringRepresentable.fromEnum(TFCReplacementType::values);

    @Override
    public String getSerializedName() {
        return name();
    }
}
