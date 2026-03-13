package com.smanzana.autodungeons.block;

import java.util.function.Supplier;

import com.smanzana.autodungeons.AutoDungeons;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = AutoDungeons.MODID, bus = Bus.MOD)
public class BuiltinBlocks {
	
	public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, AutoDungeons.MODID);
	public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AutoDungeons.MODID);
	
	private static final String ID_ENTRY_BLOCK = "entry_block";
	private static final String ID_EXIT_BLOCK = "exit_block";
	
	public static final RegistryObject<EntryBlock> entryBlock = registerBlockWithItem(ID_ENTRY_BLOCK, EntryBlock::new);
	public static final RegistryObject<ExitBlock> exitBlock = registerBlockWithItem(ID_EXIT_BLOCK, ExitBlock::new);
	
	private static <T extends Block> RegistryObject<T> registerBlockWithItem(String id, Supplier<T> block, Supplier<Item.Properties> itemProps) {
		RegistryObject<T> registeredBlock = BLOCKS.register(id, block);
		ITEMS.register(id, () -> new BlockItem(registeredBlock.get(), itemProps.get()));
		return registeredBlock;
	}
	
	private static <T extends Block> RegistryObject<T> registerBlockWithItem(String id, Supplier<T> block) {
		return registerBlockWithItem(id, block, () -> new Item.Properties());
	}
	
	@SubscribeEvent
	public static final void onCreativeTabBuild(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
			event.accept(entryBlock);
			event.accept(exitBlock);
		}
	}
}
