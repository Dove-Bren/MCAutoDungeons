package com.smanzana.autodungeons.world.dungeon.room;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.api.world.IDungeonExitData;
import com.smanzana.autodungeons.util.NetUtils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record DungeonExitData(
		String tagFilter,
		int priority,
		BlockState replacementState,
		@Nullable CompoundTag replacementTag
		) implements IDungeonExitData {
	
	public static final DungeonExitData EMPTY = new DungeonExitData(null, 0, Blocks.AIR.defaultBlockState(), null);
	
	public CompoundTag toNBT() {
		CompoundTag tag = new CompoundTag();
		
		if (tagFilter != null) {
			tag.putString("tagFilter", tagFilter);
		}
		tag.putInt("priority", priority);
		tag.put("replacementState", NbtUtils.writeBlockState(replacementState));
		if (replacementTag != null) {
			tag.put("replacementTag", replacementTag);
		}
		
		return tag;
	}
	
	public static final DungeonExitData FromNBT(CompoundTag nbt) {
		final String tagFilter = nbt.contains("tagFilter") ? nbt.getString("tagFilter") : null;
		final int priority = nbt.getInt("priority");
		final BlockState replacementState = NetUtils.readBlockState(nbt.getCompound("replacementState"));
		final CompoundTag replacementTag = nbt.contains("replacementTag") ? nbt.getCompound("replacementTag") : null;
		return new DungeonExitData(tagFilter, priority, replacementState, replacementTag);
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
	
	@Override
	public @Nullable CompoundTag getReplacementTag() {
		return replacementTag;
	}
}
