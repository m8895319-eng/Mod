package com.minepilot.path;

import com.minepilot.logic.path.PathFinder;
import com.minepilot.logic.path.PathGrid;
import com.minepilot.logic.path.PathLimits;
import com.minepilot.logic.path.PathPos;
import com.minepilot.logic.path.PathResult;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs A* on a snapshot off the client thread. Results are published atomically.
 */
public final class PathPlanner {
	private static final AtomicInteger JOB = new AtomicInteger();
	private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "minepilot-path");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});

	private static volatile PathResult published;
	private static volatile int publishedJob;
	private static volatile boolean busy;
	private static volatile int lastNodes;
	private static volatile String lastReason = "";

	private PathPlanner() {
	}

	public static void request(PathGrid grid, PathPos start, PathPos goal, PathLimits limits) {
		int id = JOB.incrementAndGet();
		busy = true;
		EXEC.execute(() -> {
			if (id != JOB.get()) {
				return;
			}
			PathResult result = PathFinder.find(grid, start, goal, limits);
			if (id != JOB.get()) {
				return;
			}
			published = result;
			publishedJob = id;
			lastNodes = result.nodes;
			lastReason = result.reason;
			busy = false;
		});
	}

	public static void cancel() {
		JOB.incrementAndGet();
		busy = false;
	}

	public static boolean busy() {
		return busy;
	}

	public static PathResult takeReady() {
		if (busy || published == null) {
			return null;
		}
		if (publishedJob != JOB.get()) {
			return null;
		}
		PathResult r = published;
		published = null;
		return r;
	}

	public static int lastNodes() {
		return lastNodes;
	}

	public static String lastReason() {
		return lastReason;
	}

	public static void reset() {
		cancel();
		published = null;
		lastNodes = 0;
		lastReason = "";
	}
}
