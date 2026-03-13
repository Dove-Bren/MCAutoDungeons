package com.smanzana.autodungeons.command;

import java.util.LinkedList;

import javax.annotation.Nullable;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.smanzana.autodungeons.api.event.GetPlayerRegionSelectionEvent;
import com.smanzana.autodungeons.util.WorldUtil;
import com.smanzana.autodungeons.world.blueprints.Blueprint;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.room.BlueprintDungeonRoom;
import com.smanzana.autodungeons.world.dungeon.room.DungeonRoomLoader;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;

public class CommandWriteRoom {
	
	public static final void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
				Commands.literal("writeroom")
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
		GetPlayerRegionSelectionEvent event = new GetPlayerRegionSelectionEvent(player);
		MinecraftForge.EVENT_BUS.post(event);
		
		if (!event.hasRegion()) {
			context.getSource().sendSuccess(() -> Component.literal("No selected region was obtained by any providing mods"), true);
			//return 1;
			event.setPos1(player.blockPosition().south().west(2));
			event.setPos2(player.blockPosition().south(5).east(2).above(5));
		}
		
		final BlockPos pos1 = event.getPos1();
		final BlockPos pos2 = event.getPos2();
		final BlockPos minPos = new BlockPos(Math.min(pos1.getX(), pos2.getX()),
				Math.min(pos1.getY(), pos2.getY()),
				Math.min(pos1.getZ(), pos2.getZ()));
		final BlockPos maxPos = new BlockPos(Math.max(pos1.getX(), pos2.getX()),
				Math.max(pos1.getY(), pos2.getY()),
				Math.max(pos1.getZ(), pos2.getZ()));
		BlueprintLocation[] foundEntry = {null};
		
		// Look for entry marker
		WorldUtil.ScanBlocks(player.level(), minPos, maxPos, (world, pos) -> {
			BlockState state = world.getBlockState(pos);
			if (BlueprintDungeonRoom.IsEntry(state)) {
				foundEntry[0] = new BlueprintLocation(pos.immutable().subtract(minPos), state.getValue(ComparatorBlock.FACING).getOpposite());
				return false;
			}
			
			return true;
		});
		
		if (foundEntry[0] == null) {
			// if player is in bounds, use their location (1 below)
			final BlockPos standPos = player.blockPosition();
			if (standPos.getX() >= minPos.getX() && standPos.getY() >= minPos.getY() && standPos.getZ() >= minPos.getZ()
					&& standPos.getX() <= maxPos.getX() && standPos.getY() <= maxPos.getY() && standPos.getZ() <= maxPos.getZ()	
					) {
				foundEntry[0] = new BlueprintLocation(standPos.subtract(minPos), player.getDirection());
				context.getSource().sendSuccess(() -> Component.literal("Centering on pos below player %s (offset: %s)".formatted(standPos, foundEntry[0])), false);
			} else {
				context.getSource().sendSuccess(() -> Component.literal("No entry found, so offsetting to center"), false);
			}
		} else {
			context.getSource().sendSuccess(() -> Component.literal("Using entry %s".formatted(foundEntry[0])), false);
		}
		
		Blueprint blueprint = Blueprint.Capture(player.level(),
				minPos, maxPos,
				foundEntry[0]);
		
		if (DungeonRoomLoader.instance().writeRoomAsFile(blueprint, name, displayname, weight, cost, new LinkedList<>())) {
			context.getSource().sendSuccess(() -> Component.literal("Room written!"), true);
		} else {
			context.getSource().sendSuccess(() -> Component.literal("An error was encountered while writing the room"), true);
		}
		
		return 0;
	}
}
