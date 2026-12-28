package com.minepilot.esp;

import com.minepilot.config.MinePilotConfig;
import com.minepilot.logic.EspRules;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * World overlay via Fabric 26.3 COLLECT_SUBMITS. Uses only the tick cache.
 */
public final class OreEspRenderer {
	private static final float LINE = 2.2F;
	private static final float INSET = 0.002F;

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

		if (outlines || tracers) {
			matrices.pushPose();
			matrices.translate(-camera.x, -camera.y, -camera.z);
			context.submitNodeCollector().submitCustomGeometry(matrices, RenderTypes.linesTranslucent(), (pose, consumer) -> {
				for (OreEsp.Hit hit : hits) {
					float[] rgb = EspRules.rgb(hit.kind.accent);
					if (outlines) {
						lineBox(pose, consumer,
							hit.x + INSET, hit.y + INSET, hit.z + INSET,
							hit.x + 1.0 - INSET, hit.y + 1.0 - INSET, hit.z + 1.0 - INSET,
							rgb[0], rgb[1], rgb[2], alpha);
					}
					if (tracers) {
						double cx = hit.x + 0.5;
						double cy = hit.y + 0.5;
						double cz = hit.z + 0.5;
						line(pose, consumer, camera.x, camera.y, camera.z, cx, cy, cz, rgb[0], rgb[1], rgb[2], alpha * 0.85F);
					}
				}
			});
			matrices.popPose();
		}

		if (finder && hits.length > 0) {
			OreEsp.Hit nearest = hits[0];
			float[] rgb = EspRules.rgb(nearest.kind.accent);
			double x = nearest.x;
			double y = nearest.y;
			double z = nearest.z;
			matrices.pushPose();
			matrices.translate(-camera.x, -camera.y, -camera.z);
			context.submitNodeCollector().submitCustomGeometry(matrices, RenderTypes.debugFilledBox(), (pose, consumer) ->
				filled(pose, consumer,
					(float) (x + 0.08), (float) (y + 0.08), (float) (z + 0.08),
					(float) (x + 0.92), (float) (y + 0.92), (float) (z + 0.92),
					rgb[0], rgb[1], rgb[2], alpha * 0.28F)
			);
			matrices.popPose();
		}
	}

	private static void line(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		double x0, double y0, double z0,
		double x1, double y1, double z1,
		float r, float g, float b, float a
	) {
		float dx = (float) (x1 - x0);
		float dy = (float) (y1 - y0);
		float dz = (float) (z1 - z0);
		int color = argb(r, g, b, a);
		Vector3f start = new Vector3f((float) x0, (float) y0, (float) z0);
		consumer.addVertex(pose, start).setColor(color).setNormal(pose, dx, dy, dz).setLineWidth(LINE);
		consumer.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(color).setNormal(pose, dx, dy, dz).setLineWidth(LINE);
	}

	private static int argb(float r, float g, float b, float a) {
		int ai = Math.max(0, Math.min(255, Math.round(a * 255.0F)));
		int ri = Math.max(0, Math.min(255, Math.round(r * 255.0F)));
		int gi = Math.max(0, Math.min(255, Math.round(g * 255.0F)));
		int bi = Math.max(0, Math.min(255, Math.round(b * 255.0F)));
		return (ai << 24) | (ri << 16) | (gi << 8) | bi;
	}

	private static void lineBox(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		double minX, double minY, double minZ,
		double maxX, double maxY, double maxZ,
		float r, float g, float b, float a
	) {
		float q = (float) minX;
		float s = (float) minY;
		float t = (float) minZ;
		float u = (float) maxX;
		float v = (float) maxY;
		float w = (float) maxZ;
		edge(pose, consumer, q, s, t, u, s, t, r, g, b, a, 1, 0, 0);
		edge(pose, consumer, q, s, t, q, v, t, r, g, b, a, 0, 1, 0);
		edge(pose, consumer, q, s, t, q, s, w, r, g, b, a, 0, 0, 1);
		edge(pose, consumer, u, s, t, u, v, t, r, g, b, a, 0, 1, 0);
		edge(pose, consumer, u, v, t, q, v, t, r, g, b, a, -1, 0, 0);
		edge(pose, consumer, q, v, t, q, v, w, r, g, b, a, 0, 0, 1);
		edge(pose, consumer, q, v, w, q, s, w, r, g, b, a, 0, -1, 0);
		edge(pose, consumer, q, s, w, u, s, w, r, g, b, a, 1, 0, 0);
		edge(pose, consumer, u, s, w, u, s, t, r, g, b, a, 0, 0, -1);
		edge(pose, consumer, q, v, w, u, v, w, r, g, b, a, 1, 0, 0);
		edge(pose, consumer, u, s, w, u, v, w, r, g, b, a, 0, 1, 0);
		edge(pose, consumer, u, v, t, u, v, w, r, g, b, a, 0, 0, 1);
	}

	private static void edge(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		float x0, float y0, float z0,
		float x1, float y1, float z1,
		float r, float g, float b, float a,
		float nx, float ny, float nz
	) {
		consumer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(LINE);
		consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz).setLineWidth(LINE);
	}

	private static void filled(
		PoseStack.Pose pose,
		VertexConsumer consumer,
		float minX, float minY, float minZ,
		float maxX, float maxY, float maxZ,
		float r, float g, float b, float a
	) {
		consumer.addVertex(pose, minX, minY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, minY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, minY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, minY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, maxY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, maxY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, maxY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, maxY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, minY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, maxY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, maxY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, minY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, minY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, maxY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, maxY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, minY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, minY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, maxY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, maxY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, minX, minY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, minY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, maxY, minZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, maxY, maxZ).setColor(r, g, b, a);
		consumer.addVertex(pose, maxX, minY, maxZ).setColor(r, g, b, a);
	}
}
