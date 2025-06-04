package com.smanzana.autodungeons.world.dungeon.room;

import com.smanzana.autodungeons.api.world.IDungeonExitData;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;

public record DungeonRoomExit(BlueprintLocation location, IDungeonExitData data) { }
