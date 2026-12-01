package com.plutomacros.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** The settings rows (cards) shown in the main pane: toggle, slider, key bind, cycle, button, preset. */
final class Rows {
	private Rows() {
	}

	/** What a row needs from the screen. */
	interface Host {
		void listen(KeyRow row);

		KeyRow listening();
	}

	abstract static class Row {
		final String title;
		final String desc;
		/** Where the row was drawn last frame, used for hit tests. */
		int lx, ly, lw;
		boolean hovered;
		float hoverAnim;

		Row(String title, String desc) {
			this.title = title;
			this.desc = desc;
		}

		int height() {
			return 34;
		}

		boolean searchable() {
			return true;
		}

		boolean matches(String query) {
			String q = query.toLowerCase(Locale.ROOT);
			return title.toLowerCase(Locale.ROOT).contains(q) || desc.toLowerCase(Locale.ROOT).contains(q);
		}

		abstract void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView);

		boolean click(double mx, double my, int button, Host host) {
			return false;
		}

		boolean drag(double mx, double my) {
			return false;
		}

		void release() {
		}

		final boolean hit(double mx, double my) {
			return Ui.inside(mx, my, lx, ly, lw, height());
		}

		/** Draws the card background plus title and description. controlWidth is the space kept free for the control. */
		final void card(GuiGraphics g, Font f, int x, int y, int w, int mx, int my, boolean mouseInView, int controlWidth) {
			lx = x;
			ly = y;
			lw = w;
			hovered = mouseInView && Ui.inside(mx, my, x, y, w, height());
			hoverAnim = Anim.approach(hoverAnim, hovered ? 1.0F : 0.0F, 7.0F);
			Ui.rrect(g, x, y, x + w, y + height(), 4, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hoverAnim));
			if (hoverAnim > 0.02F) {
				g.fill(x, y + 7, x + 2, y + height() - 7, Theme.alpha(Theme.accent(), Math.round(hoverAnim * 255)));
			}
			int textWidth = w - controlWidth - 24;
			Ui.text(g, f, Ui.fit(f, title, textWidth), x + 10, y + 7, Theme.TEXT);
			if (!desc.isEmpty()) {
				Ui.text(g, f, Ui.fit(f, desc, textWidth), x + 10, y + 19, Theme.MUTED);
			}
		}
	}

	// ---- Section label ------------------------------------------------------------------------

	static final class HeaderRow extends Row {
		HeaderRow(String text) {
			super(text, "");
		}

		@Override
		int height() {
			return 16;
		}

		@Override
		boolean searchable() {
			return false;
		}

		@Override
		void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView) {
			lx = x;
			ly = y;
			lw = w;
			String label = title.toUpperCase(Locale.ROOT);
			Ui.text(g, f, label, x + 4, y + 6, Theme.MUTED);
			int lineX = x + 10 + f.width(label);
			g.fill(lineX, y + 10, x + w, y + 11, Theme.BORDER);
		}
	}

	// ---- On / off switch --------------------------------------------------------------------------

	static final class ToggleRow extends Row {
		private final BooleanSupplier get;
		private final Consumer<Boolean> set;
		private float knob = -1.0F;

		ToggleRow(String title, String desc, BooleanSupplier get, Consumer<Boolean> set) {
			super(title, desc);
			this.get = get;
			this.set = set;
		}

		@Override
		void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView) {
			card(g, f, x, y, w, mx, my, mouseInView, 30);
			boolean on = get.getAsBoolean();
			int sx = x + w - 12 - 26;
			int sy = y + 10;
			float target = on ? 1.0F : 0.0F;
			knob = knob < 0.0F ? target : Anim.approach(knob, target, 8.0F);
			Ui.rrect(g, sx, sy, sx + 26, sy + 14, 7, Theme.mix(Theme.CONTROL, Theme.accent(), Anim.ease(knob)));
			int kx = sx + 2 + Math.round(12.0F * Anim.ease(knob));
			Ui.rrect(g, kx, sy + 2, kx + 10, sy + 12, 5, Theme.WHITE);
		}

		@Override
		boolean click(double mx, double my, int button, Host host) {
			if (button == 0 && hit(mx, my)) {
				set.accept(!get.getAsBoolean());
				return true;
			}
			return false;
		}
	}

	// ---- Slider -------------------------------------------------------------------------------

	static final class SliderRow extends Row {
		private static final int TRACK = 96;

		private final double min;
		private final double max;
		private final double step;
		private final DoubleSupplier get;
		private final DoubleConsumer set;
		private final DoubleFunction<String> format;
		private boolean dragging;
		private int trackX;

		SliderRow(String title, String desc, double min, double max, double step,
		          DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> format) {
			super(title, desc);
			this.min = min;
			this.max = max;
			this.step = step;
			this.get = get;
			this.set = set;
			this.format = format;
		}

		@Override
		void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView) {
			card(g, f, x, y, w, mx, my, mouseInView, TRACK + 70);
			double v = get.getAsDouble();
			double frac = max > min ? (v - min) / (max - min) : 0;
			frac = Math.max(0, Math.min(1, frac));
			trackX = x + w - 12 - TRACK;
			int ty = y + 15;
			Ui.textRight(g, f, format.apply(v), trackX - 10, y + 12, Theme.TEXT);
			Ui.rrect(g, trackX, ty, trackX + TRACK, ty + 4, 2, Theme.CONTROL);
			int filled = (int) Math.round(frac * TRACK);
			if (filled > 0) {
				Ui.rrect(g, trackX, ty, trackX + Math.max(filled, 4), ty + 4, 2, Theme.accent());
			}
			int kx = trackX + filled - 4;
			Ui.rrect(g, kx, ty - 2, kx + 8, ty + 6, 4, Theme.WHITE);
		}

		@Override
		boolean click(double mx, double my, int button, Host host) {
			if (button == 0 && Ui.inside(mx, my, trackX - 6, ly + 6, TRACK + 12, 22)) {
				dragging = true;
				apply(mx);
				return true;
			}
			return false;
		}

		@Override
		boolean drag(double mx, double my) {
			if (dragging) {
				apply(mx);
				return true;
			}
			return false;
		}

		@Override
		void release() {
			dragging = false;
		}

		private void apply(double mx) {
			double frac = Math.max(0, Math.min(1, (mx - trackX) / TRACK));
			double raw = min + frac * (max - min);
			double snapped = min + Math.round((raw - min) / step) * step;
			set.accept(Math.max(min, Math.min(max, snapped)));
		}
	}

	// ---- Key bind -----------------------------------------------------------------------------

	static final class KeyRow extends Row {
		private final KeyMapping mapping;

		KeyRow(String title, String desc, KeyMapping mapping) {
			super(title, desc);
			this.mapping = mapping;
		}

		@Override
		void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView) {
			card(g, f, x, y, w, mx, my, mouseInView, 100);
			boolean listening = host.listening() == this;
			int bx = x + w - 12 - 92;
			int by = y + 8;
			boolean over = mouseInView && Ui.inside(mx, my, bx, by, 92, 18);
			if (listening) {
				Ui.outline(g, bx, by, bx + 92, by + 18, 4, Theme.accent(), Theme.accentDim());
			} else {
				Ui.rrect(g, bx, by, bx + 92, by + 18, 4, over ? Theme.CONTROL_HOVER : Theme.CONTROL);
			}
			String label = listening ? "Press a key..." : mapping.getTranslatedKeyMessage().getString();
			Ui.textCentered(g, f, Ui.fit(f, label, 86), bx + 46, by + 5, listening ? Theme.WHITE : Theme.SOFT_TEXT);
		}

		@Override
		boolean click(double mx, double my, int button, Host host) {
			if (!Ui.inside(mx, my, lx + lw - 12 - 92, ly + 8, 92, 18)) {
				return false;
			}
			if (button == 1) {
				bind(InputConstants.UNKNOWN);
			} else if (button == 0) {
				host.listen(this);
			}
			return true;
		}

		void bindKey(int keyCode) {
			bind(InputConstants.Type.KEYSYM.getOrCreate(keyCode));
		}

		private void bind(InputConstants.Key key) {
			mapping.setKey(key);
			KeyMapping.resetMapping();
			Minecraft.getInstance().options.save();
		}
	}

	// ---- Cycle button ---------------------------------------------------------------------------

	static final class CycleRow extends Row {
		private final String[] options;
		private final IntSupplier get;
		private final IntConsumer set;

		CycleRow(String title, String desc, String[] options, IntSupplier get, IntConsumer set) {
			super(title, desc);
			this.options = options;
			this.get = get;
			this.set = set;
		}

		@Override
		void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView) {
			card(g, f, x, y, w, mx, my, mouseInView, 100);
			int bx = x + w - 12 - 92;
			int by = y + 8;
			boolean over = mouseInView && Ui.inside(mx, my, bx, by, 92, 18);
			Ui.rrect(g, bx, by, bx + 92, by + 18, 4, over ? Theme.CONTROL_HOVER : Theme.CONTROL);
			int i = Math.max(0, Math.min(options.length - 1, get.getAsInt()));
			Ui.textCentered(g, f, Ui.fit(f, options[i], 86), bx + 46, by + 5, Theme.SOFT_TEXT);
		}

		@Override
		boolean click(double mx, double my, int button, Host host) {
			if (!hit(mx, my) || (button != 0 && button != 1)) {
				return false;
			}
			int i = get.getAsInt() + (button == 0 ? 1 : -1);
			set.accept(Math.floorMod(i, options.length));
			return true;
		}
	}

	// ---- Action button --------------------------------------------------------------------------

	static final class ButtonRow extends Row {
		private final String label;
		private final Runnable action;
		private final boolean primary;

		ButtonRow(String title, String desc, String label, Runnable action, boolean primary) {
			super(title, desc);
			this.label = label;
			this.action = action;
			this.primary = primary;
		}

		@Override
		void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView) {
			card(g, f, x, y, w, mx, my, mouseInView, 100);
			int bx = x + w - 12 - 92;
			int by = y + 8;
			boolean over = mouseInView && Ui.inside(mx, my, bx, by, 92, 18);
			int bg = primary ? (over ? Theme.mix(Theme.accent(), Theme.WHITE, 0.15f) : Theme.accent())
					: (over ? Theme.CONTROL_HOVER : Theme.CONTROL);
			Ui.rrect(g, bx, by, bx + 92, by + 18, 4, bg);
			Ui.textCentered(g, f, label, bx + 46, by + 5, Theme.WHITE);
		}

		@Override
		boolean click(double mx, double my, int button, Host host) {
			if (button == 0 && Ui.inside(mx, my, lx + lw - 12 - 92, ly + 8, 92, 18)) {
				action.run();
				return true;
			}
			return false;
		}
	}

	// ---- Preset row (Configs page) --------------------------------------------------------------

	static final class PresetRow extends Row {
		private final String[] tags;
		private final Runnable apply;
		private final Runnable share;
		private final Runnable delete;

		PresetRow(String name, String description, String[] tags, Runnable apply, Runnable share, Runnable delete) {
			super(name, description);
			this.tags = tags;
			this.apply = apply;
			this.share = share;
			this.delete = delete;
		}

		@Override
		int height() {
			return 40;
		}

		private int buttonsWidth() {
			return 52 + 4 + 46 + (delete != null ? 4 + 18 : 0);
		}

		@Override
		void render(GuiGraphics g, Font f, Host host, int x, int y, int w, int mx, int my, boolean mouseInView) {
			lx = x;
			ly = y;
			lw = w;
			hovered = mouseInView && Ui.inside(mx, my, x, y, w, height());
			Ui.rrect(g, x, y, x + w, y + height(), 4, hovered ? Theme.CARD_HOVER : Theme.CARD);

			int right = x + w - 10;
			int by = y + 12;
			int bx = right - buttonsWidth();
			int cx = bx;

			boolean overApply = mouseInView && Ui.inside(mx, my, cx, by, 52, 16);
			Ui.rrect(g, cx, by, cx + 52, by + 16, 4, overApply ? Theme.mix(Theme.accent(), Theme.WHITE, 0.15f) : Theme.accent());
			Ui.textCentered(g, f, "Apply", cx + 26, by + 4, Theme.WHITE);
			cx += 56;

			boolean overShare = mouseInView && Ui.inside(mx, my, cx, by, 46, 16);
			Ui.rrect(g, cx, by, cx + 46, by + 16, 4, overShare ? Theme.CONTROL_HOVER : Theme.CONTROL);
			Ui.textCentered(g, f, "Share", cx + 23, by + 4, Theme.SOFT_TEXT);
			cx += 50;

			if (delete != null) {
				boolean overDelete = mouseInView && Ui.inside(mx, my, cx, by, 18, 16);
				Ui.rrect(g, cx, by, cx + 18, by + 16, 4, overDelete ? 0xFF7A2B35 : Theme.CONTROL);
				Ui.textCentered(g, f, "x", cx + 9, by + 4, overDelete ? Theme.WHITE : Theme.SOFT_TEXT);
			}

			int textRight = bx - 10;
			Ui.text(g, f, Ui.fit(f, title, textRight - (x + 10)), x + 10, y + 7, Theme.TEXT);
			int tx = x + 10 + f.width(title) + 6;
			for (String tag : tags) {
				int tw = f.width(tag) + 8;
				if (tx + tw > textRight) {
					break;
				}
				Ui.rrect(g, tx, y + 5, tx + tw, y + 17, 3, Theme.accentDim());
				Ui.text(g, f, tag, tx + 4, y + 7, Theme.SOFT_TEXT);
				tx += tw + 4;
			}
			Ui.text(g, f, Ui.fit(f, desc, textRight - (x + 10)), x + 10, y + 24, Theme.MUTED);
		}

		@Override
		boolean click(double mx, double my, int button, Host host) {
			if (button != 0 || !hit(mx, my)) {
				return false;
			}
			int bx = lx + lw - 10 - buttonsWidth();
			int by = ly + 12;
			if (Ui.inside(mx, my, bx, by, 52, 16)) {
				apply.run();
				return true;
			}
			if (Ui.inside(mx, my, bx + 56, by, 46, 16)) {
				share.run();
				return true;
			}
			if (delete != null && Ui.inside(mx, my, bx + 106, by, 18, 16)) {
				delete.run();
				return true;
			}
			return false;
		}
	}
}
