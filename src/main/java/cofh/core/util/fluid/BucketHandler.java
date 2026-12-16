package cofh.core.util.fluid;

import cofh.lib.util.BlockWrapper;
import cofh.lib.util.ItemWrapper;
import cofh.lib.util.helpers.ServerHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.IFluidBlock;

import java.util.Map.Entry;

public class BucketHandler
{
	public static BucketHandler instance = new BucketHandler();
	private static BiMap<BlockWrapper, ItemWrapper> buckets = HashBiMap.create();

	public static void initialize()
	{
	}

	private BucketHandler()
	{
		if (instance != null)
			throw new IllegalArgumentException();
		else
			MinecraftForge.EVENT_BUS.register(this);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onPreBucketFill(FillBucketEvent var1)
	{
		this.onBucketFill(var1, true);
	}

	@SubscribeEvent(priority = EventPriority.LOW)
	public void onPostBucketFill(FillBucketEvent var1)
	{
		this.onBucketFill(var1, false);
	}

	private void onBucketFill(FillBucketEvent var1, boolean var2)
	{
		if (!(ServerHelper.isClientWorld(var1.world) | var1.result != null) && var1.getResult() == Result.DEFAULT)
		{
			ItemStack var3 = var1.current;
			if (var1.target.typeOfHit == MovingObjectType.BLOCK)
			{
				boolean var4 = true;
				int var5 = var1.target.blockX;
				int var6 = var1.target.blockY;
				int var7 = var1.target.blockZ;
				int var8 = var1.target.sideHit;
				if (!var3.getItem().equals(Items.bucket))
				{
					if (!FluidContainerRegistry.isBucket(var3))
						return;

					ForgeDirection var9 = ForgeDirection.getOrientation(var8);
					Block var10 = var1.world.getBlock(var5, var6, var7);
					var5 += var9.offsetX;
					var6 += var9.offsetY;
					var7 += var9.offsetZ;
					if (!var10.isReplaceable(var1.world, var5, var6, var7) && var10.getMaterial().isSolid())
					{
						var5 -= var9.offsetX;
						var6 -= var9.offsetY;
						var7 -= var9.offsetZ;
					}

					var4 = false;
				}

				if (!var2)
				{
					// TODO gamerforEA code start
					if (EventUtils.cantBreak(var1.entityPlayer, var5, var6, var7))
					{
						var1.setCanceled(true);
						return;
					}
					// TODO gamerforEA code end

					ItemStack var11 = null;
					if (var4)
						var11 = fillBucket(var1.world, var5, var6, var7);
					else if (emptyBucket(var1.world, var5, var6, var7, var3))
						var11 = new ItemStack(Items.bucket);

					if (var11 != null)
					{
						var1.result = var11;
						var1.setResult(Result.ALLOW);
					}
				}
				else if (var1.entityPlayer != null && (!var1.world.canMineBlock(var1.entityPlayer, var5, var6, var7) || var4 && !var1.entityPlayer.canPlayerEdit(var5, var6, var7, var8, var3)))
					var1.setCanceled(true);
			}
		}
	}

	public static boolean registerBucket(Block var0, int var1, ItemStack var2)
	{
		if (var0 != null && var1 >= 0 && var2 != null && !buckets.containsKey(new BlockWrapper(var0, var1)))
		{
			buckets.put(new BlockWrapper(var0, var1), new ItemWrapper(var2));
			return true;
		}
		else
			return false;
	}

	public static ItemStack fillBucket(World var0, int var1, int var2, int var3)
	{
		Block var4 = var0.getBlock(var1, var2, var3);
		int var5 = var0.getBlockMetadata(var1, var2, var3);
		if (!buckets.containsKey(new BlockWrapper(var4, var5)))
		{
			if (!var4.equals(Blocks.water) && !var4.equals(Blocks.flowing_water))
			{
				if (!var4.equals(Blocks.lava) && !var4.equals(Blocks.flowing_lava))
				{
					if (var4 instanceof IFluidBlock)
					{
						IFluidBlock var8 = (IFluidBlock) var4;
						if (var8.canDrain(var0, var1, var2, var3))
						{
							ItemStack var7 = new ItemStack(Items.bucket);
							var7 = FluidContainerRegistry.fillFluidContainer(var8.drain(var0, var1, var2, var3, false), var7);
							if (var7 != null)
							{
								var8.drain(var0, var1, var2, var3, true);
								return var7;
							}
						}
					}

					return null;
				}
				else if (var0.getBlockMetadata(var1, var2, var3) == 0)
				{
					var0.setBlockToAir(var1, var2, var3);
					return new ItemStack(Items.lava_bucket);
				}
				else
					return null;
			}
			else if (var0.getBlockMetadata(var1, var2, var3) == 0)
			{
				var0.setBlockToAir(var1, var2, var3);
				return new ItemStack(Items.water_bucket);
			}
			else
				return null;
		}
		else if (!var0.setBlockToAir(var1, var2, var3))
			return null;
		else
		{
			ItemWrapper var6 = buckets.get(new BlockWrapper(var4, var5));
			return new ItemStack(var6.item, 1, var6.metadata);
		}
	}

	public static boolean emptyBucket(World var0, int var1, int var2, int var3, ItemStack var4)
	{
		boolean var5 = false;
		if (!buckets.inverse().containsKey(new ItemWrapper(var4)))
		{
			if (var4.getItem() instanceof ItemBucket)
			{
				var5 = ((ItemBucket) var4.getItem()).tryPlaceContainedLiquid(var0, var1, var2, var3);
				var0.markBlockForUpdate(var1, var2, var3);
			}

			return var5;
		}
		else
		{
			BlockWrapper var6 = buckets.inverse().get(new ItemWrapper(var4));
			Material var7 = var0.getBlock(var1, var2, var3).getMaterial();
			boolean var8 = !var7.isSolid();
			if (var0.isAirBlock(var1, var2, var3) || var8)
			{
				if (!var0.isRemote && var8 && !var7.isLiquid())
					var0.func_147480_a(var1, var2, var3, true);

				var5 = var0.setBlock(var1, var2, var3, var6.block, var6.metadata, 3);
				var0.markBlockForUpdate(var1, var2, var3);
			}

			return var5;
		}
	}

	public static void refreshMap()
	{
		HashBiMap var0 = HashBiMap.create(buckets.size());

		for (Entry var2 : buckets.entrySet())
		{
			BlockWrapper var3 = new BlockWrapper(((BlockWrapper) var2.getKey()).block, ((BlockWrapper) var2.getKey()).metadata);
			ItemWrapper var4 = new ItemWrapper(((ItemWrapper) var2.getValue()).item, ((ItemWrapper) var2.getValue()).metadata);
			var0.put(var3, var4);
		}

		buckets.clear();
		buckets = var0;
	}
}
