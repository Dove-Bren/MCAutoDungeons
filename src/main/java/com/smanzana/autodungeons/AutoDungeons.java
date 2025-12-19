package com.smanzana.autodungeons;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.smanzana.autodungeons.api.AutoDungeonAPI;
import com.smanzana.autodungeons.api.world.IWorldKeyRegistry;
import com.smanzana.autodungeons.init.ModInit;
import com.smanzana.autodungeons.listener.DungeonTracker;
import com.smanzana.autodungeons.proxy.ClientProxy;
import com.smanzana.autodungeons.proxy.CommonProxy;
import com.smanzana.autodungeons.world.WorldKeyRegistry;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(AutoDungeons.MODID)
public class AutoDungeons implements AutoDungeonAPI
{

	public static final String MODID = "autodungeons";
	public static final Logger LOGGER = LogManager.getLogger(MODID);

	private static AutoDungeons instance;
	
	private CommonProxy proxy;
	private DungeonTracker dungeonTracker;

	private static WorldKeyRegistry worldKeys;
//
//	private final TargetManager serverTargetManager;
//	private final TargetManager clientTargetManager;

	public AutoDungeons(FMLJavaModLoadingContext context) {
		instance = this;
		AutoDungeonAPI.SupplyInstance(this);
		
		proxy = DistExecutor.unsafeRunForDist(() -> ClientProxy::new, () -> CommonProxy::new);
		dungeonTracker = DistExecutor.unsafeRunForDist(() -> DungeonTracker.Client::new, () -> DungeonTracker::new);;

		MinecraftForge.EVENT_BUS.register(this);
		
		ModInit.addRegistries(context);
	}
	
	public static CommonProxy GetProxy() {
		return instance.proxy;
	}
	
	public static WorldKeyRegistry GetWorldKeys() {
		if (worldKeys == null) {
			if (instance.proxy.isServer()) {
				throw new RuntimeException("Accessing WorldKeys before a world has been loaded!");
			} else {
				worldKeys = new WorldKeyRegistry();
			}
		}
		return worldKeys;
	}

	public static DungeonTracker GetDungeonTracker() {
		return instance.dungeonTracker;
	}
	
	private void initWorldKeys(Level world) {
		worldKeys = (WorldKeyRegistry) ((ServerLevel) world).getServer().getLevel(Level.OVERWORLD).getDataStorage().computeIfAbsent(WorldKeyRegistry::load, WorldKeyRegistry::new,
				WorldKeyRegistry.DATA_NAME);
	}
	
	@SubscribeEvent
	public void onWorldLoad(LevelEvent.Load event) {
		if (!event.getLevel().isClientSide()) {
			// force an exception here if this is wrong
			ServerLevel world = (ServerLevel) event.getLevel();
			
			// Do the correct initialization for persisted data
			initWorldKeys(world);
		}
	}

	@Override
	public IWorldKeyRegistry getWorldKeys() {
		return GetWorldKeys();
	}

	@Override
	public DungeonTracker getDungeonTracker() {
		return GetDungeonTracker();
	}
	
}
