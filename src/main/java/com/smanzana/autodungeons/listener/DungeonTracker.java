package com.smanzana.autodungeons.listener;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.network.NetworkHandler;
import com.smanzana.autodungeons.network.message.DungeonTrackerUpdateMessage;
import com.smanzana.autodungeons.world.dungeon.DungeonRecord;
import com.smanzana.autodungeons.world.gen.DungeonStructure;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.LogicalSidedProvider;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;

/**
 * Track which dungeon a player is in. Synchronized between server and client.
 * @author Skyler
 *
 */
public class DungeonTracker {
	
	private final Map<Player, DungeonRecord> dungeonMap;
	
	public DungeonTracker() {
		this.dungeonMap = new HashMap<>();
		MinecraftForge.EVENT_BUS.register(this);
	}
	
	public DungeonRecord getDungeon(Player player) {
		return dungeonMap.get(player);
	}
	
	protected void setDungeon(Player player, @Nullable DungeonRecord record) {
		DungeonRecord prev = this.dungeonMap.put(player, record);
		if ((prev == null || !Objects.equals(prev, record)) && !player.getCommandSenderWorld().isClientSide()) {
			notifyPlayer((ServerPlayer) player);
		}
	}
	
	protected void notifyPlayer(ServerPlayer player) {
		@Nullable DungeonRecord record = this.getDungeon(player);
		NetworkHandler.sendTo(new DungeonTrackerUpdateMessage(player.getUUID(), record), player);
	}
	
	public void overrideClientDungeon(Player player, @Nullable DungeonRecord record) {
		if (!AutoDungeons.GetProxy().hasIntegratedServer()) {
			this.setDungeon(player, record);
		}
	}
	
	protected void updatePlayer(ServerPlayer player) {
		final @Nullable DungeonRecord current;
		if (!player.isAlive()) {
			current = null;
		} else {
			current = DungeonStructure.GetDungeonAt(player.getLevel(), player.blockPosition());
		}
		setDungeon(player, current);
	}
	
	@SubscribeEvent
	public void serverTick(ServerTickEvent event) {
		if (event.phase == TickEvent.Phase.END) {
			if (LogicalSidedProvider.WORKQUEUE.get(LogicalSide.SERVER) instanceof MinecraftServer server) {
				for (ServerLevel world : server.getAllLevels()) {
					if (world.players().isEmpty()) {
						continue;
					}
					
					for (ServerPlayer player : world.players()) {
						updatePlayer(player);
					}
				}
			} else {
				throw new RuntimeException("need to update how we get worlds to iterate!");
			}
		}
	}
	
	public static class Client extends DungeonTracker {
	
		protected Component lastDungeonTitle = null;
		protected Component lastRoomTitle = null;
		
		public Client() {
			super();
		}
		
		@SubscribeEvent
		public void clientTick(ClientTickEvent event) {
			if (event.phase == TickEvent.Phase.END) {
				Player player = AutoDungeons.GetProxy().getPlayer();
				if (player != null) {
					DungeonRecord record = getDungeon(player);
					Component dungeonDisplayName = null;
					Component roomDisplayName = null;
					if (record != null && record.structure.getDungeon().countsAsDungeon(record)) {
						record.structure.getDungeon().clientTick(player.getCommandSenderWorld(), player);
						dungeonDisplayName = record.structure.getDungeon().getDisplayTitle();
						if (record.currentRoom != null) {
							roomDisplayName = record.currentRoom.getRoomTemplate().getDisplayName();
						}
					}
					
					final boolean newTitle = !Objects.equals(dungeonDisplayName, lastDungeonTitle); 
					final boolean newSubtitle = !Objects.equals(roomDisplayName, lastRoomTitle);
					if (newTitle || newSubtitle) {
						lastDungeonTitle = dungeonDisplayName;
						lastRoomTitle = roomDisplayName;
						
						Minecraft mc = Minecraft.getInstance();
						if (newTitle) {
							// if title is different, always show both
							mc.gui.setSubtitle(lastRoomTitle);
							mc.gui.setTitle(lastDungeonTitle);
						} else {
							// just room title changed, so don't show title
							mc.gui.setSubtitle(lastRoomTitle);
							mc.gui.setTitle(TextComponent.EMPTY);
						}
						
					}
				}
			}
		}
		
		@SubscribeEvent
		public void onFogDensityCheck(EntityViewRenderEvent.RenderFogEvent event) {
			Player player = AutoDungeons.GetProxy().getPlayer();
			if (player != null) {
				DungeonRecord record = getDungeon(player);
				if (record != null) {
					record.structure.getDungeon().setClientFogDensity(player.level, player, event);
				}
			}
		}
		
		@SubscribeEvent
		public void onFogColorCheck(EntityViewRenderEvent.FogColors event) {
			Player player = AutoDungeons.GetProxy().getPlayer();
			if (player != null) {
				DungeonRecord record = getDungeon(player);
				if (record != null) {
					record.structure.getDungeon().setClientFogColor(player.level, player, event);
				}
			}
		}
	}
}
