package com.smanzana.autodungeons.api.world;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.world.dungeon.room.IRoomConstraint;

public interface IDungeonExitData {
	
	public @Nullable IRoomConstraint getRoomConstraint();
	
	public int getPriority();
}
