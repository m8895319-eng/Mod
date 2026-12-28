package com.minepilot.logic.path;

public final class PathLimits {
	public final int maxNodes;
	public final long maxNanos;
	public final int maxLength;

	public PathLimits(int maxNodes, int maxMs, int maxLength) {
		this.maxNodes = Math.max(64, Math.min(20_000, maxNodes));
		this.maxNanos = Math.max(1, maxMs) * 1_000_000L;
		this.maxLength = Math.max(8, Math.min(512, maxLength));
	}

	public static PathLimits defaults() {
		return new PathLimits(5000, 20, 256);
	}
}
