package com.plutomacros.gui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Drawing helpers. GuiGraphics has no rounded rectangles, so corners are faked with stepped fills. */
public final class Ui {
	private Ui() {
	}

	public static void rrect(GuiGraphics g, int x1, int y1, int x2, int y2, int r, int color) {
		int w = x2 - x1;
		int h = y2 - y1;
		if (w <= 0 || h <= 0) {
			return;
		}
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (r == 0) {
			g.fill(x1, y1, x2, y2, color);
			return;
		}
		g.fill(x1, y1 + r, x2, y2 - r, color);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int dx = (int) Math.round(r - Math.sqrt(Math.max(0.0, (double) r * r - dy * dy)));
			g.fill(x1 + dx, y1 + i, x2 - dx, y1 + i + 1, color);
			g.fill(x1 + dx, y2 - i - 1, x2 - dx, y2 - i, color);
		}
	}

	public static void outline(GuiGraphics g, int x1, int y1, int x2, int y2, int r, int border, int fill) {
		rrect(g, x1, y1, x2, y2, r, border);
		rrect(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Math.max(0, r - 1), fill);
	}

	public static void text(GuiGraphics g, Font f, String s, int x, int y, int color) {
		g.drawString(f, s, x, y, color, false);
	}

	public static void bold(GuiGraphics g, Font f, String s, int x, int y, int color) {
		g.drawString(f, Component.literal(s).withStyle(ChatFormatting.BOLD), x, y, color, false);
	}

	public static void textRight(GuiGraphics g, Font f, String s, int rightX, int y, int color) {
		g.drawString(f, s, rightX - f.width(s), y, color, false);
	}

	public static void textCentered(GuiGraphics g, Font f, String s, int centerX, int y, int color) {
		g.drawString(f, s, centerX - f.width(s) / 2, y, color, false);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	/** Shortens a string with "..." so it fits into maxWidth pixels. */
	public static String fit(Font f, String s, int maxWidth) {
		if (maxWidth <= 0) {
			return "";
		}
		if (f.width(s) <= maxWidth) {
			return s;
		}
		int n = s.length();
		while (n > 0 && f.width(s.substring(0, n) + "...") > maxWidth) {
			n--;
		}
		return s.substring(0, n) + "...";
	}
}
