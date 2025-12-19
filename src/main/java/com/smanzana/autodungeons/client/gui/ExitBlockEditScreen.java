package com.smanzana.autodungeons.client.gui;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.block.entity.ExitBlockEntity;
import com.smanzana.autodungeons.network.NetworkHandler;
import com.smanzana.autodungeons.network.message.ExitBlockEditMessage;
import com.smanzana.autodungeons.world.dungeon.room.DungeonExitData;

import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class ExitBlockEditScreen extends Screen {
	
	private static final Component TAG_LABEL = Component.literal("Exit Tag");
	private static final Component PRIORITY_LABEL = Component.literal("Priority");
	private static final Component REPLACEBLOCK_LABEL = Component.literal("Replace With");

	protected final ExitBlockEntity entity;
	private EditBox tagEdit;
	private EditBox priorityEdit;
	private EditBox finalStateEdit;
	protected Button doneButton;
	
	public ExitBlockEditScreen(ExitBlockEntity entity) {
		super(GameNarrator.NO_TITLE);
		this.entity = entity;
	}
	
	protected void submitEdits() {
		String tag = this.tagEdit.getValue();
		if (tag.isBlank()) {
			tag = null;
		}
		int priority = 0;
		@Nullable Integer priorityParsed = ParseIntStr(priorityEdit.getValue());
		if (priorityParsed != null) {
			priority = priorityParsed;
		}
		
		BlockState replaceState;
		CompoundTag replaceTag;
		try {
			var parseResult = BlockStateParser.parseForBlock(entity.getLevel().holderLookup(Registries.BLOCK), new StringReader(finalStateEdit.getValue()), false);
			replaceState = parseResult.blockState();
			replaceTag = parseResult.nbt();
		} catch (CommandSyntaxException exception) {
			AutoDungeons.LOGGER.error("Cannot submit unparseable blockstate for replacement field: " + finalStateEdit.getValue());
			replaceState = Blocks.AIR.defaultBlockState();
			replaceTag = null;
		}
		
		final DungeonExitData data = new DungeonExitData(tag, priority, replaceState, replaceTag);
		NetworkHandler.sendToServer(new ExitBlockEditMessage(entity.getBlockPos(), data));
	}
	
	protected void onDone(Button ignored) {
		this.submitEdits();
		this.minecraft.setScreen(null);
	}
	
	protected static final @Nullable Integer ParseIntStr(String s) {
		try {
			return Integer.valueOf(s);
		} catch (NumberFormatException e) {
			;
		}
		return null;
	}
	
	@Override
	public void tick() {
		super.tick();
		
		tagEdit.tick();
		priorityEdit.tick();
		finalStateEdit.tick();
	}
	
	@Override
	protected void init() {
		super.init();
		//this.minecraft.keyboardHandler.setSendRepeatsToGui(true);
		
		final DungeonExitData initialData = entity.getExitData();
		this.tagEdit = new EditBox(this.font, this.width / 2 - 152, 55, 300, 20, Component.literal("def"));
		this.tagEdit.setMaxLength(128);
		this.tagEdit.setValue(initialData.tagFilter());
		this.addWidget(this.tagEdit);
		

		this.priorityEdit = new EditBox(this.font, this.width / 2 - 152, 90, 300, 20, Component.literal("def212"));
		this.priorityEdit.setMaxLength(128);
		this.priorityEdit.setValue(initialData.priority() + "");
		this.priorityEdit.setFilter((s) -> s.isEmpty() || ParseIntStr(s) != null);
		this.addWidget(this.priorityEdit);
		
		this.finalStateEdit = new EditBox(this.font, this.width / 2 - 152, 125, 300, 20, Component.literal("def"));
		this.finalStateEdit.setMaxLength(128);
		this.finalStateEdit.setValue(BlockStateParser.serialize(initialData.replacementState()));
		this.addWidget(this.finalStateEdit);
		
		this.doneButton = this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, this::onDone).bounds((this.width - 150) / 2, 210, 150, 20).build());

		this.setInitialFocus(this.tagEdit);
	}
	
	@Override
	public void removed() {
		super.removed();
		//this.minecraft.keyboardHandler.setSendRepeatsToGui(false);
	}
	
	@Override
	public void resize(Minecraft p_98960_, int p_98961_, int p_98962_) {
		String oldTag = this.tagEdit.getValue();
		String oldPriority = this.priorityEdit.getValue();
		String oldReplaceState = this.finalStateEdit.getValue();
		this.init(p_98960_, p_98961_, p_98962_);
		this.tagEdit.setValue(oldTag);
		this.priorityEdit.setValue(oldPriority);
		this.finalStateEdit.setValue(oldReplaceState);
	}
	
	@Override
	public void render(PoseStack matrixStackIn, int mouseX, int mousey, float partialTicks) {
		this.renderBackground(matrixStackIn);
		drawString(matrixStackIn, this.font, TAG_LABEL, this.width / 2 - 153, 45, 10526880);
		this.tagEdit.render(matrixStackIn, mouseX, mousey, partialTicks);
		drawString(matrixStackIn, this.font, PRIORITY_LABEL, this.width / 2 - 153, 80, 10526880);
		this.priorityEdit.render(matrixStackIn, mouseX, mousey, partialTicks);
		drawString(matrixStackIn, this.font, REPLACEBLOCK_LABEL, this.width / 2 - 153, 115, 10526880);
		this.finalStateEdit.render(matrixStackIn, mouseX, mousey, partialTicks);
		
		super.render(matrixStackIn, mouseX, mousey, partialTicks);
	}
	
}
