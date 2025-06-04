package com.smanzana.autodungeons.network.message;

import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.block.entity.ExitBlockEntity;
import com.smanzana.autodungeons.world.dungeon.room.DungeonExitData;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

/**
 * Client is issuing an edit to an exit block
 * @author Skyler
 *
 */
public class ExitBlockEditMessage {

	public static void handle(ExitBlockEditMessage message, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().setPacketHandled(true);
		ctx.get().enqueueWork(() -> {
			AutoDungeons.LOGGER.debug("Recieved exit block edit from client for %s".formatted(message.pos));
			
			final Player player = ctx.get().getSender();
			@Nullable BlockEntity te = player.level.getBlockEntity(message.pos);
			if (te == null || !(te instanceof ExitBlockEntity exitEntity)) {
				player.sendMessage(new TextComponent("No matching exit entity found").withStyle(ChatFormatting.RED), Util.NIL_UUID);
			} else {
				exitEntity.setExitData(message.data);
				player.sendMessage(new TextComponent("Tag saved").withStyle(ChatFormatting.GREEN), Util.NIL_UUID);
			}
		});
	}
		
	private final BlockPos pos;
	private final DungeonExitData data;
	
	public ExitBlockEditMessage(BlockPos pos, DungeonExitData data) {
		this.pos = pos;
		this.data = data;
	}
	
	public static ExitBlockEditMessage decode(FriendlyByteBuf buf) {
		final BlockPos pos = buf.readBlockPos();
		final DungeonExitData data = DungeonExitData.FromNBT(buf.readNbt());
		return new ExitBlockEditMessage(pos, data);
	}

	public static void encode(ExitBlockEditMessage msg, FriendlyByteBuf buf) {
		buf.writeBlockPos(msg.pos);
		buf.writeNbt(msg.data.toNBT());
	}

}
