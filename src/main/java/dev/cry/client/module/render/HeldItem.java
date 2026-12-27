package dev.cry.client.module.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import net.minecraft.world.entity.HumanoidArm;

/** Move, rotate and resize your first-person hands/items (like ScaleMe / ViewModel mods). */
public class HeldItem extends Module {
	public final ModeSetting editing = add(new ModeSetting("Editing", "Which hand the sliders below change", "Main hand", "Main hand", "Off hand"));
	public final BoolSetting mirror = add(new BoolSetting("Off hand copies main", "Off hand uses main hand settings (mirrored)", true));

	public final Hand main = new Hand("Main hand");
	public final Hand off = new Hand("Off hand");

	public final BoolSetting emptyHand = add(new BoolSetting("Affect empty hand", "Also move your bare arm", true));
	public final BoolSetting noEquipAnim = add(new BoolSetting("No switch animation", "Item doesn't dip down when you swap slots", false));
	public final ActionSetting reset = add(new ActionSetting("Reset", "Put both hands back to normal", () -> { main.reset(); off.reset(); }));

	public HeldItem() {
		super("Held Item", "Move, rotate and resize your hand and held items", Category.RENDER);
		addHand(main, () -> editing.is("Main hand"));
		addHand(off, () -> editing.is("Off hand") && !mirror.get());
	}

	private void addHand(Hand h, java.util.function.BooleanSupplier vis) {
		for (NumberSetting n : h.all()) { add(n); n.visibleWhen(vis); }
	}

	public void apply(PoseStack pose, HumanoidArm arm, boolean mainHand) {
		Hand h = (!mainHand && !mirror.get()) ? off : main;
		float inv = arm == HumanoidArm.RIGHT ? 1f : -1f;
		pose.translate(inv * h.x.getFloat(), h.y.getFloat(), h.z.getFloat());
		pose.rotateDegrees(Axis.XP, h.rotX.getFloat());
		pose.rotateDegrees(Axis.YP, inv * h.rotY.getFloat());
		pose.rotateDegrees(Axis.ZP, inv * h.rotZ.getFloat());
		float s = h.scale.getFloat();
		pose.scale(s, s, s);
	}

	public static final class Hand {
		final NumberSetting x, y, z, rotX, rotY, rotZ, scale;
		Hand(String p) {
			x = new NumberSetting(p + " X", "Left / right", 0, -1, 1, 0.01);
			y = new NumberSetting(p + " Y", "Up / down", 0, -1, 1, 0.01);
			z = new NumberSetting(p + " Z", "Closer / further", 0, -1, 1, 0.01);
			rotX = new NumberSetting(p + " tilt", "Rotate forward / back", 0, -180, 180, 1);
			rotY = new NumberSetting(p + " turn", "Rotate left / right", 0, -180, 180, 1);
			rotZ = new NumberSetting(p + " roll", "Rotate sideways", 0, -180, 180, 1);
			scale = new NumberSetting(p + " size", "Bigger / smaller", 1, 0.1, 2, 0.05);
		}
		NumberSetting[] all() { return new NumberSetting[] { x, y, z, rotX, rotY, rotZ, scale }; }
		void reset() { for (NumberSetting n : all()) n.reset(); }
	}
}
