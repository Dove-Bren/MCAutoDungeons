package com.smanzana.autodungeons.world.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.smanzana.autodungeons.util.ColorUtil;
import com.smanzana.autodungeons.util.NetUtils;
import com.smanzana.autodungeons.world.blueprints.BlueprintLocation;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoom;
import com.smanzana.autodungeons.world.dungeon.room.IDungeonRoomRef;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;

public abstract class Dungeon {
	
	protected final Dungeon self;
	
	protected Component title;
	protected int color;
	protected ResourceLocation lootTable;
	
	public Dungeon() {
		this.self = this;
		this.color = 0x80602080;
		this.lootTable = ResourceLocation.fromNamespaceAndPath("minecraft", "chests/simple_dungeon");
		this.title = Component.empty();
	}
	
	public ResourceLocation getRegistryName() {
		return DungeonRegistry.GetForgeRegistry().getKey(this);
	}
	
	@Deprecated
	public Dungeon add(IDungeonRoomRef<?> room) {
		//rooms.add(room);
		return this;
	}

	@Deprecated
	public void clearRooms() {
		//rooms.clear();
	}
	
	public Dungeon setColor(int color) {
		this.color = color;
		return this;
	}
	
	public ResourceLocation getLootTable() {
		return this.lootTable;
	}
	
	public Dungeon setLootTable(ResourceLocation lootTable) {
		this.lootTable = lootTable;
		return this;
	}
	
	public Dungeon setDisplayTitle(Component title) {
		this.title = title;
		return this;
	}
	
	public Component getDisplayTitle() {
		return this.title;
	}
	
	protected ResourceLocation getLootTableForRoom(DungeonRoomInstance room) {
		return getLootTable();
	}

	public HeightProvider getSpawnHeight(WorldGenerationContext genContext) {
		// Pick random Y between 45 and 75 from bottom of world by default
		return UniformHeight.of(VerticalAnchor.aboveBottom(45), VerticalAnchor.aboveBottom(75));
	}
	
	public BlockPos getSpawnChunkPos(WorldGenerationContext genContext) {
		// Be default, center in chunk
		return new BlockPos(8, 0, 8);
	}
	
	public Direction getSpawnRotation(GenerationContext genContext, RandomSource rand) {
		// Any random horizontal rotation, by default
		return Direction.Plane.HORIZONTAL.getRandomDirection(rand);
	}
	
	public List<DungeonRoomInstance> generate(IWorldHeightReader world, LevelHeightAccessor height, BlueprintLocation start, RandomSource random) {
		return generate(world, height, start, DungeonInstance.Random(this, random), random);
	}
	
	// Generates a dungeon, and returns a list of all the instances that were generated.
	// These can be used to spawn the dungeon in the world.
	public abstract List<DungeonRoomInstance> generate(IWorldHeightReader world, LevelHeightAccessor height, BlueprintLocation start, DungeonInstance instance, RandomSource random);
	
	// Generates and then spawns a dungeon in the world immediately.
	// This doesn't do the normal structure spawning that works well on background threads
	// and instead does a blocking generate + block spawning.
	public void spawn(LevelAccessor world, BlueprintLocation start, RandomSource random) {
		DungeonInstance dungeon = new DungeonInstance(this, UUID.randomUUID(), UUID.randomUUID());
		List<DungeonRoomInstance> dungeonInstances = generate((type, x, z) -> world.getHeight(type, x, z), world, start, dungeon, random);
		
		// Iterate and spawn instances
		// TODO I used to make sure to spawn the 'end room' last so it didn't get stomped.
		// Do that again? Or inforce bounds checking? Its not that expensive.
		for (DungeonRoomInstance instance : dungeonInstances) {
			instance.spawn(world);
		}
	}
	
	protected void spawnDungeonParticles(Level world, Player player) {
//		Random rand = player.world.rand;
//		final float range = 15;
//		for (int i = 0; i < 15; i++) {
//			NostrumParticles.GLOW_ORB.spawn(player.world, new SpawnParams(
//				1, player.getPosX() + (rand.nextGaussian() * range), player.getPosY() + (rand.nextGaussian() * 4), player.getPosZ() + (rand.nextGaussian() * range), .5,
//				80, 30,
//				new Vector3d(0, .025, 0), new Vector3d(.01, .0125, .01)
//				).color(color));
//		}
	}
	
	public boolean countsAsDungeon(DungeonRecord record) {
		return true;
	}
	
	public void clientTick(Level world, Player player) {
		if (world.getBrightness(LightLayer.SKY, player.blockPosition()) > 0) {
			return;
		}
		
		if (Minecraft.getInstance().isPaused()) {
			return;
		}
		
		spawnDungeonParticles(world, player);
	}
	
	public void setClientFogDensity(Level world, Player player, RenderFog event) {
		final int worldLight = world.getBrightness(LightLayer.SKY, player.blockPosition());
		if (worldLight > 4) {
			return;
		}
		
		event.setCanceled(true);
		
		if (player.hasEffect(MobEffects.BLINDNESS)) {
			//final Minecraft mc = Minecraft.getInstance();
			float farPlaneDistance = event.getRenderer().getRenderDistance();
			//final Vector3d cameraPos = event.getInfo().getProjectedView();
			//boolean nearFog = ((ClientWorld) entity.world).effects().isFoggyAt(MathHelper.floor(cameraPos.getX()), MathHelper.floor(cameraPos.getY())) || mc.ingameGUI.getBossOverlay().shouldCreateFog();
			
			int i = player.getEffect(MobEffects.BLINDNESS).getDuration();
			float rangeMod = Mth.lerp(Math.min(1.0F, (float)i / 20.0F), farPlaneDistance, 5.0F);
			final float far;
			final float near;
			if (event.getMode() == FogRenderer.FogMode.FOG_SKY) {
				near = 0.0F;
				far = rangeMod * 0.8F;
			} else {
				near = rangeMod * 0.25F;
				far = rangeMod;
			}
			
			event.setNearPlaneDistance(near);
			event.setFarPlaneDistance(far);
			

//			RenderSystem.fogStart(near);
//			RenderSystem.fogEnd(far);
//			RenderSystem.fogMode(GlStateManager.FogMode.LINEAR);
//			RenderSystem.setupNvFogDistance();
//			RenderSystem.setShaderFogStart(near);
//			RenderSystem.setShaderFogEnd(far);
//			net.minecraftforge.client.ForgeHooksClient.onFogRender(event.getType(), event.getInfo(), (float) event.getRenderPartialTicks(), far);
			//event.setDensity(far * 4); // gets halved in event handler/renderer, and starts at -8 (forced) so make more gradual
		} else {
			final float def = event.getRenderer().getRenderDistance(); // this actually is the water default range in blocks
			final float maxFog = 32; // in blocks
			if (worldLight <= 0) {
				event.setFarPlaneDistance(maxFog);
			} else {
				final float prog = ((float) (4-worldLight) / 4f);
				event.setFarPlaneDistance(Mth.lerp(prog, def, maxFog));
			}
			event.setNearPlaneDistance(5f);
		}
	}
	
	public void setClientFogColor(Level world, Player player, ViewportEvent.ComputeFogColor event) {
		final int worldLight = world.getBrightness(LightLayer.SKY, player.blockPosition());
		if (worldLight > 4) {
			return;
		}
		
		final float prog = Math.max(0, ((float) (4-worldLight) / 4f));
		
		float[] color = ColorUtil.ARGBToColor(this.color);
		event.setRed(Mth.lerp(prog, event.getRed(), color[0]));
		event.setGreen(Mth.lerp(prog, event.getRed(), color[1]));
		event.setBlue(Mth.lerp(prog, event.getRed(), color[2]));
	}
	
	public static interface IWorldHeightReader {
		public int getHeight(Heightmap.Types type, int x, int z);
	}
	
	protected static class DungeonGenerationContext {
		public final Dungeon dungeon;
		public final List<BoundingBox> boundingBoxes;
		public final RandomSource rand;
		public final DungeonInstance instance;
		public final LevelHeightAccessor levelheight;
		
		public DungeonGenerationContext(Dungeon dungeon, RandomSource rand, DungeonInstance instance, LevelHeightAccessor levelheight) {
			this.dungeon = dungeon;
			this.rand = rand;
			this.boundingBoxes = new ArrayList<>(32);
			this.instance = instance;
			this.levelheight = levelheight;
		}
	}
	
	// Checks if the provided room overlaps any existing bounds if it were to be spawned or would be out of world bounds
	protected static boolean CheckRoomBounds(IDungeonRoom room, BlueprintLocation entry, DungeonGenerationContext context) {
		BoundingBox bounds = room.getBounds(entry);
		
		if (bounds.minY() < context.levelheight.getMinBuildHeight() || bounds.maxY() < context.levelheight.getMinBuildHeight()
				|| bounds.minY() >= context.levelheight.getMaxBuildHeight() || bounds.maxY() >= context.levelheight.getMaxBuildHeight()) {
			return false;
		}
		
		// Check existing room boxes
		for (BoundingBox box : context.boundingBoxes) {
			if (bounds.intersects(box)) {
				return false;
			}
		}
		return true;
	}
	
	public static BlueprintLocation asRotated(BlueprintLocation start, BlockPos offset, Direction facing) {
		int modX = 1;
		int modZ = 1;
		boolean swap = false;
		switch (start.getFacing()) {
		case EAST:
			swap = true;
			modX = -1;
			break;
		case SOUTH:
			modX = -1;
			modZ = -1;
			break;
		case NORTH: // -z
		default:
			break;
		case WEST: // -x
			swap = true;
			modZ = -1;
			break;
		}
		

		BlockPos pos = start.getPos();
		int x = offset.getX();
		int z = offset.getZ();
		if (swap) {
			int t = x;
			x = z;
			z = t;
		}
		x *= modX;
		z *= modZ;
		
		pos = new BlockPos(pos.getX() + x, pos.getY() + offset.getY(), pos.getZ() + z);
		
		int rot;
		Direction out = start.getFacing();
		switch (facing) {
		case NORTH:
		default:
			rot = 0;
			break;
		case EAST:
			rot = 1;
			break;
		case SOUTH:
			rot = 2;
			break;
		case WEST:
			rot = 3;
			break;
		}
		
		while (rot-- > 0)
			out = out.getClockWise();
			
		return new BlueprintLocation(pos, out);
	}
	
	/**
	 * Get the postion on the OTHER side of the provided door.
	 * For entries, this is the corresponding 'exit'. For exits, this is where the next 'entry' should be.
	 * @param door
	 * @param isEntry
	 * @return
	 */
	protected static final BlueprintLocation GetDoorAdjacent(BlueprintLocation door, boolean isEntry) {
		return new BlueprintLocation(
				door.getPos().relative(!isEntry ? door.getFacing().getOpposite() : door.getFacing()),
				door.getFacing()
				);
	}
	
	/**
	 * Generate a new room ID based on the current generation context.
	 * Uses the context's random to provide a consistent ID that is also based on the dungeon ID.
	 * @param context
	 * @return
	 */
	protected static final UUID MakeNewRoomID(DungeonGenerationContext context) {
		return NetUtils.CombineUUIDs(context.instance.getInstanceID(), NetUtils.RandomUUID(context.rand));
	}
}
