package com.plutomacros.module;

import com.plutomacros.config.PlutoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;

/**
 * Fly.
 *
 * <p>Gives you the creative-mode flight controls in any game mode: jump off the ground and you float,
 * Space goes up, Shift goes down. The speed slider scales the normal flying speed. Turning the module
 * off puts everything back the way the game had it.
 *
 * <p>This only changes things on your side. Servers that do not allow flying will kick you or
 * rubber-band you back, so it is meant for your own worlds.
 */
public final class Fly {
	/** The speed the game uses for flying by default. */
	private static final float VANILLA_FLY_SPEED = 0.05F;

	private static boolean active;

	private Fly() {
	}

	/** End of a client tick, after the game has moved the player. */
	public static void endTick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			active = false;
			return;
		}
		PlutoConfig cfg = PlutoConfig.get();
		Abilities abilities = player.getAbilities();

		if (cfg.flyEnabled) {
			active = true;
			abilities.mayfly = true;
			if (!player.onGround()) {
				abilities.flying = true;
			}
			abilities.setFlyingSpeed(VANILLA_FLY_SPEED * (float) cfg.flySpeed);
		} else if (active) {
			active = false;
			abilities.setFlyingSpeed(VANILLA_FLY_SPEED);
			if (!player.isCreative() && !player.isSpectator()) {
				abilities.mayfly = false;
				abilities.flying = false;
			}
		}
	}
}
