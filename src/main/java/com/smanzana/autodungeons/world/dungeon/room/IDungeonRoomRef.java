package com.smanzana.autodungeons.world.dungeon.room;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.DungeonInstance;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomRegistry.DungeonRoomRecord;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Reference to a dungeon room. Used instead of passing instances themselves
 * because instances change out when data is reloaded.
 * Make sure to check if it's valid before using!
 * @author Skyler
 *
 */
public interface IDungeonRoomRef<T extends IDungeonRoom> extends IDungeonRoom {

	////////////////////////////////////////////////////
	/////////////// Reference methods //////////////////
	////////////////////////////////////////////////////
	
	/**
	 * Returns whether this reference is valid and points to an existing room.
	 * If true, get() should be safe to call. If false, calling get() will result in an exception.
	 * @return
	 */
	public boolean isValid();
	
	/**
	 * Attempt to dereference this reference and get the referred-to room.
	 * Throws an exception if the room does not exist.
	 * @return
	 */
	public T get() throws IllegalStateException;
	public default T getRoom() {
		return get();
	}
	
	/**
	 * Attempts to dereference this reference, but returns null on failure.
	 * @return
	 */
	public @Nullable T getUnchecked();
	
	/**
	 * Give this reference a chance to resolve any randomness needed, and return a possibly-different ref that should be
	 * used for the duration of this dungeon generation.
	 * @param rand
	 * @return
	 */
	public default IDungeonRoomRef<T> resolveRandom(RandomSource rand) {
		return this;
	}
	
	
	////////////////////////////////////////////////////
	//////// Convenience use-through methods   /////////
	////////////////////////////////////////////////////
	
	@Override
	public default boolean canSpawnAt(LevelAccessor world, BlueprintLocation start) {
		return get().canSpawnAt(world, start);
	}
	
	@Override
	public default int getNumExits() {
		return get().getNumExits();
	}
	
	@Override
	public default List<DungeonRoomExit> getExits(BlueprintLocation start) {
		return get().getExits(start);
	}
	
	@Override
	public default BoundingBox getBounds(BlueprintLocation entry) {
		return get().getBounds(entry);
	}
	
	@Override
	public default int getDifficulty() {
		return get().getDifficulty();
	}
	
	@Override
	public default int getRoomCost() { 
		return get().getRoomCost();
	}
	
	@Override
	public default boolean supportsDoor() {
		return get().supportsDoor();
	}

	@Override
	public default BlueprintLocation getDoorLocation(BlueprintLocation start) {
		return get().getDoorLocation(start);
	}

	@Override
	public default boolean supportsKey() {
		return get().supportsKey();
	}
	
	@Override
	public default BlueprintLocation getKeyLocation(BlueprintLocation start) {
		return get().getKeyLocation(start);
	}

	@Override
	public default boolean supportsTreasure() {
		return get().supportsTreasure();
	}

	@Override
	public default List<BlueprintLocation> getTreasureLocations(BlueprintLocation start) {
		return get().getTreasureLocations(start);
	}

	@Override
	public default boolean hasEnemies() {
		return get().hasEnemies();
	}

	@Override
	public default boolean hasTraps() {
		return get().hasTraps();
	}

	@Override
	public default void spawn(LevelAccessor world, BlueprintLocation start, @Nullable BoundingBox bounds, DungeonInstance dungeonInstance, UUID roomID) {
		get().spawn(world, start, bounds, dungeonInstance, roomID);
	}
	
	@Override
	public default void spawn(LevelAccessor world, BlueprintLocation start, DungeonInstance dungeonInstance) {
		get().spawn(world, start, dungeonInstance);
	}

	@Override	
	public default ResourceLocation getRoomID() {
		return get().getRoomID();
	}
	
	@Override
	public default @Nullable Component getDisplayName() {
		return get().getDisplayName();
	}
	
	
	////////////////////////////////////////////////////
	///////////// Typed wrappers  //////////////////////
	////////////////////////////////////////////////////
	
	public static abstract class BaseDungeonRoomRef<T extends IDungeonRoom> implements IDungeonRoomRef<T> {
		private final ResourceLocation roomID;
		
		public BaseDungeonRoomRef(ResourceLocation roomID) {
			this.roomID = roomID;
		}

		@Override
		public boolean isValid() {
			return get() != null;
		}

		@SuppressWarnings("unchecked")
		@Override
		public @Nullable T getUnchecked() {
			@Nullable DungeonRoomRecord raw = DungeonRoomRegistry.GetInstance().getRegisteredRoom(this.roomID);
			if (raw != null) {
				try {
					return (T) raw.room;
				} catch (ClassCastException e) {
					;
				}
			}
			return null;
		}
		
		@Override
		public T get() throws IllegalStateException {
			@Nullable T val = getUnchecked();
			if (val == null) {
				throw new IllegalStateException("Failed to look up room: " + this.roomID);
			}
			return val;
		}
		
		@Override
		public int hashCode() {
			return Objects.hash(this.roomID);
		}
		
		@Override
		public boolean equals(Object o) {
			return o instanceof BaseDungeonRoomRef base && base.roomID.equals(roomID);
		}
	}
	
	public static class DungeonRoomRef extends BaseDungeonRoomRef<IDungeonRoom> {
		public DungeonRoomRef(ResourceLocation roomID) {
			super(roomID);
		}
	}
	
	public static class DungeonStaircaseRoomRef extends BaseDungeonRoomRef<IStaircaseRoom> {
		public DungeonStaircaseRoomRef(ResourceLocation roomID) {
			super(roomID);
		}
	}
	
	public static class DungeonLobbyRoomRef extends BaseDungeonRoomRef<IDungeonLobbyRoom> {
		public DungeonLobbyRoomRef(ResourceLocation roomID) {
			super(roomID);
		}
	}

	/**
	 * Returns a dungeon room that matches the provided tag
	 * @param <T>
	 */
	public static abstract class TagDungeonRoomRef<T extends IDungeonRoom> implements IDungeonRoomRef<T> {
		private final String tag;
		
		public TagDungeonRoomRef(String tag) {
			this.tag = tag;
		}

		@Override
		public boolean isValid() {
			return !DungeonRoomRegistry.GetInstance().getAllRooms(tag).isEmpty();
		}
		
		@Override
		public IDungeonRoomRef<T> resolveRandom(RandomSource rand) {
			@Nullable DungeonRoomRecord raw = DungeonRoomRegistry.GetInstance().getRandomRoom(rand, tag);
			if (raw != null) {
				try {
					return new BaseDungeonRoomRef<T>(raw.room.getRoomID()) {};
				} catch (ClassCastException e) {
					;
				}
			}
			
			// Failure
			return new BaseDungeonRoomRef<T>(ResourceLocation.fromNamespaceAndPath(AutoDungeons.MODID, "missing_room")) {};
		}

		@SuppressWarnings("unchecked")
		@Override
		public @Nullable T getUnchecked() {
			@Nullable DungeonRoomRecord raw = DungeonRoomRegistry.GetInstance().getRandomRoom(RandomSource.create(), tag);
			if (raw != null) {
				try {
					return (T) raw.room;
				} catch (ClassCastException e) {
					;
				}
			}
			return null;
		}
		
		@Override
		public T get() throws IllegalStateException {
			@Nullable T val = getUnchecked();
			if (val == null) {
				throw new IllegalStateException("Failed to get a room for tag: " + this.tag);
			}
			return val;
		}
		
		@Override
		public int hashCode() {
			return Objects.hash(this.tag);
		}
		
		@Override
		public boolean equals(Object o) {
			return o instanceof TagDungeonRoomRef base && base.tag.equals(tag);
		}
	}
	
	public static class DungeonRoomTagRef extends TagDungeonRoomRef<IDungeonRoom> {
		public DungeonRoomTagRef(String roomTag) {
			super(roomTag);
		}
	}
	
	public static class DungeonStaircaseRoomTagRef extends TagDungeonRoomRef<IStaircaseRoom> {
		public DungeonStaircaseRoomTagRef(String roomTag) {
			super(roomTag);
		}
	}
	
	public static class DungeonLobbyRoomTagRef extends TagDungeonRoomRef<IDungeonLobbyRoom> {
		public DungeonLobbyRoomTagRef(String roomTag) {
			super(roomTag);
		}
	}
}
