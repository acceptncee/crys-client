package dev.cry.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.cry.client.CryClient;
import java.io.DataInputStream;
import java.io.BufferedInputStream;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/**
 * The two hands, drawn live in 3D: a left hand made only of glowing orbs, and a right hand that is a finished render
 * wrapped over its real depth. Used by the main menu and the menu intro, always at the game's own frame rate.
 * Everything is a handful of draw calls, one per layer.
 */
public final class Scene3D {
	private static final float DIST = 13.572f, PITCH = 5.92f, LENS = 96 / 36f, AIM_Z = -0.10f;

	/** One hand made of orbs, stored at several steps between a fist and an open hand. */
	private static final class Orbs {
		short[] pos;
		byte[] dir, lum, vis;
		float[] loose;
		int count, steps;

		Orbs(DataInputStream a) throws java.io.IOException {
			count = a.readInt(); steps = a.readInt();
			loose = new float[count];
			for (int i = 0; i < count; i++) loose[i] = a.readFloat();
			pos = new short[count * steps * 3];
			java.nio.ByteBuffer.wrap(a.readNBytes(pos.length * 2)).asShortBuffer().get(pos);
			dir = a.readNBytes(count * steps * 3);
			lum = a.readNBytes(count * steps);
			vis = a.readNBytes(count * steps);
		}
	}

	private static Orbs left, right;
	private static int gx, gy;
	private static float[] rnd, hand;
	private static byte[] cells;
	private static boolean failed = false;

	// ---- what to draw; set these before draw()
	/** Camera angle in degrees away from the front, and distance (1 = normal). */
	public float yaw, pitch, dist = 1;
	/** Sideways aim of the camera. */
	public float aim;
	/** 0 = fist, 1 = open hand. */
	public float curl = 1;
	/** How far both arms are pulled apart from their resting place. */
	public float apart = 0;
	/** Seconds into the opening move while the skin hand is still uncurling, or negative once it's done. */
	public float filmTime = -1;
	/** 0..1.5: how strong the moving background is. */
	public float lively = 1;
	/** Seconds into the orbs flying together. Anything above 2 is finished. */
	public float form = 10;
	/** How much the fingertips have closed in on the drop (0..1). */
	public float reach = 0;
	/** 0..1 size of the drop, extra light around it, and overall opacity. */
	public float drop = 1, light = 1, alpha = 1;
	/** Distance of a wave of light travelling along the orb hand from the fingertip; negative = none. */
	public float wave = -1, waveStrength = 0;
	/** 0..1: orbs drift apart. */
	public float scatter = 0;
	/** Seconds, for idle movement. */
	public float time = 0;
	/** Moves the picture up or down, as a fraction of the height. */
	public float shiftY = 0;

	/** Both hands made of orbs instead of one of skin. */
	public boolean bothOrbs = false;
	/** False leaves the hands and the drop out, so only the background is drawn. */
	public boolean hands = true;
	/** Degrees both arms hang below their resting place, turning at the elbow. */
	public float lower = 0;
	/** Turns everything around the drop (radians). */
	public float spin = 0;
	/** Orbs further along the arm than this fade out; big = the whole arm. */
	public float armLength = 99;

	private float px, py, pz, rx, ry, ux, uy, uz, fx, fy, fz, foc, cx, cy;
	private float ox, oy, oz;

	public static void load() {
		if (right != null || failed) return;
		try (DataInputStream a = open("orbs"); DataInputStream c = open("orbs_right"); DataInputStream b = open("hand")) {
			left = new Orbs(a);
			Orbs other = new Orbs(c);
			gx = b.readInt(); gy = b.readInt();
			hand = new float[(gx + 1) * (gy + 1) * 3];
			for (int i = 0; i < hand.length; i++) hand[i] = b.readFloat();
			cells = b.readNBytes(gx * gy);
			Random r = new Random(4);
			rnd = new float[Math.max(left.count, other.count) * 4];
			for (int i = 0; i < rnd.length; i++) rnd[i] = r.nextFloat();
			right = other;
		} catch (Exception e) {
			failed = true;
			CryClient.LOGGER.warn("Couldn't load the menu scene", e);
		}
	}

	private static DataInputStream open(String n) {
		return new DataInputStream(new BufferedInputStream(Scene3D.class.getResourceAsStream("/assets/cryclient/scene/" + n + ".bin")));
	}

	// ------------------------------------------------------------------ camera

	private void camera(float yawDeg, float pitchDeg, float d, int w, int h, float shift) {
		float a = (float) Math.toRadians(yawDeg), e = (float) Math.toRadians(pitchDeg);
		float ca = (float) Math.cos(a), sa = (float) Math.sin(a), ce = (float) Math.cos(e), se = (float) Math.sin(e);
		px = aim + d * sa * ce; py = -d * ca * ce; pz = AIM_Z + d * se;
		fx = -sa * ce; fy = ca * ce; fz = -se;
		rx = ca; ry = sa;
		ux = -sa * se; uy = ca * se; uz = ce;
		foc = LENS * Math.max(w, h * 16 / 9f);
		cx = w / 2f; cy = h / 2f + shift * h;
	}

	private boolean project(float x, float y, float z) {
		x -= px; y -= py; z -= pz;
		oz = x * fx + y * fy + z * fz;
		if (oz < 0.12f) return false;
		ox = cx + foc * (x * rx + y * ry) / oz;
		oy = cy - foc * (x * ux + y * uy + z * uz) / oz;
		return true;
	}

	/** Length of the opening move: the camera swings in from the right while both fists uncurl. Same numbers as the renders. */
	public static final float OPEN = 1.80f;

	/** Sets everything for a moment of the opening move. Past the end it's the resting view. */
	public void opening(float t) {
		float c = 1 - smooth(t / OPEN);
		curl = clamp((t - 0.50f) / 1.24f);
		yaw = 25 * c; pitch = 3.5f * c; dist = 1 - 0.14f * c; aim = 0.22f * c;
		apart = (1 - out((t - 0.02f) / 1.1f)) * 1.3f - 0.30f * (1 - smooth(curl));
		// the arms swing up from below, go a touch too high, then settle
		float up = clamp((t - 0.10f) / 1.15f), sink = clamp((t - 0.85f) / 1.15f);
		lower = 25 * (1 - smooth(up)) - 2.6f * (float) Math.pow(Math.sin(Math.PI * sink), 2);
		light = smooth((t - 0.3f) / 1.1f);
		drop = smooth((t - 0.75f) / 0.6f);
		form = t;
		filmTime = t < OPEN ? t : -1;
	}

	// ------------------------------------------------------------------ drawing

	private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
	public static float smooth(float v) { v = clamp(v); return v * v * v * (v * (v * 6 - 15) + 10); }
	public static float out(float v) { v = 1 - clamp(v); return 1 - v * v * v * v; }

	public void draw(GuiGraphicsExtractor g, int w, int h) {
		load();
		int al = Math.round(255 * clamp(alpha));
		if (al <= 0) return;
		if (failed) { g.fill(0, 0, w, h, (al << 24) | 0x0A0716); return; }

		// ---- backdrop, far away so it barely moves
		float s = Math.max(w / 1920f, h / 1080f) * 1.12f;
		float bx = w / 2f - yaw * w * 0.0016f, by = h / 2f - pitch * h * 0.003f, hw = 960 * s, hh = 540 * s;
		Mesh m = new Mesh(g, RenderPipelines.GUI_TEXTURED, BG, w, h, 1);
		m.quad(bx - hw, by - hh, bx + hw, by + hh, 0, 0, 1, 1, (al << 24) | 0x958CAA);
		m.submit(g);
		float live = lively * alpha;
		if (live > 0.01f) {
			cloud(g, w, h, 0, 0x6A34E0, 0.34f * live, 0.0110f, 0.0042f, 1.10f, 0.0f, 0.0040f);
			cloud(g, w, h, 1, 0x2A48D8, 0.30f * live, -0.0085f, 0.0060f, 0.80f, 2.1f, 0.0060f);
			cloud(g, w, h, 0, 0xA032C8, 0.20f * live, 0.0060f, -0.0090f, 1.60f, 4.4f, 0.0085f);
		}

		camera(yaw, PITCH + pitch, DIST * dist, w, h, shiftY);
		boolean hasDrop = project(0, 0, 0) && hands;
		float dropX = ox, dropY = oy, near = hasDrop ? DIST / oz : 0;
		Mesh add = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, halo(), w, h, 80);
		if (hasDrop) {
			float r = h * 0.46f * Math.min(3f, 0.55f + 0.45f * near), k = light * alpha;
			add.dot(dropX, dropY, r, glow(0x3A1C96, 0.62f * k));
			add.dot(dropX, dropY, r * 0.42f, glow(0x5B36D8, 0.42f * k));
		}
		if (live > 0.01f) { waves(add, live); shootingStar(add, w, h, live); }
		motes(add, w, false);
		add.submit(g);
		if (hasDrop && live > 0.01f) {
			Mesh ray = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, clouds()[2], w, h, 2);
			float r = h * 0.80f * Math.min(2.5f, 0.6f + 0.4f * near), k = Math.min(1, light) * live;
			ray.spin(dropX, dropY, r, time * 0.055f, glow(0x7A55FF, 0.19f * k * (0.8f + 0.2f * (float) Math.sin(time * 1.1f))));
			ray.spin(dropX, dropY, r * 0.8f, -time * 0.040f + 1, glow(0x4A6CFF, 0.14f * k));
			ray.submit(g);
		}

		if (hands) {
			if (bothOrbs) orbHand(g, w, h, false); else rightHand(g, w, h, al);
			orbHand(g, w, h, true);
		}
		if (hasDrop) drawDrop(g, w, h, dropX, dropY, near, al);
		Mesh front = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, halo(), w, h, 40);
		motes(front, w, true);
		front.submit(g);
	}

	/** Only the two orb hands slowly circling the drop, see-through and without a background. For behind the menu. */
	public void ghost(GuiGraphicsExtractor g, int w, int h) {
		load();
		int al = Math.round(255 * clamp(alpha));
		if (al <= 0 || failed) return;
		camera(yaw, PITCH + pitch, DIST * dist, w, h, shiftY);
		if (!project(0, 0, 0)) return;
		float dx = ox, dy = oy, near = DIST / oz;
		Mesh add = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, halo(), w, h, 1);
		add.dot(dx, dy, h * 0.20f, glow(0x5B36D8, 0.40f * light * alpha));
		add.submit(g);
		onlyLight = true;
		orbHand(g, w, h, false);
		orbHand(g, w, h, true);
		onlyLight = false;
		// the tear, also as pure light
		float k = foc / LENS / 1920f * near * drop;
		Mesh d = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, tear(), w, h, 1);
		d.quad(dx - 52 * k, dy - 82 * k, dx + 52 * k, dy + 58 * k, 0, 0, 1, 1, glow(0xC9B6FF, alpha * 1.5f));
		d.submit(g);
	}

	/** Draws the orbs by adding light only, so nothing underneath gets covered. */
	private boolean onlyLight = false;

	private void drawDrop(GuiGraphicsExtractor g, int w, int h, float dropX, float dropY, float near, int al) {
		if (drop > 0.01f) {
			// the part of the finished render that holds the drop
			float k = foc / LENS / 1920f * near * drop;
			float mx = 0, my = -35.5f; // the drop's origin in the render, from its centre
			Mesh d = new Mesh(g, RenderPipelines.GUI_TEXTURED, DROP, w, h, 1);
			d.quad(dropX + (-150 - mx) * k, dropY + (-190 - my) * k, dropX + (150 - mx) * k, dropY + (130 - my) * k,
					0, 0, 1, 1, (al << 24) | 0xFFFFFF);
			d.submit(g);
			Mesh core = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, halo(), w, h, 2);
			core.dot(dropX, dropY + 6 * k, 74 * k, glow(0x9C7BFF, 0.62f * alpha * Math.min(1, light)));
			core.dot(dropX, dropY + 12 * k, 26 * k, glow(0xE9DFFF, 0.60f * alpha * Math.min(1, light)));
			core.submit(g);
		}
	}

	/** The skin hand's uncurl, or null when it isn't playing. */
	public HandFilm film;

	/** Idle sway starts from zero after the opening so nothing jumps. */
	private float idleIn() { return smooth((form - OPEN) / 1.5f); }

	/** Where the arms turn when they rise, for the right side; the left is mirrored. */
	private static final float PIVOT_X = 3.38f, PIVOT_Z = 0.37f;

	private void rightHand(GuiGraphicsExtractor g, int w, int h, int al) {
		if (filmTime >= 0 && film != null) {
			// a small slide on top of the film brings the fingertip to the drop
			float k = foc / (LENS * 1920), a = clamp(filmTime / 0.35f);
			film.draw(g, w, h, filmTime, cx - reach * 0.115f * foc / (DIST * dist), cy, k, (float) Math.toRadians(lower), (Math.round(al * a) << 24) | 0xFFFFFF);
			return;
		}
		int col = (al << 24) | 0xFFFFFF;
		float dx = -reach * 0.115f + (float) Math.sin(time * 0.6f + 2) * 0.012f * idleIn();
		float dz = (float) Math.sin(time * 0.8f + 1.4f) * 0.014f * idleIn();
		float lc = (float) Math.cos(Math.toRadians(lower)), ls = (float) Math.sin(Math.toRadians(lower));
		int nx = gx + 1, n = nx * (gy + 1);
		float[] sx = new float[n], sy = new float[n];
		for (int i = 0; i < n; i++) {
			float hx = hand[i * 3] + dx - PIVOT_X, hz = hand[i * 3 + 2] + dz - PIVOT_Z;
			if (project(PIVOT_X + hx * lc - hz * ls, hand[i * 3 + 1], PIVOT_Z + hx * ls + hz * lc)) { sx[i] = ox; sy[i] = oy; } else sx[i] = Float.NaN;
		}
		Mesh m = new Mesh(g, RenderPipelines.GUI_TEXTURED, HAND, w, h, 7000);
		for (int j = 0; j < gy; j++) for (int i = 0; i < gx; i++) {
			if (cells[j * gx + i] == 0) continue;
			int a = j * nx + i, b = a + nx;
			if (Float.isNaN(sx[a]) || Float.isNaN(sx[b]) || Float.isNaN(sx[a + 1]) || Float.isNaN(sx[b + 1])) continue;
			float u0 = i / (float) gx, u1 = (i + 1) / (float) gx, v0 = j / (float) gy, v1 = (j + 1) / (float) gy;
			m.vert(sx[a], sy[a], u0, v0, col); m.vert(sx[b], sy[b], u0, v1, col);
			m.vert(sx[b + 1], sy[b + 1], u1, v1, col); m.vert(sx[a + 1], sy[a + 1], u1, v0, col);
		}
		m.submit(g);
	}

	private void orbHand(GuiGraphicsExtractor g, int w, int h, boolean isLeft) {
		Orbs hd = isLeft ? left : right;
		short[] orbPos = hd.pos;
		byte[] orbDir = hd.dir, orbLum = hd.lum, orbVis = hd.vis;
		int orbCount = hd.count, steps = hd.steps;
		float side = isLeft ? -1 : 1; // which way the arm points
		float sway = (float) Math.sin(time * (isLeft ? 0.7f : 0.6f) + (isLeft ? 0 : 2)) * 0.012f * idleIn() + side * apart, bob = (float) Math.sin(time * (isLeft ? 0.9f : 0.8f) + (isLeft ? 0 : 1.4f)) * 0.014f * idleIn();
		float la = (float) Math.toRadians(lower) * side, lc = (float) Math.cos(la), ls = (float) Math.sin(la), pivX = PIVOT_X * side;
		float sc = (float) Math.cos(spin), ss = (float) Math.sin(spin);
		float at = clamp(curl) * (steps - 1);
		int k0 = Math.min(steps - 2, (int) at), k1 = k0 + 1;
		float kf = at - k0, ks = 8 / 32767f;
		long[] order = new long[orbCount];
		float[] X = new float[orbCount], Y = new float[orbCount], R = new float[orbCount], L = new float[orbCount], A = new float[orbCount];
		int n = 0;
		for (int i = 0; i < orbCount; i++) {
			int q = i * 4, a0 = (k0 * orbCount + i), a1 = (k1 * orbCount + i), p0 = a0 * 3, p1 = a1 * 3;
			float vis = ((orbVis[a0] & 255) * (1 - kf) + (orbVis[a1] & 255) * kf) / 255f;
			if (vis < 0.02f && form > 1.5f) continue;
			float x = (orbPos[p0] * (1 - kf) + orbPos[p1] * kf) * ks, y = (orbPos[p0 + 1] * (1 - kf) + orbPos[p1 + 1] * kf) * ks, z = (orbPos[p0 + 2] * (1 - kf) + orbPos[p1 + 2] * kf) * ks;
			float nx = (orbDir[p0] * (1 - kf) + orbDir[p1] * kf) / 127f, ny = (orbDir[p0 + 1] * (1 - kf) + orbDir[p1 + 1] * kf) / 127f, nz = (orbDir[p0 + 2] * (1 - kf) + orbDir[p1 + 2] * kf) / 127f;
			float lum = ((orbLum[a0] & 255) * (1 - kf) + (orbLum[a1] & 255) * kf) / 255f, dis = hd.loose[i], along = side * x - 0.24f;
			float a = along > armLength ? clamp(1 - (along - armLength) / 1.1f) : 1, size = 1;
			if (a <= 0) continue;
			if (form < 1.6f) {
				// each orb spirals in from the elbow side; the wrist fills first and the fingertips last
				float start = 0.34f * clamp(1 - along / 2.6f) + 0.12f * rnd[q] - 0.06f;
				float k = out((form - start) / 0.75f);
				if (k <= 0.001f) continue;
				float away = 1 - k, ang = rnd[q + 1] * 6.2832f + away * 2.4f, rad = away * (0.35f + 0.75f * rnd[q + 2]);
				x += side * away * (1.1f + 1.3f * rnd[q + 3]);
				y += Math.cos(ang) * rad; z += Math.sin(ang) * rad;
				a *= clamp(k * 1.5f); size = 0.45f + 0.55f * k;
				vis = vis + (1 - vis) * away * 0.8f;
			}
			float breathe = (float) Math.sin(time * 1.4f - along * 3.2f + rnd[q] * 1.5f) * 0.0035f + (dis > 0 ? (float) Math.sin(time * 0.5f + rnd[q + 1] * 6.28f) * 0.03f * dis : 0);
			float push = breathe + 0.006f + scatter * (0.10f + 0.55f * rnd[q + 2]);
			x += nx * push - side * reach * 0.115f + sway; y += ny * push; z += nz * push + bob;
			if (lower != 0) {
				float hx = x - pivX, hz = z - PIVOT_Z, n0 = nx;
				x = pivX + hx * lc - hz * ls; z = PIVOT_Z + hx * ls + hz * lc;
				nx = n0 * lc - nz * ls; nz = n0 * ls + nz * lc;
			}
			if (spin != 0) {
				float x0 = x, n0 = nx;
				x = x0 * sc - z * ss; z = x0 * ss + z * sc;
				nx = n0 * sc - nz * ss; nz = n0 * ss + nz * sc;
			}
			if (wave >= 0) {
				float d = (along - wave) / 0.30f, p = waveStrength * (float) Math.exp(-d * d);
				lum = Math.min(1.15f, lum + 0.55f * p); size *= 1 + 0.18f * p;
			}
			// orbs facing away from you fade out, which is what makes the hand read as solid
			float vx = px - x, vy = py - y, vz = pz - z;
			float face = (nx * vx + ny * vy + nz * vz) / (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
			float f = clamp((face + 0.02f) / 0.30f);
			if (form < 1.6f || scatter > 0) f = Math.max(f, Math.max(0.35f * scatter, form < 1.6f ? 0.5f * (1 - out((form - 0.35f) / 0.7f)) : 0));
			a *= f * vis * alpha;
			if (a < 0.02f || !project(x, y, z)) continue;
			float r = foc / oz * (0.0074f + 0.0054f * Math.min(1, lum)) * size;
			if (ox < -r || oy < -r || ox > w + r || oy > h + r) continue;
			X[n] = ox; Y[n] = oy; R[n] = r; L[n] = lum; A[n] = a;
			order[n] = ((long) (1e6f - Math.min(900f, oz) * 1000f) << 20) | n;
			n++;
		}
		Arrays.sort(order, 0, n);
		Mesh soft = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, halo(), w, h, n);
		Mesh m = new Mesh(g, onlyLight ? RenderPipelines.GUI_NAUSEA_OVERLAY : RenderPipelines.GUI_TEXTURED, onlyLight ? bead() : ball(), w, h, n);
		for (int j = 0; j < n; j++) {
			int i = (int) (order[j] & 0xFFFFF);
			float l = clamp(L[i]);
			soft.dot(X[i], Y[i], R[i] * 3.4f, glow(ramp(l), A[i] * (0.05f + 0.16f * l * l)));
			m.dot(X[i], Y[i], R[i], onlyLight ? glow(ramp(l), A[i]) : (Math.round(255 * clamp(A[i])) << 24) | ramp(l));
		}
		soft.submit(g);
		m.submit(g);
	}

	/** One layer of drifting, slowly folding cloud. */
	private void cloud(GuiGraphicsExtractor g, int w, int h, int tex, int rgb, float k, float su, float sv, float scale, float ph, float par) {
		int nx = 18, ny = 11;
		Mesh m = new Mesh(g, RenderPipelines.GUI_NAUSEA_OVERLAY, clouds()[tex], w, h, nx * ny);
		float asp = w / (float) h;
		float[] u = new float[(nx + 1) * (ny + 1)], v = new float[u.length];
		int[] c = new int[u.length];
		for (int j = 0; j <= ny; j++) for (int i = 0; i <= nx; i++) {
			float x = i / (float) nx, y = j / (float) ny;
			int o = j * (nx + 1) + i;
			u[o] = x * asp * 0.55f * scale + time * su + ph + yaw * par + 0.050f * (float) Math.sin(y * 5 + time * 0.23f + ph) + 0.022f * (float) Math.sin(x * 11 - time * 0.31f);
			v[o] = y * 0.55f * scale + time * sv + ph * 0.7f + pitch * par + 0.050f * (float) Math.sin(x * 6 - time * 0.19f + ph * 2);
			// brighter towards the middle and pulsing in slow patches
			float d = (x - 0.5f) * (x - 0.5f) * 1.5f + (y - 0.45f) * (y - 0.45f) * 2.2f;
			float b = (0.35f + 0.65f * clamp(1 - d * 2)) * (0.80f + 0.20f * (float) Math.sin(time * 0.5f + x * 4 + y * 3 + ph));
			c[o] = glow(rgb, k * b);
		}
		for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) {
			int a = j * (nx + 1) + i, b = a + nx + 1;
			float x0 = i * w / (float) nx, x1 = (i + 1) * w / (float) nx, y0 = j * h / (float) ny, y1 = (j + 1) * h / (float) ny;
			m.vert(x0, y0, u[a], v[a], c[a]); m.vert(x0, y1, u[b], v[b], c[b]);
			m.vert(x1, y1, u[b + 1], v[b + 1], c[b + 1]); m.vert(x1, y0, u[a + 1], v[a + 1], c[a + 1]);
		}
		m.submit(g);
	}

	/** Rolling sheets of tiny lights behind and under the hands. */
	private void waves(Mesh m, float live) {
		for (int side = 0; side < 2; side++) for (int j = 0; j < 12; j++) for (int i = 0; i < 84; i++) {
			float x = (i - 41.5f) * 0.135f + (j % 2) * 0.067f, y = 0.8f + j * 0.62f;
			float f = (float) (Math.sin(x * 0.95f + time * 0.62f + j * 0.33f) + 0.6 * Math.sin(x * 2.1f - time * 0.85f + j * 0.55f + side));
			float z = side == 0 ? -1.62f - j * 0.02f + f * 0.17f : 1.75f + j * 0.05f + f * 0.15f;
			if (!project(x, y, z)) continue;
			float edge = clamp(1.15f - Math.abs(x) / 5.6f) * (1 - j / 15f), b = clamp(0.42f + 0.36f * f);
			m.dot(ox, oy, foc / oz * (0.014f + 0.015f * b), glow(lerp(0x4238E0, 0xC08CFF, b), live * edge * (0.20f + 0.80f * b * b) * (side == 0 ? 1 : 0.45f)));
		}
	}

	/** A quick streak across the far background every few seconds. */
	private void shootingStar(Mesh m, int w, int h, float live) {
		float each = 3.4f, n = (float) Math.floor(time / each), t = (time - n * each) / 0.85f;
		if (t > 1) return;
		float a = frac(n * 0.618f + 0.2f), b = frac(n * 0.381f + 0.55f), dir = frac(n * 0.5f) < 0.5f ? 1 : -1;
		float x0 = w * (dir > 0 ? 0.05f + 0.5f * a : 0.95f - 0.5f * a), y0 = h * (0.03f + 0.28f * b), len = w * 0.36f;
		float hx = x0 + dir * len * out(t), hy = y0 + len * 0.32f * out(t), k = live * (float) Math.sin(Math.PI * Math.min(1, t));
		for (int i = 0; i < 22; i++) {
			float q = i / 22f, r = h * (0.0062f - 0.0045f * q);
			m.dot(hx - dir * q * len * 0.20f, hy - q * len * 0.064f, r, glow(0xCDBEFF, k * (1 - q) * (1 - q) * 0.75f));
		}
	}

	/** Slow specks of light floating in the space around the hands. */
	private void motes(Mesh m, int w, boolean front) {
		int n = front ? 20 : 90;
		for (int i = 0; i < n; i++) {
			float a = frac(i * 0.7548f + (front ? 0.31f : 0)), b = frac(i * 0.5698f + 0.17f), c = frac(i * 0.3247f + 0.4f);
			float x = (frac(a + time * 0.004f) - 0.5f) * 8, z = (frac(b + time * (0.006f + 0.006f * a)) - 0.5f) * 4.4f, y = front ? -2 - 5 * c : 5 * c - 1;
			if (!project(x, y, z)) continue;
			float tw = 0.5f + 0.5f * (float) Math.sin(time * (0.5f + c) + i * 2.1f);
			m.dot(ox, oy, foc / oz * (front ? 0.020f : 0.024f), glow(0xA08CFF, alpha * tw * (front ? 0.22f : 0.55f)));
		}
	}

	private static float frac(float v) { return v - (float) Math.floor(v); }

	/** Deep violet through purple to nearly white. */
	private static int ramp(float l) {
		return l < 0.45f ? lerp(0x3F1FA6, 0x8B66FF, l / 0.45f) : lerp(0x8B66FF, 0xF1ECFF, (l - 0.45f) / 0.55f);
	}

	private static int lerp(int a, int b, float t) {
		int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t), gr = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
		return r << 16 | gr << 8 | Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
	}

	/** A color for the additive layers, where brightness is the strength. */
	private static int glow(int rgb, float k) { return 0xFF000000 | lerp(0, rgb, clamp(k)); }

	// ------------------------------------------------------------------ textures

	private static final Identifier BG = id("textures/menu/scene_bg.png"), HAND = id("textures/menu/hand_right.png"), DROP = id("textures/menu/drop.png");
	private static Identifier halo, ball;
	private static Identifier[] clouds;

	/** A texture that repeats, for things that scroll forever. */
	private static final class Tiled extends net.minecraft.client.renderer.texture.DynamicTexture {
		Tiled(String label, NativeImage img) {
			super(() -> label, img);
			this.sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getRepeat(com.mojang.renderpearl.api.textures.FilterMode.LINEAR);
		}
	}

	private static Identifier[] clouds() {
		if (clouds == null) {
			Identifier[] c = new Identifier[3];
			String[] f = {"cloud0", "cloud1", "rays"};
			for (int i = 0; i < 3; i++) {
				NativeImage img;
				try (var in = Scene3D.class.getResourceAsStream("/assets/cryclient/textures/menu/" + f[i] + ".png")) { img = NativeImage.read(in); }
				catch (Exception e) { img = new NativeImage(1, 1, true); }
				c[i] = id("scene/" + f[i]);
				Minecraft.getInstance().getTextureManager().register(c[i], i < 2 ? new Tiled("cry " + f[i], img) : new Ui.SmoothTexture("cry " + f[i], img));
			}
			clouds = c;
		}
		return clouds;
	}
	private static Identifier id(String p) { return Identifier.fromNamespaceAndPath("cryclient", p); }

	private interface Pixel { int at(float x, float y); }
	private static Identifier make(String name, int n, Pixel p) {
		NativeImage img = new NativeImage(n, n, false);
		for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) img.setPixel(x, y, p.at((x + 0.5f) / n * 2 - 1, (y + 0.5f) / n * 2 - 1));
		Identifier i = id("scene/" + name);
		Minecraft.getInstance().getTextureManager().register(i, new Ui.SmoothTexture("cry scene " + name, img));
		return i;
	}

	private static Identifier halo() {
		if (halo == null) halo = make("halo", 128, (x, y) -> {
			float d = (float) Math.sqrt(x * x + y * y), k = d >= 1 ? 0 : (float) (Math.exp(-d * d * 4.2) - 0.015) * (1 - d * d);
			int v = Math.round(255 * clamp(k));
			return 0xFF000000 | v << 16 | v << 8 | v;
		});
		return halo;
	}

	private static Identifier bead, tear;

	/** The same little sphere on black, for adding light. */
	private static Identifier bead() {
		if (bead == null) bead = make("bead", 48, (x, y) -> {
			float d = (float) Math.sqrt(x * x + y * y);
			float a = clamp((0.98f - d) / 0.22f), z = (float) Math.sqrt(Math.max(0, 1 - d * d));
			int v = Math.round(255 * a * clamp(0.40f + 0.62f * clamp(-0.42f * x - 0.55f * y + 0.72f * z)));
			return 0xFF000000 | v << 16 | v << 8 | v;
		});
		return bead;
	}

	/** A soft teardrop on black. */
	private static Identifier tear() {
		if (tear == null) tear = make("tear", 96, (x, y) -> {
			float q = y / 0.92f, half = Math.abs(q) >= 1 ? 0 : 0.95f * (float) (Math.sqrt(1 - q * q) * Math.pow((1 + q) / 2, 0.8));
			float e = clamp((half - Math.abs(x)) / 0.10f), in = clamp(1 - (float) Math.sqrt(x * x * 3 + (y - 0.32f) * (y - 0.32f) * 2.2f) * 1.5f);
			int v = half <= 0 ? 0 : Math.round(255 * e * (0.45f + 0.55f * in));
			return 0xFF000000 | v << 16 | v << 8 | v;
		});
		return tear;
	}

	/** A small lit sphere with a soft edge. */
	private static Identifier ball() {
		if (ball == null) ball = make("ball", 48, (x, y) -> {
			float d = (float) Math.sqrt(x * x + y * y);
			float a = clamp((0.98f - d) / 0.16f);
			float z = (float) Math.sqrt(Math.max(0, 1 - d * d)), lit = clamp(-0.42f * x - 0.55f * y + 0.72f * z);
			int v = Math.round(255 * clamp(0.50f + 0.62f * lit));
			return Math.round(255 * a) << 24 | v << 16 | v << 8 | v;
		});
		return ball;
	}

	// ------------------------------------------------------------------ one draw call with many quads

	static final class Mesh implements GuiElementRenderState {
		private final RenderPipeline pipe;
		private final TextureSetup tex;
		private final Matrix3x2f pose;
		private final ScreenRectangle bounds, scissor;
		private float[] v;
		private int[] c;
		private int n = 0;

		Mesh(GuiGraphicsExtractor g, RenderPipeline pipe, Identifier t, int w, int h, int quads) {
			AbstractTexture at = Minecraft.getInstance().getTextureManager().getTexture(t);
			this.pipe = pipe;
			this.tex = TextureSetup.singleTexture(at.getTextureView(), at.getSampler());
			this.pose = new Matrix3x2f(g.pose());
			this.scissor = null;
			this.bounds = new ScreenRectangle(0, 0, w, h);
			v = new float[Math.max(1, quads) * 16];
			c = new int[Math.max(1, quads) * 4];
		}

		void vert(float x, float y, float u, float w, int col) {
			if (n == c.length) { v = Arrays.copyOf(v, v.length * 2); c = Arrays.copyOf(c, c.length * 2); }
			int o = n * 4;
			v[o] = x; v[o + 1] = y; v[o + 2] = u; v[o + 3] = w; c[n++] = col;
		}

		void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int col) {
			vert(x0, y0, u0, v0, col); vert(x0, y1, u0, v1, col); vert(x1, y1, u1, v1, col); vert(x1, y0, u1, v0, col);
		}

		/** A rotated square. */
		void spin(float x, float y, float r, float ang, int col) {
			float c = (float) Math.cos(ang) * r, q = (float) Math.sin(ang) * r;
			vert(x - c + q, y - q - c, 0, 0, col); vert(x - c - q, y - q + c, 0, 1, col);
			vert(x + c - q, y + q + c, 1, 1, col); vert(x + c + q, y + q - c, 1, 0, col);
		}

		void dot(float x, float y, float r, int col) { quad(x - r, y - r, x + r, y + r, 0, 0, 1, 1, col); }

		void submit(GuiGraphicsExtractor g) { if (n > 0) g.guiRenderState.addGuiElement(this); }

		@Override public void buildVertices(VertexConsumer b) {
			for (int i = 0; i < n; i++) { int o = i * 4; b.addVertexWith2DPose(pose, v[o], v[o + 1]).setUv(v[o + 2], v[o + 3]).setColor(c[i]); }
		}
		@Override public RenderPipeline pipeline() { return pipe; }
		@Override public TextureSetup textureSetup() { return tex; }
		@Override public ScreenRectangle scissorArea() { return scissor; }
		@Override public ScreenRectangle bounds() { return bounds; }
	}
}
