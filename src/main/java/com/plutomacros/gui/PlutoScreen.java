package com.plutomacros.gui;

import com.plutomacros.PlutoMacrosClient;
import com.plutomacros.config.PlutoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Bomba Client menu: a dark sidebar with the pages on the left and the settings cards on the right.
 */
public final class PlutoScreen extends Screen implements Rows.Host {

	private enum Page {
		AUTO_MACE("Auto Mace", "Smash and stun slam", "Swap to the mace and smash when you attack from a fall."),
		STUN("Stun Slams", "Axe + mace combo", "Axe hit drops the shield, the mace smash follows."),
		LUNGE("Lunge Swap", "Spear lunge macro", "Press your key: equip a spear, jab, swap back."),
		FLY("Fly", "Flight module", "Float through the air with adjustable speed."),
		HITBOXES("Hitboxes", "Bigger hitboxes", "Make other players easier to hit."),
		DELAYS("Delays", "Delay removers", "Jump again at once and swing without the pause."),
		REACH("Reach", "Longer reach", "Hit and break things from further away."),
		VISUALS("Visuals", "HUD and mace size", "Overlay, module list and dropped mace size."),
		MISC("Misc", "Feedback and extras", "Messages and housekeeping."),
		CONFIGS("Configs", "Presets and sharing", "Apply, save and share setups."),
		SETTINGS("Settings", "Keybinds and theme", "Menu key, accent colour and more.");

		final String label;
		final String sub;
		final String blurb;

		Page(String label, String sub, String blurb) {
			this.label = label;
			this.sub = sub;
			this.blurb = blurb;
		}
	}

	/** Stun Slams is a sub-page of Auto Mace, so it has no entry of its own in the sidebar. */
	private static final Page[] SIDEBAR = {
			Page.AUTO_MACE, Page.LUNGE, Page.FLY, Page.HITBOXES, Page.DELAYS, Page.REACH, Page.VISUALS, Page.MISC, Page.CONFIGS, Page.SETTINGS
	};
	private static final String[] CONFIG_TABS = {"All", "Mine", "Built-in"};

	/** A button in the top right of the main pane. */
	private static final class HBtn {
		final String label;
		final boolean primary;
		final Runnable action;
		int x, y, w, h;

		HBtn(String label, boolean primary, Runnable action) {
			this.label = label;
			this.primary = primary;
			this.action = action;
		}
	}

	private final Map<Page, List<Rows.Row>> pages = new EnumMap<>(Page.class);
	private final List<HBtn> headerButtons = new ArrayList<>();
	private final List<Rows.Row> visibleRows = new ArrayList<>();

	private Page page = Page.AUTO_MACE;
	private EditBox search;
	private String searchText = "";
	private double scroll;
	private int configTab;
	private List<Rows.Row> configCache;
	private int configCacheTab = -1;
	private Rows.Row active;
	private Rows.KeyRow listening;
	private float openAnim;
	private String toastText = "";
	private long toastUntil;

	// layout, recomputed in init()/layout()
	private int px, py, pw, ph, sw, mainX;
	private int itemsTop, itemH, footerTop;

	public PlutoScreen() {
		super(Component.literal("Bomba Client"));
		buildPages();
	}

	private static PlutoConfig cfg() {
		return PlutoConfig.get();
	}

	// ---- Rows.Host ---------------------------------------------------------------------------

	@Override
	public void listen(Rows.KeyRow row) {
		listening = row;
	}

	@Override
	public Rows.KeyRow listening() {
		return listening;
	}

	// ---- Pages -------------------------------------------------------------------------------

	private static List<Rows.Row> rows(Rows.Row... rows) {
		return new ArrayList<>(Arrays.asList(rows));
	}

	private static String fmt0(double v) {
		return String.format(Locale.ROOT, "%.0f", v);
	}

	private static String fmt1(double v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}

	private static String ticks(double v) {
		return fmt0(v) + (Math.round(v) == 1 ? " tick" : " ticks");
	}

	private void buildPages() {
		String[] slots = {"Auto", "Slot 1", "Slot 2", "Slot 3", "Slot 4", "Slot 5", "Slot 6", "Slot 7", "Slot 8", "Slot 9"};

		pages.put(Page.AUTO_MACE, rows(
				new Rows.HeaderRow("Module"),
				new Rows.ToggleRow("Enabled", "Turns Auto Mace and stun slams on or off.",
						() -> cfg().maceEnabled, v -> cfg().maceEnabled = v),
				new Rows.KeyRow("Toggle key", "Press it in-game to switch Auto Mace. Right click to unbind.",
						PlutoMacrosClient.maceKey),
				new Rows.HeaderRow("Smash"),
				new Rows.SliderRow("Minimum fall", "Only activates after falling this far.",
						1.5, 30.0, 0.5, () -> cfg().minFall, v -> cfg().minFall = v, v -> fmt1(v) + " blocks"),
				new Rows.CycleRow("Targets", "Which entities the smash swap works on.",
						new String[]{"Players", "All living"}, () -> cfg().targets, v -> cfg().targets = v),
				new Rows.ToggleRow("Swap back", "Return to the slot you were holding afterwards.",
						() -> cfg().swapBack, v -> cfg().swapBack = v),
				new Rows.ToggleRow("Auto attack", "Smash a target under your crosshair by itself, no click needed.",
						() -> cfg().maceAutoAttack, v -> cfg().maceAutoAttack = v),
				new Rows.HeaderRow("Combos"),
				new Rows.ButtonRow("Stun Slams", "Shield-breaking axe + mace combo and attribute swap.",
						"Open >", () -> openPage(Page.STUN), true)
		));

		pages.put(Page.STUN, rows(
				new Rows.HeaderRow("Stun slam"),
				new Rows.ToggleRow("Stun slam", "Axe hit to drop the shield, then the mace smash.",
						() -> cfg().stunEnabled, v -> cfg().stunEnabled = v),
				new Rows.SliderRow("Speed", "Ticks between the axe hit and the mace hit.",
						1, 5, 1, () -> cfg().stunSpeed, v -> cfg().stunSpeed = (int) Math.round(v), PlutoScreen::ticks),
				new Rows.SliderRow("Accuracy", "Chance a qualifying click runs the combo instead of a normal click.",
						1, 100, 1, () -> cfg().stunAccuracy, v -> cfg().stunAccuracy = (int) Math.round(v), v -> fmt0(v) + "%"),
				new Rows.ToggleRow("Only blocking players", "Skip the combo when the target is not holding up a shield.",
						() -> cfg().stunOnlyBlocking, v -> cfg().stunOnlyBlocking = v),
				new Rows.HeaderRow("Attribute swap"),
				new Rows.ToggleRow("Attribute swap", "Let a sword or spear in your hand start the combo.",
						() -> cfg().attrSwap, v -> cfg().attrSwap = v),
				new Rows.ToggleRow("Sword trigger", "Holding a sword counts as a trigger weapon.",
						() -> cfg().attrSword, v -> cfg().attrSword = v),
				new Rows.ToggleRow("Spear trigger", "Holding a spear counts as a trigger weapon.",
						() -> cfg().attrSpear, v -> cfg().attrSpear = v)
		));

		pages.put(Page.LUNGE, rows(
				new Rows.HeaderRow("Module"),
				new Rows.ToggleRow("Enabled", "Allows the lunge swap key to do anything.",
						() -> cfg().lungeEnabled, v -> cfg().lungeEnabled = v),
				new Rows.KeyRow("Lunge swap key", "Equip a spear, jab, swap back. Right click to unbind.",
						PlutoMacrosClient.lungeKey),
				new Rows.HeaderRow("Timing"),
				new Rows.SliderRow("Swap speed", "Ticks between equipping the spear and jabbing (0 = instant).",
						0, 5, 1, () -> cfg().lungeSpeed, v -> cfg().lungeSpeed = (int) Math.round(v),
						v -> Math.round(v) == 0 ? "Instant" : ticks(v)),
				new Rows.CycleRow("Spear slot", "Which hotbar slot holds your spear.",
						slots, () -> cfg().lungeSlot, v -> cfg().lungeSlot = v),
				new Rows.ToggleRow("Swap back", "Return to the previous slot after the jab.",
						() -> cfg().lungeSwapBack, v -> cfg().lungeSwapBack = v)
		));

		pages.put(Page.FLY, rows(
				new Rows.HeaderRow("Module"),
				new Rows.ToggleRow("Enabled", "Jump to start floating. Space goes up, Shift goes down.",
						() -> cfg().flyEnabled, v -> cfg().flyEnabled = v),
				new Rows.KeyRow("Toggle key", "Press it in-game to switch Fly. Right click to unbind.",
						PlutoMacrosClient.flyKey),
				new Rows.HeaderRow("Movement"),
				new Rows.SliderRow("Speed", "How fast you fly compared to normal flying.",
						1.0, 10.0, 0.5, () -> cfg().flySpeed, v -> cfg().flySpeed = v, v -> fmt1(v) + "x")
		));

		pages.put(Page.HITBOXES, rows(
				new Rows.HeaderRow("Module"),
				new Rows.ToggleRow("Enabled", "Widens how far off the target your crosshair can be and still hit.",
						() -> cfg().hitboxEnabled, v -> cfg().hitboxEnabled = v),
				new Rows.KeyRow("Toggle key", "Press it in-game to switch Hitboxes. Right click to unbind.",
						PlutoMacrosClient.hitboxKey),
				new Rows.HeaderRow("Size"),
				new Rows.SliderRow("Hitbox size", "1x is normal, 5x is five times as wide.",
						1.0, 5.0, 0.1, () -> cfg().hitboxScale, v -> cfg().hitboxScale = v, v -> fmt1(v) + "x"),
				new Rows.CycleRow("Targets", "Which entities get the bigger hitbox.",
						new String[]{"Players", "All living"}, () -> cfg().hitboxTargets, v -> cfg().hitboxTargets = v)
		));

		pages.put(Page.DELAYS, rows(
				new Rows.HeaderRow("Modules"),
				new Rows.ToggleRow("No Jump Delay", "Jump again the moment you land. Hold jump to bunny-hop.",
						() -> cfg().noJumpDelayEnabled, v -> cfg().noJumpDelayEnabled = v),
				new Rows.ToggleRow("No Hit Delay", "Swing again at once when holding the attack button.",
						() -> cfg().noHitDelayEnabled, v -> cfg().noHitDelayEnabled = v)
		));

		pages.put(Page.REACH, rows(
				new Rows.HeaderRow("Module"),
				new Rows.ToggleRow("Enabled", "Adds to how far your hits and block breaking reach.",
						() -> cfg().reachEnabled, v -> cfg().reachEnabled = v),
				new Rows.HeaderRow("Distance"),
				new Rows.SliderRow("Entity reach", "How far you can hit players and mobs. 3 is normal.",
						3.0, 6.0, 0.1, () -> cfg().reachEntity, v -> cfg().reachEntity = v, v -> fmt1(v) + " blocks"),
				new Rows.SliderRow("Block reach", "How far you can break and place blocks. 4.5 is normal.",
						4.5, 8.0, 0.1, () -> cfg().reachBlock, v -> cfg().reachBlock = v, v -> fmt1(v) + " blocks")
		));

		pages.put(Page.VISUALS, rows(
				new Rows.HeaderRow("HUD"),
				new Rows.ToggleRow("Show FPS", "Frames per second counter.",
						() -> cfg().showFps, v -> cfg().showFps = v),
				new Rows.ToggleRow("Show ping", "Your latency to the server.",
						() -> cfg().showPing, v -> cfg().showPing = v),
				new Rows.ToggleRow("Module list", "List the modules that are switched on.",
						() -> cfg().moduleList, v -> cfg().moduleList = v),
				new Rows.CycleRow("HUD corner", "Where the overlay sits on screen.",
						new String[]{"Top left", "Top right", "Bottom left", "Bottom right"},
						() -> cfg().hudCorner, v -> cfg().hudCorner = v),
				new Rows.HeaderRow("World"),
				new Rows.ToggleRow("Bigger dropped maces", "Maces lying on the ground are drawn larger so you spot them.",
						() -> cfg().bigMace, v -> cfg().bigMace = v),
				new Rows.SliderRow("Mace size", "How much bigger a dropped mace is drawn.",
						1.0, 3.0, 0.1, () -> cfg().maceScale, v -> cfg().maceScale = v, v -> fmt1(v) + "x")
		));

		pages.put(Page.MISC, rows(
				new Rows.HeaderRow("Feedback"),
				new Rows.ToggleRow("Action bar messages", "Shows when a module is toggled or a spear is missing.",
						() -> cfg().chatFeedback, v -> cfg().chatFeedback = v),
				new Rows.HeaderRow("Data"),
				new Rows.ButtonRow("Reload config", "Read plutomacros.json from disk again.", "Reload", () -> {
					PlutoConfig.load();
					toast("Config reloaded");
				}, false),
				new Rows.ButtonRow("Reset settings", "Back to defaults. Saved configs and key binds are kept.", "Reset", () -> {
					cfg().resetKeepingPresets();
					PlutoConfig.save();
					toast("Settings reset to defaults");
				}, false)
		));

		pages.put(Page.SETTINGS, rows(
				new Rows.HeaderRow("Keys"),
				new Rows.KeyRow("Menu key", "Opens this menu (also under Options > Controls).", PlutoMacrosClient.menuKey),
				new Rows.HeaderRow("Look"),
				new Rows.CycleRow("Theme", "Dark, Midnight, AMOLED black or Light.",
						Theme.SCHEME_NAMES, () -> cfg().scheme, v -> cfg().scheme = v),
				new Rows.CycleRow("Accent colour", "Colour of switches, sliders and buttons.",
						Theme.NAMES, () -> cfg().accent, v -> cfg().accent = v),
				new Rows.ToggleRow("Dim background", "Darken the game behind the menu.",
						() -> cfg().dimBackground, v -> cfg().dimBackground = v)
		));
	}

	private List<Rows.Row> configRows() {
		if (configCache != null && configCacheTab == configTab) {
			return configCache;
		}
		List<Rows.Row> out = new ArrayList<>();
		PlutoConfig cfg = cfg();
		if (configTab == 0 || configTab == 1) {
			for (int i = 0; i < cfg.presets.size(); i++) {
				final int index = i;
				final PlutoConfig.Preset preset = cfg.presets.get(i);
				out.add(new Rows.PresetRow(preset.name, "Saved from your own settings.", new String[]{"Mine"},
						() -> applyJson(preset.data, preset.name),
						() -> share(preset.data, preset.name),
						() -> deletePreset(index)));
			}
		}
		if (configTab == 0 || configTab == 2) {
			for (PlutoConfig.Builtin b : PlutoConfig.BUILTINS) {
				out.add(new Rows.PresetRow(b.name(), b.description(), b.tags(),
						() -> {
							cfg().applyBuiltin(b);
							PlutoConfig.save();
							toast("Applied " + b.name());
						},
						() -> share(PlutoConfig.builtinJson(b), b.name()),
						null));
			}
		}
		if (out.isEmpty()) {
			out.add(new Rows.HeaderRow("Nothing here yet - press + New to save your current settings"));
		}
		configCache = out;
		configCacheTab = configTab;
		return out;
	}

	private void invalidateConfigs() {
		configCache = null;
	}

	private void applyJson(String json, String name) {
		if (cfg().applyJson(json)) {
			PlutoConfig.save();
			toast("Applied " + name);
		} else {
			toast("That config could not be read");
		}
	}

	private void share(String json, String name) {
		Minecraft.getInstance().keyboardHandler.setClipboard(json);
		toast("Copied \"" + name + "\" to the clipboard");
	}

	private void deletePreset(int index) {
		PlutoConfig cfg = cfg();
		if (index >= 0 && index < cfg.presets.size()) {
			String name = cfg.presets.remove(index).name;
			PlutoConfig.save();
			invalidateConfigs();
			toast("Deleted " + name);
		}
	}

	private void saveNewPreset() {
		PlutoConfig cfg = cfg();
		String name = "Config " + (cfg.presets.size() + 1);
		cfg.presets.add(new PlutoConfig.Preset(name, cfg.snapshotJson()));
		PlutoConfig.save();
		invalidateConfigs();
		configTab = 1;
		scroll = 0;
		toast("Saved your settings as " + name);
	}

	private void importPreset() {
		String text = Minecraft.getInstance().keyboardHandler.getClipboard();
		PlutoConfig probe = new PlutoConfig();
		if (text == null || !probe.applyJson(text)) {
			toast("The clipboard does not hold a Bomba Client config");
			return;
		}
		PlutoConfig cfg = cfg();
		String name = "Imported " + (cfg.presets.size() + 1);
		cfg.presets.add(new PlutoConfig.Preset(name, probe.snapshotJson()));
		PlutoConfig.save();
		invalidateConfigs();
		configTab = 1;
		scroll = 0;
		toast("Imported as " + name + ", press Apply to use it");
	}

	private void toast(String text) {
		toastText = text;
		toastUntil = System.currentTimeMillis() + 2800;
	}

	private void openPage(Page target) {
		page = target;
		scroll = 0;
		active = null;
		listening = null;
		if (!searchText.isEmpty()) {
			searchText = "";
			if (search != null) {
				search.setValue("");
			}
		}
	}

	private List<Rows.Row> currentRows() {
		if (!searchText.isBlank()) {
			String q = searchText.trim();
			List<Rows.Row> out = new ArrayList<>();
			for (Page p : Page.values()) {
				List<Rows.Row> list = pages.get(p);
				if (list == null) {
					continue;
				}
				for (Rows.Row r : list) {
					if (r.searchable() && r.matches(q)) {
						out.add(r);
					}
				}
			}
			return out;
		}
		if (page == Page.CONFIGS) {
			return configRows();
		}
		return pages.get(page);
	}

	// ---- Screen lifecycle ----------------------------------------------------------------------

	@Override
	protected void init() {
		pw = Math.min(this.width - 16, 580);
		ph = Math.min(this.height - 16, 340);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		sw = Math.max(112, Math.min(150, pw / 3));
		mainX = px + sw;
		layout();

		search = new EditBox(this.font, px + 22, py + 51, sw - 40, 12, Component.literal("Search features"));
		search.setBordered(false);
		search.setHint(Component.literal("Search features..."));
		search.setTextColor(Theme.TEXT);
		search.setMaxLength(32);
		search.setValue(searchText);
		search.setResponder(text -> {
			searchText = text;
			scroll = 0;
		});
		this.addRenderableWidget(search);
	}

	private void layout() {
		footerTop = py + ph - 54;
		itemsTop = py + 72;
		itemH = Math.max(18, Math.min(26, (footerTop - itemsTop) / SIDEBAR.length));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void removed() {
		PlutoConfig.save();
		super.removed();
	}

	/** The dim layer is drawn in render(), so the vanilla background (and its blur) is skipped. */
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
	}

	// ---- Rendering -----------------------------------------------------------------------------

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		PlutoConfig cfg = cfg();
		Font f = this.font;
		Anim.tick();
		Theme.applyScheme(cfg.scheme);
		if (search != null) {
			search.setTextColor(Theme.TEXT);
		}
		openAnim = Anim.approach(openAnim, 1.0F, 6.0F);
		layout();
		if (cfg.dimBackground) {
			g.fill(0, 0, this.width, this.height, Math.round(0xA8 * Anim.ease(openAnim)) << 24);
		}

		// soft shadow, then a border with a hint of the accent colour
		for (int i = 4; i >= 1; i--) {
			Ui.rrect(g, px - 1 - i * 2, py - 1 - i * 2, px + pw + 1 + i * 2, py + ph + 1 + i * 2, 7 + i * 2, Theme.alpha(0x000000, 14));
		}
		Ui.rrect(g, px - 1, py - 1, px + pw + 1, py + ph + 1, 7, Theme.mix(Theme.BORDER, Theme.accent(), 0.3F));
		Ui.rrect(g, px, py, px + pw, py + ph, 6, Theme.SIDEBAR);
		Ui.rrect(g, mainX, py, px + pw, py + ph, 6, Theme.MAIN);
		g.fill(mainX, py, mainX + 8, py + ph, Theme.MAIN);
		g.fill(mainX, py + 6, mainX + 1, py + ph - 6, Theme.BORDER);

		renderSidebar(g, f, mouseX, mouseY, cfg);
		renderMain(g, f, mouseX, mouseY, cfg);
		renderToast(g, f);

		super.render(g, mouseX, mouseY, delta);
	}

	private void renderSidebar(GuiGraphics g, Font f, int mouseX, int mouseY, PlutoConfig cfg) {
		int accent = Theme.accent();

		Ui.rrect(g, px + 14, py + 13, px + 36, py + 35, 6, accent);
		Ui.bold(g, f, "B", px + 22, py + 20, Theme.WHITE);
		Ui.bold(g, f, "Bomba Client", px + 44, py + 14, Theme.TEXT);
		Ui.text(g, f, "Fabric  1.21.11", px + 44, py + 25, Theme.MUTED);

		Ui.rrect(g, px + 12, py + 47, px + sw - 12, py + 63, 5, Theme.CARD);

		boolean searching = !searchText.isBlank();
		for (int i = 0; i < SIDEBAR.length; i++) {
			Page p = SIDEBAR[i];
			int iy = itemsTop + i * itemH;
			boolean selected = !searching && (page == p || (p == Page.AUTO_MACE && page == Page.STUN));
			boolean hover = Ui.inside(mouseX, mouseY, px + 8, iy, sw - 16, itemH - 2);
			if (selected || hover) {
				Ui.rrect(g, px + 8, iy, px + sw - 8, iy + itemH - 2, 5, selected ? Theme.CARD_HOVER : Theme.CARD);
			}
			if (selected) {
				Ui.rrect(g, px + 8, iy + 4, px + 11, iy + itemH - 6, 1, accent);
			}
			if (itemH >= 24) {
				Ui.text(g, f, p.label, px + 18, iy + 4, selected ? Theme.TEXT : Theme.SOFT_TEXT);
				Ui.text(g, f, Ui.fit(f, p.sub, sw - 32), px + 18, iy + 14, Theme.MUTED);
			} else {
				Ui.text(g, f, p.label, px + 18, iy + (itemH - 2 - 8) / 2, selected ? Theme.TEXT : Theme.SOFT_TEXT);
			}
		}

		int cardTop = footerTop + 4;
		Ui.rrect(g, px + 10, cardTop, px + sw - 10, py + ph - 10, 5, Theme.CARD);
		Ui.bold(g, f, "Bomba Client", px + 18, cardTop + 5, accent);
		Ui.text(g, f, "Auto Mace " + (cfg.maceEnabled ? "ON" : "OFF"), px + 18, cardTop + 17,
				cfg.maceEnabled ? 0xFF4ADE80 : Theme.MUTED);
		Ui.text(g, f, "Lunge Swap " + (cfg.lungeEnabled ? "ON" : "OFF"), px + 18, cardTop + 27,
				cfg.lungeEnabled ? 0xFF4ADE80 : Theme.MUTED);
	}

	private void renderMain(GuiGraphics g, Font f, int mouseX, int mouseY, PlutoConfig cfg) {
		int accent = Theme.accent();
		int hx = mainX + 16;
		boolean searching = !searchText.isBlank();

		String title = searching ? "Search" : page.label;
		String sub = searching ? "Results for \"" + searchText.trim() + "\"" : page.blurb;

		layoutHeaderButtons(f, searching);
		int buttonsLeft = px + pw - 16;
		for (HBtn b : headerButtons) {
			buttonsLeft = Math.min(buttonsLeft, b.x);
		}
		Ui.bold(g, f, title, hx, py + 14, Theme.TEXT);
		Ui.text(g, f, Ui.fit(f, sub, buttonsLeft - 12 - hx), hx, py + 27, Theme.MUTED);
		for (HBtn b : headerButtons) {
			boolean over = Ui.inside(mouseX, mouseY, b.x, b.y, b.w, b.h);
			int bg = b.primary ? (over ? Theme.mix(accent, Theme.WHITE, 0.15f) : accent)
					: (over ? Theme.CONTROL_HOVER : Theme.CONTROL);
			Ui.rrect(g, b.x, b.y, b.x + b.w, b.y + b.h, 4, bg);
			Ui.textCentered(g, f, b.label, b.x + b.w / 2, b.y + 5, Theme.WHITE);
		}

		boolean tabs = !searching && page == Page.CONFIGS;
		if (tabs) {
			int tx = hx;
			for (int i = 0; i < CONFIG_TABS.length; i++) {
				int tw = f.width(CONFIG_TABS[i]) + 16;
				boolean selected = i == configTab;
				boolean over = Ui.inside(mouseX, mouseY, tx, py + 42, tw, 14);
				Ui.rrect(g, tx, py + 42, tx + tw, py + 56, 4, selected ? accent : (over ? Theme.CONTROL_HOVER : Theme.CONTROL));
				Ui.textCentered(g, f, CONFIG_TABS[i], tx + tw / 2, py + 45, selected ? Theme.WHITE : Theme.SOFT_TEXT);
				tx += tw + 4;
			}
		}

		int vx1 = mainX + 12;
		int vx2 = px + pw - 12;
		int vy1 = py + (tabs ? 62 : 44);
		int vy2 = py + ph - 10;

		List<Rows.Row> rows = currentRows();
		int total = 0;
		for (Rows.Row r : rows) {
			total += r.height() + 4;
		}
		total = Math.max(0, total - 4);
		int viewH = vy2 - vy1;
		int maxScroll = Math.max(0, total - viewH);
		scroll = Math.max(0, Math.min(maxScroll, scroll));

		visibleRows.clear();
		int rowW = vx2 - vx1 - (maxScroll > 0 ? 8 : 0);
		int y = vy1 - (int) Math.round(scroll);
		boolean inView = Ui.inside(mouseX, mouseY, vx1, vy1, vx2 - vx1, viewH);
		g.enableScissor(vx1, vy1, vx2, vy2);
		for (Rows.Row r : rows) {
			int h = r.height();
			if (y + h > vy1 && y < vy2) {
				r.render(g, f, this, vx1, y, rowW, mouseX, mouseY, inView);
				visibleRows.add(r);
			}
			y += h + 4;
		}
		g.disableScissor();

		if (rows.isEmpty()) {
			Ui.textCentered(g, f, "No settings match your search", (vx1 + vx2) / 2, vy1 + 20, Theme.MUTED);
		}
		if (maxScroll > 0) {
			int safeView = Math.max(1, viewH);
			int thumbH = Math.max(16, (int) ((long) safeView * safeView / Math.max(1, total)));
			int thumbY = vy1 + (int) Math.round((viewH - thumbH) * (scroll / maxScroll));
			g.fill(vx2 - 3, vy1, vx2, vy2, Theme.CARD);
			Ui.rrect(g, vx2 - 3, thumbY, vx2, thumbY + thumbH, 1, Theme.CONTROL_HOVER);
		}
	}

	private void layoutHeaderButtons(Font f, boolean searching) {
		headerButtons.clear();
		if (!searching) {
			switch (page) {
				case AUTO_MACE -> headerButtons.add(new HBtn("Stun Slams >", true, () -> openPage(Page.STUN)));
				case STUN -> headerButtons.add(new HBtn("< Back", false, () -> openPage(Page.AUTO_MACE)));
				case CONFIGS -> {
					headerButtons.add(new HBtn("+ New", true, this::saveNewPreset));
					headerButtons.add(new HBtn("Import", false, this::importPreset));
				}
				default -> {
				}
			}
		}
		int right = px + pw - 16;
		for (HBtn b : headerButtons) {
			b.w = f.width(b.label) + 20;
			b.h = 18;
			b.x = right - b.w;
			b.y = py + 12;
			right = b.x - 6;
		}
	}

	private void renderToast(GuiGraphics g, Font f) {
		if (System.currentTimeMillis() >= toastUntil || toastText.isEmpty()) {
			return;
		}
		int tw = f.width(toastText) + 20;
		int cx = mainX + (px + pw - mainX) / 2;
		int tx = cx - tw / 2;
		int ty = py + ph - 32;
		Ui.outline(g, tx, ty, tx + tw, ty + 18, 5, Theme.accent(), Theme.CARD_HOVER);
		Ui.text(g, f, toastText, tx + 10, ty + 5, Theme.TEXT);
	}

	// ---- Input ---------------------------------------------------------------------------------

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = Inputs.x(event);
		double my = Inputs.y(event);
		int button = Inputs.button(event);

		if (!Ui.inside(mx, my, px, py, pw, ph)) {
			this.onClose();
			return true;
		}

		// the search box handles its own focus and caret
		if (Ui.inside(mx, my, px + 12, py + 47, sw - 24, 16)) {
			listening = null;
			return super.mouseClicked(event, doubleClick);
		}
		this.clearFocus();
		listening = null;

		// sidebar pages
		for (int i = 0; i < SIDEBAR.length; i++) {
			if (Ui.inside(mx, my, px + 8, itemsTop + i * itemH, sw - 16, itemH - 2)) {
				openPage(SIDEBAR[i]);
				return true;
			}
		}

		// header buttons
		for (HBtn b : headerButtons) {
			if (button == 0 && Ui.inside(mx, my, b.x, b.y, b.w, b.h)) {
				b.action.run();
				return true;
			}
		}

		// config tabs
		if (page == Page.CONFIGS && searchText.isBlank()) {
			int tx = mainX + 16;
			for (int i = 0; i < CONFIG_TABS.length; i++) {
				int tw = this.font.width(CONFIG_TABS[i]) + 16;
				if (button == 0 && Ui.inside(mx, my, tx, py + 42, tw, 14)) {
					configTab = i;
					scroll = 0;
					return true;
				}
				tx += tw + 4;
			}
		}

		// settings rows
		int vy1 = py + (page == Page.CONFIGS && searchText.isBlank() ? 62 : 44);
		if (Ui.inside(mx, my, mainX + 12, vy1, px + pw - 12 - (mainX + 12), py + ph - 10 - vy1)) {
			for (Rows.Row r : visibleRows) {
				if (r.click(mx, my, button, this)) {
					active = r;
					return true;
				}
			}
		}
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (active != null) {
			active.drag(Inputs.x(event), Inputs.y(event));
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (active != null) {
			active.release();
			active = null;
			PlutoConfig.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (Ui.inside(mouseX, mouseY, mainX, py, px + pw - mainX, ph)) {
			scroll = Math.max(0, scroll - scrollY * 18);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = Inputs.key(event);
		if (listening != null) {
			Rows.KeyRow row = listening;
			listening = null;
			if (key != GLFW.GLFW_KEY_ESCAPE) {
				row.bindKey(key);
			}
			return true;
		}
		if (search != null && !search.isFocused() && PlutoMacrosClient.menuKey.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
