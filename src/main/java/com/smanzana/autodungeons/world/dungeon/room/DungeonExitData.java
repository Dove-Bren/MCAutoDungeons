package com.smanzana.autodungeons.world.dungeon.room;

import com.smanzana.autodungeons.api.world.IDungeonExitData;

import net.minecraft.nbt.CompoundTag;

public record DungeonExitData(
		String tagFilter,
		int priority
		) implements IDungeonExitData {
	
	public static final DungeonExitData EMPTY = new DungeonExitData(null, 0);
	
	public CompoundTag toNBT() {
		CompoundTag tag = new CompoundTag();
		
		if (tagFilter != null) {
			tag.putString("tagFilter", tagFilter);
		}
		tag.putInt("priority", priority);
		
		return tag;
	}
	
	public static final DungeonExitData FromNBT(CompoundTag nbt) {
		final String tagFilter = nbt.contains("tagFilter") ? nbt.getString("tagFilter") : null;
		final int priority = nbt.getInt("priority");
		return new DungeonExitData(tagFilter, priority);
	}

	@Override
	public IRoomConstraint getRoomConstraint() {
		return tagFilter != null ? new RoomTagConstraint(tagFilter) : null;
	}

	@Override
	public int getPriority() {
		return priority;
	}
}
