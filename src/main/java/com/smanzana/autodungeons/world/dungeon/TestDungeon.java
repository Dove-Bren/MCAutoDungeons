package com.smanzana.autodungeons.world.dungeon;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoomRef.DungeonRoomRef;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class TestDungeon extends StaticDungeon {
	
	private static final String ID_TEST_DUNGEON = "test_dungeon";
	private static final ResourceLocation ID_TEST_DUNGEON_START = ResourceLocation.fromNamespaceAndPath(AutoDungeons.MODID, "testdungeon/testdungeon_start");
	
	private static final DungeonRoomRef RefTestDungeonStart = new DungeonRoomRef(ID_TEST_DUNGEON_START);
	
	public static DeferredRegister<Dungeon> DUNGEONS = DeferredRegister.create(DungeonRegistry.KEY_REG_DUNGEON_TYPES, AutoDungeons.MODID);
	public static RegistryObject<TestDungeon> TEST_DUNGEON = DUNGEONS.register(ID_TEST_DUNGEON, () -> new TestDungeon());
	
	public static Dungeon DUNGEON = new TestDungeon();
	
	public TestDungeon() {
		super(RefTestDungeonStart);
	}

}
