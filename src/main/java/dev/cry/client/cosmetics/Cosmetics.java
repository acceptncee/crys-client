package dev.cry.client.cosmetics;

import dev.cry.client.cosmetics.Cosmetic.Type;
import dev.cry.client.progress.Progress;
import java.util.*;

/** The shop catalogue + what you have on. */
public final class Cosmetics {
	public static final List<Cosmetic> ALL = new ArrayList<>();
	private static final Map<String, Cosmetic> BY_ID = new HashMap<>();

	/** Set while hovering an item in the shop, so the preview shows it. */
	public static String previewCape = null, previewHat = null;

	static {
		// capes (color1/color2 drive the generated pattern)
		cape("cape_cry", "Cry Cape", 0, 0xFF7C5CFF, 0xFF2A1B66, "The official Cry Client cape. Free!");
		cape("cape_midnight", "Midnight", 200, 0xFF1B1038, 0xFFB9A8FF, "Deep night sky with twinkling stars");
		cape("cape_mint", "Mint Leaf", 200, 0xFF1ED6A0, 0xFFE6FFF6, "A fresh mint leaf on soft green bokeh");
		cape("cape_checker", "Checkered Flag", 250, 0xFF101010, 0xFFF0F0F0, "A race flag rippling in the wind");
		cape("cape_flame", "Inferno", 300, 0xFFFF3B00, 0xFFFFD000, "Roaring flames with drifting sparks");
		cape("cape_ocean", "Tidal", 300, 0xFF0A4BFF, 0xFF33E6FF, "Rolling waves under a summer sun");
		cape("cape_frost", "Frostbite", 400, 0xFFB9E7FB, 0xFF4A9FD6, "A glowing snowflake on frozen glass");
		cape("cape_sakura", "Sakura", 400, 0xFFFFB7D5, 0xFFFF5C9A, "A blooming cherry branch with falling petals");
		cape("cape_rainbow", "Rainbow", 600, 0xFFFF3B3B, 0xFF5B5BFF, "A rainbow arching over a starry sky");
		cape("cape_thunder", "Thunderstorm", 600, 0xFF2A2F45, 0xFFCFE0FF, "Lightning tearing through storm clouds");
		cape("cape_aurora", "Aurora", 700, 0xFF1FFFD2, 0xFF7D5CFF, "Northern lights over snowy peaks");
		cape("cape_galaxy", "Galaxy", 800, 0xFF3A0CA3, 0xFFF72585, "Glowing nebula filaments and stars");
		cape("cape_enchanted", "Enchanted", 900, 0xFF5B1FA8, 0xFFE9C6FF, "Floating runes around a magic orb");
		cape("cape_gold", "Royal Gold", 1000, 0xFFFFC83D, 0xFF8A5A00, "Brushed gold with a jeweled crown");
		cape("cape_custom", "Custom Image", 500, 0xFF808080, 0xFFFFFFFF, "Use any picture from your PC as your cape");
		// hats
		hat("hat_cap", "Cap", 150, 0xFF7C5CFF, 0xFF2A1B66, "A backwards-ready baseball cap");
		hat("hat_beanie", "Beanie", 150, 0xFFE04848, 0xFFF0F0F0, "Cozy winter beanie");
		hat("hat_tophat", "Top Hat", 300, 0xFF15151A, 0xFFB01E3A, "Fancy");
		hat("hat_party", "Party Hat", 200, 0xFFFF5CC6, 0xFFFFE14D, "It's always your birthday");
		hat("hat_crown", "Crown", 800, 0xFFFFC83D, 0xFFE0283C, "Royalty only");
		hat("hat_halo", "Halo", 600, 0xFFFFF4A0, 0xFFFFFFFF, "Glows in the dark");
		hat("hat_horns", "Devil Horns", 500, 0xFFB0101A, 0xFF300005, "A little evil");
		hat("hat_cat", "Cat Ears", 300, 0xFF2A2A2A, 0xFFFF9EC4, "Meow");
		hat("hat_bunny", "Bunny Ears", 300, 0xFFF4F4F4, 0xFFFFB0C8, "Hop hop");
		hat("hat_wizard", "Wizard Hat", 450, 0xFF3B1C8C, 0xFFFFD447, "Magic included");
		// emotes
		emote("emote_wave", "Wave", 0, "Say hi! Free.");
		emote("emote_clap", "Clap", 100, "Good game");
		emote("emote_dab", "Dab", 150, "You know what it is");
		emote("emote_salute", "Salute", 100, "o7");
		emote("emote_facepalm", "Facepalm", 150, "Really?");
		emote("emote_bow", "Bow", 150, "Thank you, thank you");
		emote("emote_tpose", "T-Pose", 200, "Assert dominance");
		emote("emote_floss", "Floss", 300, "The classic dance");
		emote("emote_spin", "Spin", 250, "Weeee");
		emote("emote_cheer", "Cheer", 200, "Let's gooo");
		emote("emote_think", "Think", 150, "Hmm...");
		emote("emote_zombie", "Zombie", 200, "Braaains");
	}

	private static void cape(String id, String name, int price, int c1, int c2, String d) { reg(new Cosmetic(id, name, Type.CAPE, price, c1, c2, d)); }
	private static void hat(String id, String name, int price, int c1, int c2, String d) { reg(new Cosmetic(id, name, Type.HAT, price, c1, c2, d)); }
	private static void emote(String id, String name, int price, String d) { reg(new Cosmetic(id, name, Type.EMOTE, price, 0, 0, d)); }
	private static void reg(Cosmetic c) { ALL.add(c); BY_ID.put(c.id(), c); }

	public static Cosmetic get(String id) { return BY_ID.get(id); }
	public static List<Cosmetic> ofType(Type t) { return ALL.stream().filter(c -> c.type() == t).toList(); }

	/** Free items are owned automatically. */
	public static boolean owned(Cosmetic c) { return c.price() == 0 || Progress.owns(c.id()); }

	public static boolean buy(Cosmetic c) {
		if (owned(c)) return true;
		if (!Progress.spend(c.price())) return false;
		Progress.get().owned.add(c.id());
		Progress.markDirty();
		return true;
	}

	public static String activeCape() { return previewCape != null ? previewCape : Progress.get().cape; }
	public static String activeHat() { return previewHat != null ? previewHat : Progress.get().hat; }

	public static void equip(Cosmetic c) {
		var d = Progress.get();
		if (c.type() == Type.CAPE) d.cape = c.id().equals(d.cape) ? "" : c.id();
		else if (c.type() == Type.HAT) d.hat = c.id().equals(d.hat) ? "" : c.id();
		Progress.markDirty();
	}

	public static boolean equipped(Cosmetic c) {
		var d = Progress.get();
		return c.id().equals(d.cape) || c.id().equals(d.hat);
	}
}
