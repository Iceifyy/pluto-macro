package com.plutomacros.module;

import com.plutomacros.config.PlutoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/**
 * No Jump Delay and No Hit Delay.
 *
 * <p>No Jump Delay lets you jump again the moment you land (holding the jump key bunny-hops).
 * No Hit Delay removes the client-side pause after a swing. Both only change your own game; a server
 * still applies its own attack cooldown, so damage is not changed.
 */
public final class Delays {
	private Delays() {
	}

	public static boolean noJumpDelay() {
		return PlutoConfig.get().noJumpDelayEnabled;
	}

	public static boolean noHitDelay() {
		return PlutoConfig.get().noHitDelayEnabled;
	}

	public static boolean isLocalPlayer(LivingEntity entity) {
		return entity == Minecraft.getInstance().player;
	}
}
