package com.minepilot.logic;

/**
 * Chebyshev shells: each cell once, no interior re-walk. Pure ints for tests.
 */
public final class OreScan {
	@FunctionalInterface
	public interface Cell {
		boolean accept(int dx, int dy, int dz);
	}

	private OreScan() {
	}

	public static int shells(int radius, int budget, Cell cell) {
		int rMax = Math.max(1, radius);
		int cap = Math.max(1, budget);
		int n = 0;
		for (int r = 1; r <= rMax && n < cap; r++) {
			for (int x = -r; x <= r && n < cap; x++) {
				for (int y = -r; y <= r && n < cap; y++) {
					n++;
					if (!cell.accept(x, y, r)) {
						return n;
					}
					if (r > 0) {
						n++;
						if (n > cap || !cell.accept(x, y, -r)) {
							return n;
						}
					}
				}
			}
			for (int z = -r + 1; z <= r - 1 && n < cap; z++) {
				for (int y = -r; y <= r && n < cap; y++) {
					n++;
					if (!cell.accept(r, y, z)) {
						return n;
					}
					n++;
					if (n > cap || !cell.accept(-r, y, z)) {
						return n;
					}
				}
			}
			for (int x = -r + 1; x <= r - 1 && n < cap; x++) {
				for (int z = -r + 1; z <= r - 1 && n < cap; z++) {
					n++;
					if (!cell.accept(x, r, z)) {
						return n;
					}
					n++;
					if (n > cap || !cell.accept(x, -r, z)) {
						return n;
					}
				}
			}
		}
		return n;
	}
}
