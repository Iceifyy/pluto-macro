package com.plutomacros.gui;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Minecraft 1.21.9 turned mouse and key input into event objects. Everything that reads one lives in this
 * single class, so if a later version renames an accessor there is exactly one place to fix.
 */
final class Inputs {
	private Inputs() {
	}

	static double x(MouseButtonEvent event) {
		return event.x();
	}

	static double y(MouseButtonEvent event) {
		return event.y();
	}

	static int button(MouseButtonEvent event) {
		return event.button();
	}

	static int key(KeyEvent event) {
		return event.key();
	}
}
