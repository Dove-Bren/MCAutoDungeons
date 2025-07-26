package com.smanzana.autodungeons.api.block.scan;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Allows a block to directly specify whether it should be considered a boundary block while scanning.
 */
public interface IRoomBoundary {

	public default boolean isBoundary(BlockState state) {return true;}
	
}
