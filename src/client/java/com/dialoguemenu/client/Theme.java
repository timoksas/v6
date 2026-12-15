package com.dialoguemenu.client;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Готовые цвета (ARGB) после применения пресета и переопределений из JSON. */
final class Theme {
	private static final String[] KEYS = {
		"border", "borderHot", "inner", "corner", "bgTop", "bgBottom", "text", "textHover",
		"name", "nameLine", "portraitBorder", "portraitLine", "portraitBgTop", "portraitBgBottom"
	};
	private static final Map<String, String[]> PRESETS = new HashMap<>();

	static {
		PRESETS.put("neon", new String[] {
			"#D23CFF", "#FF7BFF", "#8F32CF", "#FF4DF5", "#04050D", "#0A1F55", "#6FD6FF", "#E2F8FF",
			"#58C8FF", "#D23CFF", "#E43CFF", "#FFFFFF", "#35105E", "#16072F"});
		PRESETS.put("classic", new String[] {
			"#C6C6C6", "#FFFFFF", "#555555", "#FFFFFF", "#101010", "#1C1C1C", "#E0E0E0", "#FFFFA0",
			"#FFFFFF", "#C6C6C6", "#C6C6C6", "#FFFFFF", "#202020", "#101010"});
		PRESETS.put("parchment", new String[] {
			"#6B4423", "#A8672D", "#C9A66B", "#8B5A2B", "#E8D5A3", "#D2B47A", "#3B2412", "#7A2E0E",
			"#4A2A12", "#6B4423", "#6B4423", "#F5E6C0", "#D2B47A", "#B8935A"});
		PRESETS.put("hospital", new String[] {
			"#D8E6E8", "#FF6B6B", "#5E8E94", "#FF6B6B", "#122228", "#0A1519", "#F2FAFB", "#FF8E8E",
			"#FF8E8E", "#5EC2B7", "#D8E6E8", "#FF6B6B", "#162A32", "#0C181D"});
		PRESETS.put("medic", new String[] {
			"#48CAE4", "#FF595E", "#1D4E68", "#FF595E", "#091822", "#0F293A", "#FFFFFF", "#FFD166",
			"#90E0EF", "#FF595E", "#48CAE4", "#FFFFFF", "#0D2230", "#07131B"});
	}

	final int border, borderHot, inner, corner, bgTop, bgBottom, text, textHover;
	final int name, nameLine, portraitBorder, portraitLine, portraitBgTop, portraitBgBottom;
	final boolean scanlines;
	final boolean bandages;

	Theme(Dialogue d) {
		String preset = d.preset == null ? "neon" : d.preset.toLowerCase(Locale.ROOT);
		String[] base = PRESETS.getOrDefault(preset, PRESETS.get("neon"));
		int[] v = new int[KEYS.length];
		for (int i = 0; i < KEYS.length; i++) {
			String custom = d.theme == null ? null : d.theme.get(KEYS[i]);
			v[i] = parse(custom != null ? custom : base[i]);
		}
		border = v[0]; borderHot = v[1]; inner = v[2]; corner = v[3]; bgTop = v[4]; bgBottom = v[5];
		text = v[6]; textHover = v[7]; name = v[8]; nameLine = v[9];
		portraitBorder = v[10]; portraitLine = v[11]; portraitBgTop = v[12]; portraitBgBottom = v[13];
		String sc = d.theme == null ? null : d.theme.get("scanlines");
		scanlines = sc != null ? Boolean.parseBoolean(sc.trim()) : preset.equals("neon");
		String bd = d.theme == null ? null : d.theme.get("bandages");
		bandages = bd != null ? Boolean.parseBoolean(bd.trim()) : (preset.equals("hospital") || preset.equals("medic"));
	}

	static int parse(String s) {
		try {
			String h = s.trim();
			if (h.startsWith("#")) {
				h = h.substring(1);
			}
			long v = Long.parseLong(h, 16);
			if (h.length() <= 6) {
				v |= 0xFF000000L;
			}
			return (int) v;
		} catch (Exception e) {
			return 0xFFFF00FF;
		}
	}
}
