package com.minepilot.nav;

import com.minepilot.logic.path.PathPos;
import com.minepilot.logic.path.PathResult;
import net.minecraft.core.BlockPos;

/**
 * Consumes a planned path on the client tick. No world mutation.
 */
public final class PathFollower {
	private static PathPos[] points = new PathPos[0];
	private static int index;
	private static long goalKey;

	private PathFollower() {
	}

	public static void set(PathResult result, long goalKey) {
		if (result == null || !result.ok || result.path.isEmpty()) {
			clear();
			return;
		}
		points = result.path.toArray(PathPos[]::new);
		index = 0;
		PathFollower.goalKey = goalKey;
	}

	public static void clear() {
		points = new PathPos[0];
		index = 0;
		goalKey = 0L;
	}

	public static boolean active() {
		return index < points.length;
	}

	public static boolean matchesGoal(long key) {
		return goalKey == key && active();
	}

	public static PathPos current() {
		return index < points.length ? points[index] : null;
	}

	public static BlockPos currentBlock() {
		PathPos p = current();
		return p == null ? null : new BlockPos(p.x, p.y, p.z);
	}

	public static void advanceIfNear(double x, double y, double z) {
		PathPos n = current();
		if (n == null) {
			return;
		}
		double dx = x - (n.x + 0.5);
		double dz = z - (n.z + 0.5);
		double dy = y - n.y;
		if (dx * dx + dz * dz < 0.62 && Math.abs(dy) < 1.45) {
			index++;
		}
	}

	public static void skip() {
		if (index < points.length) {
			index++;
		}
	}

	public static boolean finished() {
		return points.length > 0 && index >= points.length;
	}

	public static int remaining() {
		return Math.max(0, points.length - index);
	}

	public static int size() {
		return points.length;
	}

	public static int index() {
		return index;
	}

	public static boolean wantSprint() {
		return remaining() > 8;
	}

	public static void reset() {
		clear();
	}
}
