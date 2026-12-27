package dev.cry.client.module;

public enum Category {
	RENDER("Render"),
	PERFORMANCE("Performance"),
	HUD("HUD"),
	QOL("QOL"),
	CHAT("Chat"),
	WORLD("World"),
	CLIENT("Client");

	public final String title;
	Category(String title) { this.title = title; }
}
