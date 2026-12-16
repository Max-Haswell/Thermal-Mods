package cofh.thermalexpansion.item.tool;

import cofh.api.energy.IEnergyContainerItem;
import cofh.api.energy.IEnergyProvider;
import cofh.api.energy.IEnergyReceiver;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.EnergyHelper;
import cofh.lib.util.helpers.ServerHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public class ItemTransfuser extends ItemToolBase
{
	IIcon extractIcon;
	IIcon transferIcon;
	static final int INPUT = 0;
	static final int OUTPUT = 1;
	static final int TRANSFER = 100000;

	public ItemTransfuser()
	{
		super("transfuser");
		this.setTextureName("thermalexpansion:tool/Transfuser");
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
		MovingObjectPosition var4 = BlockHelper.getCurrentMovingObjectPosition(var3, this.getMode(var1) == 0);
		if (var4 != null)
		{
			if (ServerHelper.isServerWorld(var2))
			{
				// TODO gamerforEA code start
				if (EventUtils.cantBreak(var3, var4.blockX, var4.blockY, var4.blockZ))
					return false;
				// TODO gamerforEA code end

				TileEntity var5 = var2.getTileEntity(var4.blockX, var4.blockY, var4.blockZ);
				ForgeDirection var6 = ForgeDirection.values()[var4.sideHit];
				boolean var8 = false;
				if (this.getMode(var1) == 0)
				{
					if (EnergyHelper.isEnergyProviderFromSide(var5, var6))
					{
						IEnergyProvider var9 = (IEnergyProvider) var5;
						int var7 = var9.extractEnergy(var6, 100000, true);
						if (var7 <= 0)
						{
							var7 = var9.extractEnergy(ForgeDirection.UNKNOWN, 100000, true);
							var9.extractEnergy(ForgeDirection.UNKNOWN, this.chargeEnergyContainerItems(var7, var3.inventory, false), false);
						}
						else
							var9.extractEnergy(var6, this.chargeEnergyContainerItems(var7, var3.inventory, false), false);

						var8 = true;
					}
				}
				else if (this.getMode(var1) == 1 && EnergyHelper.isEnergyReceiverFromSide(var5, var6))
				{
					IEnergyReceiver var14 = (IEnergyReceiver) var5;
					ItemStack var10 = null;
					var10 = this.findTransferContainerItem(var3.inventory);
					if (var10 != null)
					{
						IEnergyContainerItem var11 = (IEnergyContainerItem) var10.getItem();
						int var12 = var11.extractEnergy(var10, 100000, true);
						if (var14.receiveEnergy(var6, var12, true) > 0)
							var11.extractEnergy(var10, var14.receiveEnergy(var6, var12, false), false);
						else
							var11.extractEnergy(var10, var14.receiveEnergy(ForgeDirection.UNKNOWN, var12, false), false);

						var8 = true;
					}
				}

				if (var8)
				{
					var3.openContainer.detectAndSendChanges();
					((EntityPlayerMP) var3).sendContainerAndContentsToPlayer(var3.openContainer, var3.openContainer.getInventory());
					return true;
				}
			}

			var3.swingItem();
		}

		return false;
	}

	protected ItemStack findTransferContainerItem(IInventory var1)
	{
		ItemStack var2 = null;

		for (int var3 = 0; var3 < var1.getSizeInventory(); ++var3)
		{
			if (EnergyHelper.isEnergyContainerItem(var1.getStackInSlot(var3)))
			{
				IEnergyContainerItem var4 = (IEnergyContainerItem) var1.getStackInSlot(var3).getItem();
				int var5 = var4.extractEnergy(var1.getStackInSlot(var3), 100000, true);
				if (var5 > 0)
				{
					var2 = var1.getStackInSlot(var3);
					break;
				}
			}
		}

		return var2;
	}

	protected int chargeEnergyContainerItems(int amount, IInventory inventory, boolean doCharge)
	{
		if (amount <= 0)
			return 0;

		int prevAmount = amount;

		for (int slot = 0; slot < inventory.getSizeInventory() && amount > 0; ++slot)
		{
			amount -= EnergyHelper.insertEnergyIntoContainer(inventory.getStackInSlot(slot), amount, doCharge);
		}

		return prevAmount - amount;
	}

	@Override
	public IIcon getIconIndex(ItemStack var1)
	{
		return this.getIcon(var1, 0);
	}

	@Override
	public IIcon getIcon(ItemStack var1, int var2)
	{
		return this.getMode(var1) == 0 ? this.extractIcon : this.transferIcon;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerIcons(IIconRegister var1)
	{
		this.extractIcon = var1.registerIcon(this.getIconString() + "_Input");
		this.transferIcon = var1.registerIcon(this.getIconString() + "_Output");
	}

	@Override
	public int getNumModes(ItemStack var1)
	{
		return 2;
	}
}
