package com.smanzana.autodungeons.api.block.scan;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Interface that marks blocks that indicate a connective boundary between dungeon rooms. If dungeon scanning
 * finds one of these, it notes that on the other side of this is another room, but otherwise treat it as a room boundary.
 * 
 */
public interface IRoomPartition {

	public default boolean isPartition(BlockState state) { return true; }

	public Direction getFacing(BlockState state);
	
}
