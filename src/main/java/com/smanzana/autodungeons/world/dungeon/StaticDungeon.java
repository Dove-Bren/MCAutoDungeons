package com.smanzana.autodungeons.world.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.api.world.IDungeonExitData;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomExit;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomRegistry;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomRegistry.DungeonRoomRecord;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoom;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoomRef;
import com.smanzana.autodungeons.world.dungeon.room.IRoomConstraint;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;

/**
 * Dungeon that's always the same and has an exact series of rooms in predefined spots.
 * Works with the dungeon room system in that it's a dungeon composed of several rooms, but
 * generation is simplified to solving all exits based on their tag until there are no more.
 * The expectation is that each exit lines up with exactly one room, like when AutoDungeonScanner is used
 * to capture one.
 */
public class StaticDungeon extends Dungeon {
	
	protected final IDungeonRoomRef<?> starting;
	
	public StaticDungeon(IDungeonRoomRef<?> starting) {
		super();
		this.starting = starting;
	}
	
	protected @Nullable IDungeonRoom findRoom(IDungeonExitData data, BlueprintLocation pos) {
		final IRoomConstraint constraint = data.getRoomConstraint();
		assert(constraint != null);
		List<DungeonRoomRecord> records = DungeonRoomRegistry.GetInstance().getAllRooms().stream().filter(r -> constraint.test(r.room))
			.collect(Collectors.toUnmodifiableList());
		if (records.isEmpty()) {
			return null; // Allowed to not match anything, if room on other side of door got culled because it's part of another room
		} else if (records.size() > 1) {
			throw new IllegalArgumentException("Static dungeon found door (%s with constraint %s) that matched %d other rooms".formatted(pos, data.getRoomConstraint(), records.size()));
		}
		return records.get(0).room;
	}
	
	@Override
	public List<DungeonRoomInstance> generate(IWorldHeightReader world, LevelHeightAccessor height, BlueprintLocation start, DungeonInstance instance, RandomSource random) {
		DungeonGenerationContext context = new DungeonGenerationContext(this, random, instance, height);
		List<DungeonRoomInstance> instances = new ArrayList<>(16);
		
		// Add rooms, noting all exits. Then pop next exit and spawn that room and continue until there are no more.
		final PriorityQueue<DungeonRoomExit> exits = new PriorityQueue<>(16, (a, b) -> b.data().getPriority() - a.data().getPriority());
		
		// Unroll starting room
		{
			DungeonRoomInstance startRoom = new DungeonRoomInstance(start, this.starting, false, false, instance, MakeNewRoomID(context));
			instances.add(startRoom);
			
			exits.addAll(startRoom.getRoomTemplate().getExits(start));
		}
		
		// Process exits till empty
		while (!exits.isEmpty()) {
			final DungeonRoomExit exit = exits.remove();
			final BlueprintLocation roomStart = GetDoorAdjacent(exit.location(), false);
			final IDungeonRoom room = this.findRoom(exit.data(), roomStart);
			
			if (room == null) { // rooms may be empty if other side is captured from a different door
				continue;
			}
			
			DungeonRoomInstance startRoom = new DungeonRoomInstance(roomStart, room, false, false, instance, MakeNewRoomID(context));
			instances.add(startRoom);
			
			exits.addAll(startRoom.getRoomTemplate().getExits(roomStart));
		}
		
		return instances;
	}
}
