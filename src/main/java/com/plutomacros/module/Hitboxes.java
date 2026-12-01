package com.plutomacros.module;

import com.plutomacros.config.PlutoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Hitboxes.
 *
 * <p>Makes other entities easier to hit: the game's "is the crosshair on this entity" check is widened
 * by a margin worked out here (see EntityPickRadiusMixin). Size 1x is normal, 5x is five times as wide.
 * Only your own aiming is affected. The entity itself, and how the server sees it, stay the same.
 */
public final class Hitboxes {
	private Hitboxes() {
	}

	/** Extra blocks to add around {@code entity} when checking whether you are aiming at it (0 = none). */
	public static float extraMargin(Entity entity) {
		PlutoConfig cfg = PlutoConfig.get();
		if (!cfg.hitboxEnabled || cfg.hitboxScale <= 1.0) {
			return 0F;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || entity == mc.player || entity.level() != mc.level) {
			return 0F;
		}
		boolean target = cfg.hitboxTargets == 1 ? entity instanceof LivingEntity : entity instanceof Player;
		if (!target) {
			return 0F;
		}
		// margin is added on every side, so half the extra width per side
		return (float) ((cfg.hitboxScale - 1.0) * entity.getBbWidth() / 2.0);
	}
}
