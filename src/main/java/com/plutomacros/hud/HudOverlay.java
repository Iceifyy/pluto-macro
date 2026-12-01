package com.plutomacros.hud;

import com.plutomacros.PlutoMacrosClient;
import com.plutomacros.config.PlutoConfig;
import com.plutomacros.gui.Theme;
import com.plutomacros.gui.Ui;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** FPS, ping and the enabled-module list, drawn in one corner of the screen. */
public final class HudOverlay {
	private static int frames;
	private static long windowStart = System.nanoTime();
	private static int fps;

	private HudOverlay() {
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(PlutoMacrosClient.MOD_ID, "overlay"),
				HudOverlay::render);
	}

	private static void render(GuiGraphics g, DeltaTracker delta) {
		// Count our own frames so no game accessor is needed.
		frames++;
		long now = System.nanoTime();
		long elapsed = now - windowStart;
		if (elapsed >= 1_000_000_000L) {
			fps = (int) Math.round(frames * 1_000_000_000.0 / elapsed);
			frames = 0;
			windowStart = now;
		}

		PlutoConfig cfg = PlutoConfig.get();
		Theme.applyScheme(cfg.scheme);
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}

		List<String> info = new ArrayList<>();
		if (cfg.showFps) {
			info.add("FPS  " + fps);
		}
		if (cfg.showPing) {
			int ping = ping(mc);
			info.add(ping < 0 ? "Ping  --" : "Ping  " + ping + " ms");
		}
		List<String> modules = new ArrayList<>();
		if (cfg.moduleList) {
			if (cfg.maceEnabled) {
				modules.add("Auto Mace");
			}
			if (cfg.lungeEnabled) {
				modules.add("Lunge Swap");
			}
			if (cfg.flyEnabled) {
				modules.add("Fly");
			}
			if (cfg.hitboxEnabled) {
				modules.add("Hitboxes");
			}
			if (cfg.reachEnabled) {
				modules.add("Reach");
			}
			if (cfg.noJumpDelayEnabled) {
				modules.add("No Jump Delay");
			}
			if (cfg.noHitDelayEnabled) {
				modules.add("No Hit Delay");
			}
		}
		if (info.isEmpty() && modules.isEmpty()) {
			return;
		}

		Font font = mc.font;
		String title = "Bomba Client";
		int textWidth = font.width(title) + 8;
		for (String s : info) {
			textWidth = Math.max(textWidth, font.width(s));
		}
		for (String s : modules) {
			textWidth = Math.max(textWidth, font.width(s) + 8);
		}
		boolean both = !info.isEmpty() && !modules.isEmpty();
		int w = textWidth + 16;
		int h = 6 + 13 + (info.size() + modules.size()) * 10 + (both ? 4 : 0);

		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();
		int x = (cfg.hudCorner == 1 || cfg.hudCorner == 3) ? screenW - w - 4 : 4;
		int y = cfg.hudCorner >= 2 ? screenH - h - 4 : 4;

		int accent = Theme.accent();
		Ui.rrect(g, x - 1, y - 1, x + w + 1, y + h + 1, 5, Theme.alpha(accent, 70));
		Ui.rrect(g, x, y, x + w, y + h, 4, 0xC4101018);
		g.fill(x, y + 3, x + 2, y + h - 3, accent);

		int ty = y + 4;
		Ui.bold(g, font, title, x + 8, ty, accent);
		ty += 12;
		g.fill(x + 8, ty - 1, x + w - 6, ty, Theme.alpha(accent, 90));
		ty += 2;
		for (String s : info) {
			g.drawString(font, s, x + 8, ty, Theme.HUD_TEXT, true);
			ty += 10;
		}
		if (both) {
			ty += 4;
		}
		for (String s : modules) {
			g.fill(x + 8, ty + 3, x + 11, ty + 6, accent);
			g.drawString(font, s, x + 15, ty, accent, true);
			ty += 10;
		}
	}

	/** Round trip time in ms, or -1 when unknown. Singleplayer reports 0. */
	private static int ping(Minecraft mc) {
		ClientPacketListener connection = mc.getConnection();
		if (connection == null || mc.player == null) {
			return -1;
		}
		PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
		return info == null ? -1 : info.getLatency();
	}
}
