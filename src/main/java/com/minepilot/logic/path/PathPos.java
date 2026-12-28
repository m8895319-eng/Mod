package com.minepilot.logic.path;

public final class PathPos {
	public final int x;
	public final int y;
	public final int z;

	public PathPos(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public int manhattan(PathPos o) {
		return Math.abs(x - o.x) + Math.abs(y - o.y) + Math.abs(z - o.z);
	}

	public long pack() {
		return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
	}

	public static PathPos unpack(long v) {
		int x = (int) (v >> 38);
		int z = (int) (v << 26 >> 38);
		int y = (int) (v << 52 >> 52);
		return new PathPos(x, y, z);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof PathPos p)) {
			return false;
		}
		return x == p.x && y == p.y && z == p.z;
	}

	@Override
	public int hashCode() {
		return Long.hashCode(pack());
	}

	@Override
	public String toString() {
		return x + " " + y + " " + z;
	}
}
