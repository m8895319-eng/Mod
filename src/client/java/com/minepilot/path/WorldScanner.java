package com.minepilot.path;

import com.minepilot.core.Safety;
import com.minepilot.logic.FillerBlocks;
import com.minepilot.logic.path.PathGrid;
import com.minepilot.oreminer.OreLookup;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds a PathGrid snapshot on the client thread. The grid is then safe off-thread.
 */
public final class WorldScanner {
	private WorldScanner() {
	}

	public static PathGrid capture(ClientLevel level, BlockPos origin, int radius, int down, int up) {
		int r = Math.max(8, Math.min(48, radius));
		int d = Math.max(4, Math.min(24, down));
		int u = Math.max(4, Math.min(24, up));
		int sx = r * 2 + 1;
		int sy = d + u + 1;
		int sz = sx;
		int ox = origin.getX() - r;
		int oy = origin.getY() - d;
		int oz = origin.getZ() - r;
		PathGrid grid = new PathGrid(ox, oy, oz, sx, sy, sz);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int y = 0; y < sy; y++) {
			for (int z = 0; z < sz; z++) {
				for (int x = 0; x < sx; x++) {
					int wx = ox + x;
					int wy = oy + y;
					int wz = oz + z;
					cursor.set(wx, wy, wz);
					grid.set(wx, wy, wz, classify(level, cursor));
				}
			}
		}
		return grid;
	}

	private static byte classify(ClientLevel level, BlockPos pos) {
		if (Safety.cellUnsafe(level, pos) || Safety.hasAdjacentLava(level, pos)) {
			return PathGrid.HAZARD;
		}
		BlockState state = level.getBlockState(pos);
		if (OreLookup.of(state) != null) {
			return PathGrid.ORE;
		}
		boolean solid = Safety.isSolid(level, pos);
		if (solid) {
			return FillerBlocks.isFiller(OreLookup.path(state)) ? PathGrid.BREAK : PathGrid.BLOCKED;
		}
		if (Safety.isSolid(level, pos.above())) {
			return PathGrid.BLOCKED;
		}
		BlockPos floor = pos.below();
		if (!Safety.isSolid(level, floor) || Safety.isHazard(level.getBlockState(floor), level.getFluidState(floor))) {
			return PathGrid.BLOCKED;
		}
		return PathGrid.WALK;
	}
}
