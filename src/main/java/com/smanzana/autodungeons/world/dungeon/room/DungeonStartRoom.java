package com.smanzana.autodungeons.world.dungeon.room;

import java.util.List;
import java.util.UUID;

import com.google.common.collect.Lists;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.Dungeon.IWorldHeightReader;
import com.smanzana.autodungeons.world.dungeon.DungeonInstance;
import com.smanzana.autodungeons.world.dungeon.DungeonRoomInstance;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public class DungeonStartRoom {
	
	protected final IDungeonRoomRef<IDungeonLobbyRoom> lobby;
	protected final IDungeonRoomRef<IDungeonRoom> entry;
	protected final IDungeonRoomRef<IStaircaseRoom> stairs;
	
	public DungeonStartRoom(IDungeonRoomRef<IDungeonLobbyRoom> lobby, IDungeonRoomRef<IDungeonRoom> entry, IDungeonRoomRef<IStaircaseRoom> stairs) {
		this.lobby = lobby;
		this.entry = entry;
		this.stairs = stairs;
	}
	
	public List<DungeonRoomInstance> generateExtraPieces(IWorldHeightReader world, BlueprintLocation start, RandomSource rand, DungeonInstance instance) {
		final IDungeonRoomRef<IDungeonLobbyRoom> lobby = this.lobby.resolveRandom(rand);
		final IDungeonRoomRef<IDungeonRoom> entry = this.entry.resolveRandom(rand);
		final IDungeonRoomRef<IStaircaseRoom> stairs = this.stairs.resolveRandom(rand);
		
		// Stairs and entry room
		BlueprintLocation adj = new BlueprintLocation(start.getPos().offset(lobby.get().getStairOffset()), start.getFacing());
		return Lists.newArrayList(
				new DungeonRoomInstance(adj, stairs.get(), false, false, instance, UUID.randomUUID()),
				new DungeonRoomInstance(stairs.get().getEntryStart(world, adj), entry, false, false, instance, UUID.randomUUID())
				);
	}

	public boolean canSpawnAt(LevelAccessor world, BlueprintLocation start) {
		return lobby.canSpawnAt(world, start);
	}

	public List<DungeonRoomExit> getExits(BlueprintLocation start) {
		return lobby.getExits(start);
	}

	public BoundingBox getBounds(BlueprintLocation entry) {
		return lobby.getBounds(entry);
	}

	public boolean supportsDoor() {
		return lobby.supportsDoor();
	}

	public boolean supportsKey() {
		return lobby.supportsKey();
	}

	public BlueprintLocation getKeyLocation(BlueprintLocation start) {
		return lobby.getKeyLocation(start);
	}

	public boolean supportsTreasure() {
		return lobby.supportsTreasure();
	}

	public List<BlueprintLocation> getTreasureLocations(BlueprintLocation start) {
		return lobby.getTreasureLocations(start);
	}

	public IDungeonRoomRef<IDungeonLobbyRoom> getLobby() {
		return lobby;
	}
}
