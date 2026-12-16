package cofh.thermalexpansion.item.tool;

import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.ServerHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import java.util.List;

public class ItemChiller extends ItemEnergyContainerBase
{
	public int range = 32;

	public ItemChiller()
	{
		super("chiller");
	}

	@Override
	public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player)
	{
		if (!player.capabilities.isCreativeMode && this.extractEnergy(stack, this.energyPerUse, true) != this.energyPerUse)
			return stack;
		else
		{
			MovingObjectPosition mop = player.isSneaking() ? BlockHelper.getCurrentMovingObjectPosition(player, true) : BlockHelper.getCurrentMovingObjectPosition(player, this.range, true);
			if (mop != null)
			{
				// TODO gamerforEA code start
				if (EventUtils.cantBreak(player, mop.blockX, mop.blockY, mop.blockZ))
					return stack;
				// TODO gamerforEA code end

				boolean success = false;
				int[] coords = BlockHelper.getAdjacentCoordinatesForSide(mop);
				world.playSoundEffect(coords[0] + 0.5D, coords[1] + 0.5D, coords[2] + 0.5D, "random.orb", 0.2F, MathHelper.RANDOM.nextFloat() * 0.4F + 0.8F);
				if (ServerHelper.isServerWorld(world))
				{
					AxisAlignedBB aabb = BlockHelper.getAdjacentAABBForSide(mop);
					List<EntityLivingBase> entities = world.getEntitiesWithinAABB(EntityLivingBase.class, aabb);
					if (!entities.isEmpty())
					{
						for (int i = 0; i < entities.size(); ++i)
						{
							entities.get(i).extinguish();
						}

						success = true;
					}
					else
					{
						Block block = world.getBlock(mop.blockX, mop.blockY, mop.blockZ);
						if (world.getBlockMetadata(mop.blockX, mop.blockY, mop.blockZ) != 0 || block != Blocks.water && block != Blocks.flowing_water)
						{
							if (world.getBlockMetadata(mop.blockX, mop.blockY, mop.blockZ) != 0 || block != Blocks.lava && block != Blocks.flowing_lava)
							{
								if (block != Blocks.snow_layer && Blocks.snow_layer.canPlaceBlockAt(world, coords[0], coords[1], coords[2]))
									// TODO gamerforEA code start
									if (!EventUtils.cantBreak(player, coords[0], coords[1], coords[2]))
										// TODO gamerforEA code end
										success = world.setBlock(coords[0], coords[1], coords[2], Blocks.snow_layer, 0, 3);
							}
							else
								success = world.setBlock(mop.blockX, mop.blockY, mop.blockZ, Blocks.obsidian, 0, 3);
						}
						else
							success = world.setBlock(mop.blockX, mop.blockY, mop.blockZ, Blocks.ice, 0, 3);
					}

					if (success)
					{
						player.openContainer.detectAndSendChanges();
						((EntityPlayerMP) player).sendContainerAndContentsToPlayer(player.openContainer, player.openContainer.getInventory());
						if (!player.capabilities.isCreativeMode)
							this.extractEnergy(stack, this.energyPerUse, false);
					}
				}

				player.swingItem();
			}

			return stack;
		}
	}
}
