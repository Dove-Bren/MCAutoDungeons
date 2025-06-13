package com.smanzana.autodungeons.api.block;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Interface that marks blocks for the scan process that doesn't affect dungeon generation but does affect scanning.
 * Progress doors for example will do this, and then scanning will find it and make it an exit and then make one in the direction
 * that it is be a new entry.
 * This is _sort of_ like IExitMarker and IEntryMarker baked into one, except the entry is offset by 1 block, and the scanning
 * process collapses multiple partition markers that are adjacent to eachother into one.
 */
public interface IRoomPartition {

	public default boolean isPartition(BlockState state) { return true; }

	public Direction getFacing(BlockState state);
	
}
