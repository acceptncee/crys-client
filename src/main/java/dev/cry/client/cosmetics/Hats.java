package dev.cry.client.cosmetics;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** 3D hat models, built from boxes in head space (head = x/z -4..4, y -8..0, front = -z). */
public final class Hats {
	public record Hat(ModelPart part, Identifier texture, boolean glow) {}

	private static final Map<String, Hat> cache = new HashMap<>();

	private Hats() {}

	/** p = primary color region, s = secondary color region. */
	private static CubeListBuilder p() { return CubeListBuilder.create().texOffs(0, 0); }
	private static CubeListBuilder s() { return CubeListBuilder.create().texOffs(0, 16); }

	public static Hat get(String id) {
		if (id == null || id.isEmpty()) return null;
		Cosmetic c = Cosmetics.get(id);
		if (c == null || c.type() != Cosmetic.Type.HAT) return null;
		return cache.computeIfAbsent(id, k -> build(c));
	}

	private static Hat build(Cosmetic c) {
		MeshDefinition mesh = new MeshDefinition();
		var root = mesh.getRoot();
		int[] n = { 0 };
		Consumer<CubeListBuilder> add = b -> root.addOrReplaceChild("p" + (n[0]++), b, PartPose.ZERO);
		switch (c.id()) {
			case "hat_cap" -> {
				add.accept(p().addBox(-4.3f, -8.7f, -4.3f, 8.6f, 3.2f, 8.6f));
				add.accept(s().addBox(-4.3f, -5.9f, -8.6f, 8.6f, 0.6f, 4.4f));
				add.accept(s().addBox(-0.6f, -9.1f, -0.6f, 1.2f, 0.5f, 1.2f));
			}
			case "hat_beanie" -> {
				add.accept(p().addBox(-4.4f, -9.0f, -4.4f, 8.8f, 4.4f, 8.8f));
				add.accept(s().addBox(-4.6f, -5.0f, -4.6f, 9.2f, 1.4f, 9.2f));
				add.accept(s().addBox(-1.2f, -10.6f, -1.2f, 2.4f, 1.8f, 2.4f));
			}
			case "hat_tophat" -> {
				add.accept(p().addBox(-6f, -8.6f, -6f, 12f, 0.6f, 12f));
				add.accept(p().addBox(-3.5f, -15.4f, -3.5f, 7f, 6.8f, 7f));
				add.accept(s().addBox(-3.65f, -9.8f, -3.65f, 7.3f, 1.2f, 7.3f));
			}
			case "hat_party" -> {
				float[][] layers = { { 7f, 2f }, { 5.2f, 2f }, { 3.6f, 2f }, { 2.2f, 1.6f } };
				float y = -8f;
				for (float[] l : layers) { y -= l[1]; add.accept((n[0] % 2 == 0 ? p() : s()).addBox(-l[0] / 2, y, -l[0] / 2, l[0], l[1], l[0])); }
				add.accept(s().addBox(-1.1f, y - 1.6f, -1.1f, 2.2f, 1.6f, 2.2f));
			}
			case "hat_crown" -> {
				add.accept(p().addBox(-4.5f, -10.6f, -4.5f, 9f, 2.6f, 0.6f));
				add.accept(p().addBox(-4.5f, -10.6f, 3.9f, 9f, 2.6f, 0.6f));
				add.accept(p().addBox(-4.5f, -10.6f, -4.5f, 0.6f, 2.6f, 9f));
				add.accept(p().addBox(3.9f, -10.6f, -4.5f, 0.6f, 2.6f, 9f));
				for (float x : new float[] { -4.5f, -0.5f, 3.5f }) {
					add.accept(p().addBox(x, -12.2f, -4.5f, 1f, 1.6f, 0.6f));
					add.accept(p().addBox(x, -12.2f, 3.9f, 1f, 1.6f, 0.6f));
					add.accept(p().addBox(-4.5f, -12.2f, x, 0.6f, 1.6f, 1f));
					add.accept(p().addBox(3.9f, -12.2f, x, 0.6f, 1.6f, 1f));
				}
				add.accept(s().addBox(-0.7f, -10.0f, -4.9f, 1.4f, 1.4f, 0.5f));
				add.accept(s().addBox(-3.2f, -9.6f, -4.9f, 1f, 1f, 0.5f));
				add.accept(s().addBox(2.2f, -9.6f, -4.9f, 1f, 1f, 0.5f));
			}
			case "hat_halo" -> {
				add.accept(p().addBox(-3.5f, -11.6f, -3.5f, 7f, 0.6f, 1f));
				add.accept(p().addBox(-3.5f, -11.6f, 2.5f, 7f, 0.6f, 1f));
				add.accept(p().addBox(-3.5f, -11.6f, -2.5f, 1f, 0.6f, 5f));
				add.accept(p().addBox(2.5f, -11.6f, -2.5f, 1f, 0.6f, 5f));
			}
			case "hat_horns" -> {
				add.accept(p().addBox(-4.2f, -9.6f, -2.2f, 1.8f, 2f, 1.8f));
				add.accept(p().addBox(-4.6f, -11.0f, -1.8f, 1.2f, 1.6f, 1.2f));
				add.accept(s().addBox(-5.0f, -12.0f, -1.5f, 0.7f, 1.2f, 0.7f));
				add.accept(p().addBox(2.4f, -9.6f, -2.2f, 1.8f, 2f, 1.8f));
				add.accept(p().addBox(3.4f, -11.0f, -1.8f, 1.2f, 1.6f, 1.2f));
				add.accept(s().addBox(4.3f, -12.0f, -1.5f, 0.7f, 1.2f, 0.7f));
			}
			case "hat_cat" -> {
				add.accept(p().addBox(-4.0f, -10.0f, -1f, 2.8f, 2f, 1f));
				add.accept(p().addBox(-3.4f, -11.2f, -1f, 1.6f, 1.2f, 1f));
				add.accept(s().addBox(-3.4f, -9.7f, -1.15f, 1.6f, 1.5f, 0.2f));
				add.accept(p().addBox(1.2f, -10.0f, -1f, 2.8f, 2f, 1f));
				add.accept(p().addBox(1.8f, -11.2f, -1f, 1.6f, 1.2f, 1f));
				add.accept(s().addBox(1.8f, -9.7f, -1.15f, 1.6f, 1.5f, 0.2f));
			}
			case "hat_bunny" -> {
				add.accept(p().addBox(-3.2f, -14.5f, -0.5f, 1.8f, 6.5f, 1f));
				add.accept(s().addBox(-2.9f, -14.0f, -0.65f, 1.2f, 5.5f, 0.2f));
				add.accept(p().addBox(1.4f, -14.5f, -0.5f, 1.8f, 6.5f, 1f));
				add.accept(s().addBox(1.7f, -14.0f, -0.65f, 1.2f, 5.5f, 0.2f));
			}
			case "hat_wizard" -> {
				add.accept(p().addBox(-6f, -8.5f, -6f, 12f, 0.5f, 12f));
				float[][] layers = { { 7f, 2.6f }, { 5.4f, 2.4f }, { 3.8f, 2.3f }, { 2.4f, 2f }, { 1.2f, 1.6f } };
				float y = -8.5f;
				for (float[] l : layers) { y -= l[1]; add.accept(p().addBox(-l[0] / 2 + (y + 8.5f) * -0.05f, y, -l[0] / 2 + (y + 8.5f) * 0.08f, l[0], l[1], l[0])); }
				add.accept(s().addBox(-3.65f, -9.4f, -3.65f, 7.3f, 0.9f, 7.3f));
				add.accept(s().addBox(-2.2f, -11.8f, -3.0f, 1f, 1f, 0.3f));
				add.accept(s().addBox(1.0f, -13.5f, -2.2f, 0.8f, 0.8f, 0.3f));
			}
			default -> add.accept(p().addBox(-4.3f, -8.7f, -4.3f, 8.6f, 3.2f, 8.6f));
		}
		ModelPart part = LayerDefinition.create(mesh, 64, 32).bakeRoot();

		// texture: top half = primary color, bottom half = secondary, with light shading noise
		NativeImage img = new NativeImage(64, 32, false);
		java.util.Random r = new java.util.Random(c.id().hashCode());
		for (int y = 0; y < 32; y++) for (int x = 0; x < 64; x++) {
			int base = y < 16 ? c.color1() : c.color2();
			float shade = 0.92f + r.nextFloat() * 0.12f;
			img.setPixel(x, y, 0xFF000000 | (dev.cry.client.util.ColorUtil.mul(base, shade) & 0xFFFFFF));
		}
		Identifier tex = Identifier.fromNamespaceAndPath("cryclient", "hat/" + c.id());
		Minecraft.getInstance().getTextureManager().register(tex, new DynamicTexture(() -> "cryclient hat", img));
		return new Hat(part, tex, c.id().equals("hat_halo"));
	}
}
