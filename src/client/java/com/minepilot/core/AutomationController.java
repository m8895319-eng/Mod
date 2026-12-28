package com.minepilot.core;

import com.minepilot.autoclicker.AutoClicker;
import com.minepilot.config.MinePilotConfig;
import com.minepilot.gui.MinePilotScreen;
import com.minepilot.input.ModKeyMappings;
import com.minepilot.oreminer.OreMiner;
import com.minepilot.toolmanager.ToolManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Owns the client tick. Auto Clicker and Ore Miner are exclusive modes.
 */
public final class AutomationController {
	public static boolean paused;

	private static boolean wasInWorld;

	private AutomationController() {
	}

	public static void tick(Minecraft mc) {
		handleKeys(mc);

		LocalPlayer player = mc.player;
		boolean inWorld = player != null && mc.level != null;
		if (wasInWorld && !inWorld) {
			onLeaveWorld(mc);
		}
		if (!wasInWorld && inWorld) {
			SessionStats.reset();
			OreMiner.reset();
			paused = false;
		}
		wasInWorld = inWorld;

		if (!inWorld) {
			return;
		}

		if (player.isDeadOrDying()) {
			OreMiner.release(mc);
			AutoClicker.release(mc);
			return;
		}

		boolean busyScreen = mc.gui.screen() != null;
		boolean run = !paused && !busyScreen;

		if (run) {
			BlockState looking = lookingBlock(mc);
			boolean mining = MinePilotConfig.INSTANCE.oreMinerEnabled || MinePilotConfig.INSTANCE.autoClickerEnabled;
			if (mining && !ToolManager.ensureReady(mc, looking) && MinePilotConfig.INSTANCE.oreMinerEnabled) {
				setMinerEnabled(mc, false);
				notify(mc, "minepilot.notify.no_tool");
			}
		}

		if (run && MinePilotConfig.INSTANCE.oreMinerEnabled) {
			OreMiner.tick(mc, true);
			AutoClicker.release(mc);
		} else if (run && MinePilotConfig.INSTANCE.autoClickerEnabled) {
			OreMiner.tick(mc, false);
			AutoClicker.tick(mc, true);
		} else {
			OreMiner.tick(mc, false);
			AutoClicker.tick(mc, false);
		}
	}

	public static void setClickerEnabled(Minecraft mc, boolean on) {
		MinePilotConfig.INSTANCE.autoClickerEnabled = on;
		if (on) {
			MinePilotConfig.INSTANCE.oreMinerEnabled = false;
			OreMiner.release(mc);
			OreMiner.reset();
			paused = false;
		} else {
			AutoClicker.release(mc);
		}
		MinePilotConfig.save();
	}

	public static void setMinerEnabled(Minecraft mc, boolean on) {
		MinePilotConfig.INSTANCE.oreMinerEnabled = on;
		if (on) {
			MinePilotConfig.INSTANCE.autoClickerEnabled = false;
			AutoClicker.release(mc);
			OreMiner.reset();
			paused = false;
		} else {
			OreMiner.release(mc);
		}
		MinePilotConfig.save();
	}

	public static void onLeaveWorld(Minecraft mc) {
		paused = false;
		OreMiner.release(mc);
		AutoClicker.release(mc);
		OreMiner.reset();
		SessionStats.lastNotice = Component.translatable("minepilot.notify.world").getString();
		SessionStats.reset();
	}

	public static void halt(Minecraft mc, String key) {
		paused = false;
		MinePilotConfig.INSTANCE.oreMinerEnabled = false;
		MinePilotConfig.INSTANCE.autoClickerEnabled = false;
		MinePilotConfig.save();
		OreMiner.release(mc);
		AutoClicker.release(mc);
		OreMiner.reset();
		notify(mc, key);
	}

	public static void notify(Minecraft mc, String key) {
		Component text = Component.translatable(key);
		SessionStats.lastNotice = text.getString();
		if (mc.player != null) {
			mc.gui.hud.setOverlayMessage(text, false);
		}
	}

	private static void handleKeys(Minecraft mc) {
		while (ModKeyMappings.openMenu.consumeClick()) {
			if (mc.gui.screen() instanceof MinePilotScreen) {
				mc.gui.setScreen(null);
			} else {
				mc.gui.setScreen(new MinePilotScreen());
			}
		}
		while (ModKeyMappings.toggleHud.consumeClick()) {
			MinePilotConfig.INSTANCE.hudEnabled = !MinePilotConfig.INSTANCE.hudEnabled;
			MinePilotConfig.save();
		}
		while (ModKeyMappings.pause.consumeClick()) {
			if (mc.player == null) {
				continue;
			}
			paused = !paused;
			if (paused) {
				OreMiner.release(mc);
				AutoClicker.release(mc);
				notify(mc, "minepilot.notify.paused");
			} else {
				notify(mc, "minepilot.notify.resumed");
			}
		}
		while (ModKeyMappings.toggleClicker.consumeClick()) {
			boolean on = !MinePilotConfig.INSTANCE.autoClickerEnabled;
			setClickerEnabled(mc, on);
			notify(mc, on ? "minepilot.notify.clicker.on" : "minepilot.notify.clicker.off");
		}
		while (ModKeyMappings.toggleMiner.consumeClick()) {
			boolean on = !MinePilotConfig.INSTANCE.oreMinerEnabled;
			setMinerEnabled(mc, on);
			notify(mc, on ? "minepilot.notify.miner.on" : "minepilot.notify.miner.off");
		}
	}

	private static BlockState lookingBlock(Minecraft mc) {
		if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return null;
		}
		return mc.level.getBlockState(hit.getBlockPos());
	}

	public static String clickerStatus() {
		if (!MinePilotConfig.INSTANCE.autoClickerEnabled) {
			return "Off";
		}
		return paused ? "Paused" : AutoClicker.modeLabel();
	}

	public static String minerStatus() {
		if (!MinePilotConfig.INSTANCE.oreMinerEnabled) {
			return "Off";
		}
		return paused ? "Paused" : OreMiner.modeLabel();
	}

	public static String activeMode() {
		if (paused) {
			return "Paused";
		}
		if (MinePilotConfig.INSTANCE.oreMinerEnabled) {
			return "Ore Dig";
		}
		if (MinePilotConfig.INSTANCE.autoClickerEnabled) {
			return "Clicker";
		}
		return "Idle";
	}
}
