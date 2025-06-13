package com.smanzana.autodungeons.world.dungeon;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoomRef.DungeonRoomRef;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.IForgeRegistry;

@Mod.EventBusSubscriber(modid = AutoDungeons.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TestDungeon extends StaticDungeon {
	
	private static final ResourceLocation ID_TEST_DUNGEON = new ResourceLocation(AutoDungeons.MODID, "test_dungeon");
	private static final ResourceLocation ID_TEST_DUNGEON_START = new ResourceLocation(AutoDungeons.MODID, "testdungeon/testdungeon_start");
	
	private static final DungeonRoomRef RefTestDungeonStart = new DungeonRoomRef(ID_TEST_DUNGEON_START);
	
	public static Dungeon DUNGEON = new TestDungeon();
	
	@SubscribeEvent
	public static final void onRoomRegistration(RegistryEvent.Register<Dungeon> event) {
		final IForgeRegistry<Dungeon> registry = event.getRegistry();
		
		registry.register(DUNGEON.setRegistryName(ID_TEST_DUNGEON));
	}

	public TestDungeon() {
		super(RefTestDungeonStart);
	}

}
