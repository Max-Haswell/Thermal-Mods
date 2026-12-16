package cofh.thermalexpansion.item.tool;

import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.FluidHelper;
import cofh.lib.util.helpers.ServerHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

public class ItemPump extends ItemEnergyContainerBase
{
	IIcon fillIcon;
	IIcon drainIcon;
	static final int INPUT = 0;
	static final int OUTPUT = 1;

	public ItemPump()
	{
		super("pump");
		this.setTextureName("thermalexpansion:tool/Pump");
		this.energyPerUse = 200;
	}

	@Override
	public boolean onItemUse(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		return true;
	}

	@Override
	public boolean onItemUseFirst(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		boolean var11 = this.doItemUse(var1, var3, var2);
		if (var11)
			ServerHelper.sendItemUsePacket(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10);

		return var11;
	}

	@Override
	public ItemStack onItemRightClick(ItemStack var1, World var2, EntityPlayer var3)
	{
		this.doItemUse(var1, var2, var3);
		return var1;
	}

	public boolean doItemUse(ItemStack var1, World var2, EntityPlayer var3)
	{
		if (!var3.capabilities.isCreativeMode && this.extractEnergy(var1, this.energyPerUse, true) != this.energyPerUse)
			return false;
		else
		{
			MovingObjectPosition var4 = BlockHelper.getCurrentMovingObjectPosition(var3, this.getMode(var1) == 0);
			if (var4 != null && var2.canMineBlock(var3, var4.blockX, var4.blockY, var4.blockZ))
			{
				// TODO gamerforEA code start
				if (EventUtils.cantBreak(var3, var4.blockX, var4.blockY, var4.blockZ))
					return false;
				// TODO gamerforEA code end

				TileEntity var5 = var2.getTileEntity(var4.blockX, var4.blockY, var4.blockZ);
				ForgeDirection var6 = ForgeDirection.values()[var4.sideHit];
				boolean var8 = false;
				if (this.getMode(var1) == 0 && var3.canPlayerEdit(var4.blockX, var4.blockY, var4.blockZ, var4.sideHit, var1))
				{
					if (FluidHelper.isFluidHandler(var5))
					{
						if (ServerHelper.isServerWorld(var2))
						{
							IFluidHandler var21 = (IFluidHandler) var5;
							FluidStack var16 = var21.drain(var6, 1000, false);
							if (var16 == null)
							{
								var16 = var21.drain(ForgeDirection.UNKNOWN, 1000, false);
								var21.drain(ForgeDirection.UNKNOWN, this.fillFluidContainerItems(var16, var3.inventory, true), true);
							}
							else
								var21.drain(var6, this.fillFluidContainerItems(var16, var3.inventory, true), true);
						}

						var8 = true;
					}
					else
					{
						FluidStack var18 = FluidHelper.getFluidFromWorld(var2, var4.blockX, var4.blockY, var4.blockZ, false);
						if (this.canFillFluidContainerItems(var18, var3.inventory))
						{
							if (ServerHelper.isServerWorld(var2))
							{
								this.fillFluidContainerItems(var18, var3.inventory, true);
								var2.setBlockToAir(var4.blockX, var4.blockY, var4.blockZ);
							}

							var8 = true;
						}
					}
				}
				else if (this.getMode(var1) == 1)
					if (!FluidHelper.isFluidHandler(var5))
					{
						Block var19 = null;
						ItemStack var23 = null;
						var23 = this.findDrainContainerItem(null, 1000, var3.inventory);
						if (var23 != null)
						{
							IFluidContainerItem var26 = (IFluidContainerItem) var23.getItem();
							Fluid var30 = var26.getFluid(var23).getFluid();
							var19 = var30.getBlock();
							if (var30.getName() == "water")
								var19 = Blocks.flowing_water;
							else if (var30.getName() == "lava")
								var19 = Blocks.flowing_lava;

							if (var19 != null)
							{
								int[] var31 = BlockHelper.getAdjacentCoordinatesForSide(var4);
								Block var14 = var2.getBlock(var31[0], var31[1], var31[2]);
								if ((var2.getBlockMetadata(var31[0], var31[1], var31[2]) != 0 || !(var14.getMaterial() instanceof MaterialLiquid)) && (var2.isAirBlock(var31[0], var31[1], var31[2]) || var14.getMaterial().isReplaceable() || var14 == Blocks.snow_layer))
								{
									if (ServerHelper.isServerWorld(var2))
									{
										// TODO gamerforEA code start
										if (EventUtils.cantBreak(var3, var31[0], var31[1], var31[2]))
											return false;
										// TODO gamerforEA code end

										var2.setBlock(var31[0], var31[1], var31[2], var19, 0, 3);
										var2.markBlockForUpdate(var31[0], var31[1], var31[2]);
										var26.drain(var23, 1000, true);
									}

									var8 = true;
								}
							}
						}
					}
					else
					{
						IFluidHandler var9 = (IFluidHandler) var5;
						FluidTankInfo[] var10 = var9.getTankInfo(var6);
						if (var10 != null)
						{
							ItemStack var25 = null;

							for (int var28 = 0; var28 < var10.length; ++var28)
							{
								FluidStack var15 = var10[var28].fluid;
								var25 = this.findDrainContainerItem(var15, 1000, var3.inventory);
								if (var25 != null)
									break;
							}

							if (var25 != null)
							{
								if (ServerHelper.isServerWorld(var2))
								{
									IFluidContainerItem var29 = (IFluidContainerItem) var25.getItem();
									FluidStack var13 = new FluidStack(var29.getFluid(var25), 1000);
									if (var9.fill(var6, var13, false) > 0)
										var29.drain(var25, var9.fill(var6, var13, true), true);
									else
										var29.drain(var25, var9.fill(ForgeDirection.UNKNOWN, var13, true), true);
								}

								var8 = true;
							}
						}
						else
						{
							var10 = var9.getTankInfo(ForgeDirection.UNKNOWN);
							if (var10 != null)
							{
								ItemStack var11 = null;

								for (int var12 = 0; var12 < var10.length; ++var12)
								{
									FluidStack var7 = var10[var12].fluid;
									var11 = this.findDrainContainerItem(var7, 1000, var3.inventory);
									if (var11 != null)
										break;
								}

								if (var11 != null)
								{
									if (ServerHelper.isServerWorld(var2))
									{
										IFluidContainerItem var27 = (IFluidContainerItem) var11.getItem();
										var27.drain(var11, var9.fill(ForgeDirection.UNKNOWN, new FluidStack(var27.getFluid(var11), 1000), true), true);
									}

									var8 = true;
								}
							}
						}
					}

				if (var8)
				{
					var3.swingItem();
					if (ServerHelper.isServerWorld(var2))
					{
						var3.openContainer.detectAndSendChanges();
						((EntityPlayerMP) var3).sendContainerAndContentsToPlayer(var3.openContainer, var3.openContainer.getInventory());
						if (!var3.capabilities.isCreativeMode)
							this.extractEnergy(var1, this.energyPerUse, false);
					}

					return true;
				}
			}

			return false;
		}
	}

	protected ItemStack findDrainContainerItem(FluidStack var1, int var2, IInventory var3)
	{
		ItemStack var4 = null;
		if (var1 == null)
		{
			for (int var5 = 0; var5 < var3.getSizeInventory(); ++var5)
			{
				if (FluidHelper.isFluidContainerItem(var3.getStackInSlot(var5)))
				{
					IFluidContainerItem var6 = (IFluidContainerItem) var3.getStackInSlot(var5).getItem();
					FluidStack var7 = var6.drain(var3.getStackInSlot(var5), var2, false);
					if (var7 != null && var7.amount >= var2)
					{
						var4 = var3.getStackInSlot(var5);
						break;
					}
				}
			}
		}
		else
			for (int var8 = 0; var8 < var3.getSizeInventory(); ++var8)
			{
				if (FluidHelper.isFluidContainerItem(var3.getStackInSlot(var8)))
				{
					IFluidContainerItem var9 = (IFluidContainerItem) var3.getStackInSlot(var8).getItem();
					FluidStack var10 = var9.drain(var3.getStackInSlot(var8), var2, false);
					if (var10 != null && FluidHelper.isFluidEqual(var1, var10) && var10.amount >= var2)
					{
						var4 = var3.getStackInSlot(var8);
						break;
					}
				}
			}

		return var4;
	}

	protected boolean canFillFluidContainerItems(FluidStack var1, IInventory var2)
	{
		return var1 != null && this.fillFluidContainerItems(var1, var2, false) >= var1.amount;
	}

	protected int fillFluidContainerItems(FluidStack var1, IInventory var2, boolean var3)
	{
		if (var1 == null)
			return 0;
		else
		{
			int var4 = var1.amount;

			for (int var5 = 0; var5 < var2.getSizeInventory() && var1.amount > 0; ++var5)
			{
				var1.amount -= FluidHelper.fillFluidContainerItem(var2.getStackInSlot(var5), var1, var3);
			}

			int var6 = var4 - var1.amount;
			var1.amount = var4;
			return var6;
		}
	}

	@Override
	public boolean canItemEditBlocks()
	{
		return true;
	}

	@Override
	public IIcon getIconIndex(ItemStack var1)
	{
		return this.getIcon(var1, 0);
	}

	@Override
	public IIcon getIcon(ItemStack var1, int var2)
	{
		return this.getMode(var1) == 0 ? this.fillIcon : this.drainIcon;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerIcons(IIconRegister var1)
	{
		this.fillIcon = var1.registerIcon(this.getIconString() + "_Input");
		this.drainIcon = var1.registerIcon(this.getIconString() + "_Output");
	}

	@Override
	public int getNumModes(ItemStack var1)
	{
		return 2;
	}
}
