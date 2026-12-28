package com.minepilot.core;

import com.minepilot.logic.FillerBlocks;
import com.minepilot.logic.OreKind;
import com.minepilot.logic.SafetyRules;
import com.minepilot.oreminer.OreLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Cheap local hazard checks used by the ore miner before walking or digging.
 */
public final class Safety {
	private Safety() {
	}

	public static boolean isHazard(BlockState state, FluidState fluid) {
		if (fluid.is(FluidTags.LAVA)) {
			return true;
		}
		if (SafetyRules.isHazardPath(OreLookup.path(state))) {
			return true;
		}
		return state.is(Blocks.LAVA)
			|| state.is(Blocks.FIRE)
			|| state.is(Blocks.SOUL_FIRE)
			|| state.is(Blocks.MAGMA_BLOCK)
			|| state.is(Blocks.POWDER_SNOW)
			|| state.is(Blocks.CACTUS);
	}

	public static boolean isDropAhead(BlockGetter level, BlockPos feet, BlockPos ahead) {
		BlockPos below = ahead.below();
		return SafetyRules.isDrop(
			level.getBlockState(ahead).isAir(),
			level.getBlockState(below).isAir(),
			level.getBlockState(below.below()).isAir()
		);
	}

	public static boolean isSolid(BlockGetter level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	public static boolean cellUnsafe(BlockGetter level, BlockPos pos) {
		return isHazard(level.getBlockState(pos), level.getFluidState(pos))
			|| isHazard(level.getBlockState(pos.above()), level.getFluidState(pos.above()));
	}

	public static boolean hasAdjacentLava(BlockGetter level, BlockPos pos) {
		for (Direction dir : Direction.values()) {
			BlockPos n = pos.relative(dir);
			if (level.getFluidState(n).is(FluidTags.LAVA) || level.getBlockState(n).is(Blocks.LAVA)) {
				return true;
			}
		}
		return false;
	}

	public static boolean isBreakable(BlockGetter level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.is(Blocks.BEDROCK) || state.is(Blocks.BARRIER)) {
			return false;
		}
		FluidState fluid = level.getFluidState(pos);
		if (isHazard(state, fluid)) {
			return false;
		}
		if (!fluid.isEmpty() && state.getCollisionShape(level, pos).isEmpty()) {
			return false;
		}
		return state.getDestroySpeed(level, pos) >= 0.0F;
	}

	public static boolean allowedToMine(BlockGetter level, BlockPos pos, OreKind wanted) {
		BlockState state = level.getBlockState(pos);
		if (!isBreakable(level, pos)) {
			return false;
		}
		OreKind ore = OreLookup.of(state);
		if (ore != null) {
			return ore == wanted;
		}
		return FillerBlocks.isFiller(OreLookup.path(state));
	}
}
