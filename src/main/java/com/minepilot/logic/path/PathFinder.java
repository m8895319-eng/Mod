package com.minepilot.logic.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Bounded A* on a PathGrid. Never loops forever: node cap + time cap.
 */
public final class PathFinder {
	private static final int[] DX = {1, -1, 0, 0};
	private static final int[] DZ = {0, 0, 1, -1};

	private PathFinder() {
	}

	public static PathResult find(PathGrid grid, PathPos start, PathPos goal, PathLimits limits) {
		long t0 = System.nanoTime();
		if (grid == null || start == null || goal == null) {
			return PathResult.fail("invalid", 0, 0);
		}
		if (!grid.inBounds(start.x, start.y, start.z)) {
			return PathResult.fail("start_oob", 0, 0);
		}
		if (!grid.traversable(start.x, start.y, start.z)) {
			return PathResult.fail("start_blocked", 0, 0);
		}

		Set<Integer> goals = standGoals(grid, goal);
		if (goals.isEmpty()) {
			return PathResult.fail("no_stand", 0, 0);
		}
		int startId = id(grid, start.x, start.y, start.z);
		if (goals.contains(startId)) {
			return PathResult.ok(List.of(start), 0, System.nanoTime() - t0);
		}

		PathLimits lim = limits == null ? PathLimits.defaults() : limits;
		PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));
		Map<Integer, Double> gScore = new HashMap<>();
		Map<Integer, Integer> parent = new HashMap<>();
		Set<Integer> closed = new HashSet<>();
		gScore.put(startId, 0.0);
		open.add(new Node(start.x, start.y, start.z, startId, 0.0, heuristic(grid, start, goals)));

		int expanded = 0;
		Node found = null;
		while (!open.isEmpty()) {
			if (expanded >= lim.maxNodes) {
				return PathResult.fail("budget", expanded, System.nanoTime() - t0);
			}
			if (System.nanoTime() - t0 >= lim.maxNanos) {
				return PathResult.fail("timeout", expanded, System.nanoTime() - t0);
			}
			Node cur = open.poll();
			if (closed.contains(cur.id)) {
				continue;
			}
			Double known = gScore.get(cur.id);
			if (known != null && cur.g > known + 1.0e-6) {
				continue;
			}
			closed.add(cur.id);
			expanded++;
			if (goals.contains(cur.id)) {
				found = cur;
				break;
			}
			for (int dir = 0; dir < 4; dir++) {
				tryStep(grid, cur, DX[dir], 0, DZ[dir], false, false, gScore, parent, open, closed, goals);
				tryStep(grid, cur, DX[dir], 1, DZ[dir], true, false, gScore, parent, open, closed, goals);
				tryStep(grid, cur, DX[dir], -1, DZ[dir], false, true, gScore, parent, open, closed, goals);
			}
		}
		if (found == null) {
			return PathResult.fail("no_path", expanded, System.nanoTime() - t0);
		}
		List<PathPos> path = reconstruct(grid, parent, found.id, startId);
		if (path.size() > lim.maxLength) {
			return PathResult.fail("too_long", expanded, System.nanoTime() - t0);
		}
		return PathResult.ok(path, expanded, System.nanoTime() - t0);
	}

	private static void tryStep(
		PathGrid grid,
		Node cur,
		int dx, int dy, int dz,
		boolean jump,
		boolean down,
		Map<Integer, Double> gScore,
		Map<Integer, Integer> parent,
		PriorityQueue<Node> open,
		Set<Integer> closed,
		Set<Integer> goals
	) {
		int nx = cur.x + dx;
		int ny = cur.y + dy;
		int nz = cur.z + dz;
		if (!grid.traversable(nx, ny, nz)) {
			return;
		}
		int nid = id(grid, nx, ny, nz);
		if (closed.contains(nid)) {
			return;
		}
		byte cell = grid.get(nx, ny, nz);
		double step = grid.stepCost(cell, jump, down);
		double ng = cur.g + step;
		Double old = gScore.get(nid);
		if (old != null && ng >= old) {
			return;
		}
		gScore.put(nid, ng);
		parent.put(nid, cur.id);
		double h = heuristic(grid, new PathPos(nx, ny, nz), goals);
		open.add(new Node(nx, ny, nz, nid, ng, ng + h));
	}

	/**
	 * If the real goal is outside the snapshot, aim at the in-grid cell
	 * closest to it so A* still walks the right way.
	 */
	public static PathPos clampGoal(PathGrid grid, PathPos goal) {
		if (grid == null || goal == null) {
			return goal;
		}
		if (grid.inBounds(goal.x, goal.y, goal.z)) {
			return goal;
		}
		int x = Math.max(grid.ox, Math.min(grid.ox + grid.sx - 1, goal.x));
		int y = Math.max(grid.oy, Math.min(grid.oy + grid.sy - 1, goal.y));
		int z = Math.max(grid.oz, Math.min(grid.oz + grid.sz - 1, goal.z));
		return new PathPos(x, y, z);
	}

	private static Set<Integer> standGoals(PathGrid grid, PathPos goal) {
		Set<Integer> out = new HashSet<>();
		byte at = grid.get(goal.x, goal.y, goal.z);
		if (at == PathGrid.WALK || at == PathGrid.BREAK) {
			out.add(id(grid, goal.x, goal.y, goal.z));
			return out;
		}
		for (int dir = 0; dir < 4; dir++) {
			for (int dy = -1; dy <= 1; dy++) {
				int x = goal.x + DX[dir];
				int y = goal.y + dy;
				int z = goal.z + DZ[dir];
				if (grid.get(x, y, z) == PathGrid.WALK) {
					out.add(id(grid, x, y, z));
				}
			}
		}
		return out;
	}

	private static double heuristic(PathGrid grid, PathPos from, Set<Integer> goals) {
		double best = Double.POSITIVE_INFINITY;
		for (int gid : goals) {
			PathPos g = fromId(grid, gid);
			int d = Math.abs(from.x - g.x) + Math.abs(from.y - g.y) + Math.abs(from.z - g.z);
			if (d < best) {
				best = d;
			}
		}
		return best;
	}

	private static List<PathPos> reconstruct(PathGrid grid, Map<Integer, Integer> parent, int end, int start) {
		ArrayList<PathPos> rev = new ArrayList<>();
		int cur = end;
		int guard = 0;
		while (guard++ < 1024) {
			rev.add(fromId(grid, cur));
			if (cur == start) {
				break;
			}
			Integer p = parent.get(cur);
			if (p == null) {
				break;
			}
			cur = p;
		}
		Collections.reverse(rev);
		return rev;
	}

	private static int id(PathGrid grid, int x, int y, int z) {
		int lx = x - grid.ox;
		int ly = y - grid.oy;
		int lz = z - grid.oz;
		return ly * grid.sx * grid.sz + lz * grid.sx + lx;
	}

	private static PathPos fromId(PathGrid grid, int id) {
		int area = grid.sx * grid.sz;
		int ly = id / area;
		int rem = id - ly * area;
		int lz = rem / grid.sx;
		int lx = rem - lz * grid.sx;
		return new PathPos(grid.ox + lx, grid.oy + ly, grid.oz + lz);
	}

	private record Node(int x, int y, int z, int id, double g, double f) {
	}
}
