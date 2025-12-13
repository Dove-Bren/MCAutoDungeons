package com.smanzana.autodungeons.block.entity;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.util.NetUtils;
import com.smanzana.autodungeons.world.dungeon.room.DungeonExitData;
import com.smanzana.autodungeons.world.dungeon.room.IRoomConstraint;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ExitBlockEntity extends BlockEntity {
	
	private static final String NBT_EXITDATA_TAG = "exit_data";
	
	private DungeonExitData data;

	public ExitBlockEntity(BlockPos pos, BlockState state) {
		super(BuiltinBlockEntities.exitBlock.get(), pos, state);
		data = DungeonExitData.EMPTY;
	}
	
	@Override
	protected void saveAdditional(CompoundTag nbt) {
		super.saveAdditional(nbt);
		
		nbt.put(NBT_EXITDATA_TAG, data.toNBT());
	}
	
	@Override
	public void load(CompoundTag nbt) {
		super.load(nbt);
		
		data = DungeonExitData.FromNBT(nbt.getCompound(NBT_EXITDATA_TAG));
	}
	
	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag() {
		return this.saveWithId(); // force ID so that it's non-empty and will always be read on client
	}
	
	@Override
	public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
		super.onDataPacket(net, pkt);
		//handleUpdateTag(pkt.getTag());
	}
	
	private void dirty() {
		level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
		setChanged();
	}
	
	public @Nullable IRoomConstraint getConstraint() {
		return data.getRoomConstraint();
	}
	
	public void setExitData(DungeonExitData data) {
		this.data = data;
		this.dirty();
	}

	public DungeonExitData getExitData() {
		return data;
	}
	
	public static DungeonExitData ParseExitData(CompoundTag nbt) {
		return DungeonExitData.FromNBT(nbt == null ? new CompoundTag() : nbt.getCompound(NBT_EXITDATA_TAG));
	}

	public static CompoundTag ForgeExitData(DungeonExitData data) {
		CompoundTag additional = new CompoundTag();
		additional.put(NBT_EXITDATA_TAG, data.toNBT());
		
		return NetUtils.ForgeBlockEntityTag(BuiltinBlockEntities.exitBlock.get(), additional);
	}

}
