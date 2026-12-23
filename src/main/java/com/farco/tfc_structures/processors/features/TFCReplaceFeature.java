package com.farco.tfc_structures.processors.features;

import com.farco.tfc_structures.TFCStructuresMod;
import com.farco.tfc_structures.config.TFCReplacementType;
import com.farco.tfc_structures.mixin.tfc.ConnectedGrassBlockAccessorMixin;
import com.farco.tfc_structures.mixin.tfc.ForestFeatureAccessorMixin;
import com.farco.tfc_structures.processors.DummySurfaceBuilderContext;
import com.farco.tfc_structures.processors.PostProcessHelper;
import com.farco.tfc_structures.utils.Pair;
import net.dries007.tfc.common.blockentities.DecayingBlockEntity;
import net.dries007.tfc.common.blocks.SandstoneBlockType;
import net.dries007.tfc.common.blocks.TFCBlockStateProperties;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.crop.CropBlock;
import net.dries007.tfc.common.blocks.crop.DoubleCropBlock;
import net.dries007.tfc.common.blocks.crop.WildCropBlock;
import net.dries007.tfc.common.blocks.plant.ITallPlant;
import net.dries007.tfc.common.blocks.plant.PlantBlock;
import net.dries007.tfc.common.blocks.rock.Ore;
import net.dries007.tfc.common.blocks.rock.Rock;
import net.dries007.tfc.common.blocks.soil.SandBlockType;
import net.dries007.tfc.common.blocks.soil.SoilBlockType;
import net.dries007.tfc.common.blocks.wood.Wood;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.fluids.FluidProperty;
import net.dries007.tfc.common.fluids.IFluidLoggable;
import net.dries007.tfc.common.fluids.TFCFluids;
import net.dries007.tfc.util.Metal;
import net.dries007.tfc.util.climate.OverworldClimateModel;
import net.dries007.tfc.world.TFCChunkGenerator;
import net.dries007.tfc.world.biome.BiomeExtension;
import net.dries007.tfc.world.biome.TFCBiomes;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.dries007.tfc.world.chunkdata.ChunkDataProvider;
import net.dries007.tfc.world.chunkdata.RockData;
import net.dries007.tfc.world.feature.tree.*;
import net.dries007.tfc.world.settings.RockSettings;
import net.dries007.tfc.world.surface.SoilSurfaceState;
import net.dries007.tfc.world.surface.SurfaceBuilderContext;
import net.dries007.tfc.world.surface.SurfaceState;
import net.dries007.tfc.world.surface.SurfaceStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class TFCReplaceFeature implements ReplaceFeature {
    private static final TagKey<ConfiguredFeature<?, ?>> FOREST_TREES_TAG = TagKey.create(
            Registries.CONFIGURED_FEATURE,
            ResourceLocation.fromNamespaceAndPath("tfc", "forest_trees")
    );

    private static final TagKey<Block> TFC_SHELVES = TagKey.create(Registries.BLOCK, ResourceLocation.parse("tfc:bookshelves"));
    private static final Direction[] HORIZONTAL_DIRECTIONS = new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final Direction[] SEARCH_DIRECTIONS = new Direction[]{Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private final Map<ResourceLocation, TFCReplacementType> replacementMap;

    private final Map<Block, Wood.BlockType> blockToWoodBlockTypeMap;
    private final List<Pair<TagKey<Block>, Wood.BlockType>> tagToWoodBlockTypeMappings;
    private final List<Pair<Block, SoilBlockType>> blockToSoilBlockTypeMappings;
    private final List<Pair<TagKey<Block>, Ore>> tagToOreMappings;

    private boolean tfcGeneratorAvailable;
    private Registry<Block> blockRegistry;
    private DummySurfaceBuilderContext surfaceBuilderContext;
    private Biome cachedBiome;
    private BiomeExtension cachedBiomeExtension;
    private RockSettings cachedSurfaceRock;
    private Wood cachedWood;

    public TFCReplaceFeature(Map<ResourceLocation, TFCReplacementType> replacementMap) {
        this.replacementMap = replacementMap;

        blockToWoodBlockTypeMap = Map.of(
                Blocks.CRAFTING_TABLE, Wood.BlockType.WORKBENCH,
                Blocks.LECTERN, Wood.BlockType.LECTERN,
                Blocks.CHISELED_BOOKSHELF, Wood.BlockType.BOOKSHELF
        );

        tagToWoodBlockTypeMappings = List.of(
                new Pair<>(BlockTags.LEAVES, Wood.BlockType.LEAVES),
                new Pair<>(BlockTags.PLANKS, Wood.BlockType.PLANKS),
                new Pair<>(BlockTags.WOODEN_DOORS, Wood.BlockType.DOOR),
                new Pair<>(BlockTags.WOODEN_TRAPDOORS, Wood.BlockType.TRAPDOOR),
                new Pair<>(BlockTags.WOODEN_FENCES, Wood.BlockType.FENCE),
                new Pair<>(BlockTags.FENCE_GATES, Wood.BlockType.FENCE_GATE),
                new Pair<>(BlockTags.WOODEN_BUTTONS, Wood.BlockType.BUTTON),
                new Pair<>(BlockTags.WOODEN_PRESSURE_PLATES, Wood.BlockType.PRESSURE_PLATE),
                new Pair<>(BlockTags.WOODEN_SLABS, Wood.BlockType.SLAB),
                new Pair<>(BlockTags.WOODEN_STAIRS, Wood.BlockType.STAIRS),
                new Pair<>(BlockTags.STANDING_SIGNS, Wood.BlockType.SIGN),
                new Pair<>(BlockTags.WALL_SIGNS, Wood.BlockType.WALL_SIGN),
                new Pair<>(Tags.Blocks.CHESTS_TRAPPED, Wood.BlockType.TRAPPED_CHEST),
                new Pair<>(Tags.Blocks.CHESTS_WOODEN, Wood.BlockType.CHEST),
                new Pair<>(Tags.Blocks.BOOKSHELVES, Wood.BlockType.BOOKSHELF),
                new Pair<>(TFCStructuresMod.STRIPPED_LOG_TAG, Wood.BlockType.STRIPPED_LOG),
                new Pair<>(TFCStructuresMod.STRIPPED_WOOD_TAG, Wood.BlockType.STRIPPED_WOOD),
                new Pair<>(BlockTags.LOGS, Wood.BlockType.LOG),
                new Pair<>(BlockTags.SAPLINGS, Wood.BlockType.SAPLING)
        );

        blockToSoilBlockTypeMappings = List.of(
                new Pair<>(Blocks.DIRT, SoilBlockType.DIRT),
                new Pair<>(Blocks.COARSE_DIRT, SoilBlockType.MUD),
                new Pair<>(Blocks.GRASS_BLOCK, SoilBlockType.GRASS),
                new Pair<>(Blocks.DIRT_PATH, SoilBlockType.GRASS_PATH),
                new Pair<>(Blocks.FARMLAND, SoilBlockType.FARMLAND),
                new Pair<>(Blocks.ROOTED_DIRT, SoilBlockType.ROOTED_DIRT),
                new Pair<>(Blocks.MUD, SoilBlockType.MUD),
                new Pair<>(Blocks.MUD_BRICKS, SoilBlockType.MUD_BRICKS),
                new Pair<>(Blocks.MUD_BRICK_STAIRS, SoilBlockType.MUD_BRICKS),
                new Pair<>(Blocks.MUD_BRICK_SLAB, SoilBlockType.MUD_BRICKS),
                new Pair<>(Blocks.MUD_BRICK_WALL, SoilBlockType.MUD_BRICKS),
                new Pair<>(Blocks.MUDDY_MANGROVE_ROOTS, SoilBlockType.MUDDY_ROOTS),
                new Pair<>(Blocks.PODZOL, SoilBlockType.ROOTED_DIRT),
                new Pair<>(Blocks.MYCELIUM, SoilBlockType.ROOTED_DIRT)
        );

        tagToOreMappings = List.of(
                new Pair<>(BlockTags.GOLD_ORES, Ore.NATIVE_GOLD),
                new Pair<>(BlockTags.IRON_ORES, Ore.MAGNETITE),
                new Pair<>(BlockTags.DIAMOND_ORES, Ore.GRAPHITE),
                new Pair<>(BlockTags.REDSTONE_ORES, Ore.CINNABAR),
                new Pair<>(BlockTags.LAPIS_ORES, Ore.LAPIS_LAZULI),
                new Pair<>(BlockTags.COAL_ORES, Ore.BITUMINOUS_COAL),
                new Pair<>(BlockTags.EMERALD_ORES, Ore.EMERALD),
                new Pair<>(BlockTags.COPPER_ORES, Ore.NATIVE_COPPER)
        );
    }

    @Override
    public void prepareData(WorldGenLevel level, RandomSource random, ChunkPos rootChunkPos, BoundingBox box) {
        ServerChunkCache chunkSource = level.getLevel().getChunkSource();
        ChunkGenerator chunkGenerator = chunkSource.getGenerator();
        tfcGeneratorAvailable = chunkGenerator instanceof TFCChunkGenerator;
        if (!tfcGeneratorAvailable) {
            TFCStructuresMod.LOGGER.warn("Cannot use TFCReplaceFeature due TFCChunkGenerator is not in use");
            return;
        }

        blockRegistry = level.registryAccess().registryOrThrow(Registries.BLOCK);

        int x = rootChunkPos.getMiddleBlockX();
        int z = rootChunkPos.getMiddleBlockZ();
        int y = chunkGenerator.getBaseHeight(
                x,
                z,
                Heightmap.Types.WORLD_SURFACE_WG,
                level,
                chunkSource.randomState()
        );

        ChunkDataProvider provider = ChunkDataProvider.get(level);
        ChunkData chunkData = provider.get(level, rootChunkPos);
        RockData cachedRockData = chunkData.getRockData();
        cachedSurfaceRock = cachedRockData.getSurfaceRock(x, z);

        BlockPos rootChunkSurface = new BlockPos(x, y, z);
        cachedBiome = level.getBiome(rootChunkSurface).get();
        cachedBiomeExtension = TFCBiomes.getExtensionOrThrow(level, cachedBiome);

        Wood wood = null;
        int woodIndex = random.nextInt(Integer.MAX_VALUE);
        var forestEntries = getForestEntry(level, chunkData, rootChunkSurface, random);
        if (forestEntries == null || forestEntries.isEmpty()) {
            TFCStructuresMod.LOGGER.warn("Can't detect ForestEntry");
        } else {
            var forestEntry = forestEntries.get(woodIndex % forestEntries.size());
            wood = getWoodFromConfigEntry(forestEntry);
        }

        if (wood == null) {
            TFCStructuresMod.LOGGER.warn("Wood was not detected, will be used random wood");
            wood = Wood.VALUES[woodIndex % Wood.VALUES.length];
        }

        cachedWood = wood;
    }

    @Override
    public @Nullable Block replaceBlock(WorldGenLevel level, BlockPos pos, BlockState originalState, ResourceLocation originalLocation) {
        if (!tfcGeneratorAvailable) {
            return null;
        }

        TFCReplacementType replacementType = replacementMap.get(originalLocation);
        if (replacementType == null) {
            return null;
        }

        return switch (replacementType) {
            case SKIP -> null;
            case STONE ->
                    replaceTFCStone(originalState, originalState.is(TFCStructuresMod.MOSSY_TAG)
                            ? Rock.BlockType.MOSSY_COBBLE
                            : Rock.BlockType.SMOOTH);
            case BRICK ->
                    replaceTFCStone(originalState, originalState.is(TFCStructuresMod.MOSSY_TAG)
                            ? Rock.BlockType.MOSSY_BRICKS
                            : Rock.BlockType.BRICKS);
            case WOOD -> replaceTFCWood(originalState);
            case SOIL -> replaceTFCSoil(level, pos, originalState);
            case SAND -> replaceTFCSand(level, pos, originalState);
            case ORE -> replaceTFCOre(originalState);
        };
    }

    private Block replaceTFCStone(BlockState original, Rock.BlockType blockType) {
        var rock = getRockFromRockSettings(cachedSurfaceRock);
        if (rock == null) {
            TFCStructuresMod.LOGGER.warn("Rock was not detected, so it will be hardened one");
            return cachedSurfaceRock.hardened();
        }

        Block replacement;
        if (original.is(BlockTags.STONE_BUTTONS)) {
            replacement = rock.getBlock(Rock.BlockType.BUTTON).get();
        } else if (original.is(BlockTags.STONE_PRESSURE_PLATES)) {
            replacement = rock.getBlock(Rock.BlockType.PRESSURE_PLATE).get();
        } else if (original.is(BlockTags.STAIRS)) {
            replacement = rock.getStair(blockType).get();
        } else if (original.is(BlockTags.SLABS)) {
            replacement = rock.getSlab(blockType).get();
        } else if (original.is(BlockTags.WALLS)) {
            replacement = rock.getWall(blockType).get();
        } else if (original.is(TFCStructuresMod.CRACKED_BRICKS_TAG)) {
            replacement = rock.getBlock(Rock.BlockType.CRACKED_BRICKS).get();
        } else {
            replacement = rock.getBlock(blockType).get();
        }

        return replacement;
    }

    private Block replaceTFCWood(BlockState original) {
        Block originalBlock = original.getBlock();
        if (original.is(BlockTags.ALL_HANGING_SIGNS)) {
            return getHangingSignBlock(originalBlock);
        } else {
            Wood.BlockType blockType = getWoodBlockType(original, originalBlock);
            return cachedWood.getBlock(blockType).get();
        }
    }

    private @Nullable SignBlock getHangingSignBlock(Block originalBlock) {
        var woodMap = originalBlock instanceof CeilingHangingSignBlock
                ? TFCBlocks.CEILING_HANGING_SIGNS
                : TFCBlocks.WALL_HANGING_SIGNS;

        var metalMap = woodMap.getOrDefault(cachedWood, null);
        if (metalMap != null) {
            return metalMap.get(Metal.Default.COPPER).get();
        } else {
            TFCStructuresMod.LOGGER.error("Can't get hanging sign block for {} wood", cachedWood);
            return null;
        }
    }

    private Wood.@NotNull BlockType getWoodBlockType(BlockState original, Block originalBlock) {
        Wood.BlockType blockType = null;
        var possibleReplacement = blockToWoodBlockTypeMap.get(originalBlock);
        if (possibleReplacement != null) {
            blockType = possibleReplacement;
        } else {
            for (var mapping : tagToWoodBlockTypeMappings) {
                if (original.is(mapping.first())) {
                    blockType = mapping.second();
                    break;
                }
            }
        }

        if (blockType == null) {
            var location = blockRegistry.getKey(original.getBlock());
            TFCStructuresMod.LOGGER.warn("Wood block type of {} was not detected, will be used common WOOD", location);
            blockType = Wood.BlockType.WOOD;
        }

        return blockType;
    }

    private Block replaceTFCSoil(WorldGenLevel level, BlockPos pos, BlockState original) {
        SoilBlockType blockType = null;
        for (var mapping : blockToSoilBlockTypeMappings) {
            if (original.is(mapping.first())) {
                blockType = mapping.second();
                break;
            }
        }

        if (blockType == null) {
            var location = blockRegistry.getKey(original.getBlock());
            TFCStructuresMod.LOGGER.warn("Soil block type of {} was not detected, will be used common DIRT", location);
            blockType = SoilBlockType.DIRT;
        }

        if (blockType == SoilBlockType.MUD_BRICKS) {
            return replaceTFCMudBricks(level, pos, original);
        }

        SurfaceState surfaceState = SoilSurfaceState.buildType(blockType);
        SurfaceBuilderContext context = buildSoilContext(level, pos);
        return surfaceState.getState(context).getBlock();
    }

    private Block replaceTFCMudBricks(WorldGenLevel level, BlockPos pos, BlockState original) {
        var mudBricks = TFCBlocks.SOIL.get(SoilBlockType.MUD_BRICKS);

        // In dry climate TFC surface gives sand instead of soil, so SANDY_LOAM is used then
        SurfaceBuilderContext context = buildSoilContext(level, pos);
        Block surfaceBlock = SoilSurfaceState.buildType(SoilBlockType.MUD_BRICKS).getState(context).getBlock();
        SoilBlockType.Variant variant = SoilBlockType.Variant.SANDY_LOAM;
        for (var entry : mudBricks.entrySet()) {
            if (entry.getValue().get() == surfaceBlock) {
                variant = entry.getKey();
                break;
            }
        }

        var decorations = TFCBlocks.MUD_BRICK_DECORATIONS.get(variant);
        if (original.is(BlockTags.STAIRS)) {
            return decorations.stair().get();
        } else if (original.is(BlockTags.SLABS)) {
            return decorations.slab().get();
        } else if (original.is(BlockTags.WALLS)) {
            return decorations.wall().get();
        } else {
            return mudBricks.get(variant).get();
        }
    }

    private Block replaceTFCSand(WorldGenLevel level, BlockPos pos, BlockState original) {
        boolean isSandstoneBlock = original.is(Tags.Blocks.SANDSTONE);
        boolean isStair = original.is(BlockTags.STAIRS);
        boolean isSlab = original.is(BlockTags.SLABS);
        boolean isWall = original.is(BlockTags.WALLS);
        boolean isCommonSandstone = isSandstoneBlock || isStair || isSlab || isWall;

        var context = buildSoilContext(level, pos);
        boolean isShore = cachedBiomeExtension.isShore();
        Block sandBlock = isShore ? SurfaceStates.SHORE_SAND.getState(context).getBlock() : cachedSurfaceRock.sand();
        if (!isCommonSandstone) {
            if (original.is(Tags.Blocks.GRAVEL)) {
                return isShore ? context.getBottomRock().gravel() : cachedSurfaceRock.gravel();
            } else {
                return sandBlock;
            }
        }

        var sandBlockType = genSandBlockType(sandBlock);
        if (sandBlockType == null) {
            var location = blockRegistry.getKey(original.getBlock());
            TFCStructuresMod.LOGGER.warn("SandBlockType of {} was not detected, can't replace block", location);
            return null;
        }

        Block originalBlock = original.getBlock();
        var sandstoneBlockType = getSandstoneBlockType(originalBlock);
        if (sandstoneBlockType == null) {
            var location = blockRegistry.getKey(original.getBlock());
            TFCStructuresMod.LOGGER.warn("SandStoneBlockType of {} was not detected, can't replace block", location);
            return null;
        }

        Block replacement;
        var decorations = TFCBlocks.SANDSTONE_DECORATIONS;
        if (isStair) {
            replacement = decorations.get(sandBlockType).get(sandstoneBlockType).stair().get();
        } else if (isSlab) {
            replacement = decorations.get(sandBlockType).get(sandstoneBlockType).slab().get();
        } else if (isWall) {
            replacement = decorations.get(sandBlockType).get(sandstoneBlockType).wall().get();
        } else {
            replacement = TFCBlocks.SANDSTONE.get(sandBlockType).get(sandstoneBlockType).get();
        }

        return replacement;
    }

    private @Nullable Block replaceTFCOre(BlockState originalState) {
        var rock = getRockFromRockSettings(cachedSurfaceRock);
        if (rock == null) {
            var location = blockRegistry.getKey(originalState.getBlock());
            TFCStructuresMod.LOGGER.warn("Rock was not detected, can't replace block {}", location);
            return null;
        }

        Ore ore = null;
        for (Pair<TagKey<Block>, Ore> mapping : tagToOreMappings) {
            if (originalState.is(mapping.first())) {
                ore = mapping.second();
                break;
            }
        }

        if (ore == null) {
            var location = blockRegistry.getKey(originalState.getBlock());
            TFCStructuresMod.LOGGER.warn("Ore type was not detected, can't replace block {}", location);
            return null;
        }

        if (ore.isGraded()) {
            return TFCBlocks.GRADED_ORES.get(rock).get(ore).get(Ore.Grade.NORMAL).get();
        } else {
            return TFCBlocks.ORES.get(rock).get(ore).get();
        }
    }

    private static Rock getRockFromRockSettings(RockSettings rockSettings) {
        var block = rockSettings.raw();
        for (Rock rock : Rock.VALUES) {
            Block rockBlock = rock.getBlock(Rock.BlockType.RAW).get();
            if (block.equals(rockBlock)) {
                return rock;
            }
        }

        return null;
    }

    private List<ForestConfig.Entry> getForestEntry(WorldGenLevel level, ChunkData chunkData, BlockPos pos, RandomSource random) {
        Set<PlacedFeature> featureSet = cachedBiomeExtension.getFlattenedFeatureSet(cachedBiome);

        for (PlacedFeature placedFeature : featureSet) {
            var configuredFeature = placedFeature.feature().value();
            if (configuredFeature.feature() instanceof ForestFeature forestFeature) {
                var accessor = (ForestFeatureAccessorMixin) forestFeature;
                var config = (ForestConfig) configuredFeature.config();
                var tree = accessor.invokeGetTree(chunkData, random.fork(), config, pos);
                if (tree != null) {
                    return List.of(tree);
                }
            }
        }

        List<Holder<ConfiguredFeature<?, ?>>> features = new ArrayList<>();
        var featureRegistry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (Holder<ConfiguredFeature<?, ?>> holder : featureRegistry.getTagOrEmpty(FOREST_TREES_TAG)) {
            features.add(holder);
        }

        if (features.isEmpty()) {
            return null;
        }

        float rainfall = chunkData.getRainfall(pos);
        float averageTemperature = OverworldClimateModel.getAdjustedAverageTempByElevation(pos, chunkData);

        var entries = new ArrayList<ForestConfig.Entry>();
        for (var entryHolder : features) {
            var entry = (ForestConfig.Entry) entryHolder.value().config();
            if (entry.isValid(averageTemperature, rainfall)) {
                entries.add(entry);
            }
        }

        return entries;
    }

    private static Wood getWoodFromConfigEntry(ForestConfig.Entry forestEntry) {
        var configuredFeature = forestEntry.treeFeature().get();
        FeatureConfiguration config = configuredFeature.config();

        String path;
        if (config instanceof RandomTreeConfig treeConfig) {
            path = treeConfig.structureNames().get(0).getPath();
        } else if (config instanceof OverlayTreeConfig treeConfig) {
            path = treeConfig.base().getPath();
        } else if (config instanceof StackedTreeConfig treeConfig) {
            path = treeConfig.layers().get(0).templates().get(0).getPath();
        } else {
            return null;
        }

        for (Wood wood : Wood.VALUES) {
            if (path.startsWith(wood.getSerializedName())) {
                return wood;
            }
        }

        return null;
    }

    private SurfaceBuilderContext buildSoilContext(WorldGenLevel level, BlockPos pos) {
        ChunkData chunkData = ChunkDataProvider.get(level).get(level, pos);
        if (surfaceBuilderContext == null) {
            var chunkGenerator = (TFCChunkGenerator) level.getLevel().getChunkSource().getGenerator();
            var rockLayerSettings = chunkGenerator.rockLayerSettings();
            surfaceBuilderContext = new DummySurfaceBuilderContext(chunkData, rockLayerSettings);
        }

        var accessor = surfaceBuilderContext.getAccessor();
        accessor.setRockData(chunkData.getRockData());
        accessor.setRainfall(chunkData.getRainfall(pos));
        accessor.setCursor(pos.mutable());

        return surfaceBuilderContext;
    }

    private static SandBlockType genSandBlockType(Block originalBlock) {
        for (var entry : TFCBlocks.SAND.entrySet()) {
            if (originalBlock == entry.getValue().get()) {
                return entry.getKey();
            }
        }

        return null;
    }

    private static SandstoneBlockType getSandstoneBlockType(Block originalBlock) {
        var resourceLocation = ForgeRegistries.BLOCKS.getKey(originalBlock);
        if (resourceLocation == null) {
            return null;
        }

        String path = resourceLocation.getPath();
        if (path.startsWith(SandstoneBlockType.CUT.name().toLowerCase()) || path.startsWith("chiseled")) {
            return SandstoneBlockType.CUT;
        } else if (path.startsWith(SandstoneBlockType.SMOOTH.name().toLowerCase())) {
            return SandstoneBlockType.SMOOTH;
        } else {
            return SandstoneBlockType.RAW;
        }
    }

    @Override
    public void postProcessBlock(BlockPos pos, BlockState originalState, Block newBlock, BlockState newState, PostProcessHelper postProcessHelper) {
        newState = postProcessFluid(pos, originalState, newState, postProcessHelper);
        newState = postProcessPlantStage(pos, newState, postProcessHelper);
        postProcessTallPlants(pos, originalState.getBlock(), newBlock, newState, postProcessHelper);

        postProcessDecayingBlock(pos, newBlock, postProcessHelper);
        postProcessShelves(pos, newState, postProcessHelper);
    }

    private static BlockState postProcessFluid(BlockPos pos, BlockState originalState, BlockState newState, PostProcessHelper helper) {
        if (!(newState.getBlock() instanceof IFluidLoggable fluidLoggable)) {
            return newState;
        }

        Fluid fluid = originalState.getFluidState().getType();
        if (fluid == Fluids.EMPTY) {
            return newState;
        }

        if (!helper.level.getBlockState(pos).is(newState.getBlock())) {
            return newState;
        }

        FluidProperty fluidProperty = fluidLoggable.getFluidProperty();
        fluid = resolveFluid(fluidProperty, fluid);
        if (fluid == Fluids.EMPTY) {
            return newState;
        }

        newState = newState.setValue(fluidProperty, fluidProperty.keyFor(fluid));
        helper.updateBlock(pos, newState);
        return newState;
    }

    private static Fluid resolveFluid(FluidProperty fluidProperty, Fluid fluid) {
        if (fluidProperty.canContain(fluid)) {
            return fluid;
        }

        Fluid saltWater = TFCFluids.SALT_WATER.getSource();
        if (fluid.isSame(Fluids.WATER) && fluidProperty.canContain(saltWater)) {
            return saltWater;
        }

        return Fluids.EMPTY;
    }

    private static BlockState withFluidAt(BlockState state, BlockPos pos, PostProcessHelper helper) {
        if (!(state.getBlock() instanceof IFluidLoggable fluidLoggable)) {
            return state;
        }

        FluidProperty fluidProperty = fluidLoggable.getFluidProperty();
        Fluid fluid = resolveFluid(fluidProperty, helper.level.getBlockState(pos).getFluidState().getType());
        return state.setValue(fluidProperty, fluidProperty.keyFor(fluid));
    }

    private static BlockState postProcessPlantStage(BlockPos pos, BlockState newState, PostProcessHelper helper) {
        if (!(newState.getBlock() instanceof PlantBlock plant)) {
            return newState;
        }

        BlockState stagedState = plant.updateStateWithCurrentMonth(newState);
        if (stagedState != newState && helper.level.getBlockState(pos).is(plant)) {
            helper.updateBlock(pos, stagedState);
        }

        return stagedState;
    }

    private void postProcessTallPlants(BlockPos pos, Block originalBlock, Block newBlock, BlockState newState, PostProcessHelper helper) {
        var tallPlantProperty = TFCBlockStateProperties.TALL_PLANT_PART;
        var isTallPlant = newState.hasProperty(tallPlantProperty);

        var doubleCropProperty = TFCBlockStateProperties.DOUBLE_CROP_PART;
        var isDoubleCrop = newState.hasProperty(doubleCropProperty);
        if (!isTallPlant && !isDoubleCrop) {
            return;
        }

        BlockPos bottomPos = detectBottomBlock(helper.level, pos, originalBlock);
        BlockPos topPos = detectTopBlock(helper.level, pos, originalBlock);
        postProcessGroundUnderPlant(bottomPos, newBlock, helper);

        BlockPos upperPos = bottomPos.above();
        boolean canPlaceUpper = upperPos.getY() <= topPos.getY() || helper.level.isEmptyBlock(upperPos);
        if (isTallPlant && !canPlaceUpper) {
            helper.setEmptyState(bottomPos, helper.level.getBlockState(bottomPos));
            return;
        }

        BlockState baseState = helper.copyProperties(newBlock.defaultBlockState(), newState);
        if (canPlaceUpper && newBlock instanceof DoubleCropBlock crop) {
            var ageProperty = crop.getAgeProperty();
            baseState = baseState.setValue(ageProperty, Collections.max(ageProperty.getPossibleValues()));
        }

        var tallGrassAgeProperty = TFCBlockStateProperties.AGE_3;
        boolean isTallOriginal = topPos.getY() > bottomPos.getY();
        if (isTallPlant && isTallOriginal && baseState.hasProperty(tallGrassAgeProperty)) {
            baseState = baseState.setValue(tallGrassAgeProperty, 3);
        }

        BlockState lowerState = isTallPlant
                ? baseState.setValue(tallPlantProperty, ITallPlant.Part.LOWER)
                : baseState.setValue(doubleCropProperty, DoubleCropBlock.Part.BOTTOM);
        helper.replaceOtherBlock(bottomPos, withFluidAt(lowerState, bottomPos, helper));

        if (canPlaceUpper) {
            BlockState upperState = isTallPlant
                    ? baseState.setValue(tallPlantProperty, ITallPlant.Part.UPPER)
                    : baseState.setValue(doubleCropProperty, DoubleCropBlock.Part.TOP);
            helper.replaceOtherBlock(upperPos, withFluidAt(upperState, upperPos, helper));
        }

        for (BlockPos extraPos = upperPos.above(); extraPos.getY() <= topPos.getY(); extraPos = extraPos.above()) {
            helper.setEmptyState(extraPos, helper.level.getBlockState(extraPos));
        }
    }

    private static void postProcessDecayingBlock(BlockPos pos, Block newBlock, PostProcessHelper helper) {
        var blockEntity = helper.level.getBlockEntity(pos);
        if (blockEntity instanceof DecayingBlockEntity decaying) {
            Item item = newBlock.asItem();
            ItemStack itemStack = new ItemStack(item, 1);
            IFood food = FoodCapability.get(itemStack);
            if (food != null) {
                food.setCreationDate(FoodCapability.getRoundedCreationDate());
                decaying.setStack(itemStack);
                blockEntity.setChanged();
            }
        }
    }

    private static void postProcessShelves(BlockPos pos, BlockState newState, PostProcessHelper helper) {
        if (!newState.is(TFC_SHELVES)) {
            return;
        }

        Direction chosenDirection = null;

        for (Direction dir : SEARCH_DIRECTIONS) {
            BlockState neighborState = helper.level.getBlockState(pos.relative(dir));
            if (neighborState.is(TFC_SHELVES) && neighborState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                chosenDirection = neighborState.getValue(BlockStateProperties.HORIZONTAL_FACING);
                break;
            }
        }

        if (chosenDirection == null) {
            int openCount = 0;
            Direction firstOpen = null;
            Direction singleOccupiedDirection = null;

            for (Direction direction : HORIZONTAL_DIRECTIONS) {
                var neighbourPos = pos.relative(direction);
                var neighbourState = helper.level.getBlockState(neighbourPos);

                if (neighbourState.isAir()) {
                    openCount++;
                    if (firstOpen == null) {
                        firstOpen = direction;
                    }
                } else {
                    singleOccupiedDirection = direction;
                }
            }

            if (openCount == 1) {
                chosenDirection = firstOpen;
            } else if (openCount == 3 && singleOccupiedDirection != null) {
                chosenDirection = singleOccupiedDirection.getOpposite();
            } else if (openCount > 0) {
                chosenDirection = firstOpen;
            }

        }

        if (chosenDirection != null && newState.getValue(BlockStateProperties.HORIZONTAL_FACING) != chosenDirection) {
            newState = newState.setValue(BlockStateProperties.HORIZONTAL_FACING, chosenDirection);
            helper.updateBlock(pos, newState);
        }
    }

    private static @NotNull BlockPos detectBottomBlock(WorldGenLevel level, BlockPos pos, Block originalBlock) {
        BlockPos bottomPos = pos;
        while (true) {
            BlockState stateBelow = level.getBlockState(bottomPos.below());
            if (stateBelow.is(originalBlock)) {
                bottomPos = bottomPos.below();
            } else {
                break;
            }
        }

        return bottomPos;
    }

    private static @NotNull BlockPos detectTopBlock(WorldGenLevel level, BlockPos pos, Block originalBlock) {
        BlockPos topPos = pos;
        while (true) {
            BlockState stateAbove = level.getBlockState(topPos.above());
            if (stateAbove.is(originalBlock)) {
                topPos = topPos.above();
            } else {
                break;
            }
        }

        return topPos;
    }

    private void postProcessGroundUnderPlant(BlockPos blockPos, Block newBlock, PostProcessHelper helper) {
        BlockPos groundPos = blockPos.below();
        var soilContext = buildSoilContext(helper.level, groundPos);
        var grassState = SurfaceStates.GRASS.getState(soilContext);
        if (newBlock instanceof CropBlock) {
            // In dry regions SurfaceStates.GRASS returns sand instead of grass, so there is no farmland to place
            if (grassState.getBlock() instanceof ConnectedGrassBlockAccessorMixin connectedGrassAccessor) {
                var farmlandState = connectedGrassAccessor.getFarmlandSupplier().get().defaultBlockState();
                helper.replaceOtherBlock(groundPos, farmlandState);
            }
        } else if (newBlock instanceof WildCropBlock) {
            helper.replaceOtherBlock(groundPos, grassState);
        }
    }
}