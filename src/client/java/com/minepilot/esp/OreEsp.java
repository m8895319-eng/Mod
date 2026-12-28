package com.minepilot.esp;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.logic.EspRules;
import com.minepilot.logic.OreKind;
import com.minepilot.oreminer.OreLookup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Cached, budgeted scan of client-known ore blocks. No unloaded-chunk claims.
 */
public final class OreEsp {
	private static final int SCAN_BUDGET = 12000;
	private static final Hit[] EMPTY = new Hit[0];

	private static Hit[] published = EMPTY;
	private static int tickAge;
	private static String lastDim = "";

	private OreEsp() {
	}

	public static final class Hit {
		public final int x;
		public final int y;
		public final int z;
		public final OreKind kind;
		public final double dist;

		Hit(int x, int y, int z, OreKind kind, double dist) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.kind = kind;
			this.dist = dist;
		}
	}

	public static void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (player == null || level == null || player.isDeadOrDying()) {
			reset();
			return;
		}
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!config.espEnabled) {
			if (published.length != 0) {
				published = EMPTY;
			}
			return;
		}
		String dim = String.valueOf(level.dimension());
		if (!dim.equals(lastDim)) {
			published = EMPTY;
			tickAge = 0;
			lastDim = dim;
		}
		tickAge++;
		if (!EspRules.shouldScan(tickAge, config.espScanTicks)) {
			return;
		}
		published = scan(player, level, config);
	}

	public static void reset() {
		published = EMPTY;
		tickAge = 0;
		lastDim = "";
	}

	public static Hit[] hits() {
		return published;
	}

	public static int count() {
		return published.length;
	}

	public static Hit nearest() {
		return published.length == 0 ? null : published[0];
	}

	private static Hit[] scan(LocalPlayer player, ClientLevel level, MinePilotConfig config) {
		int radius = EspRules.radius(config.espRadius);
		int cap = EspRules.maxHits(config.espMaxHits);
		BlockPos origin = player.blockPosition();
		Vec3 eyes = player.position();
		int minY = level.getMinY() + 1;
		int maxY = level.getMaxY() - 1;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		List<Hit> found = new ArrayList<>(Math.min(64, cap));
		int checks = 0;

		for (int r = 1; r <= radius && checks < SCAN_BUDGET && found.size() < cap; r++) {
			for (int dx = -r; dx <= r && checks < SCAN_BUDGET && found.size() < cap; dx++) {
				for (int dz = -r; dz <= r && checks < SCAN_BUDGET && found.size() < cap; dz++) {
					for (int dy = -r; dy <= r && found.size() < cap; dy++) {
						if (Math.max(Math.max(Math.abs(dx), Math.abs(dy)), Math.abs(dz)) != r) {
							continue;
						}
						checks++;
						int y = origin.getY() + dy;
						if (y < minY || y > maxY) {
							continue;
						}
						cursor.set(origin.getX() + dx, y, origin.getZ() + dz);
						BlockState state = level.getBlockState(cursor);
						if (state.isAir()) {
							continue;
						}
						OreKind kind = OreLookup.of(state);
						if (kind == null) {
							continue;
						}
						if (!EspRules.include(true, config.isEspOreEnabled(kind), true)) {
							continue;
						}
						double dist = eyes.distanceTo(Vec3.atCenterOf(cursor));
						found.add(new Hit(cursor.getX(), cursor.getY(), cursor.getZ(), kind, dist));
					}
				}
			}
		}

		found.sort(Comparator.comparingDouble(h -> h.dist));
		int keep = EspRules.keepNearest(found.size(), cap);
		Hit[] out = new Hit[keep];
		for (int i = 0; i < keep; i++) {
			out[i] = found.get(i);
		}
		return out;
	}

}
