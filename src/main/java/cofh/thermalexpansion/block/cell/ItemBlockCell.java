package cofh.thermalexpansion.block.cell;

import cofh.api.energy.IEnergyContainerItem;
import cofh.api.tileentity.IRedstoneControl.ControlMode;
import cofh.core.item.ItemBlockBase;
import cofh.lib.util.helpers.*;
import cofh.thermalexpansion.util.helpers.ReconfigurableHelper;
import com.gamerforea.cofh.EventConfig;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;

import java.util.List;

public class ItemBlockCell extends ItemBlockBase implements IEnergyContainerItem
{
	public static ItemStack setDefaultTag(ItemStack var0, int var1)
	{
		ReconfigurableHelper.setFacing(var0, 3);
		ReconfigurableHelper.setSideCache(var0, ItemHelper.getItemDamage(var0) == BlockCell.Types.CREATIVE.ordinal() ? TileCellCreative.DEFAULT_SIDES : TileCell.DEFAULT_SIDES);
		RedstoneControlHelper.setControl(var0, ControlMode.LOW);
		EnergyHelper.setDefaultEnergyTag(var0, var1);
		var0.stackTagCompound.setInteger("Send", TileCell.MAX_SEND[var0.getItemDamage()]);
		var0.stackTagCompound.setInteger("Recv", TileCell.MAX_RECEIVE[var0.getItemDamage()]);
		return var0;
	}

	public ItemBlockCell(Block var1)
	{
		super(var1);
		this.setHasSubtypes(true);

		// TODO gamerforEA code start
		if (EventConfig.fixMaxDamage)
			this.setMaxDamage(0);
		else
			// TODO gamerforEA code en
			this.setMaxDamage(1);

		this.setMaxStackSize(1);
		this.setNoRepair();
	}

	// TODO gamerforEA code start
	@Override
	public boolean isRepairable()
	{
		return false;
	}

	@Override
	public boolean getIsRepairable(ItemStack stack1, ItemStack stack2)
	{
		return false;
	}
	// TODO gamerforEA code end

	@Override
	public String getUnlocalizedName(ItemStack var1)
	{
		return "tile.thermalexpansion.cell." + BlockCell.NAMES[ItemHelper.getItemDamage(var1)] + ".name";
	}

	@Override
	public int getDisplayDamage(ItemStack var1)
	{
		return var1.stackTagCompound == null ? TileCell.CAPACITY[ItemHelper.getItemDamage(var1)] : TileCell.CAPACITY[ItemHelper.getItemDamage(var1)] - var1.stackTagCompound.getInteger("Energy");
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		// TODO gamerforEA code start
		if (EventConfig.fixMaxDamage)
			return super.getMaxDamage(stack);
		// TODO gamerforEA code end

		return TileCell.CAPACITY[ItemHelper.getItemDamage(stack)];
	}

	@Override
	public boolean isDamaged(ItemStack var1)
	{
		return ItemHelper.getItemDamage(var1) != BlockCell.Types.CREATIVE.ordinal();
	}

	@Override
	public EnumRarity getRarity(ItemStack var1)
	{
		switch (BlockCell.Types.values()[ItemHelper.getItemDamage(var1)])
		{
			case CREATIVE:
				return EnumRarity.epic;
			case RESONANT:
				return EnumRarity.rare;
			case REINFORCED:
				return EnumRarity.uncommon;
			default:
				return EnumRarity.common;
		}
	}

	@Override
	public void addInformation(ItemStack var1, EntityPlayer var2, List var3, boolean var4)
	{
		if (var1.stackTagCompound == null)
			setDefaultTag(var1, 0);

		SecurityHelper.addOwnerInformation(var1, var3);
		if (StringHelper.displayShiftForDetail && !StringHelper.isShiftKeyDown())
			var3.add(StringHelper.shiftForDetails());

		if (StringHelper.isShiftKeyDown())
		{
			SecurityHelper.addAccessInformation(var1, var3);
			if (ItemHelper.getItemDamage(var1) == BlockCell.Types.CREATIVE.ordinal())
				var3.add(StringHelper.localize("info.cofh.charge") + ": 1.21G RF");
			else
				var3.add(StringHelper.localize("info.cofh.charge") + ": " + StringHelper.getScaledNumber((long) var1.stackTagCompound.getInteger("Energy")) + " / " + StringHelper.getScaledNumber((long) TileCell.CAPACITY[ItemHelper.getItemDamage(var1)]) + " RF");

			var3.add(StringHelper.localize("info.cofh.send") + "/" + StringHelper.localize("info.cofh.receive") + ": " + var1.stackTagCompound.getInteger("Send") + "/" + var1.stackTagCompound.getInteger("Recv") + " RF/t");
			RedstoneControlHelper.addRSControlInformation(var1, var3);
		}
	}

	@Override
	public int receiveEnergy(ItemStack stack, int maxRecieve, boolean simulate)
	{
		if (stack.stackTagCompound == null)
			setDefaultTag(stack, 0);

		// TODO gamerforEA code start
		if (maxRecieve <= 0)
			return 0;
		// TODO gamerforEA code end

		int type = ItemHelper.getItemDamage(stack);
		if (type == BlockCell.Types.CREATIVE.ordinal())
			return 0;
		int energy = stack.stackTagCompound.getInteger("Energy");
		int recieved = Math.min(maxRecieve, Math.min(TileCell.CAPACITY[type] - energy, TileCell.MAX_RECEIVE[type]));

		// TODO gamerforEA code start
		if (recieved <= 0)
			return 0;
		// TODO gamerforEA code end

		if (!simulate)
		{
			energy = energy + recieved;
			stack.stackTagCompound.setInteger("Energy", energy);
		}

		return recieved;
	}

	@Override
	public int extractEnergy(ItemStack stack, int maxExtract, boolean simulate)
	{
		if (stack.stackTagCompound == null)
			setDefaultTag(stack, 0);

		// TODO gamerforEA code start
		if (maxExtract <= 0)
			return 0;
		// TODO gamerforEA code end

		int type = ItemHelper.getItemDamage(stack);
		if (type == BlockCell.Types.CREATIVE.ordinal())
			return maxExtract;
		int energy = stack.stackTagCompound.getInteger("Energy");
		int extracted = Math.min(maxExtract, Math.min(energy, TileCell.MAX_SEND[type]));

		// TODO gamerforEA code start
		if (extracted <= 0)
			return 0;
		// TODO gamerforEA code end

		if (!simulate)
		{
			energy = energy - extracted;
			stack.stackTagCompound.setInteger("Energy", energy);
		}

		return extracted;
	}

	@Override
	public int getEnergyStored(ItemStack var1)
	{
		if (var1.stackTagCompound == null)
			setDefaultTag(var1, 0);

		return var1.stackTagCompound.getInteger("Energy");
	}

	@Override
	public int getMaxEnergyStored(ItemStack var1)
	{
		return TileCell.CAPACITY[ItemHelper.getItemDamage(var1)];
	}
}
