package com.plutomacros.module;

import com.plutomacros.config.PlutoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Reach.
 *
 * <p>Adds to your player's "interaction range" attributes (3 blocks for entities, 4.5 for blocks), which is
 * what the game uses to decide how far away you can hit or break something. Setting the slider back to
 * the normal value (or turning the module off) removes the bonus.
 *
 * <p>Only your own game is changed. A server checks the distance again itself, so hits from too far away
 * may simply not register there, and many servers' anti-cheat flags long reach.
 */
public final class Reach {
	private static final Identifier ENTITY_ID = Identifier.fromNamespaceAndPath("plutomacros", "reach_entity");
	private static final Identifier BLOCK_ID = Identifier.fromNamespaceAndPath("plutomacros", "reach_block");
	private static final double VANILLA_ENTITY = 3.0;
	private static final double VANILLA_BLOCK = 4.5;

	private Reach() {
	}

	/** End of a client tick. */
	public static void endTick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		PlutoConfig cfg = PlutoConfig.get();
		apply(player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE), ENTITY_ID,
				cfg.reachEnabled ? cfg.reachEntity - VANILLA_ENTITY : 0.0);
		apply(player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE), BLOCK_ID,
				cfg.reachEnabled ? cfg.reachBlock - VANILLA_BLOCK : 0.0);
	}

	private static void apply(AttributeInstance attribute, Identifier id, double extra) {
		if (attribute == null) {
			return;
		}
		AttributeModifier existing = attribute.getModifier(id);
		if (extra <= 0.001) {
			if (existing != null) {
				attribute.removeModifier(id);
			}
			return;
		}
		if (existing == null || Math.abs(existing.amount() - extra) > 0.001) {
			attribute.addOrUpdateTransientModifier(new AttributeModifier(id, extra, AttributeModifier.Operation.ADD_VALUE));
		}
	}
}
