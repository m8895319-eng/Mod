package com.minepilot.client;

import com.minepilot.MinePilot;
import com.minepilot.command.CommandHandler;
import com.minepilot.config.MinePilotConfig;
import com.minepilot.core.AutomationController;
import com.minepilot.esp.OreEspRenderer;
import com.minepilot.hud.MinePilotHud;
import com.minepilot.input.ModKeyMappings;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;

public final class MinePilotClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MinePilotConfig.load();
		ModKeyMappings.register();
		OreEspRenderer.register();
		HudElementRegistry.addLast(MinePilot.id("status"), MinePilotHud::extract);
		ClientTickEvents.END_CLIENT_TICK.register(AutomationController::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
			client.execute(() -> AutomationController.onLeaveWorld(client))
		);
		ClientSendMessageEvents.ALLOW_CHAT.register(message ->
			!CommandHandler.handleChat(Minecraft.getInstance(), message)
		);
		MinePilot.LOGGER.info("MinePilot client ready");
	}
}
