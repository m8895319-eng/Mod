package com.minepilot.logic.path;

/**
 * Packed occupancy grid in world coordinates. Safe to use off-thread.
 */
public final class PathGrid {
	public static final byte BLOCKED = 0;
	public static final byte WALK = 1;
	public static final byte HAZARD = 2;
	public static final byte BREAK = 3;
	public static final byte ORE = 4;

	public final int ox;
	public final int oy;
	public final int oz;
	public final int sx;
	public final int sy;
	public final int sz;
	private final byte[] cells;

	public PathGrid(int ox, int oy, int oz, int sx, int sy, int sz) {
		this.ox = ox;
		this.oy = oy;
		this.oz = oz;
		this.sx = Math.max(1, sx);
		this.sy = Math.max(1, sy);
		this.sz = Math.max(1, sz);
		this.cells = new byte[this.sx * this.sy * this.sz];
	}

	public int volume() {
		return cells.length;
	}

	public boolean inBounds(int x, int y, int z) {
		int lx = x - ox;
		int ly = y - oy;
		int lz = z - oz;
		return lx >= 0 && ly >= 0 && lz >= 0 && lx < sx && ly < sy && lz < sz;
	}

	public byte get(int x, int y, int z) {
		if (!inBounds(x, y, z)) {
			return BLOCKED;
		}
		return cells[index(x - ox, y - oy, z - oz)];
	}

	public void set(int x, int y, int z, byte value) {
		if (!inBounds(x, y, z)) {
			return;
		}
		cells[index(x - ox, y - oy, z - oz)] = value;
	}

	public boolean traversable(int x, int y, int z) {
		byte v = get(x, y, z);
		return v == WALK || v == BREAK;
	}

	public double stepCost(byte cell, boolean jump, boolean down) {
		double base = cell == BREAK ? 4.5 : 1.0;
		if (jump) {
			base += 0.6;
		}
		if (down) {
			base += 0.25;
		}
		return base;
	}

	private int index(int lx, int ly, int lz) {
		return ly * sx * sz + lz * sx + lx;
	}
}
