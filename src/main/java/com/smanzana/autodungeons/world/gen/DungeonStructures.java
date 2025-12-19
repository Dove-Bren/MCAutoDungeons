package com.smanzana.autodungeons.world.gen;

import com.smanzana.autodungeons.AutoDungeons;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class DungeonStructures {
	
	// No types to register, since that's the implementing mod's job
	
	public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, AutoDungeons.MODID);
	
	public static final RegistryObject<StructurePieceType> DungeonPiece = PIECES.register(DungeonStructure.DungeonPieceSerializer.PIECE_ID, () -> DungeonStructure.DungeonPieceSerializer.instance);
}
