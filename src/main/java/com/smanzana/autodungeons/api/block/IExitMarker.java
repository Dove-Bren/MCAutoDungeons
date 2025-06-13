package com.smanzana.autodungeons.api.block;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.api.block.scan.IRoomPartition;
import com.smanzana.autodungeons.api.world.IDungeonExitData;
import com.smanzana.autodungeons.world.dungeon.room.DungeonExitData;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * This block, when in a dungeon-room blueprint, stands for one possible exit of the room
 */
public interface IExitMarker extends IRoomPartition {
	
	public default boolean isExit(BlockState state) { return true; }

	@Override
	public Direction getFacing(BlockState state);
	
	public default IDungeonExitData getExitData(BlockState state, @Nullable CompoundTag blockEntData) { return DungeonExitData.EMPTY; }
	
	@Override
	public default boolean isPartition(BlockState state) { return isExit(state); }
	
}
