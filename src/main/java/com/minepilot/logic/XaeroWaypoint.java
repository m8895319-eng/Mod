package com.minepilot.logic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * One Xaero minimap waypoint. Parsed from the text files Xaero writes.
 */
public final class XaeroWaypoint {
	public final String name;
	public final String initials;
	public final int x;
	public final int y;
	public final int z;
	public final boolean disabled;
	public final boolean death;
	public final String set;
	public final String dimension;

	public XaeroWaypoint(String name, String initials, int x, int y, int z, boolean disabled, boolean death, String set, String dimension) {
		this.name = name == null ? "" : name;
		this.initials = initials == null ? "" : initials;
		this.x = x;
		this.y = y;
		this.z = z;
		this.disabled = disabled;
		this.death = death;
		this.set = set == null ? "" : set;
		this.dimension = dimension == null ? "" : dimension;
	}

	public boolean usable(boolean includeDeath, boolean includeDisabled) {
		if (disabled && !includeDisabled) {
			return false;
		}
		if (death && !includeDeath) {
			return false;
		}
		return !name.isEmpty();
	}

	public double distSq(int px, int py, int pz) {
		double dx = x - px;
		double dy = y - py;
		double dz = z - pz;
		return dx * dx + dy * dy + dz * dz;
	}

	/**
	 * {@code waypoint:name:initials:x:y:z:color:disabled:type:set:...}
	 */
	public static XaeroWaypoint parseLine(String line, String dimension) {
		if (line == null) {
			return null;
		}
		String s = line.trim();
		if (!s.startsWith("waypoint:")) {
			return null;
		}
		String[] p = s.split(":", -1);
		if (p.length < 9) {
			return null;
		}
		Integer x = toInt(p[3]);
		Integer z = toInt(p[5]);
		if (x == null || z == null) {
			return null;
		}
		Integer y = toInt(p[4]);
		int yy = y == null ? Integer.MIN_VALUE : y;
		boolean disabled = "true".equalsIgnoreCase(p[7]);
		int type = 0;
		try {
			type = Integer.parseInt(p[8].trim());
		} catch (NumberFormatException ignored) {
		}
		String set = p.length > 9 ? p[9] : "";
		return new XaeroWaypoint(p[1], p[2], x, yy, z, disabled, type != 0, set, dimension);
	}

	public static XaeroWaypoint match(List<XaeroWaypoint> list, String query) {
		if (list == null || list.isEmpty() || query == null || query.isBlank()) {
			return null;
		}
		String q = query.trim().toLowerCase(Locale.ROOT);
		XaeroWaypoint exact = null;
		XaeroWaypoint start = null;
		XaeroWaypoint has = null;
		for (XaeroWaypoint w : list) {
			String n = w.name.toLowerCase(Locale.ROOT);
			String i = w.initials.toLowerCase(Locale.ROOT);
			if (n.equals(q) || i.equals(q)) {
				exact = w;
				break;
			}
			if (start == null && n.startsWith(q)) {
				start = w;
			}
			if (has == null && n.contains(q)) {
				has = w;
			}
		}
		if (exact != null) {
			return exact;
		}
		if (start != null) {
			return start;
		}
		return has;
	}

	public static List<XaeroWaypoint> nearestOrder(List<XaeroWaypoint> pts, int x, int y, int z) {
		List<XaeroWaypoint> left = new ArrayList<>(pts);
		List<XaeroWaypoint> out = new ArrayList<>(left.size());
		int cx = x;
		int cy = y;
		int cz = z;
		while (!left.isEmpty()) {
			int bx = cx;
			int by = cy;
			int bz = cz;
			XaeroWaypoint best = left.stream()
				.min(Comparator.comparingDouble(w -> w.distSq(bx, by, bz)))
				.orElse(null);
			if (best == null) {
				break;
			}
			left.remove(best);
			out.add(best);
			cx = best.x;
			cy = best.y == Integer.MIN_VALUE ? cy : best.y;
			cz = best.z;
		}
		return out;
	}

	public static String dimKey(String raw) {
		if (raw == null) {
			return "";
		}
		String s = raw.toLowerCase(Locale.ROOT);
		if (s.contains("nether") || s.contains("%-1")) {
			return "nether";
		}
		if (s.contains("the_end") || s.contains("theend") || s.contains("dim%1") || s.equals("end")) {
			return "end";
		}
		if (s.contains("overworld") || s.contains("%0") || s.equals("0")) {
			return "overworld";
		}
		return s.replace("dim%", "").replace('$', ':');
	}

	public static boolean sameDimension(String folderOrId, String current) {
		String a = dimKey(folderOrId);
		String b = dimKey(current);
		if (a.isEmpty() || b.isEmpty()) {
			return true;
		}
		return a.equals(b);
	}

	private static Integer toInt(String raw) {
		if (raw == null) {
			return null;
		}
		String t = raw.trim();
		if (t.isEmpty() || "~".equals(t)) {
			return null;
		}
		try {
			return Integer.parseInt(t);
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
