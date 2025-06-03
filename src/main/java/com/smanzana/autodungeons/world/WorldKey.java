package com.smanzana.autodungeons.world;

import java.util.UUID;

import javax.annotation.Nonnull;

import com.smanzana.autodungeons.api.world.IWorldKey;
import com.smanzana.autodungeons.util.NetUtils;

import net.minecraft.nbt.CompoundTag;

public class WorldKey implements IWorldKey {
	
	private static final String NBT_ID = "key_id";
	;//private static final String NBT_COLOR = "color";
	
	private final UUID id;
	;//private final int color;
	
	public WorldKey(@Nonnull UUID id) {;//, int colorARGB) {
		this.id = id;
		;//this.color = colorARGB;
	}
	
	public WorldKey() {
		this(UUID.randomUUID());
	}
	
	@Override
	public UUID condenseToUUID() {
		return this.id;
	}
	
	@Override
	public WorldKey mutateWithID(UUID id) {
		return new WorldKey(NetUtils.CombineUUIDs(this.id, id));
	}

	public CompoundTag asNBT() {
		CompoundTag nbt = new CompoundTag();
		nbt.putUUID(NBT_ID, id);
		;//nbt.putInt(NBT_COLOR, color);
		return nbt;
	}
	
	public static WorldKey fromNBT(CompoundTag nbt) {
		UUID id = nbt.getUUID(NBT_ID);
		;//int color = nbt.getInt(NBT_COLOR);
		return new WorldKey(id);//, color);
	}
	
	@Override
	public boolean equals(Object o) {
		if (o instanceof WorldKey) {
			WorldKey other = (WorldKey) o;
			if (other.id.equals(this.id)) {;// && other.color == this.color) {
				return true;
			}
		}
		
		return false;
	}
	
	@Override
	public int hashCode() {
		return id.hashCode();// * 37 + Integer.hashCode(color);
	}
	
	@Override
	public String toString() {
		return this.id.toString();// + " - " + this.color;
	}
}