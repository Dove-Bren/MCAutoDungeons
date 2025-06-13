package com.smanzana.autodungeons.api.block;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.api.world.IDungeonEntryData;
import com.smanzana.autodungeons.world.dungeon.room.DungeonEntryData;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * This block, when in a dungeon-room blueprint, stands for the entry of the room.
 */
public interface IEntryMarker {
	
	public default boolean isEntry(BlockState state) { return true; }

	public Direction getFacing(BlockState state);
	
	public default IDungeonEntryData getEntryData(BlockState state, @Nullable CompoundTag blockEntData) { return DungeonEntryData.EMPTY; }
	
}
