package com.plutomacros.gui;

import com.plutomacros.config.PlutoConfig;

/** Colours (all ARGB, always fully opaque unless noted), colour schemes and accent presets. */
public final class Theme {
	public static final String[] NAMES = {
			"Purple", "Blue", "Green", "Red", "Pink", "Orange", "Cyan", "Teal", "Lime", "Gold", "Silver", "Crimson"
	};
	private static final int[] ACCENTS = {
			0xFF8B5CF6, 0xFF3B82F6, 0xFF22C55E, 0xFFEF4444, 0xFFEC4899, 0xFFF59E0B, 0xFF06B6D4,
			0xFF14B8A6, 0xFF84CC16, 0xFFEAB308, 0xFFCBD5E1, 0xFFDC2626
	};

	public static final String[] SCHEME_NAMES = {"Dark", "Midnight", "AMOLED", "Light"};

	// Order: sidebar, main, card, card hover, border, control, control hover, text, soft text, muted
	private static final int[][] SCHEMES = {
			{0xFF111118, 0xFF15151D, 0xFF1B1B26, 0xFF222232, 0xFF2A2A3B, 0xFF2C2C3F, 0xFF37374D, 0xFFEDEDF6, 0xFFC9C9DA, 0xFF8D8DA6},
			{0xFF0B0F1A, 0xFF0E1322, 0xFF141B2E, 0xFF1B2440, 0xFF243053, 0xFF222C4A, 0xFF2D3A60, 0xFFE8EEFF, 0xFFC3CCE6, 0xFF8591B5},
			{0xFF000000, 0xFF050505, 0xFF0E0E0E, 0xFF161616, 0xFF222222, 0xFF202020, 0xFF2C2C2C, 0xFFF2F2F2, 0xFFCFCFCF, 0xFF8A8A8A},
			{0xFFE9E9F0, 0xFFF4F4F8, 0xFFFFFFFF, 0xFFF0F0F7, 0xFFD4D4E0, 0xFFD8D8E4, 0xFFC9C9D9, 0xFF1B1B26, 0xFF3A3A4D, 0xFF6E6E86}
	};

	// These follow the chosen colour scheme (see applyScheme), so they are not final.
	public static int SIDEBAR = SCHEMES[0][0];
	public static int MAIN = SCHEMES[0][1];
	public static int CARD = SCHEMES[0][2];
	public static int CARD_HOVER = SCHEMES[0][3];
	public static int BORDER = SCHEMES[0][4];
	public static int CONTROL = SCHEMES[0][5];
	public static int CONTROL_HOVER = SCHEMES[0][6];
	public static int TEXT = SCHEMES[0][7];
	public static int SOFT_TEXT = SCHEMES[0][8];
	public static int MUTED = SCHEMES[0][9];

	public static final int WHITE = 0xFFFFFFFF;
	/** The HUD box is always dark, so its text does not follow the scheme. */
	public static final int HUD_TEXT = 0xFFEDEDF6;

	private static int applied = 0;

	private Theme() {
	}

	/** Switches the colours to a scheme. Cheap to call every frame. */
	public static void applyScheme(int index) {
		int i = Math.max(0, Math.min(SCHEMES.length - 1, index));
		if (i == applied) {
			return;
		}
		applied = i;
		int[] c = SCHEMES[i];
		SIDEBAR = c[0];
		MAIN = c[1];
		CARD = c[2];
		CARD_HOVER = c[3];
		BORDER = c[4];
		CONTROL = c[5];
		CONTROL_HOVER = c[6];
		TEXT = c[7];
		SOFT_TEXT = c[8];
		MUTED = c[9];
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

	/** The colour with a new alpha (0 - 255). */
	public static int alpha(int rgb, int a) {
		return Math.max(0, Math.min(255, a)) << 24 | (rgb & 0xFFFFFF);
	}
}
