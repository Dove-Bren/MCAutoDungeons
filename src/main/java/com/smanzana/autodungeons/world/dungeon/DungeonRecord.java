package com.smanzana.autodungeons.world.dungeon;

import java.util.Objects;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public final class DungeonRecord {
	public final @Nonnull Dungeon dungeon;
	public final @Nonnull DungeonInstance instance;
	public final DungeonRoomInstance currentRoom;
//	public final List<DungeonRoomInstance> rooms;
	
	public DungeonRecord(Dungeon dungeon, DungeonInstance instance, DungeonRoomInstance currentRoom) {
		this.dungeon = dungeon;
		this.instance = instance;
		this.currentRoom = currentRoom;
//		this.rooms = new ArrayList<>(rooms);
	}
	
	@Override
	public int hashCode() {
		return Objects.hash(this.dungeon, this.instance, this.currentRoom);
	}
	
	@Override
	public boolean equals(Object o) {
		if (o instanceof DungeonRecord) {
			DungeonRecord other = (DungeonRecord) o;
			return other.instance.equals(instance)
					&& dungeon.equals(other.dungeon)
					&& Objects.equals(this.currentRoom, other.currentRoom)
					//&& rooms.equals(other.rooms)
					;
		}
		return false;
	}

	private static final String NBT_DUNGEON = "dungeon";
	private static final String NBT_INSTANCE = "instance";
	//private static final String NBT_ROOMS = "rooms";
	private static final String NBT_CURRENT_ROOM = "current_room";
	
	public CompoundTag toNBT() {
		CompoundTag tag = new CompoundTag();
		tag.putString(NBT_DUNGEON, dungeon.getRegistryName().toString());
		tag.put(NBT_INSTANCE, instance.toNBT());
		//tag.put(NBT_ROOMS, NetUtils.ToNBT(rooms, (r) -> r.toNBT(null)));
		tag.put(NBT_CURRENT_ROOM, currentRoom.toNBT(null));
		return tag;
	}
	
	public static final DungeonRecord FromNBT(CompoundTag nbt) {
		final ResourceLocation dungeonID = ResourceLocation.parse(nbt.getString(NBT_DUNGEON));
		final @Nullable Dungeon dungeon = DungeonRegistry.Get(dungeonID);
		if (dungeon == null) {
			throw new RuntimeException("Failed to look up structure with key " + dungeonID);
		}

		final @Nullable DungeonInstance instance = DungeonInstance.FromNBT(nbt.get(NBT_INSTANCE));
		if (instance == null) {
			throw new RuntimeException("Failed to parse dungeon instance");
		}
		
		final DungeonRoomInstance room = DungeonRoomInstance.fromNBT(nbt.getCompound(NBT_CURRENT_ROOM));
		
		return new DungeonRecord(dungeon, instance, room);
	}
}