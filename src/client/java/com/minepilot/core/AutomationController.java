package com.minepilot.core;

import com.minepilot.autoclicker.AutoClicker;
import com.minepilot.config.MinePilotConfig;
import com.minepilot.engine.MineEngine;
import com.minepilot.esp.OreEsp;
import com.minepilot.gui.MinePilotScreen;
import com.minepilot.input.ModKeyMappings;
import com.minepilot.oreminer.OreMiner;
import com.minepilot.safety.SafetyEngine;
import com.minepilot.toolmanager.ToolManager;
import com.minepilot.xray.Xray;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Owns the client tick. Clicker and miner can both be enabled; the miner
 * owns movement and attack while it is busy.
 */
public final class AutomationController {
	public static boolean paused;

	private static boolean wasInWorld;
	private static String lastDimension;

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
			OreEsp.reset();
			MineEngine.reset();
			SafetyEngine.reset();
			paused = false;
			lastDimension = dimensionId(mc);
			Xray.sync(mc);
		}
		wasInWorld = inWorld;

		if (!inWorld) {
			return;
		}

		String dim = dimensionId(mc);
		if (lastDimension != null && !lastDimension.equals(dim)) {
			OreMiner.release(mc);
			OreMiner.reset();
			OreEsp.reset();
			MineEngine.reset();
			AutoClicker.release(mc);
			notify(mc, "minepilot.notify.dimension");
		}
		lastDimension = dim;

		OreEsp.tick(mc);

		if (player.isDeadOrDying()) {
			OreMiner.release(mc);
			AutoClicker.release(mc);
			OreEsp.reset();
			MineEngine.reset();
			return;
		}

		boolean busyScreen = mc.gui.screen() != null;
		boolean run = !paused && !busyScreen;
		SessionStats.ensureClock();

		if (!run) {
			OreMiner.tick(mc, false);
			AutoClicker.tick(mc, false);
			if (paused) {
				MineEngine.pause();
			}
			return;
		}

		boolean minerOn = MinePilotConfig.INSTANCE.oreMinerEnabled;
		boolean clickerOn = MinePilotConfig.INSTANCE.autoClickerEnabled;

		MineEngine.tick(mc, minerOn);

		boolean gotoDrive = MineEngine.job() == MineEngine.Job.GOTO && MineEngine.driving();

		if (minerOn && !gotoDrive) {
			OreMiner.tick(mc, true);
		} else if (!gotoDrive) {
			OreMiner.tick(mc, false);
		}

		boolean minerBusy = minerOn && OreMiner.isBusy();
		if (clickerOn && !minerBusy) {
			ToolManager.ensureReady(mc, lookingBlock(mc));
			AutoClicker.tick(mc, true);
		} else {
			AutoClicker.tick(mc, false);
		}
	}

	public static void setClickerEnabled(Minecraft mc, boolean on) {
		MinePilotConfig.INSTANCE.autoClickerEnabled = on;
		if (!on) {
			AutoClicker.release(mc);
		} else {
			paused = false;
		}
		MinePilotConfig.save();
	}

	public static void setMinerEnabled(Minecraft mc, boolean on) {
		MinePilotConfig.INSTANCE.oreMinerEnabled = on;
		if (on) {
			OreMiner.reset();
			paused = false;
			MineEngine.beginMine();
		} else {
			OreMiner.release(mc);
			MineEngine.cancel(mc);
		}
		MinePilotConfig.save();
	}

	public static void startAll(Minecraft mc) {
		paused = false;
		MineEngine.resume();
		if (!MinePilotConfig.INSTANCE.oreMinerEnabled && !MinePilotConfig.INSTANCE.autoClickerEnabled) {
			MinePilotConfig.INSTANCE.oreMinerEnabled = true;
			OreMiner.reset();
			MineEngine.beginMine();
			MinePilotConfig.save();
		}
		notify(mc, "minepilot.notify.resumed");
	}

	public static void stopAll(Minecraft mc) {
		halt(mc, "minepilot.notify.stopped");
	}

	public static boolean anyEnabled() {
		return MinePilotConfig.INSTANCE.oreMinerEnabled
			|| MinePilotConfig.INSTANCE.autoClickerEnabled
			|| MinePilotConfig.INSTANCE.xrayEnabled
			|| MineEngine.job() != MineEngine.Job.NONE;
	}

	public static void pauseFor(Minecraft mc, String key) {
		paused = true;
		OreMiner.release(mc);
		AutoClicker.release(mc);
		MineEngine.pause();
		notify(mc, key);
	}

	public static void notifyRaw(Minecraft mc, String text) {
		SessionStats.lastNotice = text;
		if (mc.player != null) {
			mc.gui.hud.setOverlayMessage(Component.literal(text), false);
		}
	}

	public static void onLeaveWorld(Minecraft mc) {
		paused = false;
		OreMiner.release(mc);
		AutoClicker.release(mc);
		OreMiner.reset();
		OreEsp.reset();
		MineEngine.reset();
		lastDimension = null;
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
		MineEngine.cancel(mc);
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
				MineEngine.pause();
				notify(mc, "minepilot.notify.paused");
			} else {
				MineEngine.resume();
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
		while (ModKeyMappings.toggleEsp.consumeClick()) {
			boolean on = !MinePilotConfig.INSTANCE.espEnabled;
			MinePilotConfig.INSTANCE.espEnabled = on;
			MinePilotConfig.save();
			if (!on) {
				OreEsp.reset();
			}
			notify(mc, on ? "minepilot.notify.esp.on" : "minepilot.notify.esp.off");
		}
		while (ModKeyMappings.toggleXray.consumeClick()) {
			boolean on = !MinePilotConfig.INSTANCE.xrayEnabled;
			Xray.setEnabled(mc, on);
			notify(mc, on ? "minepilot.notify.xray.on" : "minepilot.notify.xray.off");
		}
	}

	private static BlockState lookingBlock(Minecraft mc) {
		if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return null;
		}
		return mc.level.getBlockState(hit.getBlockPos());
	}

	private static String dimensionId(Minecraft mc) {
		if (mc.level == null) {
			return "";
		}
		return String.valueOf(mc.level.dimension());
	}

	public static String clickerStatus() {
		if (!MinePilotConfig.INSTANCE.autoClickerEnabled) {
			return Component.translatable("minepilot.status.off").getString();
		}
		return paused ? Component.translatable("minepilot.status.paused").getString() : AutoClicker.modeLabel();
	}

	public static String minerStatus() {
		if (paused) {
			return Component.translatable("minepilot.status.paused").getString();
		}
		if (MineEngine.job() == MineEngine.Job.GOTO) {
			return Component.translatable(MineEngine.stateKey()).getString();
		}
		if (!MinePilotConfig.INSTANCE.oreMinerEnabled) {
			return Component.translatable("minepilot.status.off").getString();
		}
		return Component.translatable(MineEngine.stateKey()).getString() + " · " + OreMiner.modeLabel();
	}

	public static String activeMode() {
		if (paused) {
			return Component.translatable("minepilot.status.paused").getString();
		}
		if (MineEngine.job() == MineEngine.Job.GOTO) {
			return Component.translatable("minepilot.dash.goto").getString();
		}
		if (MinePilotConfig.INSTANCE.oreMinerEnabled) {
			return Component.translatable("minepilot.dash.miner").getString();
		}
		if (MinePilotConfig.INSTANCE.autoClickerEnabled) {
			return Component.translatable("minepilot.dash.clicker").getString();
		}
		if (MinePilotConfig.INSTANCE.espEnabled) {
			return Component.translatable("minepilot.dash.esp").getString();
		}
		if (MinePilotConfig.INSTANCE.xrayEnabled) {
			return Component.translatable("minepilot.dash.xray").getString();
		}
		return Component.translatable("minepilot.status.idle").getString();
	}

	public static String espStatus() {
		if (!MinePilotConfig.INSTANCE.espEnabled) {
			return Component.translatable("minepilot.status.off").getString();
		}
		return Component.translatable("minepilot.esp.found", OreEsp.count()).getString();
	}
}
