package com.plutomacros.module;

import com.mojang.blaze3d.platform.InputConstants;
import com.plutomacros.config.PlutoConfig;
import com.plutomacros.util.Weapons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Auto Mace.
 *
 * <p>When you left-click a target while falling further than the configured minimum, the macro
 * takes over the click:
 * <ul>
 *   <li><b>Stun slam</b> (target is a blocking player): axe hit now, then, {@code stunSpeed} ticks
 *       later, the mace smash, then back to your original slot.</li>
 *   <li><b>Quick smash</b> (anything else): swap to the mace, hit, swap back, all in one tick.</li>
 * </ul>
 * The macro only starts when the item in your hand is an axe or mace, or (attribute swap) a sword or
 * spear.
 *
 * <p>Swords, axes and maces attack through the normal attack call, which Fabric lets us intercept.
 * Spears do not: in 1.21.11 a spear click is a "jab" that never goes through that call, so for a spear
 * in hand the macro watches the attack key instead ({@link #startTick}).
 */
public final class AutoMace {
	private enum Stage {IDLE, WAIT_MACE}

	/** The axe and mace only reach this far (eye to the point being looked at). */
	private static final double AXE_REACH = 3.0;

	private static Stage stage = Stage.IDLE;
	/** True while we are sending our own attacks, so the attack callback ignores them. */
	private static boolean running;
	private static int ticksLeft;
	private static int originalSlot;
	private static LivingEntity target;
	/** Ticks to wait before the auto attack may fire again. */
	private static int autoCooldown;

	private AutoMace() {
	}

	/** True while a stun slam is in progress. */
	public static boolean busy() {
		return stage != Stage.IDLE;
	}

	/** Called from the Fabric attack callback (client side). */
	public static InteractionResult onAttack(Player player, InteractionHand hand, Entity entity) {
		if (running) {
			return InteractionResult.PASS;
		}
		PlutoConfig cfg = PlutoConfig.get();
		Minecraft mc = Minecraft.getInstance();
		if (!cfg.maceEnabled || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (mc.player == null || player != mc.player || mc.gameMode == null) {
			return InteractionResult.PASS;
		}
		if (stage != Stage.IDLE) {
			// A combo is already running: swallow extra clicks so they do not hit with the wrong item.
			return InteractionResult.FAIL;
		}
		return tryCombo(mc, player, entity, cfg) ? InteractionResult.FAIL : InteractionResult.PASS;
	}

	/**
	 * Start of a client tick, before the game handles the attack key. Only used with a spear in hand:
	 * a spear click never reaches {@link #onAttack}, so the click is taken out of the queue here and
	 * either used for the combo or handed straight back for the normal jab.
	 */
	public static void startTick(Minecraft mc) {
		PlutoConfig cfg = PlutoConfig.get();
		Player player = mc.player;
		if (!cfg.maceEnabled || !cfg.attrSwap || !cfg.attrSpear) {
			return;
		}
		if (player == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		if (running || stage != Stage.IDLE || LungeSwap.busy()) {
			return;
		}
		if (!Weapons.isSpear(player.getMainHandItem())) {
			return;
		}

		int clicks = 0;
		while (mc.options.keyAttack.consumeClick()) {
			clicks++;
		}
		if (clicks == 0) {
			return;
		}

		Entity looked = lookedAtTarget(mc, player);
		if (looked != null && tryCombo(mc, player, looked, cfg)) {
			player.swing(InteractionHand.MAIN_HAND);
			return;
		}

		// Not ours: give the clicks back so the normal jab happens this tick.
		InputConstants.Key key = InputConstants.getKey(mc.options.keyAttack.saveString());
		for (int i = 0; i < clicks; i++) {
			KeyMapping.click(key);
		}
	}

	/**
	 * Auto attack. When "Auto attack" is on and you are falling far enough with the right item in hand, a
	 * target under your crosshair (within reach) is smashed without you clicking. Call once per client tick.
	 */
	public static void autoTick(Minecraft mc) {
		PlutoConfig cfg = PlutoConfig.get();
		Player player = mc.player;
		if (!cfg.maceEnabled || !cfg.maceAutoAttack || player == null || mc.gameMode == null || mc.level == null) {
			return;
		}
		if (mc.screen != null || running || stage != Stage.IDLE || LungeSwap.busy() || !player.isAlive()) {
			return;
		}
		if (autoCooldown > 0) {
			autoCooldown--;
			return;
		}
		if (!canSmash(player, cfg.minFall) || player.getAttackStrengthScale(0.5F) < 0.9F) {
			return;
		}
		ItemStack held = player.getMainHandItem();
		if (!isTrigger(held, cfg)) {
			return;
		}
		Entity looked = lookedAtTarget(mc, player);
		if (!(looked instanceof LivingEntity victim) || !victim.isAlive()) {
			return;
		}
		if (cfg.targets == 0 && !(looked instanceof Player)) {
			return;
		}

		autoCooldown = 6;
		if (tryCombo(mc, player, looked, cfg)) {
			player.swing(InteractionHand.MAIN_HAND);
			return;
		}
		// Already holding the mace: a normal hit is the smash.
		if (Weapons.isMace(held)) {
			running = true;
			try {
				mc.gameMode.attack(player, looked);
			} finally {
				running = false;
			}
			player.swing(InteractionHand.MAIN_HAND);
		}
	}

	/** Advances a running stun slam. Call at the end of every client tick. */
	public static void endTick(Minecraft mc) {
		if (stage != Stage.WAIT_MACE) {
			return;
		}
		Player player = mc.player;
		if (player == null || mc.gameMode == null || mc.level == null) {
			reset();
			return;
		}
		if (--ticksLeft > 0) {
			return;
		}
		try {
			finishStunSlam(mc, player);
		} finally {
			reset();
		}
	}

	// ---- decisions ---------------------------------------------------------------------------------

	/** Decides whether this attack becomes a combo. Returns true when the macro took the click over. */
	private static boolean tryCombo(Minecraft mc, Player player, Entity entity, PlutoConfig cfg) {
		if (!(entity instanceof LivingEntity victim) || !victim.isAlive()) {
			return false;
		}
		if (cfg.targets == 0 && !(entity instanceof Player)) {
			return false;
		}
		if (!canSmash(player, cfg.minFall)) {
			return false;
		}

		ItemStack held = player.getMainHandItem();
		if (!isTrigger(held, cfg)) {
			return false;
		}

		Inventory inventory = player.getInventory();
		int maceSlot = Weapons.findHotbar(inventory, Weapons::isMace);
		if (maceSlot < 0) {
			return false;
		}

		// Stun slam: the target is a (blocking) player and we have an axe.
		if (cfg.stunEnabled && entity instanceof Player && (victim.isBlocking() || !cfg.stunOnlyBlocking)) {
			int axeSlot = Weapons.findHotbar(inventory, Weapons::isAxe);
			if (axeSlot < 0 || !roll(cfg.stunAccuracy)) {
				return false;
			}
			startStunSlam(mc, player, victim, axeSlot, cfg);
			return true;
		}

		// Quick smash. Already holding the mace? A normal click already smashes.
		if (Weapons.isMace(held)) {
			return false;
		}
		quickSmash(mc, player, victim, maceSlot, cfg);
		return true;
	}

	/** The entity under the crosshair, if the axe and mace could reach it too. */
	private static Entity lookedAtTarget(Minecraft mc, Player player) {
		if (mc.hitResult instanceof EntityHitResult hit
				&& hit.getLocation().distanceTo(player.getEyePosition()) <= Math.max(AXE_REACH, player.entityInteractionRange())) {
			return hit.getEntity();
		}
		return null;
	}

	// ---- the two combos ------------------------------------------------------------------------------

	private static void startStunSlam(Minecraft mc, Player player, LivingEntity victim, int axeSlot, PlutoConfig cfg) {
		originalSlot = player.getInventory().getSelectedSlot();
		attack(mc, player, victim, axeSlot);
		target = victim;
		// endTick runs once at the end of this very tick, so add one to make "speed 1" mean the next tick.
		ticksLeft = cfg.stunSpeed + 1;
		stage = Stage.WAIT_MACE;
	}

	private static void finishStunSlam(Minecraft mc, Player player) {
		PlutoConfig cfg = PlutoConfig.get();
		Inventory inventory = player.getInventory();
		int maceSlot = Weapons.findHotbar(inventory, Weapons::isMace);
		LivingEntity victim = target;
		boolean stillValid = maceSlot >= 0
				&& player.isAlive()
				&& victim != null && victim.isAlive() && !victim.isRemoved()
				&& player.fallDistance > 1.5 && !player.isFallFlying()
				&& mc.screen == null;
		if (stillValid) {
			attack(mc, player, victim, maceSlot);
			player.swing(InteractionHand.MAIN_HAND);
		}
		if (cfg.swapBack) {
			inventory.setSelectedSlot(originalSlot);
		}
	}

	private static void quickSmash(Minecraft mc, Player player, LivingEntity victim, int maceSlot, PlutoConfig cfg) {
		Inventory inventory = player.getInventory();
		int original = inventory.getSelectedSlot();
		attack(mc, player, victim, maceSlot);
		if (cfg.swapBack) {
			inventory.setSelectedSlot(original);
		}
	}

	private static void attack(Minecraft mc, Player player, Entity victim, int slot) {
		running = true;
		try {
			player.getInventory().setSelectedSlot(slot);
			mc.gameMode.attack(player, victim);
		} finally {
			running = false;
		}
	}

	private static void reset() {
		stage = Stage.IDLE;
		target = null;
		ticksLeft = 0;
	}

	/** The mace only smashes when you fell more than 1.5 blocks and are not gliding. */
	private static boolean canSmash(Player player, double minFall) {
		return player.fallDistance > Math.max(1.5, minFall) && !player.isFallFlying();
	}

	private static boolean isTrigger(ItemStack held, PlutoConfig cfg) {
		if (Weapons.isMace(held) || Weapons.isAxe(held)) {
			return true;
		}
		if (!cfg.attrSwap) {
			return false;
		}
		return (cfg.attrSword && Weapons.isSword(held)) || (cfg.attrSpear && Weapons.isSpear(held));
	}

	private static boolean roll(int percent) {
		return percent >= 100 || ThreadLocalRandom.current().nextInt(100) < percent;
	}
}
