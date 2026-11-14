package com.plutomacros.module;

import com.mojang.blaze3d.platform.InputConstants;
import com.plutomacros.PlutoMacrosClient;
import com.plutomacros.config.PlutoConfig;
import com.plutomacros.util.Chat;
import com.plutomacros.util.Weapons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;

/**
 * Auto Lunge Swap.
 *
 * <p>Press the key: equip a spear, jab with the real attack key (so the game runs its normal jab code),
 * then put your previous item back. With speed 0 the whole thing happens inside one tick; with speed N
 * the jab comes N ticks after the spear is equipped.
 */
public final class LungeSwap {
	private enum Stage {IDLE, WAIT_JAB, RESTORE}

	private static Stage stage = Stage.IDLE;
	private static int countdown;
	private static int originalSlot;

	private LungeSwap() {
	}

	/** True while a lunge swap is in progress (Auto Mace keeps its hands off the attack key meanwhile). */
	public static boolean busy() {
		return stage != Stage.IDLE;
	}

	/** Start of a client tick: this runs before the game processes the attack key, which we rely on. */
	public static void startTick(Minecraft mc) {
		if (mc.player == null || mc.gameMode == null) {
			stage = Stage.IDLE;
			while (PlutoMacrosClient.lungeKey.consumeClick()) {
				// drop clicks from outside a world
			}
			return;
		}
		boolean pressed = false;
		while (PlutoMacrosClient.lungeKey.consumeClick()) {
			pressed = true;
		}
		PlutoConfig cfg = PlutoConfig.get();
		if (stage == Stage.WAIT_JAB) {
			if (mc.screen != null) {
				// A menu opened while we were waiting: a click now would land later, so cancel instead.
				if (cfg.lungeSwapBack) {
					mc.player.getInventory().setSelectedSlot(originalSlot);
				}
				stage = Stage.IDLE;
				return;
			}
			if (--countdown <= 0) {
				jab(mc);
			}
		} else if (stage == Stage.IDLE && pressed && cfg.lungeEnabled && mc.screen == null && !AutoMace.busy()) {
			begin(mc, cfg);
		}
	}

	/** End of a client tick: puts the previous item back after the jab went through. */
	public static void endTick(Minecraft mc) {
		if (stage != Stage.RESTORE) {
			return;
		}
		if (mc.player != null && PlutoConfig.get().lungeSwapBack) {
			mc.player.getInventory().setSelectedSlot(originalSlot);
		}
		stage = Stage.IDLE;
	}

	private static void begin(Minecraft mc, PlutoConfig cfg) {
		Inventory inventory = mc.player.getInventory();
		int slot;
		if (cfg.lungeSlot >= 1) {
			slot = Weapons.isSpear(inventory.getItem(cfg.lungeSlot - 1)) ? cfg.lungeSlot - 1 : -1;
		} else {
			slot = Weapons.findHotbar(inventory, Weapons::isSpear);
		}
		if (slot < 0) {
			Chat.info(cfg.lungeSlot >= 1 ? "No spear in hotbar slot " + cfg.lungeSlot : "No spear in your hotbar");
			return;
		}
		originalSlot = inventory.getSelectedSlot();
		inventory.setSelectedSlot(slot);
		if (cfg.lungeSpeed <= 0) {
			jab(mc);
		} else {
			countdown = cfg.lungeSpeed;
			stage = Stage.WAIT_JAB;
		}
	}

	/** Queues a left click; the game consumes it later in this same tick, exactly like a real click. */
	private static void jab(Minecraft mc) {
		KeyMapping.click(InputConstants.getKey(mc.options.keyAttack.saveString()));
		stage = Stage.RESTORE;
	}
}
