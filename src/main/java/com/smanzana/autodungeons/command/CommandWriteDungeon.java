package com.smanzana.autodungeons.command;

import java.util.List;

import javax.annotation.Nullable;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.smanzana.autodungeons.api.event.GetPlayerSelectionEvent;
import com.smanzana.autodungeons.world.dungeon.AutoDungeonScanner;
import com.smanzana.autodungeons.world.dungeon.AutoDungeonScanner.ScannedRoomRecord;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomLoader;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;

public class CommandWriteDungeon {
	
	public static final void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
				Commands.literal("writedungeon")
					.requires(s -> s.hasPermission(2))
					.then(Commands.argument("name", StringArgumentType.string())
						.then(Commands.argument("displayname", StringArgumentType.word())
							.then(Commands.argument("weight", IntegerArgumentType.integer(1))
								.then(Commands.argument("cost", IntegerArgumentType.integer(1))
									.executes(ctx -> execute(ctx, StringArgumentType.getString(ctx, "name"), StringArgumentType.getString(ctx, "displayname"), IntegerArgumentType.getInteger(ctx, "weight"), IntegerArgumentType.getInteger(ctx, "cost")))
									)
								.executes(ctx -> execute(ctx, StringArgumentType.getString(ctx, "name"), StringArgumentType.getString(ctx, "displayname"), IntegerArgumentType.getInteger(ctx, "weight")))
								)
							.executes(ctx -> execute(ctx, StringArgumentType.getString(ctx, "name"), StringArgumentType.getString(ctx, "displayname")))
							)
						.executes(ctx -> execute(ctx, StringArgumentType.getString(ctx, "name")))
						)
				);
	}
	
	private static final int execute(CommandContext<CommandSourceStack> context, final String name) throws CommandSyntaxException {
		return execute(context, name, null);
	}
	
	private static final int execute(CommandContext<CommandSourceStack> context, final String name, final @Nullable String displayname) throws CommandSyntaxException {
		return execute(context, name, displayname, 1);
	}
	
	private static final int execute(CommandContext<CommandSourceStack> context, final String name, final @Nullable String displayname, final int weight) throws CommandSyntaxException {
		return execute(context, name, displayname, weight, 1);
	}
	
	private static final int execute(CommandContext<CommandSourceStack> context, final String name, final @Nullable String displayname, final int weight, final int cost) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		
		if (!player.isCreative()) {
			context.getSource().sendSuccess(() -> Component.literal("This command must be run as a creative player"), true);
			return 1;
		}
		
		// Try to get a player selection
		GetPlayerSelectionEvent event = new GetPlayerSelectionEvent(player);
		MinecraftForge.EVENT_BUS.post(event);
		
		if (event.getSelection() == null) {
			context.getSource().sendFailure(Component.literal("No selected position was obtained by any providing mods"));
			//return 1;
			event.setSelection(player.blockPosition());
		}
		
		final BlockPos start = event.getSelection();
		
		context.getSource().sendSuccess(() -> Component.literal("Starting scan from %s".formatted(start)), false);
		
		final List<ScannedRoomRecord> rooms = AutoDungeonScanner.ScanDungeon(player.level(), start, name, displayname);
		int successCount = 0;
		for (var room : rooms) {
			if (!DungeonRoomLoader.instance().writeRoomAsFile(room.blueprint(), room.roomName(), room.displayName(), weight, cost, Lists.newArrayList(room.roomTag()))) {
				context.getSource().sendFailure(Component.literal("An error was encountered while writing room %s".formatted(room.roomName())));
				break;
			}
			successCount++;
		}
		
		final var successCountToPrint = successCount;
		context.getSource().sendSuccess(() -> Component.literal("Discovered and wrote %d out of %d rooms".formatted(successCountToPrint, rooms.size())), true);
		
		return 0;
	}
}
