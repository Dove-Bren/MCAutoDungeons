package com.smanzana.autodungeons.api.world;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.world.dungeon.room.IRoomConstraint;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public interface IDungeonExitData {
	
	public @Nullable IRoomConstraint getRoomConstraint();
	
	public int getPriority();
	
	public default BlockState getReplacementState() { return Blocks.AIR.defaultBlockState(); }
	
	public default @Nullable CompoundTag getReplacementTag() { return null; }
}
