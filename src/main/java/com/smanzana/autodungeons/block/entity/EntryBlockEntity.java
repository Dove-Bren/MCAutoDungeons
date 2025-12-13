package com.smanzana.autodungeons.block.entity;

import com.smanzana.autodungeons.util.NetUtils;
import com.smanzana.autodungeons.world.dungeon.room.DungeonEntryData;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class EntryBlockEntity extends BlockEntity {
	
	private static final String NBT_ENTRYDATA_TAG = "entry_data";
	
	private DungeonEntryData data;

	public EntryBlockEntity(BlockPos pos, BlockState state) {
		super(BuiltinBlockEntities.entryBlock.get(), pos, state);
		data = DungeonEntryData.EMPTY;
	}
	
	@Override
	protected void saveAdditional(CompoundTag nbt) {
		super.saveAdditional(nbt);
		
		// NOTE: this func duplicated in ForgeEntryData static method
		
		nbt.put(NBT_ENTRYDATA_TAG, data.toNBT());
	}
	
	@Override
	public void load(CompoundTag nbt) {
		super.load(nbt);
		
		data = DungeonEntryData.FromNBT(nbt.getCompound(NBT_ENTRYDATA_TAG));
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
	
	public void setEntryData(DungeonEntryData data) {
		this.data = data;
		this.dirty();
	}

	public DungeonEntryData getEntryData() {
		return data;
	}
	
	public static DungeonEntryData ParseEntryData(CompoundTag nbt) {
		return DungeonEntryData.FromNBT(nbt == null ? new CompoundTag() : nbt.getCompound(NBT_ENTRYDATA_TAG));
	}

	public static CompoundTag ForgeEntryData(BlockState entryState) {
		CompoundTag additional = new CompoundTag();
		DungeonEntryData data = new DungeonEntryData(entryState);
		additional.put(NBT_ENTRYDATA_TAG, data.toNBT());
		
		return NetUtils.ForgeBlockEntityTag(BuiltinBlockEntities.entryBlock.get(), additional);
	}

}
