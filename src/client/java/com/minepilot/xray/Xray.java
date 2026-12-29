package com.minepilot.xray;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.logic.XrayRules;
import com.minepilot.oreminer.OreLookup;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.IdentityHashMap;

/**
 * Client X-ray: hide terrain meshes. Collision is unchanged. No teleport.
 */
public final class Xray {
	private static final IdentityHashMap<Block, Boolean> CACHE = new IdentityHashMap<>();

	private Xray() {
	}

	public static boolean hide(BlockState state) {
		if (!MinePilotConfig.INSTANCE.xrayEnabled || state == null || state.isAir()) {
			return false;
		}
		Block block = state.getBlock();
		Boolean cached = CACHE.get(block);
		if (cached != null) {
			return cached;
		}
		boolean hide = XrayRules.hide(OreLookup.path(state));
		CACHE.put(block, hide);
		return hide;
	}

	public static void setEnabled(Minecraft mc, boolean on) {
		MinePilotConfig.INSTANCE.xrayEnabled = on;
		MinePilotConfig.save();
		CACHE.clear();
		reloadChunks(mc);
	}

	public static void sync(Minecraft mc) {
		CACHE.clear();
		if (MinePilotConfig.INSTANCE.xrayEnabled) {
			reloadChunks(mc);
		}
	}

	private static void reloadChunks(Minecraft mc) {
		if (mc == null || mc.levelExtractor == null) {
			return;
		}
		mc.levelExtractor.allChanged();
	}
}
