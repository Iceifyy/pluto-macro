package com.plutomacros.duck;

import com.plutomacros.config.PlutoConfig;

/** How much larger a dropped item should be drawn. 1.0 means "leave it alone". */
public final class MaceScale {
	private MaceScale() {
	}

	public static float of(Object renderState) {
		PlutoConfig cfg = PlutoConfig.get();
		if (!cfg.bigMace) {
			return 1.0f;
		}
		if (renderState instanceof MaceFlag flag && flag.plutomacros$isMace()) {
			return (float) cfg.maceScale;
		}
		return 1.0f;
	}
}
