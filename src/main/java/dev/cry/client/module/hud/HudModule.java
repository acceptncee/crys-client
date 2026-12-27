package dev.cry.client.module.hud;

import com.google.gson.JsonObject;
import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A module that draws something on screen and can be dragged in the HUD editor. */
public abstract class HudModule extends Module {
	/** Position of the top-left corner as a fraction of the screen (0..1). */
	public float x, y;
	public final float defaultX, defaultY;
	/** Size in unscaled pixels from the last render. */
	public int width = 20, height = 10;
	/** False until the player drags it; until then it's placed automatically. */
	public boolean moved = false;
	/** Auto-stacked in the top-left info column when not moved. */
	public boolean leftStack = false;

	public final NumberSetting scale = add(new NumberSetting("Scale", "Element size", 1.0, 0.5, 2.5, 0.05));
	public final ColorSetting textColor = add(new ColorSetting("Text color", "Main text color", 0xFFFFFFFF));
	public final ColorSetting accentColor = add(new ColorSetting("Label color", "Color for labels like 'FPS:'", 0xFFB9A8FF));
	public final BoolSetting shadow = add(new BoolSetting("Text shadow", "Shadow under text", true));
	public final BoolSetting background = add(new BoolSetting("Background", "Dark box behind it", false));
	public final ColorSetting backgroundColor = add(new ColorSetting("Background color", "Box color", 0x80000000));

	protected HudModule(String name, String description, float defX, float defY) {
		super(name, description, Category.HUD);
		this.defaultX = defX; this.defaultY = defY;
		this.x = defX; this.y = defY;
	}

	/** Default spot (GUI pixels) for elements that aren't in the left stack. */
	public int[] autoPos(int sw, int sh, int w, int h) {
		return new int[] { Math.round(defaultX * sw), Math.round(defaultY * sh) };
	}

	/** Draw at local (0,0). Must set {@link #width} and {@link #height}. */
	public abstract void draw(GuiGraphicsExtractor g, boolean editing);

	protected int text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
		return dev.cry.client.util.Txt.hud(g, s, x, y, color, shadow.get());
	}

	protected static int tw(String s) { return dev.cry.client.util.Txt.hw(s); }

	private static boolean themed() { return dev.cry.client.ModuleManager.THEME != null && dev.cry.client.ModuleManager.THEME.hudOverride.get(); }
	public int textCol() { return themed() ? dev.cry.client.ModuleManager.THEME.hudText.color() : textColor.color(); }
	public int labelCol() { return themed() ? dev.cry.client.ModuleManager.THEME.hudLabel.color() : accentColor.color(); }
	public int bgCol() { return themed() ? dev.cry.client.ModuleManager.THEME.hudBackground.color() : backgroundColor.color(); }

	/** Draws "Label: value" style text, returns width. */
	protected int labeled(GuiGraphicsExtractor g, String label, String value, int x, int y) {
		int w = text(g, label, x, y, labelCol());
		w += text(g, value, x + w, y, textCol());
		return w;
	}

	protected void bg(GuiGraphicsExtractor g) {
		if (background.get()) dev.cry.client.gui.Ui.round(g, -4, -3, width + 8, height + 5, 4, bgCol());
	}

	/** Simple single-line element helper. */
	protected void line(GuiGraphicsExtractor g, String label, String value) {
		width = tw(label + value);
		height = 9;
		bg(g);
		labeled(g, label, value, 0, 0);
	}

	@Override
	public JsonObject save() {
		JsonObject o = super.save();
		o.addProperty("x", x);
		o.addProperty("y", y);
		o.addProperty("moved", moved);
		return o;
	}

	@Override
	public void load(JsonObject o) {
		super.load(o);
		if (o.has("x")) x = o.get("x").getAsFloat();
		if (o.has("y")) y = o.get("y").getAsFloat();
		moved = o.has("moved") && o.get("moved").getAsBoolean();
	}
}
