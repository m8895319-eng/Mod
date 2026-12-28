package com.minepilot.safety;

import com.minepilot.core.Safety;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/**
 * Independent safety gate. Never teleports or changes server state.
 */
public final class SafetyEngine {
	private static String last = "";

	private SafetyEngine() {
	}

	public static String inspect(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			return "world";
		}
		if (player.isDeadOrDying()) {
			return "death";
		}
		if (player.getHealth() <= 3.0F) {
			return "health";
		}
		if (player.getFoodData().getFoodLevel() <= 4) {
			return "hunger";
		}
		BlockPos feet = player.blockPosition();
		if (Safety.cellUnsafe(mc.level, feet) || Safety.hasAdjacentLava(mc.level, feet)) {
			return "lava";
		}
		if (player.fallDistance > 3.0F) {
			return "drop";
		}
		last = "";
		return null;
	}

	public static String lastCause() {
		return last;
	}

	public static void remember(String cause) {
		last = cause == null ? "" : cause;
	}

	public static void reset() {
		last = "";
	}
}
