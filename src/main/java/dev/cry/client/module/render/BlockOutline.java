package dev.cry.client.module.render;

import dev.cry.client.module.Category;
import dev.cry.client.module.Module;
import dev.cry.client.setting.*;

public class BlockOutline extends Module {
	public final ColorSetting color = add(new ColorSetting("Color", "Outline color", 0xFF8AB4FF));
	public final NumberSetting width = add(new NumberSetting("Width", "Line thickness", 3, 1, 10, 0.5));
	public BlockOutline() { super("Block Outline", "Custom color for the block you're looking at", Category.RENDER); }
}
