package com.minepilot.logic.path;

import java.util.Collections;
import java.util.List;

public final class PathResult {
	public final boolean ok;
	public final String reason;
	public final List<PathPos> path;
	public final int nodes;
	public final long nanos;

	private PathResult(boolean ok, String reason, List<PathPos> path, int nodes, long nanos) {
		this.ok = ok;
		this.reason = reason == null ? "" : reason;
		this.path = path == null ? List.of() : Collections.unmodifiableList(path);
		this.nodes = nodes;
		this.nanos = nanos;
	}

	public static PathResult ok(List<PathPos> path, int nodes, long nanos) {
		return new PathResult(true, "ok", path, nodes, nanos);
	}

	public static PathResult fail(String reason, int nodes, long nanos) {
		return new PathResult(false, reason, List.of(), nodes, nanos);
	}

	public int length() {
		return path.size();
	}

	public PathPos end() {
		return path.isEmpty() ? null : path.get(path.size() - 1);
	}

	public PathPos at(int i) {
		if (i < 0 || i >= path.size()) {
			return null;
		}
		return path.get(i);
	}
}
