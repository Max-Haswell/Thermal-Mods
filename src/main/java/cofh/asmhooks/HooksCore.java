package cofh.asmhooks;

import cofh.asmhooks.event.ModPopulateChunkEvent;
import cofh.core.CoFHProps;
import cofh.core.item.IEqualityOverrideItem;
import cofh.lib.util.helpers.MathHelper;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPane;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.ITickable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;

public class HooksCore
{
	public static void preGenerateWorld(World var0, int var1, int var2)
	{
		MinecraftForge.EVENT_BUS.post(new ModPopulateChunkEvent.Pre(var0, var1, var2));
	}

	public static void postGenerateWorld(World var0, int var1, int var2)
	{
		MinecraftForge.EVENT_BUS.post(new ModPopulateChunkEvent.Post(var0, var1, var2));
	}

	public static boolean areItemsEqualHook(ItemStack var0, ItemStack var1)
	{
		if (var0.getItem() != var1.getItem())
			return false;
		Item var2 = var0.getItem();
		return var2 instanceof IEqualityOverrideItem && ((IEqualityOverrideItem) var2).isLastHeldItemEqual(var0, var1) || (!var0.isItemStackDamageable() || var0.getItemDamage() == var1.getItemDamage()) && ItemStack.areItemStackTagsEqual(var0, var1);
	}

	public static void stackItems(EntityItem var0)
	{
		if (CoFHProps.enableItemStacking)
		{
			ItemStack var1 = var0.getEntityItem();
			if (var1 != null && var1.stackSize < var1.getMaxStackSize())
			{

				for (Object o : var0.worldObj.getEntitiesWithinAABB(EntityItem.class, var0.boundingBox.expand(0.5D, 0.0D, 0.5D)))
				{
					var0.combineItems((EntityItem) o);
				}

			}
		}
	}

	public static List getEntityCollisionBoxes(World world, Entity entity, AxisAlignedBB aabb)
	{
		if (entity.canBePushed())
			return world.getCollidingBoundingBoxes(entity, aabb);
		ArrayList collidingBoundingBoxes = world.collidingBoundingBoxes;
		if (collidingBoundingBoxes == null)
			collidingBoundingBoxes = world.collidingBoundingBoxes = new ArrayList();

		collidingBoundingBoxes.clear();
		int minX = MathHelper.floor(aabb.minX);
		int maxX = MathHelper.floor(aabb.maxX + 1.0D);
		int minY = MathHelper.floor(aabb.minY);
		int maxY = MathHelper.floor(aabb.maxY + 1.0D);
		int minZ = MathHelper.floor(aabb.minZ);
		int maxZ = MathHelper.floor(aabb.maxZ + 1.0D);

		// TODO gamerforEA code start
		if (EventConfig.useFastEntityAABBCheck)
		{
			IChunkProvider chunkProvider = world.getChunkProvider();
			int startY = minY - 1 < 0 ? 0 : minY - 1;

			for (int chunkX = minX >> 4; chunkX <= maxX - 1 >> 4; chunkX++)
			{
				int cx = chunkX << 4;
				int startX = minX < cx ? cx : minX;

				for (int chunkZ = minZ >> 4; chunkZ <= maxZ - 1 >> 4; chunkZ++)
				{
					if (!chunkProvider.chunkExists(chunkX, chunkZ))
						continue;

					int cz = chunkZ << 4;
					Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
					int endX = maxX < cx + 16 ? maxX : cx + 16;
					int startZ = minZ < cz ? cz : minZ;
					int endZ = maxZ < cz + 16 ? maxZ : cz + 16;

					for (int x = startX; x < endX; x++)
					{
						for (int z = startZ; z < endZ; z++)
						{
							for (int y = startY; y < maxY; y++)
							{
								Block block = chunk.getBlock(x - cx, y, z - cz);
								if (block != null)
									block.addCollisionBoxesToList(world, x, y, z, aabb, collidingBoundingBoxes, entity);
							}
						}
					}
				}
			}
		}
		else
			// TODO gamerforEA code end
			for (int x = minX; x < maxX; ++x)
			{
				boolean validX = x >= -30000000 & x < 30000000;
				for (int z = minZ; z < maxZ; ++z)
				{
					boolean validZ = validX & z >= -30000000 & z < 30000000;
					if (world.blockExists(x, 64, z))
						if (validZ)
							for (int y = minY - 1; y < maxY; ++y)
							{
								world.getBlock(x, y, z).addCollisionBoxesToList(world, x, y, z, aabb, collidingBoundingBoxes, entity);
							}
						else
							for (int y = minY - 1; y < maxY; ++y)
							{
								Blocks.bedrock.addCollisionBoxesToList(world, x, y, z, aabb, collidingBoundingBoxes, entity);
							}
				}
			}

		return collidingBoundingBoxes;
	}

	@SideOnly(Side.CLIENT)
	public static void tickTextures(ITickable var0)
	{
		if (CoFHProps.enableAnimatedTextures)
			var0.tick();

	}

	public static boolean paneConnectsTo(IBlockAccess var0, int var1, int var2, int var3, ForgeDirection var4)
	{
		Block var5 = var0.getBlock(var1, var2, var3);
		return var5.func_149730_j() || var5.getMaterial() == Material.glass || var5 instanceof BlockPane || var0.isSideSolid(var1, var2, var3, var4.getOpposite(), false);
	}
}
