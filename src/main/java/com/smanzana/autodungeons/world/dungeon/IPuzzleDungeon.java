package com.smanzana.autodungeons.world.dungeon;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public interface IPuzzleDungeon {

	public void spawnLargeKey(DungeonRoomInstance instance, LevelAccessor world, BlueprintLocation keyLocation);
	
	public void spawnLargeDoor(DungeonRoomInstance instance, LevelAccessor world, BlueprintLocation doorLocation);
	
	public void spawnSmallKey(DungeonRoomInstance instance, LevelAccessor world, BlueprintLocation keyLocation);
	
	public void spawnSmallDoor(DungeonRoomInstance instance, LevelAccessor world, BlueprintLocation smallDoor, @Nullable BoundingBox bounds);
	
}
