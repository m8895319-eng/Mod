package com.minepilot.esp;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.logic.EspRules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/**
 * World overlay via Fabric 26.3 COLLECT_SUBMITS. Geometry matches Fabric's
 * own debugFilledBox test helper — no undocumented line APIs.
 */
public final class OreEspRenderer {
	private static final float SHELL = 0.045F;

	private OreEspRenderer() {
	}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(OreEspRenderer::collect);
	}

	private static void collect(LevelRenderContext context) {
		MinePilotConfig config = MinePilotConfig.INSTANCE;
		if (!config.espEnabled) {
			return;
		}
		OreEsp.Hit[] hits = OreEsp.hits();
		if (hits.length == 0) {
			return;
		}
		if (context.levelState() == null || context.levelState().cameraRenderState == null) {
			return;
		}
		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack matrices = context.poseStack();
		float alpha = EspRules.alpha(config.espOpacity);
		boolean outlines = config.espOutlines;
		boolean tracers = config.espTracers;
		boolean finder = config.espFinder;
		if (!outlines && !tracers && !finder) {
			return;
		}

		matrices.pushPose();
		matrices.translate(-camera.x, -camera.y, -camera.z);
		context.submitNodeCollector().submitCustomGeometry(matrices, RenderTypes.debugFilledBox(), (pose, buffer) -> {
			for (int i = 0; i < hits.length; i++) {
				OreEsp.Hit hit = hits[i];
				float[] rgb = EspRules.rgb(hit.kind.accent);
				int fill = ARGB.colorFromFloat(alpha * 0.22F, rgb[0], rgb[1], rgb[2]);
				int shell = ARGB.colorFromFloat(alpha, rgb[0], rgb[1], rgb[2]);
				float x = hit.x;
				float y = hit.y;
				float z = hit.z;
				if (outlines) {
					shellBox(pose, buffer, x, y, z, x + 1.0F, y + 1.0F, z + 1.0F, shell);
				}
				if (finder && i == 0) {
					filled(pose, buffer, x + 0.12F, y + 0.12F, z + 0.12F, x + 0.88F, y + 0.88F, z + 0.88F, fill);
				}
				if (tracers) {
					dotted(pose, buffer, camera, x + 0.5F, y + 0.5F, z + 0.5F, shell);
				}
			}
		});
		matrices.popPose();
	}

	private static void shellBox(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		float minX, float minY, float minZ,
		float maxX, float maxY, float maxZ,
		int color
	) {
		float t = SHELL;
		filled(pose, buffer, minX, minY, minZ, maxX, minY + t, maxZ, color);
		filled(pose, buffer, minX, maxY - t, minZ, maxX, maxY, maxZ, color);
		filled(pose, buffer, minX, minY, minZ, maxX, maxY, minZ + t, color);
		filled(pose, buffer, minX, minY, maxZ - t, maxX, maxY, maxZ, color);
		filled(pose, buffer, minX, minY, minZ, minX + t, maxY, maxZ, color);
		filled(pose, buffer, maxX - t, minY, minZ, maxX, maxY, maxZ, color);
	}

	private static void dotted(
		PoseStack.Pose pose,
		VertexConsumer buffer,
		Vec3 from,
		float toX, float toY, float toZ,
		int color
	) {
		int steps = 10;
		for (int i = 1; i <= steps; i++) {
			float t = i / (float) (steps + 1);
			float x = (float) (from.x + (toX - from.x) * t);
			float y = (float) (from.y + (toY - from.y) * t);
			float z = (float) (from.z + (toZ - from.z) * t);
			float s = 0.035F;
			filled(pose, buffer, x - s, y - s, z - s, x + s, y + s, z + s, color);
		}
	}

	private static void filled(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		float minX, float minY, float minZ,
		float maxX, float maxY, float maxZ,
		int color
	) {
		consumer.addVertex(pose, minX, minY, minZ).setColor(color);
		consumer.addVertex(pose, maxX, minY, minZ).setColor(color);
		consumer.addVertex(pose, maxX, maxY, minZ).setColor(color);
		consumer.addVertex(pose, minX, maxY, minZ).setColor(color);
		consumer.addVertex(pose, maxX, minY, maxZ).setColor(color);
		consumer.addVertex(pose, minX, minY, maxZ).setColor(color);
		consumer.addVertex(pose, minX, maxY, maxZ).setColor(color);
		consumer.addVertex(pose, maxX, maxY, maxZ).setColor(color);
		consumer.addVertex(pose, minX, minY, maxZ).setColor(color);
		consumer.addVertex(pose, minX, minY, minZ).setColor(color);
		consumer.addVertex(pose, minX, maxY, minZ).setColor(color);
		consumer.addVertex(pose, minX, maxY, maxZ).setColor(color);
		consumer.addVertex(pose, maxX, minY, minZ).setColor(color);
		consumer.addVertex(pose, maxX, minY, maxZ).setColor(color);
		consumer.addVertex(pose, maxX, maxY, maxZ).setColor(color);
		consumer.addVertex(pose, maxX, maxY, minZ).setColor(color);
		consumer.addVertex(pose, minX, maxY, minZ).setColor(color);
		consumer.addVertex(pose, maxX, maxY, minZ).setColor(color);
		consumer.addVertex(pose, maxX, maxY, maxZ).setColor(color);
		consumer.addVertex(pose, minX, maxY, maxZ).setColor(color);
		consumer.addVertex(pose, minX, minY, maxZ).setColor(color);
		consumer.addVertex(pose, maxX, minY, maxZ).setColor(color);
		consumer.addVertex(pose, maxX, minY, minZ).setColor(color);
		consumer.addVertex(pose, minX, minY, minZ).setColor(color);
	}
}
