package com.plutomacros.duck;

/**
 * Implemented at runtime by the item render state through a mixin. It remembers whether the dropped
 * item being drawn is a mace. Lives outside the mixin package on purpose: classes in there cannot be
 * referenced directly.
 */
public interface MaceFlag {
	boolean plutomacros$isMace();

	void plutomacros$setMace(boolean mace);
}
