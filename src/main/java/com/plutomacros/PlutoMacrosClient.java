package com.plutomacros;

import com.plutomacros.config.PlutoConfig;
import com.plutomacros.gui.PlutoScreen;
import com.plutomacros.hud.HudOverlay;
import com.plutomacros.module.AutoMace;
import com.plutomacros.module.Fly;
import com.plutomacros.module.Reach;
import com.plutomacros.module.LungeSwap;
import com.plutomacros.util.Chat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public final class PlutoMacrosClient implements ClientModInitializer {
	public static final String MOD_ID = "plutomacros";

	public static KeyMapping menuKey;
	public static KeyMapping maceKey;
	public static KeyMapping lungeKey;
	public static KeyMapping flyKey;
	public static KeyMapping hitboxKey;

	@Override
	public void onInitializeClient() {
		PlutoConfig.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.plutomacros.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
		maceKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.plutomacros.toggle_mace", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, category));
		lungeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.plutomacros.lunge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, category));
		flyKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.plutomacros.toggle_fly", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
		hitboxKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.plutomacros.toggle_hitboxes", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, category));

		// Both of these have to act before the game handles the attack key this tick: the lunge swap
		// equips the spear, and Auto Mace picks up spear clicks (which skip the normal attack call).
		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			guard("Lunge Swap", () -> LungeSwap.startTick(client));
			guard("Auto Mace", () -> AutoMace.startTick(client));
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			guard("Auto Mace", () -> AutoMace.endTick(client));
			guard("Lunge Swap", () -> LungeSwap.endTick(client));
			guard("Fly", () -> Fly.endTick(client));
			guard("Reach", () -> Reach.endTick(client));
			guard("Auto Mace attack", () -> AutoMace.autoTick(client));
			guard("Keys", () -> handleKeys(client));
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
			try {
				return AutoMace.onAttack(player, hand, entity);
			} catch (Throwable t) {
				report("Auto Mace", t);
				return InteractionResult.PASS;
			}
		});

		HudOverlay.register();
	}

	private static int reports;

	/** A bug in a macro must never crash the game: log it (a few times) and carry on. */
	private static void guard(String what, Runnable action) {
		try {
			action.run();
		} catch (Throwable t) {
			report(what, t);
		}
	}

	private static void report(String what, Throwable t) {
		if (reports++ < 3) {
			System.err.println("[Bomba Client] " + what + " failed, ignoring: " + t);
			t.printStackTrace();
		}
	}

	private static void handleKeys(Minecraft client) {
		while (menuKey.consumeClick()) {
			if (client.screen == null && client.level != null) {
				client.setScreen(new PlutoScreen());
			}
		}
		while (maceKey.consumeClick()) {
			PlutoConfig cfg = PlutoConfig.get();
			cfg.maceEnabled = !cfg.maceEnabled;
			PlutoConfig.save();
			Chat.status("Auto Mace", cfg.maceEnabled);
		}
		while (flyKey.consumeClick()) {
			PlutoConfig cfg = PlutoConfig.get();
			cfg.flyEnabled = !cfg.flyEnabled;
			PlutoConfig.save();
			Chat.status("Fly", cfg.flyEnabled);
		}
		while (hitboxKey.consumeClick()) {
			PlutoConfig cfg = PlutoConfig.get();
			cfg.hitboxEnabled = !cfg.hitboxEnabled;
			PlutoConfig.save();
			Chat.status("Hitboxes", cfg.hitboxEnabled);
		}
	}
}
