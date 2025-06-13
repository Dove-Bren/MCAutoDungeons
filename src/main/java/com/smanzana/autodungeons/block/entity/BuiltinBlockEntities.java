package com.smanzana.autodungeons.block.entity;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.block.BuiltinBlocks;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.ObjectHolder;

@Mod.EventBusSubscriber(modid = AutoDungeons.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
@ObjectHolder(AutoDungeons.MODID)
public class BuiltinBlockEntities {
	
	private static final String ID_EXIT_BLOCKENT = "exit_block";
	private static final String ID_ENTRY_BLOCKENT = "entry_block";
	
	@ObjectHolder(ID_EXIT_BLOCKENT) public static BlockEntityType<ExitBlockEntity> exitBlock;
	@ObjectHolder(ID_ENTRY_BLOCKENT) public static BlockEntityType<EntryBlockEntity> entryBlock;
	
	private static void register(IForgeRegistry<BlockEntityType<?>> registry, BlockEntityType<?> type, String ID) {
		registry.register(type.setRegistryName(ID));
	}
	
	@SubscribeEvent
	public static void registerTileEntities(RegistryEvent.Register<BlockEntityType<?>> event) {
		final IForgeRegistry<BlockEntityType<?>> registry = event.getRegistry();
	
		register(registry, BlockEntityType.Builder.of(ExitBlockEntity::new, BuiltinBlocks.exitBlock).build(null), ID_EXIT_BLOCKENT);
		register(registry, BlockEntityType.Builder.of(EntryBlockEntity::new, BuiltinBlocks.entryBlock).build(null), ID_ENTRY_BLOCKENT);
	}

}
