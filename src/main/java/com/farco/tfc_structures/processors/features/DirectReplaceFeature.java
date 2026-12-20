package com.farco.tfc_structures.processors.features;

import com.farco.tfc_structures.processors.PostProcessHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public class DirectReplaceFeature implements ReplaceFeature {
    private final Map<ResourceLocation, ResourceLocation> replacementMap;

    public DirectReplaceFeature(Map<ResourceLocation, ResourceLocation> replacementMap) {
        this.replacementMap = replacementMap;
    }

    @Override
    public void prepareData(WorldGenLevel level, RandomSource random, ChunkPos rootChunkPos, BoundingBox box) {
    }

    @Override
    public @Nullable Block replaceBlock(WorldGenLevel level, BlockPos pos, BlockState originalState, ResourceLocation originalLocation) {
        ResourceLocation replacementLocation = replacementMap.get(originalLocation);
        return replacementLocation != null ? level.registryAccess().registryOrThrow(Registries.BLOCK).get(replacementLocation) : null;
    }

    @Override
    public void postProcessBlock(BlockPos pos, BlockState originalState, Block newBlock, BlockState newState, PostProcessHelper postProcessHelper) {
        newState = postProcessDoorHinge(pos, newState, postProcessHelper);
        postProcessBed(pos, newBlock, newState, postProcessHelper);
        postProcessDoubleBlock(pos, originalState, newBlock, newState, postProcessHelper);
    }

    private static BlockState postProcessDoorHinge(BlockPos pos, BlockState newState, PostProcessHelper helper) {
        if (!(newState.getBlock() instanceof DoorBlock)) {
            return newState;
        }

        Direction facing = newState.getValue(DoorBlock.FACING);
        DoubleBlockHalf half = newState.getValue(DoorBlock.HALF);
        boolean doorOnClockWise = isPairedDoor(helper.level, pos.relative(facing.getClockWise()), facing, half);
        boolean doorOnCounterClockWise = isPairedDoor(helper.level, pos.relative(facing.getCounterClockWise()), facing, half);
        if (doorOnClockWise == doorOnCounterClockWise) {
            return newState;
        }

        DoorHingeSide hinge = doorOnClockWise ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT;
        if (newState.getValue(DoorBlock.HINGE) == hinge) {
            return newState;
        }

        newState = newState.setValue(DoorBlock.HINGE, hinge);
        helper.updateBlock(pos, newState);
        return newState;
    }

    private static boolean isPairedDoor(WorldGenLevel level, BlockPos pos, Direction facing, DoubleBlockHalf half) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof DoorBlock
                && state.getValue(DoorBlock.FACING) == facing
                && state.getValue(DoorBlock.HALF) == half;
    }

    private static void postProcessBed(BlockPos pos, Block newBlock, BlockState newState, PostProcessHelper helper) {
        var bedPartProperty = BlockStateProperties.BED_PART;
        if (!newState.hasProperty(bedPartProperty)) {
            return;
        }

        BlockState secondPartState = helper.copyProperties(newBlock.defaultBlockState(), newState);
        Direction direction = newState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (newState.getValue(bedPartProperty) == BedPart.FOOT) {
            secondPartState = secondPartState.setValue(bedPartProperty, BedPart.HEAD);
        } else {
            secondPartState = secondPartState.setValue(bedPartProperty, BedPart.FOOT);
            direction = direction.getOpposite();
        }

        helper.replaceOtherBlock(pos.relative(direction), secondPartState);
    }

    private static void postProcessDoubleBlock(BlockPos pos, BlockState originalState, Block newBlock, BlockState newState, PostProcessHelper helper) {
        var doubleBlockHalfProperty = BlockStateProperties.DOUBLE_BLOCK_HALF;
        if (originalState.hasProperty(doubleBlockHalfProperty) && !newState.hasProperty(doubleBlockHalfProperty)) {
            if (originalState.getValue(doubleBlockHalfProperty) == DoubleBlockHalf.UPPER) {
                helper.updateBlock(pos, Blocks.AIR.defaultBlockState());
            }
        } else if (newState.hasProperty(doubleBlockHalfProperty)) {
            boolean isLower = newState.getValue(doubleBlockHalfProperty) == DoubleBlockHalf.LOWER;
            BlockPos secondPartPos = isLower ? pos.above() : pos.below();
            BlockState stateAtSecondPart = helper.level.getBlockState(secondPartPos);
            if (stateAtSecondPart.isAir() || stateAtSecondPart.is(originalState.getBlock())) {
                DoubleBlockHalf half = isLower ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER;
                BlockState secondPartState = helper
                        .copyProperties(newBlock.defaultBlockState(), newState)
                        .setValue(doubleBlockHalfProperty, half);
                helper.replaceOtherBlock(secondPartPos, secondPartState);
            } else {
                helper.updateBlock(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }
}
