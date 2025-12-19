package com.smanzana.autodungeons.world.dungeon;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import org.apache.commons.lang3.Validate;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.api.world.IDungeonExitData;
import com.smanzana.autodungeons.util.JavaUtils;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomExit;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomRegistry;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomRegistry.DungeonRoomRecord;
import com.smanzana.autodungeons.world.dungeon.room.DungeonStartRoom;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoom;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoomRef;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoomRef.DungeonRoomRef;
import com.smanzana.autodungeons.world.dungeon.room.IRoomConstraint;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public abstract class RandomPoolDungeon extends Dungeon implements IPuzzleDungeon {
	
	private final String tag;
	private final int pathLen;
	private final int pathRand;
	//private final List<IDungeonRoomRef<?>> rooms;
	protected final IDungeonRoomRef<?> ending;
	protected final DungeonStartRoom starting;
	
	// Puzzle sets per spawn run
//	private List<Path> doorPoints;
//	private List<Path> keyPoints; // Potential keys, that is
	
	public RandomPoolDungeon(String tag, DungeonStartRoom starting, IDungeonRoomRef<?> ending) {
		this(tag, starting, ending, 2, 3);
	}
	
	public RandomPoolDungeon(String tag, DungeonStartRoom starting, IDungeonRoomRef<?> ending, int minPath, int randPath) {
		super();
		this.tag = tag;
		//rooms = new ArrayList<>();
		this.ending = ending;
		this.starting = starting;
		this.pathLen = minPath; // minimum length of paths
		this.pathRand = randPath; // add rand(0, (pathRand-1)) to the length of paths
	}
	
	protected List<IDungeonRoomRef<?>> getRooms() {
		List<IDungeonRoomRef<?>> ret = new ArrayList<>();
		
		for (DungeonRoomRecord record : DungeonRoomRegistry.GetInstance().getAllRooms(tag)) {
			ret.add(new DungeonRoomRef(record.room.getRoomID()));
		}
		
		return ret;
	}
	
	@Override
	public List<DungeonRoomInstance> generate(IWorldHeightReader world, LevelHeightAccessor height, BlueprintLocation start, DungeonInstance instance, RandomSource rand) {
		RandomPoolGenerationContext context = new RandomPoolGenerationContext(this, rand, instance, height);
		
		// Calculate caches
		{
			for (IDungeonRoomRef<?> room : getRooms()) {
				room = room.resolveRandom(rand);
				
				if (!room.isValid()) {
					continue;
				}
				
				if (room.supportsKey())
					context.keyRooms.add(room);
				else if (room.supportsDoor())
					context.doorRooms.add(room);
				else if (room.getNumExits() == 0)
					context.endRooms.add(room);
				else
					context.contRooms.add(room);
			}
		}
		
		if (context.contRooms.isEmpty()) {
			AutoDungeons.LOGGER.error("No continuation rooms found in dungeon. Aborting spawn...");
			return new ArrayList<>();
		}
		
		// Genereate lobby/stair/etc. early and add thier boxes to aid in generation
		final List<DungeonRoomInstance> startingExtras = this.starting.generateExtraPieces(world, start, rand, instance);
		for (DungeonRoomInstance extra : startingExtras) {
			context.boundingBoxes.add(extra.getBounds());
		}
		
		final boolean supportsPuzzle = (!context.keyRooms.isEmpty() && !context.doorRooms.isEmpty());
		
		if (!supportsPuzzle) {
			// Signal to generation not to place a key door by clearing out pool of key doors dooms
			context.doorRooms.clear();
		}
		
		Path startPath = new Path(new DungeonRoomInstance(start, this.starting.getLobby(), false, false, instance, MakeNewRoomID(context))); // Note: false means starting won't ever have key
		
		startPath.generateChildren(context, pathLen + rand.nextInt(pathRand), ending.resolveRandom(rand), supportsPuzzle);
		
		addPuzzle(startPath, context);
		
		List<DungeonRoomInstance> ret = startPath.getInstances();
		ret.addAll(startingExtras);
		return ret;
	}
	
	private void makeSmallDoor(DungeonRoomInstance room, BlueprintLocation entry, RandomPoolGenerationContext context) {
		room.addSmallDoor(GetDoorAdjacent(entry, true));
	}
	
	private void addSmallKey(DungeonRoomInstance room, RandomPoolGenerationContext context) {
		room.addSmallKey();
	}
	
	private void addPuzzle(Path root, RandomPoolGenerationContext context) {
		// Puzzle algo is as follows:
		//   1) Before final ending room, put a LARGE door
		//   2) Somewhere else in dungeon (excluding ending or door rooms), put a LARGE key
		//   3) Let curKey be the room with LARGE key and curDoor be the same room.
		//   4) Let curPool be all rooms excluding the end room, LARGE door room, and curKey.
		//   5) Loop:
		//      6) Resolve common ancestor between curKey and curDoor
		//      7) IF ancestor is root, STOP
		//      8) Pick entry on path from common ancestor to root and create a SMALL door. Update curDoor to the room with this entry as an exit.
		//      9) Reduce curPool by removing all children of curDoor
		//     10) Pick random room from curPool and add a SMALL key. Update curKey to be this room.
		//     11) ENDLOOP (go back to 6)
		//
		// Note that steps 1 and 2 are done during initial generation but are validated here.
		
		// Find LARGE door and key rooms and verify both exist
		Path largeDoor = root.findChild(p -> p.hasLargeDoor);
		Path largeKey = root.findChild(p -> p.hasLargeKey);
		
		if (largeDoor == null || largeKey == null) {
			AutoDungeons.LOGGER.warn("Could not make puzzle in dungeon, as door and key rooms are not both present");
			return;
		} else {
			// #3
			Path curKey = largeKey;
			Path curDoor = largeKey;
			
			// #4
			Set<Path> curPool = new HashSet<>();
			root.addSelfAndChildren(curPool, p -> p.myRoom.getRoomTemplate().supportsTreasure());
			largeDoor.removeSelfAndChildren(curPool);
			largeKey.removeSelfAndChildren(curPool);
			if (curPool.isEmpty()) {
				AutoDungeons.LOGGER.warn("Could not make puzzle in dungeon, as first-pass pool of rooms was empty");
				return;
			}
			
			// Stats
			int loops = 0;
			int addedDoors = 0;
			int addedKeys = 0;
			
			// #5
			while (true) {
				loops++;
				
				// #6
				Path commonParent = curKey.getCommonParent(curDoor);
				// #7
				if (commonParent.isRoot()) {
					break;
				}
				
				// #8
				// Want to only go back 1 or 2 nodes to try and make more complex puzzles by default.
				// Do so by peeking and seeing if what comes after us is the root already or not
				final Path roomBeforeDoor;
				final BlueprintLocation doorEntry;
				
				final Path roomAfterDoor;
				Deque<Path> rootPath = commonParent.getRootPath();
				rootPath.removeLast(); // will be commonParent
				if (loops == 1 || context.rand.nextBoolean() || rootPath.peekLast().isRoot()) {
					// Either we rolled a 1, this is the large key room, or only possible place is 1 back (which will be root)
					roomAfterDoor = commonParent;
				} else {
					roomAfterDoor = rootPath.peekLast();
				}
				doorEntry = roomAfterDoor.myRoom.getEntry();
				roomBeforeDoor = roomAfterDoor.parent;
				
				makeSmallDoor(roomBeforeDoor.myRoom, doorEntry, context);
				curDoor = roomBeforeDoor;
				addedDoors++;
				
				// #9
				// Reduce curpool
				roomAfterDoor.removeSelfAndChildren(curPool);
				
				// #10 Pick new key location
				final Path newKeyRoom = JavaUtils.GetRandom(curPool, context.rand).orElse(root);
				addSmallKey(newKeyRoom.myRoom, context);
				curKey = newKeyRoom;
				addedKeys++;
			}
			
			AutoDungeons.LOGGER.debug("Generated dungeon puzzle in " + loops + " iterations with " + addedKeys + " keys and " + addedDoors + " doors");
		}
	}
	
	protected static class RandomPoolGenerationContext extends DungeonGenerationContext {
		public final List<IDungeonRoomRef<?>> endRooms;
		public final List<IDungeonRoomRef<?>> contRooms;
		public final List<IDungeonRoomRef<?>> keyRooms;
		public final List<IDungeonRoomRef<?>> doorRooms;
		public final Set<IDungeonRoomRef<?>> seenRooms;
		
		public RandomPoolGenerationContext(RandomPoolDungeon dungeon, RandomSource rand, DungeonInstance instance, LevelHeightAccessor levelheight) {
			super(dungeon, rand, instance, levelheight);
			this.endRooms = new ArrayList<>();
			this.contRooms = new ArrayList<>();
			this.keyRooms = new ArrayList<>();
			this.doorRooms = new ArrayList<>();
			this.seenRooms = new HashSet<>();
		}
	}
	
	private class Path {
		
		private final Path parent;
		private final List<Path> children;
		//private final Path parent;
		private boolean hasLargeKey; // whether this room itself has a large key
		private boolean hasLargeDoor; // Whether the room itself has an exit blocked by a large door
		
		private DungeonRoomInstance myRoom;
		
		public Path(Path parent) {
			this.parent = parent;
			this.children = new ArrayList<>();
		}
		
		public Path(DungeonRoomInstance startingRoom) {
			this((Path) null);
			this.myRoom = startingRoom;
		}
		
		public boolean isRoot() {
			return this.parent == null;
		}
		
		/**
		 * Gets all nodes on the way from this node to the root.
		 * Includes this node in the path.
		 * Path is a stack with the root at the top of the stack and itself at the base.
		 * @return
		 */
		protected Deque<Path> getRootPath() {
			Deque<Path> stack = new ArrayDeque<>(4);
			
			Path cur = this;
			while (true) {
				stack.push(cur);
				if (cur.isRoot()) {
					break;
				}
				cur = cur.parent;
			}
			return stack;
		}
		
		protected Path getCommonParent(Path other) {
			Deque<Path> myStack = this.getRootPath();
			Deque<Path> theirStack = other.getRootPath();
			
			// Find node before first divergence in the stacks
			Path lastCommon = myStack.pop();
			Validate.isTrue(lastCommon == theirStack.pop()); // Root should be first in both no matter what
			Validate.isTrue(lastCommon.isRoot());
			
			while (!myStack.isEmpty() && !theirStack.isEmpty()) {
				Path next = myStack.pop();
				if (next != theirStack.pop()) {
					break;
				}
				lastCommon = next;
			}
			
			return lastCommon;
		}
		
		protected void addSelfAndChildren(Collection<Path> paths, @Nullable Predicate<Path> filter) {
			if (filter == null || filter.test(this)) {
				paths.add(this);
			}
			for (Path child : this.children) {
				child.addSelfAndChildren(paths, filter);
			}
		}
		
		protected void removeSelfAndChildren(Collection<Path> paths) {
			paths.remove(this);
			for (Path child : this.children) {
				child.removeSelfAndChildren(paths);
			}
		}
		
		protected @Nullable Path findChild(Predicate<Path> filter) {
			if (filter.test(this)) {
				return this;
			}
			for (Path child : this.children) {
				Path foundChild = child.findChild(filter);
				if (foundChild != null) {
					return foundChild;
				}
			}
			return null;
		}
		
		protected @Nonnull IDungeonRoom pickRandomContRoom(RandomPoolGenerationContext context, BlueprintLocation entry, int remaining, @Nullable IRoomConstraint constraint) {
			if (constraint == null) constraint = t -> true;
			List<IDungeonRoom> eligibleRooms = context.contRooms.stream().filter(r -> !context.seenRooms.contains(r)).filter(r -> r.getRoomCost() <= remaining).filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
			if (eligibleRooms.isEmpty()) {
				// Relax uniqueness
				eligibleRooms = context.contRooms.stream().filter(r -> !r.getRoomID().equals(parent.myRoom.getRoomTemplate().getRoomID())).filter(r -> r.getRoomCost() <= remaining).filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
			}
			
			if (eligibleRooms.isEmpty()) {
				AutoDungeons.LOGGER.warn("Failed to find a cont room that fit. Picking a random one for start " + entry);
				return context.contRooms.get(context.rand.nextInt(context.contRooms.size()));
			}
			return eligibleRooms.get(context.rand.nextInt(eligibleRooms.size()));
		}
		
		protected @Nonnull IDungeonRoom pickRandomEndRoom(RandomPoolGenerationContext context, BlueprintLocation entry, @Nullable IRoomConstraint constraint) {
			if (context.endRooms.isEmpty()) {
				return getRooms().get(context.rand.nextInt(getRooms().size()));
			} else {
				if (constraint == null) constraint = t -> true;
				List<IDungeonRoom> eligibleRooms = context.endRooms.stream().filter(r -> !context.seenRooms.contains(r)).filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
				if (eligibleRooms.isEmpty()) {
					// Relax ...
					eligibleRooms = context.endRooms.stream().filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
				}
				if (eligibleRooms.isEmpty()) {
					AutoDungeons.LOGGER.warn("Failed to find an end room that fit. Picking a random one for start " + entry);
					return context.endRooms.get(context.rand.nextInt(context.endRooms.size()));
				}
				return eligibleRooms.get(context.rand.nextInt(eligibleRooms.size()));
			}
		}
		
		protected @Nonnull IDungeonRoom pickRandomKeyRoom(RandomPoolGenerationContext context, BlueprintLocation entry, @Nullable IRoomConstraint constraint) {
			if (constraint == null) constraint = t -> true;
			List<IDungeonRoom> eligibleRooms = context.keyRooms.stream().filter(r -> !context.seenRooms.contains(r)).filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
			if (eligibleRooms.isEmpty()) {
				// relax
				eligibleRooms = context.keyRooms.stream().filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
			}
			if (eligibleRooms.isEmpty()) {
				AutoDungeons.LOGGER.warn("Failed to find a key room that fit. Picking a random one for start " + entry);
				return context.keyRooms.get(context.rand.nextInt(context.keyRooms.size()));
			}
			return eligibleRooms.get(context.rand.nextInt(eligibleRooms.size()));
		}
		
		protected @Nonnull IDungeonRoom pickRandomDoorRoom(RandomPoolGenerationContext context, BlueprintLocation entry, int remaining, @Nullable IRoomConstraint constraint) {
			if (constraint == null) constraint = t -> true;
			List<IDungeonRoom> eligibleRooms = context.doorRooms.stream().filter(r -> !context.seenRooms.contains(r)).filter(r -> r.getRoomCost() <= remaining).filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
			if (eligibleRooms.isEmpty()) {
				eligibleRooms = context.doorRooms.stream().filter(r -> r.getRoomCost() <= remaining).filter(r -> RandomPoolDungeon.CheckRoomBounds(r, entry, context)).filter(constraint).collect(Collectors.toList());
			}
			if (eligibleRooms.isEmpty()) {
				AutoDungeons.LOGGER.warn("Failed to find a door room that fit. Picking a random one for start " + entry);
				return context.doorRooms.get(context.rand.nextInt(context.doorRooms.size()));
			}
			return eligibleRooms.get(context.rand.nextInt(eligibleRooms.size()));
		}
		
		// Fill out this path, including a room for this node and spawning any children that are needed.
		protected void generate(RandomPoolGenerationContext context, int remaining, BlueprintLocation entry, IDungeonExitData exitData, @Nullable IDungeonRoom ending, boolean hasKey) {
			Validate.isTrue(this.myRoom == null); // If room is already set, only generate children!
			
			/*
			 * 0) If remaining is 0, spawn end if we have it. Otherwise, if we
			 *    somehow still have the key, spawn a keyroom. Otherwise, try to
			 *    find a room that has 0 exists and spawn taht. Otherwise, spawn
			 *    whatever.
			 * 2) If we have a door or key, roll to spawn that. If we have both,
			 *    roll for key first. Otherwise place regular >0 door room.
			 */
			if (remaining <= 0) {
				// Terminal
				if (ending != null) {
					this.myRoom = new DungeonRoomInstance(entry, ending, false, false, context.instance, MakeNewRoomID(context));
				} else if (hasKey) {
					this.myRoom = new DungeonRoomInstance(entry, pickRandomKeyRoom(context, entry, exitData.getRoomConstraint()), true, false, context.instance, MakeNewRoomID(context));
					this.hasLargeKey = true;
				} else {
					this.myRoom = new DungeonRoomInstance(entry, pickRandomEndRoom(context, entry, exitData.getRoomConstraint()), false, false, context.instance, MakeNewRoomID(context));
				}
			} else {
				// If we have an ending and are about to terminate, get a door room.
				// Otherwise, do a regular cont room.
				
				// If we will need a key door, select that FIRST on every step to get a cost.
				// Then if there is still leftover remaining, generate a cont with that.
				if (ending != null && !context.doorRooms.isEmpty()) {
					IDungeonRoom doorRoom = pickRandomDoorRoom(context, entry, remaining, exitData.getRoomConstraint());
					if (doorRoom.getRoomCost() >= remaining) {
						// Has to be door room
						Validate.isTrue(!hasKey); // Never want to get here. A room with a door AND a key would suck.
						myRoom = new DungeonRoomInstance(entry, doorRoom, false, true, context.instance, MakeNewRoomID(context));
						this.hasLargeDoor = true;
					} else {
						myRoom = new DungeonRoomInstance(entry, pickRandomContRoom(context, entry, remaining - doorRoom.getRoomCost(), exitData.getRoomConstraint()),
								false, false, context.instance, MakeNewRoomID(context));
					}
				} else {
					myRoom = new DungeonRoomInstance(entry, pickRandomContRoom(context, entry, remaining, exitData.getRoomConstraint()), false, false, context.instance, MakeNewRoomID(context));
				}
				
				context.seenRooms.add(new DungeonRoomRef(myRoom.getRoomTemplate().getRoomID()));
				
				this.generateChildren(context, remaining - (myRoom.getRoomTemplate().getRoomCost()), ending, hasKey);
			}
		}
		
		// Fill out this path's children
		protected void generateChildren(RandomPoolGenerationContext context, int remaining, IDungeonRoom ending, boolean hasKey) {
			Validate.notNull(this.myRoom);
			// Add bounding box to context
			{
				final BoundingBox innerBounds = myRoom.getBounds();
				// Shrink to not include walls, if walls are allowed to be shared
//				innerBounds.offset(1, 1, 1);
//				innerBounds.maxX -= 2;
//				innerBounds.maxY -= 2;
//				innerBounds.maxZ -= 2;
				context.boundingBoxes.add(innerBounds);
			}
			
			// Select a subpath to have the ending or key
			int keyI = -1;
			int endI = -1;
			
			if (hasKey) {
				keyI = context.rand.nextInt(myRoom.getRoomTemplate().getNumExits());
			}
			if (ending != null) {
				endI = context.rand.nextInt(myRoom.getRoomTemplate().getNumExits());
			}
			
			if (keyI != -1 && endI != -1 && keyI == endI) {
				// Note: can still be equal if there's one exit, but then a future child will do this same thing
				// until eventually there are multiple exits.
				endI = (endI + 1) % myRoom.getRoomTemplate().getNumExits();
			}

			// Add subpaths based on doors
			final List<DungeonRoomExit> rawExits = myRoom.getRoomTemplate().getExits(myRoom.getEntry());
			final PriorityQueue<DungeonRoomExit> exits = new PriorityQueue<>(rawExits.size(), (a, b) -> b.data().getPriority() - a.data().getPriority());
			exits.addAll(rawExits);
			
			while (!exits.isEmpty()) {
				final DungeonRoomExit exit = exits.remove();
				Path path = new Path(this);
				IDungeonRoom inEnd = null;
				boolean childHasKey = false;
				
				if (endI == 0) {
					inEnd = ending; // just set to null again if we don't have one 
				}
				if (keyI == 0) {
					childHasKey = true;
				}
				
				// TODO evaluate making 'remaining' be random to be like 1-remaining
				path.generate(context, remaining, GetDoorAdjacent(exit.location(), false), exit.data(), inEnd, childHasKey);
				keyI -= 1;
				endI -= 1;
				this.children.add(path);
			}
		}
		
		public List<DungeonRoomInstance> getInstances() {
			return getInstances(new ArrayList<>());
		}
		
		public List<DungeonRoomInstance> getInstances(@Nonnull List<DungeonRoomInstance> list) {
			list.add(this.myRoom);
			
			for (Path child : this.children) {
				child.getInstances(list);
			}
			
			return list;
		}
	}
}
