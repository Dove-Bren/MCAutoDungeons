package com.smanzana.autodungeons.api.block.scan;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Marks a block that bridges some distant part of the same 'room' to its world position.
 * Consider a 'room' that is two distinct regions joined by some sort of teleporting block.
 * This interface allows the block to inform scanning functions about the joint that might not
 * be discovered naturally with regular adjacent block scanning.
 */
public interface IRoomBridge {

	public default boolean isBridge(BlockState state) {return true;}

	/**
	 * Return what positions the provided bridge block allows access to.
	 * All added positions will be part of a continued block scan, so only the immediate
	 * joined position needs to be added.
	 * For example, a portal between two world positions just needs to add the other side of
	 * the portal, and doesn't need to do a world scan itself to identify all positionso n the other side.
	 * @param addBridgedPosition
	 */
	public void visitBridge(BlockGetter level, BlockState state, BlockPos pos, @Nullable BlockEntity entity, Consumer<BlockPos> addBridgedPosition);
	
}
