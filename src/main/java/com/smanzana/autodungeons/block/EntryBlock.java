package com.smanzana.autodungeons.block;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.api.block.IEntryMarker;
import com.smanzana.autodungeons.api.block.scan.IRoomPartition;
import com.smanzana.autodungeons.api.world.IDungeonEntryData;
import com.smanzana.autodungeons.block.entity.EntryBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EntryBlock extends DirectionalPlaceholderBlock implements IEntryMarker, IRoomPartition, EntityBlock {
	
	private static final VoxelShape AABB = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2D, 16.0D);

	@Override
	public Direction getFacing(BlockState state) {
		return state.getValue(FACING);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter reader, BlockPos pos, CollisionContext context) {
		return AABB;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new EntryBlockEntity(pos, state);
	}
	
	@Override
	public IDungeonEntryData getEntryData(BlockState state, @Nullable CompoundTag blockEntData) {
		// not guaranteed to have tile entity, so parse data manually
		return EntryBlockEntity.ParseEntryData(blockEntData);
	}

	public CompoundTag forgeEntryWrapperData(BlockState entryState) {
		return EntryBlockEntity.ForgeEntryData(entryState);
	}
}
