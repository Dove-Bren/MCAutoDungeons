package com.smanzana.autodungeons.api;

import com.smanzana.autodungeons.api.world.IWorldKeyRegistry;
import com.smanzana.autodungeons.listener.DungeonTracker;

public interface AutoDungeonAPI {

	public static IWorldKeyRegistry GetWorldKeys() {
		return instance().getWorldKeys();
	}

	public static DungeonTracker GetDungeonTracker() {
		return instance().getDungeonTracker();
	}
	

	
	
	public IWorldKeyRegistry getWorldKeys();
	
	public DungeonTracker getDungeonTracker();
	
	
	
	
	
	////////////////////////////////////////////////////////////////
	static AutoDungeonAPI[] INSTANCE_HOLDER = {null};
	
	public static void SupplyInstance(AutoDungeonAPI api) {
		INSTANCE_HOLDER[0] = api;
	}
	
	public static AutoDungeonAPI instance() {
		return INSTANCE_HOLDER[0];
	}
	
}
