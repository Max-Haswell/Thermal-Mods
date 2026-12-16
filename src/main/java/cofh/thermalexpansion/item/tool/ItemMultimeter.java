package cofh.thermalexpansion.item.tool;

import cofh.api.block.IBlockConfigGui;
import cofh.api.block.IBlockDebug;
import cofh.api.block.IBlockInfo;
import cofh.api.tileentity.ITileInfo;
import cofh.core.chat.ChatHelper;
import cofh.core.item.ItemBase;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import com.gamerforea.eventhelper.util.EventUtils;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;

public class ItemMultimeter extends ItemBase
{
	public ItemMultimeter()
	{
		super("thermalexpansion");
		this.setMaxStackSize(1);
		this.setCreativeTab(ThermalExpansion.tabTools);
	}

	@Override
	public void addInformation(ItemStack var1, EntityPlayer var2, List var3, boolean var4)
	{
		if (StringHelper.displayShiftForDetail && !StringHelper.isShiftKeyDown())
			var3.add(StringHelper.shiftForDetails());

		if (StringHelper.isShiftKeyDown())
			if (ItemHelper.getItemDamage(var1) == 0)
			{
				var3.add(StringHelper.getInfoText("info.thermalexpansion.tool.multimeter.0"));
				var3.add(StringHelper.getNoticeText("info.thermalexpansion.tool.multimeter.1"));
			}
	}

	@Override
	public boolean hasEffect(ItemStack var1)
	{
		return ItemHelper.getItemDamage(var1) != 0;
	}

	@Override
	public boolean isFull3D()
	{
		return false;
	}

	@Override
	public boolean onItemUse(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		return false;
	}

	@Override
	public boolean onItemUseFirst(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		boolean var11 = this.doItemUse(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10);
		if (var11)
			ServerHelper.sendItemUsePacket(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10);

		return var11;
	}

	public boolean doItemUse(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		// TODO gamerforEA code start
		if (EventUtils.cantBreak(var2, var4, var5, var6))
			return false;
		// TODO gamerforEA code end

		var2.swingItem();
		Block var11 = var3.getBlock(var4, var5, var6);
		ArrayList var12 = new ArrayList();
		if (ItemHelper.getItemDamage(var1) == 0)
		{
			if (ServerHelper.isClientWorld(var3))
			{
				if (!(var11 instanceof IBlockConfigGui) && !(var11 instanceof IBlockInfo))
				{
					TileEntity var15 = var3.getTileEntity(var4, var5, var6);
					return var15 instanceof ITileInfo;
				}
				else
					return true;
			}
			else if (var2.isSneaking() && var11 instanceof IBlockConfigGui && ((IBlockConfigGui) var11).openConfigGui(var3, var4, var5, var6, ForgeDirection.VALID_DIRECTIONS[var7], var2))
				return true;
			else if (var11 instanceof IBlockInfo)
			{
				((IBlockInfo) var11).getBlockInfo(var3, var4, var5, var6, ForgeDirection.VALID_DIRECTIONS[var7], var2, var12, false);
				ChatHelper.sendIndexedChatMessagesToPlayer(var2, var12);
				var12.clear();
				return true;
			}
			else
			{
				TileEntity var14 = var3.getTileEntity(var4, var5, var6);
				if (var14 instanceof ITileInfo)
				{
					if (ServerHelper.isServerWorld(var3))
					{
						((ITileInfo) var14).getTileInfo(var12, ForgeDirection.UNKNOWN, var2, false);
						ChatHelper.sendIndexedChatMessagesToPlayer(var2, var12);
					}

					var12.clear();
					return true;
				}
				else
				{
					var12.clear();
					return false;
				}
			}
		}
		else if (var2.isSneaking() && var11 instanceof IBlockDebug)
		{
			((IBlockDebug) var11).debugBlock(var3, var4, var5, var6, ForgeDirection.VALID_DIRECTIONS[var7], var2);
			return true;
		}
		else if (var11 instanceof IBlockInfo)
		{
			if (ServerHelper.isClientWorld(var3))
				var12.add(new ChatComponentText("-Client-"));
			else
				var12.add(new ChatComponentText("-Server-"));

			((IBlockInfo) var11).getBlockInfo(var3, var4, var5, var6, ForgeDirection.VALID_DIRECTIONS[var7], var2, var12, true);
			ChatHelper.sendIndexedChatMessagesToPlayer(var2, var12);
			var12.clear();
			return true;
		}
		else
		{
			TileEntity var13 = var3.getTileEntity(var4, var5, var6);
			if (var13 instanceof ITileInfo)
			{
				if (ServerHelper.isServerWorld(var3))
				{
					((ITileInfo) var13).getTileInfo(var12, ForgeDirection.UNKNOWN, var2, var2.isSneaking());
					ChatHelper.sendIndexedChatMessagesToPlayer(var2, var12);
				}

				var12.clear();
				return true;
			}
			else
			{
				var12.clear();
				return false;
			}
		}
	}
}
