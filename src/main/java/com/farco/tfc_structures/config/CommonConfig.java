package com.farco.tfc_structures.config;

import com.farco.tfc_structures.TFCStructuresMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class CommonConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.ConfigValue<String> DATAPACKS_FOLDER = BUILDER
            .comment("Folder relative to game folder where datapacks(incl. generated one) will be placed")
            .comment("Eg, you can use \"datapacks\" name to load all datapacks from that folder")
            .comment("Be cautious, all datapacks in this folder will always be loaded")
            .define("datapacksFolder", TFCStructuresMod.MODID + "_datapacks");

    private static final ForgeConfigSpec.BooleanValue BIOMES_TAGS_STRUCTURES_TO_LOGS = BUILDER
            .comment("Print all biomes, biome tags and structures to logs upon world loading")
            .comment("You'll able to find it with [BIOME], [BIOME_TAG] and [STRUCTURE] tags")
            .define("biomesTagsStructuresToLogs", false);

    private static final ForgeConfigSpec.BooleanValue FALLBACK_TO_TFC_STRUCTURES_LOOT = BUILDER
            .comment("Should Dynamic TFC Structures fallback to mod built-in loot tables or not")
            .comment("It will be happen if mod can't get overridden loot table from lootTablesOverrideMap of Structure")
            .comment("(eg, it will use tfc_structures:chests/desert_pyramid instead of minecraft:chests/desert_pyramid)")
            .comment("Works only when TerraFirmaCraft is installed")
            .define("fallbackToTfcStructuresLoot", true);

    private static final ForgeConfigSpec.BooleanValue OVERRIDE_LOOT_TABLES_FOR_ALL_BLOCKS = BUILDER
            .comment("Should lootTablesOverrideMap and fallbackToTfcStructuresLoot be applied to all structure containers")
            .comment("If false, loot tables will be overridden only for containers that were replaced by preset")
            .define("overrideLootTablesForAllBlocks", true);

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> ALLOWED_DIMENSIONS = BUILDER
            .comment("Dimensions where structure blocks will be replaced")
            .comment("Empty list disables block replacements in all dimensions")
            .defineListAllowEmpty("allowedDimensions", List.of(Level.OVERWORLD.location().toString()), CommonConfig::validateDimensionId);

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOSSY_BLOCKS = BUILDER
            .comment("List to separate mossy blocks from others (it will generate #mossy_stones tag)")
            .defineList("mossyBlocks", List.of(
                    "minecraft:mossy_cobblestone",
                    "minecraft:mossy_cobblestone_slab",
                    "minecraft:mossy_cobblestone_stairs",
                    "minecraft:mossy_cobblestone_wall",
                    "minecraft:mossy_stone_brick_slab",
                    "minecraft:mossy_stone_brick_stairs",
                    "minecraft:mossy_stone_brick_wall",
                    "minecraft:mossy_stone_bricks"
            ), CommonConfig::validateBlockIds);

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> STRIPPED_LOGS = BUILDER
            .comment("List to separate stripped logs from others (it will generate #stripped_log tag)")
            .defineList("strippedLogs", List.of(
                    "minecraft:stripped_oak_log",
                    "minecraft:stripped_spruce_log",
                    "minecraft:stripped_birch_log",
                    "minecraft:stripped_jungle_log",
                    "minecraft:stripped_acacia_log",
                    "minecraft:stripped_dark_oak_log",
                    "minecraft:stripped_mangrove_log",
                    "minecraft:stripped_cherry_log"
            ), CommonConfig::validateBlockIds);

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> STRIPPED_WOOD = BUILDER
            .comment("List to separate stripped wood from others (it will generate #stripped_wood tag)")
            .defineList("strippedWood", List.of(
                    "minecraft:stripped_oak_wood",
                    "minecraft:stripped_spruce_wood",
                    "minecraft:stripped_birch_wood",
                    "minecraft:stripped_jungle_wood",
                    "minecraft:stripped_acacia_wood",
                    "minecraft:stripped_dark_oak_wood",
                    "minecraft:stripped_mangrove_wood",
                    "minecraft:stripped_cherry_wood"
            ), CommonConfig::validateBlockIds);

    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> CRACKED_BRICKS = BUILDER
            .comment("List to separate cracked bricks from others (it will generate #cracked_bricks tag)")
            .defineList("crackedBricks", List.of(
                    "minecraft:cracked_stone_bricks",
                    "minecraft:cracked_deepslate_bricks",
                    "minecraft:cracked_deepslate_tiles"
            ), CommonConfig::validateBlockIds);

    private static final ForgeConfigSpec.ConfigValue<String> DEFAULT_EMPTY_CHEST_LOOT_TABLE = BUILDER
            .comment("Loot table that will be used as emptyChestLootTable field for every new Structure in StructureConfig")
            .define("defaultEmptyChestLootTable", "");

    private static final ForgeConfigSpec SPEC = BUILDER.build();

    private static final String FILE_NAME = TFCStructuresMod.MODID + "/common-config.toml";

    private static volatile Set<ResourceLocation> allowedDimensionsSet;

    public static void register(FMLJavaModLoadingContext modLoadingContext) {
        modLoadingContext.registerConfig(ModConfig.Type.COMMON, SPEC, FILE_NAME);
    }

    public static boolean isLoaded() {
        return SPEC.isLoaded();
    }

    public static String getDatapacksFolder() {
        return getValueOrDefault(DATAPACKS_FOLDER);
    }

    public static boolean getBiomesTagsStructuresToLogs() {
        return getValueOrDefault(BIOMES_TAGS_STRUCTURES_TO_LOGS);
    }

    public static boolean getFallbackToTfcStructuresLoot() {
        return getValueOrDefault(FALLBACK_TO_TFC_STRUCTURES_LOOT);
    }

    public static boolean getOverrideLootTablesForAllBlocks() {
        return getValueOrDefault(OVERRIDE_LOOT_TABLES_FOR_ALL_BLOCKS);
    }

    public static List<? extends String> getMossyBlocks() {
        return getValueOrDefault(MOSSY_BLOCKS);
    }

    public static List<? extends String> getStrippedLogs() {
        return getValueOrDefault(STRIPPED_LOGS);
    }

    public static List<? extends String> getStrippedWood() {
        return getValueOrDefault(STRIPPED_WOOD);
    }

    public static List<? extends String> getCrackedBricks() {
        return getValueOrDefault(CRACKED_BRICKS);
    }

    public static String getDefaultEmptyChestLootTable() {
        return getValueOrDefault(DEFAULT_EMPTY_CHEST_LOOT_TABLE);
    }

    private static <T> T getValueOrDefault(ForgeConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static void refreshAllowedDimensions() {
        allowedDimensionsSet = getValueOrDefault(ALLOWED_DIMENSIONS).stream()
                .map(ResourceLocation::tryParse)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static boolean validateDimensionId(Object dimensionId) {
        return dimensionId instanceof String && ResourceLocation.tryParse((String) dimensionId) != null;
    }

    private static boolean validateBlockIds(Object blockId) {
        if (blockId instanceof String blockIdString) {
            ResourceLocation location = ResourceLocation.tryParse(blockIdString);
            return location != null && ForgeRegistries.BLOCKS.containsKey(location);
        } else {
            return false;
        }
    }

    public static boolean isAvailableToReplace(@NotNull WorldGenLevel worldGenLevel) {
        Set<ResourceLocation> dimensions = allowedDimensionsSet;
        if (dimensions == null) {
            TFCStructuresMod.LOGGER.warn("allowedDimensions has not been loaded yet, skipping block replacements");
            return false;
        }

        if (dimensions.isEmpty()) {
            return false;
        }

        return dimensions.contains(worldGenLevel.getLevel().dimension().location());
    }
}
