package dev.cry.client.cosmetics;

/** Something you can buy with Tears. */
public record Cosmetic(String id, String name, Type type, int price, int color1, int color2, String description) {
	public enum Type { CAPE, HAT, EMOTE }
}
