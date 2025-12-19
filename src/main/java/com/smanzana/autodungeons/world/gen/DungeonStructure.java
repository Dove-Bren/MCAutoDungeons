package com.smanzana.autodungeons.world.gen;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.util.WorldUtil;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.Dungeon;
import com.smanzana.autodungeons.world.dungeon.DungeonInstance;
import com.smanzana.autodungeons.world.dungeon.DungeonRecord;
import com.smanzana.autodungeons.world.dungeon.DungeonRoomInstance;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.StructureTemplateType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public abstract class DungeonStructure extends Structure {
	
	protected final Dungeon dungeon;
	
	public DungeonStructure(Dungeon dungeon, Structure.StructureSettings settings) {
		super(settings);
		this.dungeon = dungeon;
	}
	
	public Dungeon getDungeon() {
		return this.dungeon;
	}
	
	/**
	 * Generation stage for when to generate the structure. there are 10 stages you can pick from!
	 * This surface structure stage places the structure before plants and ores are generated.
	 */
	@Override
	public GenerationStep.Decoration step() {
		return GenerationStep.Decoration.SURFACE_STRUCTURES;
	}
	
	@Override
	public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		WorldgenRandom random = context.random();
		random.setLargeFeatureSeed(context.seed(), context.chunkPos().x, context.chunkPos().z);
		
		final WorldGenerationContext genContext = new WorldGenerationContext(context.chunkGenerator(), context.heightAccessor());
		HeightProvider height = dungeon.getSpawnHeight(genContext);
		
		final int y = height.sample(random, genContext);
		BlockPos innerChunkOffset = dungeon.getSpawnChunkPos(genContext);
		
		if (innerChunkOffset == null) {
			innerChunkOffset = BlockPos.ZERO;
		} else if (innerChunkOffset.getX() < 0 || innerChunkOffset.getX() >= 16 || innerChunkOffset.getZ() < 0 || innerChunkOffset.getZ() >= 16) {
			throw new IllegalArgumentException("Dungeon returned offset that is outside chunk boundaries");
		}
		
		final int x = (context.chunkPos().x * 16) + innerChunkOffset.getX();
		final int z = (context.chunkPos().z * 16) + innerChunkOffset.getZ();
		
		final BlockPos originPos = new BlockPos(x, y, z);
		
		return Optional.of(new Structure.GenerationStub(originPos, (c) -> generateDungeonPieces(c, context, originPos, this.dungeon)));
	}
	
	public static final @Nullable <T extends DungeonStructure> DungeonRecord GetDungeonAt(ServerLevel world, BlockPos at, DungeonStructure structure) {
		// Would like to consider using GetContainingStructure() and use the start, but the start can't carry instance info through a write/read.
		StructurePiece piece = WorldUtil.GetContainingStructurePiece(world, at, structure);
		if (piece != null && piece instanceof DungeonPiece) {
			DungeonPiece dungeonPiece = ((DungeonPiece) piece);
			return new DungeonRecord(structure.getDungeon(), dungeonPiece.instance.getDungeonInstance(), dungeonPiece.instance);
		}
		return null;
	}
	
	
	public static final @Nullable DungeonRecord GetDungeonAt(ServerLevel world, BlockPos at) {
		List<DungeonStructure> dungeonStructures = world.structureManager().getAllStructuresAt(at).keySet().stream().filter(s -> s instanceof DungeonStructure).map(s -> (DungeonStructure) s).collect(Collectors.toList());
		for (var structure : dungeonStructures) {
			@Nullable DungeonRecord record = GetDungeonAt(world, at, structure);
			if (record != null) {
				return record;
			}
		}
		return null;
	}
	
	protected static void generateDungeonPieces(StructurePiecesBuilder builder, GenerationContext context, BlockPos originPos, Dungeon dungeon) {
		
		
		final DungeonInstance instance = DungeonInstance.Random(dungeon, context.random());
		final Direction startDirection = dungeon.getSpawnRotation(context, context.random());
		final BlueprintLocation start = new BlueprintLocation(originPos, startDirection);
		List<DungeonRoomInstance> instances = dungeon.generate((type, cx, cz) -> context.chunkGenerator().getBaseHeight(cx, cz, type, context.heightAccessor(), context.randomState()), context.heightAccessor(), start, instance, context.random());
		
		for (DungeonRoomInstance inst : instances) {
			//pieces.add(new DungeonPiece(instance));
			builder.addPiece(new DungeonPiece(inst));
		}
		
		//this.calculateBoundingBox();
	}
	
	public static class DungeonPiece extends StructurePiece {
		
		protected final DungeonRoomInstance instance;
		
		public DungeonPiece(DungeonRoomInstance instance) {
			super(DungeonStructures.DungeonPiece.get(), 0, instance.getBounds());
			this.instance = instance;
		}
		
		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tagCompound) { // Note: Actually "WRITE" !!!
			DungeonPieceSerializer.write(this, tagCompound);
		}
		
		@Override
		public void postProcess(WorldGenLevel worldIn, StructureManager manager, ChunkGenerator chunkGen,
				RandomSource randomIn, BoundingBox structureBoundingBoxIn,
				ChunkPos chunkPosIn, BlockPos something) {
			
			instance.spawn(worldIn, structureBoundingBoxIn);
		}
		
	}
	
	public static class DungeonPieceSerializer implements StructureTemplateType {
		
		public static final String PIECE_ID = "dungeonpiecedynamic";
		public static final DungeonPieceSerializer instance = new DungeonPieceSerializer();
		
		private static final String NBT_DATA = "autodungeondata";

		@Override
		public DungeonPiece load(StructureTemplateManager context, CompoundTag tag) {
			final CompoundTag subTag = tag.getCompound(NBT_DATA);
			DungeonRoomInstance instance = DungeonRoomInstance.fromNBT(subTag);
			return new DungeonPiece(instance);
		}
		
		public static void write(DungeonPiece piece, CompoundTag tagCompound) {
			tagCompound.put(NBT_DATA, piece.instance.toNBT(null));
		}
	}
}
