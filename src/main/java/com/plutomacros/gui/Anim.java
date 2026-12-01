package com.plutomacros.gui;

/** Tiny animation helper: call {@link #tick()} once per frame, then ease values toward a target. */
final class Anim {
	private static long last = System.nanoTime();
	private static float dt = 0.016F;

	private Anim() {
	}

	static void tick() {
		long now = System.nanoTime();
		dt = Math.max(0.0F, Math.min(0.1F, (now - last) / 1_000_000_000F));
		last = now;
	}

	/** Moves {@code current} toward {@code target}; {@code speed} is "units per second" (1 = a full 0 to 1 swing). */
	static float approach(float current, float target, float speed) {
		float step = speed * dt;
		float diff = target - current;
		if (Math.abs(diff) <= step) {
			return target;
		}
		return current + Math.signum(diff) * step;
	}

	/** Smooth start and finish for a 0 - 1 value. */
	static float ease(float t) {
		float c = Math.max(0.0F, Math.min(1.0F, t));
		return c * c * (3.0F - 2.0F * c);
	}
}
