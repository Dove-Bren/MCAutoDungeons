package com.smanzana.autodungeons.world.dungeon.room;

import com.smanzana.autodungeons.api.world.IDungeonEntryData;
import com.smanzana.autodungeons.util.NetUtils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public record DungeonEntryData(
		BlockState replacementState
		) implements IDungeonEntryData {
	
	public static final DungeonEntryData EMPTY = new DungeonEntryData(Blocks.AIR.defaultBlockState());
	
	public CompoundTag toNBT() {
		CompoundTag tag = new CompoundTag();
		
		tag.put("replaceState", NbtUtils.writeBlockState(replacementState()));
		
		return tag;
	}
	
	public static final DungeonEntryData FromNBT(CompoundTag nbt) {
		final BlockState replaceState = NetUtils.readBlockState(nbt.getCompound("replaceState"));
		return new DungeonEntryData(replaceState);
	}

	@Override
	public BlockState getReplacementState() {
		return replacementState;
	}
}
