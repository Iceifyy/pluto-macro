package com.plutomacros.mixin;

import com.plutomacros.duck.MaceFlag;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Adds a "this dropped item is a mace" flag to the render state of dropped items. */
@Mixin(ItemEntityRenderState.class)
public class ItemEntityRenderStateMixin implements MaceFlag {
	@Unique
	private boolean plutomacros$mace;

	@Override
	public boolean plutomacros$isMace() {
		return plutomacros$mace;
	}

	@Override
	public void plutomacros$setMace(boolean mace) {
		this.plutomacros$mace = mace;
	}
}
