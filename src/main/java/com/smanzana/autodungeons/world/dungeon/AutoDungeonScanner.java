package com.smanzana.autodungeons.world.dungeon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.google.common.collect.ImmutableSet;
import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.api.block.IExitMarker;
import com.smanzana.autodungeons.api.block.scan.IRoomBoundary;
import com.smanzana.autodungeons.api.block.scan.IRoomBridge;
import com.smanzana.autodungeons.api.block.scan.IRoomPartition;
import com.smanzana.autodungeons.api.world.IDungeonExitData;
import com.smanzana.autodungeons.block.BuiltinBlocks;
import com.smanzana.autodungeons.block.DirectionalPlaceholderBlock;
import com.smanzana.autodungeons.util.WorldUtil;
import com.smanzana.autodungeons.util.WorldUtil.IBlockWalker;
import com.smanzana.autodungeons.world.blueprints.Blueprint;
import com.smanzana.autodungeons.world.blueprints.BlueprintBlock;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.room.DungeonExitData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Dev-time utility that automatically breaks a player-made large structure into multiple structure pieces in the form of dungeon rooms.
 * Uses @link IRoomPartition markers to denote rooms.
 */
public final class AutoDungeonScanner {
	
	private static final record FutureStart(BlueprintLocation start, int id) {}
	
	public static final record ScannedRoomRecord(Blueprint blueprint, String roomName, @Nullable String displayName, String roomTag) {};

	private static final class ScanContext {
		
		public final String name;
		public final @Nullable String defaultDisplayName;
		private final List<ScannedRoomRecord> rooms;
		private final List<BoundingBox> existingBounds;
		private final List<FutureStart> nextStarts;
		private final List<Set<BlockPos>> existingOverlapMap; // actual huge set of blocks captured across all rooms. Bounds checking is simpler.
		
		public int nextRoomID = 1;
		
		protected ScanContext(BlueprintLocation start, String name, @Nullable String defaultDisplayName) {
			this.name = name;
			this.defaultDisplayName = defaultDisplayName;
			existingBounds = new ArrayList<>();
			nextStarts = new ArrayList<>();
			rooms = new ArrayList<>();
			existingOverlapMap = new ArrayList<>();
			
			nextStarts.add(new FutureStart(start, -1));
		}
		
		protected final boolean alreadyInBounds(BlockPos pos) {
			for (BoundingBox box : existingBounds) {
				if (box.isInside(pos)) {
					for (Set<BlockPos> overlap : existingOverlapMap) {
						if (overlap.contains(pos)) {
							return true;
						}
					}
				}
			}
			return false;
		}
		
		protected final int addFutureStart(BlueprintLocation entry) {
			final int id = nextRoomID++;
			this.nextStarts.add(new FutureStart(entry, id));
			return id;
		}
		
		protected final void addRoom(String roomID, @Nullable String displayName, Blueprint roomBlueprint, BoundingBox bounds, Set<BlockPos> overlapSet) {
			this.existingBounds.add(bounds);
			this.existingOverlapMap.add(overlapSet);
			this.rooms.add(new ScannedRoomRecord(roomBlueprint, this.name + "/" + roomID, displayName, roomID));
		}
		
		
		public final @Nullable RoomBuilder startNextRoom() {
			// pop next starts from the end, making an ew builder for first thing that is valid
			while (!nextStarts.isEmpty()) {
				var start = nextStarts.remove(nextStarts.size() - 1);
				if (this.alreadyInBounds(start.start.getPos())) {
					AutoDungeons.LOGGER.info("Skipping room %d starting at %s since it appears to already be captured".formatted(start.id, start.start));
					continue;
				}
				return new RoomBuilder(start, this);
			}
			return null;
		}
		
		public final List<ScannedRoomRecord> getRooms() {
			return this.rooms;
		}
	}
	
	private static final class RoomBuilder implements IBlockWalker {
		
		private final FutureStart start;
		private final ScanContext context;
		private int minWorldX, minWorldY, minWorldZ;
		private int maxWorldX, maxWorldY, maxWorldZ;
		private final Map<BlockPos, BlueprintBlock> regionBlocks;
		private String displayName;
		
		public RoomBuilder(FutureStart start, ScanContext context) {
			this.start = start;
			this.context = context;
			this.regionBlocks = new HashMap<>(1024 * 1024);
			minWorldX = minWorldY = minWorldZ = Integer.MAX_VALUE;
			maxWorldX = maxWorldY = maxWorldZ = Integer.MIN_VALUE;
			this.displayName = context.defaultDisplayName;
		}
		
		public void capture(BlockGetter level) {
			WorldUtil.WalkConnectedBlocks(level, start.start().getPos(), this, 100000);
		}
		
		protected static final String makeRoomName(ScanContext context, int roomID) {
			if (roomID == -1) {
				return "%s_start".formatted(context.name);
			}
			return "%s_%d".formatted(context.name, roomID);
		}
		
		protected BlueprintBlock wrapExit(BlockState wrappedState, @Nullable CompoundTag blockEntData, Direction facing, int otherRoomID) {
			final String otherRoomTag = makeRoomName(context, otherRoomID);
			final DungeonExitData data = new DungeonExitData(otherRoomTag, 0, wrappedState, blockEntData);
			BlockState exitState = BuiltinBlocks.exitBlock.get().defaultBlockState().setValue(DirectionalPlaceholderBlock.FACING, facing);
			return BlueprintBlock.getBlueprintBlock(exitState, BuiltinBlocks.exitBlock.get().forgeExitWrapperData(data));
		}
		
		protected boolean shouldWrapInExit(BlockGetter level, BlockPos worldPos, BlockState state, @Nullable BlockEntity ent) {
			if (!isPartition(state, worldPos)) {
				return false;
			}
			
			// check if already connected via another neighboring exit block
			if (partitionAlreadyConnected(level, state, worldPos)) {
				return false;
			}
			
			// Check if it would lead us to something that's already in our greater bounding boxes (circular room doors)
			final BlueprintLocation partitionLocation = this.getPartition(worldPos, state);
			final BlueprintLocation matchedLocation = this.getMatchedEntry(partitionLocation);
			if (regionBlocks.containsKey(matchedLocation.getPos()) || context.alreadyInBounds(matchedLocation.getPos())) {
				return false;
			}
			
			return true;
		}
		
		protected void recordBlock(BlockGetter level, BlockPos worldPos, BlockState state, @Nullable BlockEntity ent) {
			BlueprintBlock block;
			if (shouldWrapInExit(level, worldPos, state, ent)) {
				final BlueprintLocation partitionLocation = this.getPartition(worldPos, state);
				final int otherRoomID = context.addFutureStart(this.getMatchedEntry(partitionLocation));
				
				final BlockState replaceState;
				final @Nullable CompoundTag replaceTag;
				if (state.getBlock() instanceof IExitMarker) {
					// For exits, collapse in this step
					final CompoundTag entTag = ent != null ? ent.saveWithId() : null;
					final IDungeonExitData data = ((IExitMarker) state.getBlock()).getExitData(state, entTag);
					replaceState = data.getReplacementState();
					replaceTag = data.getReplacementTag();
				} else {
					replaceState = state;
					replaceTag = ent != null ? ent.saveWithId() : null;
				}
				
				block = wrapExit(replaceState, replaceTag, partitionLocation.getFacing(), otherRoomID);
			} else {
				if (state.getBlock() instanceof IExitMarker) {
					final CompoundTag entTag = ent.saveWithId();
					IDungeonExitData data = ((IExitMarker) state.getBlock()).getExitData(state, entTag);
					block = BlueprintBlock.getBlueprintBlock(data.getReplacementState(), null);
				} else {
					block = BlueprintBlock.getBlueprintBlock(state, ent == null ? null : ent.saveWithId()); // leaving out x,y,z metadata
				}
			}
			this.regionBlocks.put(worldPos, block);
			maxWorldX = Math.max(maxWorldX, worldPos.getX());
			maxWorldY = Math.max(maxWorldY, worldPos.getY());
			maxWorldZ = Math.max(maxWorldZ, worldPos.getZ());
			minWorldX = Math.min(minWorldX, worldPos.getX());
			minWorldY = Math.min(minWorldY, worldPos.getY());
			minWorldZ = Math.min(minWorldZ, worldPos.getZ());
			
			// TODO: have some way for rooms to specify their display name
		}
		
		protected boolean isBoundary(BlockState state, BlockGetter level, BlockPos pos) {
			if (state.getBlock() instanceof IRoomBoundary boundary) {
				// let block tell us
				return boundary.isBoundary(state);
			}
			
			// Default processing
			return (state.canOcclude() && state.isCollisionShapeFullBlock(level, pos))
					|| state.is(Blocks.STRUCTURE_VOID);
		}
		
		protected boolean isPartition(BlockState state, BlockPos pos) {
			return state.getBlock() instanceof IRoomPartition partition
					&& partition.isPartition(state) // this specific state counts as an exit
					;
					
		}
		
		protected boolean partitionAlreadyConnected(BlockGetter level, BlockState state, BlockPos pos) {
			// Start a mini scan for all connected states and see if they are already in block map
			boolean[] found = {false};
			IBlockWalker walker = new IBlockWalker() {

				@Override
				public boolean canVisit(BlockGetter world, BlockPos startPos, BlockState startState, BlockPos pos,
						BlockState walkState, int distance) {
					return walkState == startState
							|| walkState.getBlock() instanceof IRoomPartition; // collapse into other partitions even if
													// block state doesn't match.
													// I considered checking if block was the same...
				}

				@Override
				public IBlockWalker.WalkResult walk(BlockGetter world, BlockPos startPos, BlockState startState, BlockPos pos,
						BlockState walkState, int distance, int walkCount, Consumer<BlockPos> addBlock) {
					if (regionBlocks.containsKey(pos)) {
						found[0] = true;
						return IBlockWalker.WalkResult.ABORT; // stop iterating; we found one
					}
					return IBlockWalker.WalkResult.CONTINUE;
				}
				
			};
			WorldUtil.WalkConnectedBlocks(level, pos, walker, 64);
			return found[0];
		}
		
		protected BlueprintLocation getPartition(BlockPos worldPos, BlockState state) {
			return new BlueprintLocation(worldPos, ((IRoomPartition) state.getBlock()).getFacing(state));
		}
		
		protected BlueprintLocation getMatchedEntry(BlueprintLocation parition) {
			return new BlueprintLocation(parition.getPos().relative(parition.getFacing().getOpposite()), parition.getFacing());
		}
		
		public BoundingBox determineBounds() {
			return new BoundingBox(minWorldX, minWorldY, minWorldZ, maxWorldX, maxWorldY, maxWorldZ);
		}
		
		protected BlueprintBlock[] collapseRegion(BoundingBox bounds) {
			final int blockCount = bounds.getXSpan() * bounds.getYSpan() * bounds.getZSpan(); // includes the +1 since 0->0 is 1 block
			BlueprintBlock[] blocks = new BlueprintBlock[blockCount];
			final Vec3i dimensions = new Vec3i(bounds.getXSpan(), bounds.getYSpan(), bounds.getZSpan());
			
			Arrays.fill(blocks, BlueprintBlock.Void);
			
			// Iterate region saved blocks
			// Using an iterator and destroying to try and ease memory requirements, and since it's a hashmap I don't
			// think it'll cause any resizing and take a lot of time
			var iter = regionBlocks.entrySet().iterator();
			while (iter.hasNext()) {
				var entry = iter.next();
				
				final BlockPos worldPos = entry.getKey();
				final BlueprintBlock block = entry.getValue();
				entry.setValue(null); // remove reference
				//iter.remove(); dont remove, because key set is used later
				
				// Don't bother checking that position is within bounds, since the array access
				// will bounds check since it's Java anyways and crash there.
				
				// determine position in 1d array based on saved position.
				// This has to match blueprint code.
				// it is x, then y, then z. So with length [5, 5, 5] and pos (1, 2, 3) -> (1 * 5 * 5) + (2 * 5) + (3)
				// The relvant code from Blueprint is:
				// final int bIndex = (x * dimensions.getY() * dimensions.getZ())
				// + (y * dimensions.getZ())
				// + z;
				final int x = worldPos.getX() - bounds.minX();
				final int y = worldPos.getY() - bounds.minY();
				final int z = worldPos.getZ() - bounds.minZ();
				final int arrayIdx = (x * dimensions.getY() * dimensions.getZ())
						+ (y * dimensions.getZ())
						+ z;
				
				blocks[arrayIdx] = block;
			}
			
			return blocks;
		}
		
		public Blueprint build() {
			BoundingBox bounds = determineBounds();
			
			// start's position is world space, but we need relative to the bounds
			BlockPos adjustedStartPos = start.start().getPos().offset(-bounds.minX(), -bounds.minY(), -bounds.minZ());
			BlueprintLocation adjustedStart = new BlueprintLocation(adjustedStartPos, start.start().getFacing());
			BlockPos dims = new BlockPos(bounds.getXSpan(), bounds.getYSpan(), bounds.getZSpan());
			
			// Collapse region blocks into a 1d array
			BlueprintBlock[] blocks = collapseRegion(bounds);
			
			final Blueprint blueprint = new Blueprint(dims, blocks, adjustedStart);
			context.addRoom(makeRoomName(context, start.id), displayName, blueprint, bounds, ImmutableSet.copyOf(regionBlocks.keySet()));
			regionBlocks.clear();
			return  blueprint;
		}

		@Override
		public boolean canVisit(BlockGetter world, BlockPos startPos, BlockState startState, BlockPos pos,
				BlockState state, int distance) {
			// If already part of another room, skip
			if (context.alreadyInBounds(pos)) {
				return false;
			}
			
			return true;
		}

		@Override
		public IBlockWalker.WalkResult walk(BlockGetter world, BlockPos startPos, BlockState startState, BlockPos pos, BlockState state,
				int distance, int walkCount, Consumer<BlockPos> addBlock) {
			// sanity check distance
			if (distance > 200) {
				AutoDungeons.LOGGER.error("Attempted to walk block larger than 200 blocks from start of scan. Ignoring!");
				throw new RuntimeException("Attempted to walk block larger than 200 blocks from start of scan. Ignoring!");
				//return IBlockWalker.WalkResult.ABORT;
			}
			if (walkCount != 0 && walkCount % 10000 == 0) {
				AutoDungeons.LOGGER.info("Walked %d blocks while scanning room %d".formatted(walkCount, start.id));
			} else if (walkCount == (100000) - 1) { // cap
				AutoDungeons.LOGGER.warn("Walked up to the cap number of blocks. Saved room %d is probably incomplete".formatted(start.id));
			}
			
			final @Nullable BlockEntity blockEntity = world.getBlockEntity(pos);
			this.recordBlock(world, pos, state, blockEntity);
			
			// Add any 'bridged' locations, if applicable (and not first block, as capture convenience)
			if (distance != 0 && state.getBlock() instanceof IRoomBridge bridge && bridge.isBridge(state)) {
				bridge.visitBridge(world, state, pos, blockEntity, addBlock);
			}
			
			if (this.isBoundary(state, world, pos)) {
				// Stop at boundaries after recording them
				return IBlockWalker.WalkResult.CONTINUE_NO_EXPAND;
			} else if (this.isPartition(state, pos)) {
				// Don't auto expand on exits, but do capture orthogonal to exit direction
				Direction exitFacing = ((IRoomPartition) state.getBlock()).getFacing(state);
				for (Direction tryDir : Direction.values()) {
					if (tryDir == exitFacing || tryDir == exitFacing.getOpposite()) {
						continue;
					}
					addBlock.accept(pos.relative(tryDir));
				}
				return IBlockWalker.WalkResult.CONTINUE_NO_EXPAND;
			}
			// else capture normal block
			
			return IBlockWalker.WalkResult.CONTINUE;
		}
	}
	
	/**
	 * Test function that just does a single room scan and returns the raw blueprint.
	 * Intended as an aid to me as I develop this, so use at your own risk!
	 * @param world
	 * @param startPos
	 * @param name
	 * @return
	 */
	public static final Blueprint ScanSingleRoom(BlockGetter world, BlockPos startPos, String name, @Nullable String defaultDisplayName) {
		ScanContext context = new ScanContext(new BlueprintLocation(startPos, Direction.NORTH), name, defaultDisplayName);
		RoomBuilder capture = context.startNextRoom();
		
		System.out.println("Capturing room starting at %s".formatted(startPos));
		capture.capture(world);
		
		System.out.println("Discovered bounds %s".formatted(capture.determineBounds()));
		
		return capture.build();
	}
	
	/**
	 * 
	 * @param world
	 * @param startPos
	 * @param name
	 * @return
	 */
	public static final List<ScannedRoomRecord> ScanDungeon(BlockGetter world, BlockPos startPos, String name, @Nullable String defaultDisplayName) {
		ScanContext context = new ScanContext(new BlueprintLocation(startPos, Direction.NORTH), name, defaultDisplayName);
		RoomBuilder capture = context.startNextRoom();
		
		while (capture != null) {
			System.out.println("Capturing room %d starting at %s".formatted(capture.start.id, capture.start.start));
			capture.capture(world);
			
			System.out.println("Discovered bounds %s".formatted(capture.determineBounds()));
			
			capture.build();
			
			capture = context.startNextRoom();
		}
		
		return context.getRooms();
	}
	
}
