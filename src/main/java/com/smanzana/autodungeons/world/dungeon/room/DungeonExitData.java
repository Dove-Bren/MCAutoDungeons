package com.smanzana.autodungeons.world.dungeon.room;

import com.smanzana.autodungeons.api.world.IDungeonExitData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record DungeonExitData(
		String tagFilter,
		int priority,
		BlockState replacementState
		) implements IDungeonExitData {
	
	public static final DungeonExitData EMPTY = new DungeonExitData(null, 0, Blocks.AIR.defaultBlockState());
	
	public CompoundTag toNBT() {
		CompoundTag tag = new CompoundTag();
		
		if (tagFilter != null) {
			tag.putString("tagFilter", tagFilter);
		}
		tag.putInt("priority", priority);
		tag.put("replacementState", NbtUtils.writeBlockState(replacementState));
		
		return tag;
	}
	
	public static final DungeonExitData FromNBT(CompoundTag nbt) {
		final String tagFilter = nbt.contains("tagFilter") ? nbt.getString("tagFilter") : null;
		final int priority = nbt.getInt("priority");
		final BlockState replacementState = NbtUtils.readBlockState(nbt.getCompound("replacementState"));
		return new DungeonExitData(tagFilter, priority, replacementState);
	}

	@Override
	public IRoomConstraint getRoomConstraint() {
		return tagFilter != null ? new RoomTagConstraint(tagFilter) : null;
	}

	@Override
	public int getPriority() {
		return priority;
	}
	
	@Override
	public BlockState getReplacementState() {
		return replacementState;
	}
}
