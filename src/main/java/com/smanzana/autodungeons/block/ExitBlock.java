package com.smanzana.autodungeons.block;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.api.block.IExitMarker;
import com.smanzana.autodungeons.api.world.IDungeonExitData;
import com.smanzana.autodungeons.block.entity.ExitBlockEntity;
import com.smanzana.autodungeons.world.dungeon.room.DungeonExitData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ExitBlock extends DirectionalPlaceholderBlock implements IExitMarker, EntityBlock {
	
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
		return new ExitBlockEntity(pos, state);
	}
	
	@Override
	public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult trace) {
		BlockEntity blockentity = world.getBlockEntity(pos);
		if (blockentity instanceof ExitBlockEntity && player.canUseGameMasterBlocks()) {
			AutoDungeons.GetProxy().openExitEditScreen((ExitBlockEntity)blockentity);
			return InteractionResult.sidedSuccess(world.isClientSide);
		} else {
			return InteractionResult.PASS;
		}
	}
	
	@Override
	public IDungeonExitData getExitData(BlockState state, @Nullable CompoundTag blockEntData) {
		// not guaranteed to have tile entity, so parse data manually
		return ExitBlockEntity.ParseExitData(blockEntData);
	}

	public CompoundTag forgeExitWrapperData(DungeonExitData data) {
		return ExitBlockEntity.ForgeExitData(data);
	}

}
