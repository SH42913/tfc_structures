package com.farco.tfc_structures.config;

import com.farco.tfc_structures.TFCStructuresMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class PresetContainer {
    public static final String NO_REPLACE_PRESET_NAME = "no-replace";
    public static final String DEFAULT_OVERWORLD_PRESET_NAME = "overworld-common";
    private static final String FOLDER_NAME = "presets";

    private final Path presetsFolderPath;
    private final JsonConfigProvider configProvider;
    // Replaced as a whole on reload, so worldgen threads never see a map being modified
    private volatile Map<String, ReplacementPreset> presets = Map.of();

    public PresetContainer(Path configFolderPath) {
        presetsFolderPath = configFolderPath.resolve(FOLDER_NAME);
        configProvider = new JsonConfigProvider(presetsFolderPath);
    }

    public void loadPresets() {
        if (!Files.exists(presetsFolderPath)) {
            createDefaultPresets();
        }

        var loadedPresets = new HashMap<String, ReplacementPreset>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(presetsFolderPath)) {
            for (Path path : stream) {
                if (!Files.isRegularFile(path)) {
                    continue;
                }

                var fileNameWithExt = path.getFileName().toString();
                ReplacementPreset preset = configProvider.load(fileNameWithExt, ReplacementPreset.CODEC, () -> null);
                if (preset == null) {
                    TFCStructuresMod.LOGGER.error("Can't load preset {}", fileNameWithExt);
                    continue;
                }

                var lastDotIndex = fileNameWithExt.lastIndexOf('.');
                var fileName = lastDotIndex > 0 ? fileNameWithExt.substring(0, lastDotIndex) : fileNameWithExt;
                loadedPresets.put(fileName, preset);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        presets = loadedPresets;
    }

    public ReplacementPreset getPresetByName(String name) {
        return presets.get(name);
    }

    private void createDefaultPresets() {
        try {
            Files.createDirectories(presetsFolderPath);

            var emptyPreset = new ReplacementPreset(Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
            configProvider.save(NO_REPLACE_PRESET_NAME + ".json", emptyPreset, ReplacementPreset.CODEC);

            var defaultOverworldPreset = getDefaultOverworldPreset();
            configProvider.save(DEFAULT_OVERWORLD_PRESET_NAME + ".json", defaultOverworldPreset, ReplacementPreset.CODEC);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static ReplacementPreset getDefaultOverworldPreset() {
        return new ReplacementPreset(getDefaultDirect(), getDefaultRandom(), getDefaultTFCWorld());
    }

    private static @NotNull List<ReplacementPreset.Direct> getDefaultDirect() {
        List<ReplacementPreset.Direct> list = new ArrayList<>();
        list.add(new ReplacementPreset.Direct("minecraft:iron_block", "tfc:metal/block/wrought_iron"));
        list.add(new ReplacementPreset.Direct("minecraft:gold_block", "tfc:metal/block/gold"));
        list.add(new ReplacementPreset.Direct("minecraft:cake", "tfc:cake"));
        list.add(new ReplacementPreset.Direct("minecraft:pumpkin", "tfc:pumpkin"));
        list.add(new ReplacementPreset.Direct("minecraft:pumpkin_stem", "tfc:crop/pumpkin"));
        list.add(new ReplacementPreset.Direct("minecraft:melon", "tfc:melon"));
        list.add(new ReplacementPreset.Direct("minecraft:melon_stem", "tfc:crop/melon"));
        list.add(new ReplacementPreset.Direct("minecraft:hay_block", "tfc:thatch"));
        list.add(new ReplacementPreset.Direct("minecraft:dandelion", "tfc:plant/dandelion"));
        list.add(new ReplacementPreset.Direct("minecraft:poppy", "tfc:plant/poppy"));
        list.add(new ReplacementPreset.Direct("minecraft:blue_orchid", "tfc:plant/blue_orchid"));
        list.add(new ReplacementPreset.Direct("minecraft:allium", "tfc:plant/allium"));
        list.add(new ReplacementPreset.Direct("minecraft:azure_bluet", "tfc:plant/houstonia"));
        list.add(new ReplacementPreset.Direct("minecraft:red_tulip", "tfc:plant/tulip_red"));
        list.add(new ReplacementPreset.Direct("minecraft:orange_tulip", "tfc:plant/tulip_orange"));
        list.add(new ReplacementPreset.Direct("minecraft:white_tulip", "tfc:plant/tulip_white"));
        list.add(new ReplacementPreset.Direct("minecraft:pink_tulip", "tfc:plant/tulip_pink"));
        list.add(new ReplacementPreset.Direct("minecraft:oxeye_daisy", "tfc:plant/oxeye_daisy"));
        list.add(new ReplacementPreset.Direct("minecraft:cornflower", "tfc:plant/grape_hyacinth"));
        list.add(new ReplacementPreset.Direct("minecraft:lily_of_the_valley", "tfc:plant/lily_of_the_valley"));
        list.add(new ReplacementPreset.Direct("minecraft:pink_petals", "tfc:plant/maiden_pink"));
        list.add(new ReplacementPreset.Direct("minecraft:sunflower", "tfc:plant/hibiscus"));
        list.add(new ReplacementPreset.Direct("minecraft:lilac", "tfc:plant/lilac"));
        list.add(new ReplacementPreset.Direct("minecraft:rose_bush", "tfc:plant/rose"));
        list.add(new ReplacementPreset.Direct("minecraft:peony", "tfc:plant/foxglove"));
        list.add(new ReplacementPreset.Direct("minecraft:grass", "tfc:plant/bromegrass"));
        list.add(new ReplacementPreset.Direct("minecraft:fern", "tfc:plant/lady_fern"));
        list.add(new ReplacementPreset.Direct("minecraft:dead_bush", "tfc:plant/dead_bush"));
        list.add(new ReplacementPreset.Direct("minecraft:vine", "tfc:plant/jungle_vines"));
        list.add(new ReplacementPreset.Direct("minecraft:tall_grass", "tfc:plant/tall_fescue_grass"));
        list.add(new ReplacementPreset.Direct("minecraft:large_fern", "tfc:plant/ostrich_fern"));
        list.add(new ReplacementPreset.Direct("minecraft:seagrass", "tfc:plant/turtle_grass"));
        list.add(new ReplacementPreset.Direct("minecraft:sea_pickle", "tfc:sea_pickle"));
        list.add(new ReplacementPreset.Direct("minecraft:kelp", "tfc:plant/leafy_kelp"));
        list.add(new ReplacementPreset.Direct("minecraft:kelp_plant", "tfc:plant/leafy_kelp_plant"));
        list.add(new ReplacementPreset.Direct("minecraft:granite", "tfc:rock/hardened/granite"));
        list.add(new ReplacementPreset.Direct("minecraft:granite_stairs", "tfc:rock/raw/granite_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:granite_slab", "tfc:rock/raw/granite_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:granite_wall", "tfc:rock/raw/granite_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_granite", "tfc:rock/smooth/granite"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_granite_stairs", "tfc:rock/smooth/granite_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_granite_slab", "tfc:rock/smooth/granite_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:diorite", "tfc:rock/hardened/diorite"));
        list.add(new ReplacementPreset.Direct("minecraft:diorite_stairs", "tfc:rock/raw/diorite_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:diorite_slab", "tfc:rock/raw/diorite_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:diorite_wall", "tfc:rock/raw/diorite_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_diorite", "tfc:rock/smooth/diorite"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_diorite_stairs", "tfc:rock/smooth/diorite_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_diorite_slab", "tfc:rock/smooth/diorite_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:andesite", "tfc:rock/hardened/andesite"));
        list.add(new ReplacementPreset.Direct("minecraft:andesite_stairs", "tfc:rock/raw/andesite_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:andesite_slab", "tfc:rock/raw/andesite_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:andesite_wall", "tfc:rock/raw/andesite_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_andesite", "tfc:rock/smooth/andesite"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_andesite_stairs", "tfc:rock/smooth/andesite_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_andesite_slab", "tfc:rock/smooth/andesite_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate", "tfc:rock/hardened/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:cobbled_deepslate", "tfc:rock/hardened/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:cobbled_deepslate_stairs", "tfc:rock/raw/basalt_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:cobbled_deepslate_slab", "tfc:rock/raw/basalt_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:cobbled_deepslate_wall", "tfc:rock/raw/basalt_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_deepslate", "tfc:rock/smooth/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_deepslate_stairs", "tfc:rock/smooth/basalt_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_deepslate_slab", "tfc:rock/smooth/basalt_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:polished_deepslate_wall", "tfc:rock/smooth/basalt_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_bricks", "tfc:rock/bricks/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_brick_stairs", "tfc:rock/bricks/basalt_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_brick_slab", "tfc:rock/bricks/basalt_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_brick_wall", "tfc:rock/bricks/basalt_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_tiles", "tfc:rock/bricks/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_tile_stairs", "tfc:rock/bricks/basalt_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_tile_slab", "tfc:rock/bricks/basalt_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:deepslate_tile_wall", "tfc:rock/bricks/basalt_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:cracked_deepslate_bricks", "tfc:rock/cracked_bricks/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:cracked_deepslate_tiles", "tfc:rock/cracked_bricks/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:chiseled_deepslate", "tfc:rock/chiseled/basalt"));
        list.add(new ReplacementPreset.Direct("minecraft:raw_iron_block", "tfc:metal/block/wrought_iron"));
        list.add(new ReplacementPreset.Direct("minecraft:raw_copper_block", "minecraft:copper_block"));
        list.add(new ReplacementPreset.Direct("minecraft:raw_gold_block", "tfc:metal/block/gold"));
        list.add(new ReplacementPreset.Direct("minecraft:packed_mud", "tfc:smooth_mud_bricks"));
        list.add(new ReplacementPreset.Direct("minecraft:mud_bricks", "tfc:mud_bricks/sandy_loam"));
        list.add(new ReplacementPreset.Direct("minecraft:mud_brick_stairs", "tfc:mud_bricks/sandy_loam_stairs"));
        list.add(new ReplacementPreset.Direct("minecraft:mud_brick_slab", "tfc:mud_bricks/sandy_loam_slab"));
        list.add(new ReplacementPreset.Direct("minecraft:mud_brick_wall", "tfc:mud_bricks/sandy_loam_wall"));
        list.add(new ReplacementPreset.Direct("minecraft:sugar_cane", "tfc:wild_crop/sugarcane"));
        list.add(new ReplacementPreset.Direct("minecraft:copper_block", "tfc:metal/block/copper"));
        list.add(new ReplacementPreset.Direct("minecraft:cocoa", "minecraft:air"));
        list.add(new ReplacementPreset.Direct("minecraft:calcite", "tfc:rock/smooth/chalk"));
        list.add(new ReplacementPreset.Direct("minecraft:smooth_basalt", "tfc:rock/smooth/basalt"));
        return list;
    }

    private static @NotNull List<ReplacementPreset.Random> getDefaultRandom() {
        List<String> anvils = List.of("tfc:metal/anvil/copper", "tfc:metal/anvil/bismuth_bronze", "tfc:metal/anvil/black_bronze", "tfc:metal/anvil/bronze");
        return List.of(
                new ReplacementPreset.Random("minecraft:chain", false, List.of(
                        "tfc:metal/chain/copper",
                        "tfc:metal/chain/bismuth_bronze",
                        "tfc:metal/chain/black_bronze",
                        "tfc:metal/chain/bronze",
                        "tfc:metal/chain/wrought_iron"
                )),
                new ReplacementPreset.Random("minecraft:iron_bars", false, List.of(
                        "tfc:metal/bars/copper",
                        "tfc:metal/bars/bismuth_bronze",
                        "tfc:metal/bars/black_bronze",
                        "tfc:metal/bars/bronze",
                        "tfc:metal/bars/wrought_iron"
                )),
                new ReplacementPreset.Random("minecraft:iron_trapdoor", false, List.of(
                        "tfc:metal/trapdoor/copper",
                        "tfc:metal/trapdoor/bismuth_bronze",
                        "tfc:metal/trapdoor/black_bronze",
                        "tfc:metal/trapdoor/bronze",
                        "tfc:metal/trapdoor/wrought_iron"
                )),
                new ReplacementPreset.Random("minecraft:anvil", true, anvils),
                new ReplacementPreset.Random("minecraft:chipped_anvil", true, anvils),
                new ReplacementPreset.Random("minecraft:damaged_anvil", true, anvils),
                new ReplacementPreset.Random("minecraft:wheat", true, List.of(
                        "tfc:crop/barley",
                        "tfc:crop/oat",
                        "tfc:crop/rye",
                        "tfc:crop/wheat"
                )),
                new ReplacementPreset.Random("minecraft:beetroots", true, List.of(
                        "tfc:crop/beet",
                        "tfc:crop/cabbage",
                        "tfc:crop/soybean"
                )),
                new ReplacementPreset.Random("minecraft:potatoes", true, List.of(
                        "tfc:crop/potato",
                        "tfc:crop/onion",
                        "tfc:crop/garlic",
                        "tfc:crop/pumpkin",
                        "tfc:crop/melon",
                        "tfc:crop/squash"
                )),
                new ReplacementPreset.Random("minecraft:carrots", true, List.of(
                        "tfc:crop/carrot",
                        "tfc:crop/yellow_bell_pepper",
                        "tfc:crop/red_bell_pepper"
                )),
                new ReplacementPreset.Random("minecraft:magma_block", true, List.of(
                        "tfc:rock/magma/granite",
                        "tfc:rock/magma/diorite",
                        "tfc:rock/magma/gabbro",
                        "tfc:rock/magma/rhyolite",
                        "tfc:rock/magma/basalt",
                        "tfc:rock/magma/andesite",
                        "tfc:rock/magma/dacite"
                )),
                new ReplacementPreset.Random("minecraft:white_bed", true, List.of(
                        "minecraft:white_bed",
                        "minecraft:light_gray_bed",
                        "minecraft:gray_bed",
                        "minecraft:black_bed",
                        "minecraft:brown_bed",
                        "minecraft:red_bed",
                        "minecraft:orange_bed",
                        "minecraft:yellow_bed",
                        "minecraft:lime_bed",
                        "minecraft:green_bed",
                        "minecraft:cyan_bed",
                        "minecraft:light_blue_bed",
                        "minecraft:blue_bed",
                        "minecraft:purple_bed",
                        "minecraft:magenta_bed",
                        "minecraft:pink_bed"
                ))
        );
    }

    private static @NotNull List<ReplacementPreset.TFCWorld> getDefaultTFCWorld() {
        var ignoreNames = List.of("nether", "prismarine", "end", "infested", "blackstone", "dripstone", "soul", "suspicious", "potted");
        var stoneNames = List.of("stone");
        var stoneIgnore = List.of("stonecutter", "grindstone", "lodestone", "glowstone", "redstone");
        var brickNames = List.of("brick");
        var sandNames = List.of("sand", "gravel");
        var oreNames = List.of("ore");
        var woodNames = WoodType.values().map(WoodType::name).toList();
        var woodIgnore = List.of("bamboo");
        var woodBlocksSet = Set.of(Blocks.CRAFTING_TABLE, Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BOOKSHELF, Blocks.CHISELED_BOOKSHELF,
                Blocks.AZALEA, Blocks.FLOWERING_AZALEA, Blocks.AZALEA_LEAVES, Blocks.FLOWERING_AZALEA_LEAVES);
        var soilBlockSet = Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT_PATH, Blocks.DIRT, Blocks.FARMLAND, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS);

        var list = new ArrayList<ReplacementPreset.TFCWorld>();
        for (var entry : ForgeRegistries.BLOCKS.getEntries()) {
            ResourceLocation location = entry.getKey().location();
            if (!location.getNamespace().equals("minecraft")) {
                continue;
            }

            String name = location.getPath();
            if (containsAny(name, ignoreNames)) {
                continue;
            }

            TFCReplacementType conversionType;
            Block block = entry.getValue();
            if (woodBlocksSet.contains(block) || containsAny(name, woodNames, woodIgnore)) {
                conversionType = TFCReplacementType.WOOD;
            } else if (soilBlockSet.contains(block)) {
                conversionType = TFCReplacementType.SOIL;
            } else if (containsAny(name, brickNames)) {
                conversionType = TFCReplacementType.BRICK;
            } else if (containsAny(name, sandNames)) {
                conversionType = TFCReplacementType.SAND;
            } else if (containsAny(name, oreNames)) {
                conversionType = TFCReplacementType.ORE;
            } else if (containsAny(name, stoneNames, stoneIgnore)) {
                conversionType = TFCReplacementType.STONE;
            } else {
                continue;
            }

            list.add(new ReplacementPreset.TFCWorld(location, conversionType));
        }

        list.sort(Comparator.comparing(ReplacementPreset.TFCWorld::original));
        return list;
    }

    private static boolean containsAny(String name, List<String> allowedValues) {
        return containsAny(name, allowedValues, null);
    }

    private static boolean containsAny(String name, List<String> allowedValues, List<String> ignoredValues) {
        if (ignoredValues != null) {
            if (containsAny(name, ignoredValues)) {
                return false;
            }
        }

        for (String keyword : allowedValues) {
            if (name.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}