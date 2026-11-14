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
		}
		if (info.isEmpty() && modules.isEmpty()) {
			return;
		}

		Font font = mc.font;
		int textWidth = 0;
		for (String s : info) {
			textWidth = Math.max(textWidth, font.width(s));
		}
		for (String s : modules) {
			textWidth = Math.max(textWidth, font.width(s));
		}
		boolean both = !info.isEmpty() && !modules.isEmpty();
		int w = textWidth + 14;
		int h = 6 + (info.size() + modules.size()) * 10 + (both ? 4 : 0);

		int screenW = mc.getWindow().getGuiScaledWidth();
		int screenH = mc.getWindow().getGuiScaledHeight();
		int x = (cfg.hudCorner == 1 || cfg.hudCorner == 3) ? screenW - w - 4 : 4;
		int y = cfg.hudCorner >= 2 ? screenH - h - 4 : 4;

		int accent = Theme.accent();
		Ui.rrect(g, x, y, x + w, y + h, 4, 0xB0101018);
		g.fill(x, y + 2, x + 2, y + h - 2, accent);

		int ty = y + 4;
		for (String s : info) {
			g.drawString(font, s, x + 8, ty, Theme.TEXT, true);
			ty += 10;
		}
		if (both) {
			ty += 4;
		}
		for (String s : modules) {
			g.drawString(font, s, x + 8, ty, accent, true);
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
