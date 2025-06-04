package com.smanzana.autodungeons.world.dungeon.room;

public class RoomTagConstraint implements IRoomConstraint {

	protected final String tag;
	
	public RoomTagConstraint(String tag) {
		this.tag = tag;
	}

	@Override
	public boolean test(IDungeonRoom t) {
		return DungeonRoomRegistry.GetInstance().hasTag(t, this.tag);
	}
	
	@Override
	public String toString() {
		return "RoomTagConstraint[%s]".formatted(tag);
	}
	
}
