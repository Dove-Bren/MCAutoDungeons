package com.smanzana.autodungeons.block.entity;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.block.BuiltinBlocks;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class BuiltinBlockEntities {
	
	public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AutoDungeons.MODID);
	
	private static final String ID_EXIT_BLOCKENT = "exit_block";
	private static final String ID_ENTRY_BLOCKENT = "entry_block";
	
	public static final RegistryObject<BlockEntityType<ExitBlockEntity>> exitBlock = REGISTER.register(ID_EXIT_BLOCKENT, () -> BlockEntityType.Builder.of(ExitBlockEntity::new, BuiltinBlocks.exitBlock.get()).build(null));
	public static final RegistryObject<BlockEntityType<EntryBlockEntity>> entryBlock = REGISTER.register(ID_ENTRY_BLOCKENT, () -> BlockEntityType.Builder.of(EntryBlockEntity::new, BuiltinBlocks.entryBlock.get()).build(null));
}
