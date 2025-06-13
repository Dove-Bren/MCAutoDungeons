package com.smanzana.autodungeons.api.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public interface IDungeonEntryData {
	
	public default BlockState getReplacementState() { return Blocks.AIR.defaultBlockState(); }
}
