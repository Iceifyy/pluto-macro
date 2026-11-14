package com.plutomacros.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

/** Hotbar helpers. */
public final class Weapons {
	private Weapons() {
	}

	public static boolean isAxe(ItemStack s) {
		return !s.isEmpty() && s.is(ItemTags.AXES);
	}

	public static boolean isMace(ItemStack s) {
		return !s.isEmpty() && s.is(Items.MACE);
	}

	public static boolean isSword(ItemStack s) {
		return !s.isEmpty() && idPath(s).endsWith("_sword");
	}

	/** Every spear in 1.21.11 is called "<material>_spear". */
	public static boolean isSpear(ItemStack s) {
		return !s.isEmpty() && idPath(s).endsWith("_spear");
	}

	private static String idPath(ItemStack s) {
		return BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
	}

	/** The selected slot if it matches, otherwise the first matching hotbar slot, otherwise -1. */
	public static int findHotbar(Inventory inv, Predicate<ItemStack> test) {
		int selected = inv.getSelectedSlot();
		if (test.test(inv.getItem(selected))) {
			return selected;
		}
		for (int i = 0; i < 9; i++) {
			if (test.test(inv.getItem(i))) {
				return i;
			}
		}
		return -1;
	}
}
