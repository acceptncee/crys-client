package dev.cry.client.waypoint;

public class Waypoint {
	public String name;
	public int x, y, z;
	public String dimension;
	public int color;
	public boolean visible = true;
	public boolean death = false;

	public Waypoint(String name, int x, int y, int z, String dimension, int color) {
		this.name = name; this.x = x; this.y = y; this.z = z; this.dimension = dimension; this.color = color;
	}
}
