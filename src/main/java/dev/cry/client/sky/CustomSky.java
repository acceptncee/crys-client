package dev.cry.client.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.cry.client.module.render.SkyChanger;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/** Draws a textured sphere around the camera as the sky. */
public final class CustomSky {
	private static final int STACKS = 32, SLICES = 64;
	private static final float R = 100f;
	private static @Nullable GpuBuffer panorama, dome;
	private static int quadCount;
	/** 0..1 brightness applied for day/night (also used for fog). */
	public static float dayFactor = 1f;

	private CustomSky() {}

	private static GpuBuffer build(boolean domeMapping) {
		int quads = STACKS * SLICES * 2; // double sided
		quadCount = quads;
		try (ByteBufferBuilder bb = ByteBufferBuilder.exactlySized(quads * 4 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
			BufferBuilder b = new BufferBuilder(bb, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			for (int i = 0; i < STACKS; i++) {
				float v0 = (float) i / STACKS, v1 = (float) (i + 1) / STACKS;
				float t0 = v0 * Mth.PI, t1 = v1 * Mth.PI; // 0 = straight up
				for (int j = 0; j < SLICES; j++) {
					float u0 = (float) j / SLICES, u1 = (float) (j + 1) / SLICES;
					float p0 = u0 * Mth.TWO_PI, p1 = u1 * Mth.TWO_PI;
					float[] a = pt(t0, p0), c = pt(t1, p0), d = pt(t1, p1), e = pt(t0, p1);
					float tv0 = domeMapping ? Math.min(1f, v0 * 2f) : v0, tv1 = domeMapping ? Math.min(1f, v1 * 2f) : v1;
					// front
					b.addVertex(a[0], a[1], a[2]).setUv(u0, tv0).setColor(-1);
					b.addVertex(c[0], c[1], c[2]).setUv(u0, tv1).setColor(-1);
					b.addVertex(d[0], d[1], d[2]).setUv(u1, tv1).setColor(-1);
					b.addVertex(e[0], e[1], e[2]).setUv(u1, tv0).setColor(-1);
					// back (so face culling never hides it)
					b.addVertex(e[0], e[1], e[2]).setUv(u1, tv0).setColor(-1);
					b.addVertex(d[0], d[1], d[2]).setUv(u1, tv1).setColor(-1);
					b.addVertex(c[0], c[1], c[2]).setUv(u0, tv1).setColor(-1);
					b.addVertex(a[0], a[1], a[2]).setUv(u0, tv0).setColor(-1);
				}
			}
			try (MeshData mesh = b.buildOrThrow()) {
				return RenderSystem.getDevice().createBuffer(() -> "cryclient sky sphere", 40, mesh.vertexBuffer());
			}
		}
	}

	private static float[] pt(float theta, float phi) {
		float s = Mth.sin(theta);
		return new float[] { R * s * Mth.cos(phi), R * Mth.cos(theta), R * s * Mth.sin(phi) };
	}

	/** @return true if we drew the sky (vanilla should be skipped). */
	public static boolean render(RenderPass pass, SkyRenderState state, SkyChanger s, boolean end) {
		DynamicTexture tex = SkyTexture.get();
		if (tex == null) return false;
		boolean domeMap = s.mode.is("Image") && s.mapping.is("Dome");
		if (panorama == null) panorama = build(false);
		if (dome == null) dome = build(true);

		float day = 1f;
		if (!end && s.dayNight.get() && state.skyColor != null) {
			float bright = Math.max(state.skyColor.x(), Math.max(state.skyColor.y(), state.skyColor.z()));
			bright = Math.max(0f, Math.min(1f, bright / 0.85f));
			day = 1f - (1f - bright) * s.nightDarkness.getFloat() / 100f;
		}
		day *= 0.35f + 0.65f * (end ? 1f : state.rainBrightness);
		dayFactor = day;

		float angle = (float) Math.toRadians(s.rotation.get() + (System.currentTimeMillis() % 3_600_000L) / 1000.0 * s.spin.get());
		Matrix4f mv = RenderSystem.getModelViewMatrixCopy().rotateY(angle);
		GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(mv, new Vector4f(day, day, day, 1f));

		RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		int indexCount = quadCount * 6;
		GpuBuffer indexBuffer = indices.getBuffer(indexCount);
		pass.pushDebugGroup(() -> "Cry Client sky");
		pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.END_SKY));
		RenderSystem.bindDefaultUniforms(pass);
		pass.setUniform("DynamicTransforms", transforms);
		pass.setUniform("Sampler0", tex.getTextureView(), tex.getSampler());
		pass.setVertexBuffer(0, (domeMap ? dome : panorama).slice());
		pass.setIndexBuffer(indexBuffer, indices.type());
		pass.drawIndexed(indexCount, 1, 0, 0, 0);
		pass.popDebugGroup();
		return true;
	}
}
