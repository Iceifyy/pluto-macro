package com.plutomacros.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * All Pluto Macros settings. Stored as JSON in {@code config/plutomacros.json}.
 * Key bindings are not stored here: they are normal Minecraft key binds (Options > Controls).
 */
public final class PlutoConfig {
	public static final int ACCENT_COUNT = 7;

	private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();
	private static final Gson COMPACT = new Gson();
	private static PlutoConfig instance = new PlutoConfig();

	// ---- Auto Mace -------------------------------------------------------------------------
	public boolean maceEnabled = true;
	/** Blocks you must have fallen before Auto Mace activates (1.5 - 30). */
	public double minFall = 4.0;
	/** 0 = players only, 1 = every living entity. */
	public int targets = 0;
	/** Go back to the slot you were holding after the smash. */
	public boolean swapBack = true;

	// ---- Stun slams --------------------------------------------------------------------------
	public boolean stunEnabled = true;
	/** Ticks between the axe hit and the mace hit (1 - 5). */
	public int stunSpeed = 2;
	/** Chance (1 - 100 %) that a qualifying click runs the macro instead of a normal click. */
	public int stunAccuracy = 100;
	public boolean stunOnlyBlocking = true;
	/** Attribute swap: a sword / spear in your hand can start the combo too. */
	public boolean attrSwap = true;
	public boolean attrSword = true;
	public boolean attrSpear = true;

	// ---- Auto Lunge Swap ---------------------------------------------------------------------
	public boolean lungeEnabled = true;
	/** Ticks between equipping the spear and jabbing (0 = same tick). */
	public int lungeSpeed = 0;
	/** 0 = first spear in the hotbar, 1 - 9 = a fixed hotbar slot. */
	public int lungeSlot = 0;
	public boolean lungeSwapBack = true;

	// ---- Visuals -----------------------------------------------------------------------------
	public boolean showFps = true;
	public boolean showPing = true;
	/** 0 top left, 1 top right, 2 bottom left, 3 bottom right. */
	public int hudCorner = 0;
	public boolean moduleList = true;
	public boolean bigMace = true;
	public double maceScale = 1.75;

	// ---- Misc / settings ---------------------------------------------------------------------
	public boolean chatFeedback = true;
	public int accent = 0;
	public boolean dimBackground = true;

	// ---- Saved presets (Configs page) ----------------------------------------------------------
	public List<Preset> presets = new ArrayList<>();

	public static final class Preset {
		public String name = "Config";
		public String data = "{}";

		public Preset() {
		}

		public Preset(String name, String data) {
			this.name = name;
			this.data = data;
		}
	}

	/** A ready-made preset shown on the Configs page. */
	public record Builtin(String name, String description, String[] tags, Consumer<PlutoConfig> edit) {
	}

	public static final List<Builtin> BUILTINS = List.of(
			new Builtin("Legit", "Human-like timing: speed 4, accuracy 85%, minimum fall 4.5.",
					new String[]{"Built-in", "Safer"},
					c -> {
						c.stunSpeed = 4;
						c.stunAccuracy = 85;
						c.minFall = 4.5;
						c.lungeSpeed = 2;
					}),
			new Builtin("Balanced", "Everyday setup: speed 3, accuracy 95%, minimum fall 4.",
					new String[]{"Built-in", "PvP"},
					c -> {
						c.stunSpeed = 3;
						c.stunAccuracy = 95;
						c.minFall = 4.0;
						c.lungeSpeed = 1;
					}),
			new Builtin("Max speed", "Fastest everything: speed 1, accuracy 100%, minimum fall 2.5.",
					new String[]{"Built-in", "Rage"},
					c -> {
						c.stunSpeed = 1;
						c.stunAccuracy = 100;
						c.minFall = 2.5;
						c.lungeSpeed = 0;
					})
	);

	// =========================================================================================

	public static PlutoConfig get() {
		return instance;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("plutomacros.json");
	}

	public static void load() {
		Path file = file();
		if (Files.isRegularFile(file)) {
			try {
				String json = Files.readString(file, StandardCharsets.UTF_8);
				PlutoConfig loaded = PRETTY.fromJson(json, PlutoConfig.class);
				if (loaded != null) {
					loaded.sanitize();
					instance = loaded;
				}
			} catch (Exception e) {
				System.err.println("[Pluto Macros] Could not read " + file + ", using defaults: " + e);
			}
		}
		save();
	}

	public static void save() {
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			Files.writeString(file, PRETTY.toJson(instance), StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.err.println("[Pluto Macros] Could not save config: " + e);
		}
	}

	/** Clamps every value into its legal range (the file or a pasted preset may contain anything). */
	public void sanitize() {
		minFall = clamp(minFall, 1.5, 30.0);
		targets = clamp(targets, 0, 1);
		stunSpeed = clamp(stunSpeed, 1, 5);
		stunAccuracy = clamp(stunAccuracy, 1, 100);
		lungeSpeed = clamp(lungeSpeed, 0, 5);
		lungeSlot = clamp(lungeSlot, 0, 9);
		hudCorner = clamp(hudCorner, 0, 3);
		maceScale = clamp(maceScale, 1.0, 3.0);
		accent = clamp(accent, 0, ACCENT_COUNT - 1);
		if (presets == null) {
			presets = new ArrayList<>();
		}
		presets.removeIf(p -> p == null || p.name == null || p.data == null);
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private static double clamp(double v, double lo, double hi) {
		if (Double.isNaN(v)) {
			return lo;
		}
		return Math.max(lo, Math.min(hi, v));
	}

	// ---- Presets / sharing ---------------------------------------------------------------------

	/** Current settings as compact JSON (without the preset list), ready to be shared. */
	public String snapshotJson() {
		JsonObject o = COMPACT.toJsonTree(this).getAsJsonObject();
		o.remove("presets");
		return COMPACT.toJson(o);
	}

	/** Applies settings from JSON. Returns false when the text is not a Pluto Macros config. */
	public boolean applyJson(String json) {
		try {
			JsonElement el = JsonParser.parseString(json.trim());
			if (!el.isJsonObject()) {
				return false;
			}
			JsonObject o = el.getAsJsonObject();
			o.remove("presets");
			boolean known = false;
			for (Field f : PlutoConfig.class.getFields()) {
				if (!Modifier.isStatic(f.getModifiers()) && o.has(f.getName())) {
					known = true;
					break;
				}
			}
			if (!known) {
				return false;
			}
			PlutoConfig in = COMPACT.fromJson(o, PlutoConfig.class);
			if (in == null) {
				return false;
			}
			in.sanitize();
			copyFrom(in);
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	public void applyBuiltin(Builtin b) {
		b.edit().accept(this);
		sanitize();
	}

	public static String builtinJson(Builtin b) {
		PlutoConfig tmp = new PlutoConfig();
		b.edit().accept(tmp);
		return tmp.snapshotJson();
	}

	public void resetKeepingPresets() {
		copyFrom(new PlutoConfig());
	}

	private void copyFrom(PlutoConfig o) {
		for (Field f : PlutoConfig.class.getFields()) {
			int m = f.getModifiers();
			if (Modifier.isStatic(m) || Modifier.isFinal(m) || f.getName().equals("presets")) {
				continue;
			}
			try {
				f.set(this, f.get(o));
			} catch (IllegalAccessException ignored) {
				// public fields only, cannot happen
			}
		}
	}
}
