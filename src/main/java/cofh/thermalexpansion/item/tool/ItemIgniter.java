package cofh.thermalexpansion.item.tool;

import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.ServerHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTNT;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import java.util.List;

public class ItemIgniter extends ItemEnergyContainerBase
{
	public int range = 32;

	public ItemIgniter()
	{
		super("igniter");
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
				world.playSoundEffect(coords[0] + 0.5D, coords[1] + 0.5D, coords[2] + 0.5D, "fire.ignite", 0.2F, MathHelper.RANDOM.nextFloat() * 0.4F + 0.8F);
				if (ServerHelper.isServerWorld(world))
				{
					Block block = world.getBlock(mop.blockX, mop.blockY, mop.blockZ);
					if (block == Blocks.tnt)
					{
						world.setBlockToAir(mop.blockX, mop.blockY, mop.blockZ);
						((BlockTNT) block).func_150114_a(world, mop.blockX, mop.blockY, mop.blockZ, 1, player);
					}
					else
					{
						AxisAlignedBB aabb = BlockHelper.getAdjacentAABBForSide(mop);
						List<EntityCreeper> creepers = world.getEntitiesWithinAABB(EntityCreeper.class, aabb);
						if (!creepers.isEmpty())
						{
							for (int i = 0; i < creepers.size(); ++i)
							{
								creepers.get(i).func_146079_cb();
							}

							success = true;
						}
						else
						{
							Block block1 = world.getBlock(coords[0], coords[1], coords[2]);
							if (block1 != Blocks.fire && (block1.isAir(world, coords[0], coords[1], coords[2]) || block1.getMaterial().isReplaceable()))
								// TODO gamerforEA code start
								if (!EventUtils.cantBreak(player, coords[0], coords[1], coords[2]))
									// TODO gamerforEA code end
									success = world.setBlock(coords[0], coords[1], coords[2], Blocks.fire);
						}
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
