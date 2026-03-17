package com.smanzana.autodungeons.init;

import com.smanzana.autodungeons.AutoDungeons;
import com.smanzana.autodungeons.block.BuiltinBlocks;
import com.smanzana.autodungeons.proxy.ClientProxy;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client handler for MOD bus events.
 * MOD bus is not game event bus.
 * @author Skyler
 *
 */
@Mod.EventBusSubscriber(modid = AutoDungeons.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientInit {

	@SubscribeEvent
	public static void clientSetup(FMLClientSetupEvent event) {
		registerBlockRenderLayer();
		
		//proxy.initKeybinds();
	}

	@SubscribeEvent
	public static void registerOverlays(RegisterGuiOverlaysEvent event) {
		ClientProxy proxy = (ClientProxy) AutoDungeons.GetProxy();
    	event.registerAbove(VanillaGuiOverlay.EXPERIENCE_BAR.id(), "key_overlay", proxy.getOverlayRenderer());
	}
	
	@SuppressWarnings("removal")
	private static final void registerBlockRenderLayer() {
		ItemBlockRenderTypes.setRenderLayer(BuiltinBlocks.entryBlock.get(), RenderType.cutout());
		ItemBlockRenderTypes.setRenderLayer(BuiltinBlocks.exitBlock.get(), RenderType.cutout());
	}
}
