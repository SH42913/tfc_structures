package com.farco.tfc_structures.config;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum TFCReplacementType implements StringRepresentable {
    STONE,
    BRICK,
    WOOD,
    SOIL,
    SAND,
    ORE,
    SKIP;

    public static final Codec<TFCReplacementType> CODEC = StringRepresentable.fromEnum(TFCReplacementType::values);

    public static TFCReplacementType byName(String name) {
        return valueOf(name.toUpperCase(Locale.ROOT));
    }

    @Override
    public String getSerializedName() {
        return name();
    }
}
