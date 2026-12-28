package com.minepilot.core;

import net.minecraft.core.BlockPos;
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
		return state.is(Blocks.LAVA)
			|| state.is(Blocks.FIRE)
			|| state.is(Blocks.SOUL_FIRE)
			|| state.is(Blocks.MAGMA_BLOCK)
			|| state.is(Blocks.POWDER_SNOW)
			|| state.is(Blocks.CACTUS);
	}

	public static boolean areaUnsafe(BlockGetter level, BlockPos origin, int radius) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = -1; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (isHazard(level.getBlockState(cursor), level.getFluidState(cursor))) {
						return true;
					}
				}
			}
		}
		return false;
	}

	public static boolean isDropAhead(BlockGetter level, BlockPos feet, BlockPos ahead) {
		BlockPos below = ahead.below();
		return level.getBlockState(ahead).isAir()
			&& level.getBlockState(below).isAir()
			&& level.getBlockState(below.below()).isAir();
	}

	public static boolean isSolid(BlockGetter level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	public static boolean cellUnsafe(BlockGetter level, BlockPos pos) {
		return isHazard(level.getBlockState(pos), level.getFluidState(pos))
			|| isHazard(level.getBlockState(pos.above()), level.getFluidState(pos.above()));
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
}
