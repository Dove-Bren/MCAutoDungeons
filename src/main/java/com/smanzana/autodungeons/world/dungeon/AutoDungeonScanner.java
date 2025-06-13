package com.smanzana.autodungeons.world.dungeon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.api.block.IExitMarker;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Dev-time utility that automatically breaks a player-made large structure into multiple structure pieces in the form of dungeon rooms.
 * Uses @link IRoomPartition markers to denote rooms.
 */
public final class AutoDungeonScanner {
	
	private static final record FutureStart(BlueprintLocation start, int id) {}
	
	public static final record ScannedRoomRecord(Blueprint blueprint, String roomName, String roomTag) {};

	private static final class ScanContext {
		
		public final String name;
		private final List<ScannedRoomRecord> rooms;
		private final List<BoundingBox> existingBounds;
		private final List<FutureStart> nextStarts;
		
		public int nextRoomID = 1;
		
		protected ScanContext(BlueprintLocation start, String name) {
			this.name = name;
			existingBounds = new ArrayList<>();
			nextStarts = new ArrayList<>();
			rooms = new ArrayList<>();
			
			nextStarts.add(new FutureStart(start, -1));
		}
		
		protected final boolean alreadyInBounds(BlockPos pos) {
			for (BoundingBox box : existingBounds) {
				if (box.isInside(pos)) {
					return true;
				}
			}
			return false;
		}
		
		protected final int addFutureStart(BlueprintLocation entry) {
			final int id = nextRoomID++;
			this.nextStarts.add(new FutureStart(entry, id));
			return id;
		}
		
		protected final void addRoom(String roomID, Blueprint roomBlueprint, BoundingBox bounds) {
			this.existingBounds.add(bounds);
			this.rooms.add(new ScannedRoomRecord(roomBlueprint, this.name + "/" + roomID, roomID));
		}
		
		
		public final @Nullable RoomBuilder startNextRoom() {
			// pop next starts from the end, making an ew builder for first thing that is valid
			while (!nextStarts.isEmpty()) {
				var start = nextStarts.remove(nextStarts.size() - 1);
				if (this.alreadyInBounds(start.start.getPos())) {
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
		
		public RoomBuilder(FutureStart start, ScanContext context) {
			this.start = start;
			this.context = context;
			this.regionBlocks = new HashMap<>(1024 * 1024);
			minWorldX = minWorldY = minWorldZ = Integer.MAX_VALUE;
			maxWorldX = maxWorldY = maxWorldZ = Integer.MIN_VALUE;
		}
		
		public void capture(BlockGetter level) {
			WorldUtil.WalkConnectedBlocks(level, start.start().getPos(), this, 1024 * 1024 * 1024);
		}
		
		protected static final String makeRoomName(ScanContext context, int roomID) {
			if (roomID == -1) {
				return "%s_start".formatted(context.name);
			}
			return "%s_%d".formatted(context.name, roomID);
		}
		
		protected boolean shouldMakeEntry() {
			int unused; // remove, since the ID data is stored on room record and not entry?
			return false;// start.id >= 0;
		}
		
		protected BlueprintBlock wrapEntry(BlockState wrappedState, Direction facing) {
			BlockState entryState = BuiltinBlocks.entryBlock.defaultBlockState().setValue(DirectionalPlaceholderBlock.FACING, facing);
			return BlueprintBlock.getBlueprintBlock(entryState, BuiltinBlocks.entryBlock.forgeEntryWrapperData(wrappedState));
		}
		
		protected BlueprintBlock wrapExit(BlockState wrappedState, Direction facing, int otherRoomID) {
			final String otherRoomTag = makeRoomName(context, otherRoomID);
			final DungeonExitData data = new DungeonExitData(otherRoomTag, 0, wrappedState);
			BlockState exitState = BuiltinBlocks.exitBlock.defaultBlockState().setValue(DirectionalPlaceholderBlock.FACING, facing);
			return BlueprintBlock.getBlueprintBlock(exitState, BuiltinBlocks.exitBlock.forgeExitWrapperData(data));
		}
		
		protected void recordBlock(BlockPos worldPos, BlockState state, @Nullable BlockEntity ent) {
			BlueprintBlock block;
			if (shouldMakeEntry() && worldPos.equals(start.start().getPos())) {
				assert(ent == null);
				block = wrapEntry(state, start.start().getFacing());
			} else if (isExit(state)) {
				final BlueprintLocation exitLocation = this.getExit(worldPos, state);
				final int otherRoomID = context.addFutureStart(this.getMatchedEntry(exitLocation));
				block = wrapExit(state, exitLocation.getFacing(), otherRoomID);
			} else {
				block = BlueprintBlock.getBlueprintBlock(state, ent == null ? null : ent.saveWithId()); // leaving out x,y,z metadata
			}
			this.regionBlocks.put(worldPos, block);
			maxWorldX = Math.max(maxWorldX, worldPos.getX());
			maxWorldY = Math.max(maxWorldY, worldPos.getY());
			maxWorldZ = Math.max(maxWorldZ, worldPos.getZ());
			minWorldX = Math.min(minWorldX, worldPos.getX());
			minWorldY = Math.min(minWorldY, worldPos.getY());
			minWorldZ = Math.min(minWorldZ, worldPos.getZ());
		}
		
		protected boolean isBoundary(BlockState state, BlockGetter level, BlockPos pos) {
			return state.canOcclude() && state.isCollisionShapeFullBlock(level, pos);
		}
		
		protected boolean isExit(BlockState state) {
			int unused; // should check direction in here
			return state.getBlock() instanceof IExitMarker exit
					&& exit.isExit(state);
					
		}
		
		protected BlueprintLocation getExit(BlockPos worldPos, BlockState state) {
			return new BlueprintLocation(worldPos, ((IExitMarker) state.getBlock()).getFacing(state));
		}
		
		protected BlueprintLocation getMatchedEntry(BlueprintLocation exit) {
			return new BlueprintLocation(exit.getPos().relative(exit.getFacing().getOpposite()), exit.getFacing().getOpposite()); // opposite direction?
		}
		
		public BoundingBox determineBounds() {
			return new BoundingBox(minWorldX, minWorldY, minWorldZ, maxWorldX, maxWorldY, maxWorldZ);
		}
		
		protected BlueprintBlock[] collapseRegion(BoundingBox bounds) {
			final int blockCount = bounds.getXSpan() * bounds.getYSpan() * bounds.getZSpan(); // includes the +1 since 0->0 is 1 block
			BlueprintBlock[] blocks = new BlueprintBlock[blockCount];
			final Vec3i dimensions = new Vec3i(bounds.getXSpan(), bounds.getYSpan(), bounds.getZSpan());
			
			Arrays.fill(blocks, BlueprintBlock.Air);
			
			// Iterate region saved blocks
			// Using an iterator and destroying to try and ease memory requirements, and since it's a hashmap I don't
			// think it'll cause any resizing and take a lot of time
			var iter = regionBlocks.entrySet().iterator();
			while (iter.hasNext()) {
				var entry = iter.next();
				
				final BlockPos worldPos = entry.getKey();
				final BlueprintBlock block = entry.getValue();
				iter.remove();
				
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
			context.addRoom(makeRoomName(context, start.id), blueprint, bounds);
			return  blueprint;
		}

		@Override
		public boolean canVisit(BlockGetter world, BlockPos startPos, BlockState startState, BlockPos pos,
				BlockState state, int distance) {
			// If already part of another room, skip
			if (context.alreadyInBounds(pos)) {
				return false;
			}
			
			if (this.isBoundary(state, world, pos) || this.isExit(state)) {
				// going to return false, but want to capture it as a boundary block/exit
				this.recordBlock(pos, state, world.getBlockEntity(pos));
				return false;
			}
			return true;
		}

		@Override
		public boolean walk(BlockGetter world, BlockPos startPos, BlockState startState, BlockPos pos, BlockState state,
				int distance, int walkCount) {
			this.recordBlock(pos, state, world.getBlockEntity(pos));
			return false; // false means keep walking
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
	public static final Blueprint ScanSingleRoom(BlockGetter world, BlockPos startPos, String name) {
		ScanContext context = new ScanContext(new BlueprintLocation(startPos, Direction.NORTH), name);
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
	public static final List<ScannedRoomRecord> ScanDungeon(BlockGetter world, BlockPos startPos, String name) {
		ScanContext context = new ScanContext(new BlueprintLocation(startPos, Direction.NORTH), name);
		RoomBuilder capture = context.startNextRoom();
		
		while (capture != null) {
			System.out.println("Capturing room starting at %s".formatted(startPos));
			capture.capture(world);
			
			System.out.println("Discovered bounds %s".formatted(capture.determineBounds()));
			
			capture.build();
			
			capture = context.startNextRoom();
		}
		
		return context.getRooms();
	}
	
}
