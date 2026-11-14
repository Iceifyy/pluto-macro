package com.plutomacros.gui;

import com.plutomacros.config.PlutoConfig;

/** Colours (all ARGB, always fully opaque unless noted) and accent presets. */
public final class Theme {
	public static final String[] NAMES = {"Purple", "Blue", "Green", "Red", "Pink", "Orange", "Cyan"};
	private static final int[] ACCENTS = {
			0xFF8B5CF6, 0xFF3B82F6, 0xFF22C55E, 0xFFEF4444, 0xFFEC4899, 0xFFF59E0B, 0xFF06B6D4
	};

	public static final int SIDEBAR = 0xFF111118;
	public static final int MAIN = 0xFF15151D;
	public static final int CARD = 0xFF1B1B26;
	public static final int CARD_HOVER = 0xFF222232;
	public static final int BORDER = 0xFF2A2A3B;
	public static final int CONTROL = 0xFF2C2C3F;
	public static final int CONTROL_HOVER = 0xFF37374D;
	public static final int TEXT = 0xFFEDEDF6;
	public static final int SOFT_TEXT = 0xFFC9C9DA;
	public static final int MUTED = 0xFF8D8DA6;
	public static final int WHITE = 0xFFFFFFFF;

	private Theme() {
	}

	public static int accent() {
		int i = PlutoConfig.get().accent;
		return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, i))];
	}

	/** A dark tint of the accent, used for "selected / listening" backgrounds. */
	public static int accentDim() {
		return mix(CARD, accent(), 0.32f);
	}

	/** Blends two opaque colours. t = 0 gives a, t = 1 gives b. */
	public static int mix(int a, int b, float t) {
		int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
		int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
		int r = Math.round(ar + (br - ar) * t);
		int g = Math.round(ag + (bg - ag) * t);
		int bl = Math.round(ab + (bb - ab) * t);
		return 0xFF000000 | r << 16 | g << 8 | bl;
	}
}
