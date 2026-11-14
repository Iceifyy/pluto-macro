package com.plutomacros.util;

import com.plutomacros.config.PlutoConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Small action-bar messages so you can see what the macros are doing. */
public final class Chat {
	private Chat() {
	}

	public static void status(String module, boolean on) {
		if (!PlutoConfig.get().chatFeedback) {
			return;
		}
		send(Component.literal("Pluto ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal(module + " ").withStyle(ChatFormatting.WHITE))
				.append(Component.literal(on ? "ON" : "OFF").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED)));
	}

	public static void info(String text) {
		if (!PlutoConfig.get().chatFeedback) {
			return;
		}
		send(Component.literal("Pluto ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal(text).withStyle(ChatFormatting.GRAY)));
	}

	private static void send(Component message) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.displayClientMessage(message, true);
		}
	}
}
