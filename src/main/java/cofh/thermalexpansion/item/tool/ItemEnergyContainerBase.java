package cofh.thermalexpansion.item.tool;

import cofh.api.energy.IEnergyContainerItem;
import cofh.core.item.IEqualityOverrideItem;
import cofh.lib.util.helpers.EnergyHelper;
import cofh.lib.util.helpers.StringHelper;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import java.util.List;

public abstract class ItemEnergyContainerBase extends ItemToolBase
		implements IEnergyContainerItem, IEqualityOverrideItem
{
	public int maxEnergy = 80000;
	public int maxTransfer = 160;
	public int energyPerUse = 400;

	public ItemEnergyContainerBase(String var1)
	{
		super(var1);
	}

	public ItemEnergyContainerBase setEnergyParameters(int var1, int var2, int var3)
	{
		this.maxEnergy = var1;
		this.maxTransfer = var2;
		this.energyPerUse = var3;
		return this;
	}

	@Override
	public void getSubItems(Item var1, CreativeTabs var2, List var3)
	{
		var3.add(EnergyHelper.setDefaultEnergyTag(new ItemStack(var1, 1, 0), 0));
		var3.add(EnergyHelper.setDefaultEnergyTag(new ItemStack(var1, 1, 0), this.maxEnergy));
	}

	@Override
	protected void addInformationDelegate(ItemStack var1, EntityPlayer var2, List<String> var3, boolean var4)
	{
		super.addInformationDelegate(var1, var2, var3, var4);
		if (var1.stackTagCompound == null)
			EnergyHelper.setDefaultEnergyTag(var1, 0);

		var3.add(StringHelper.localize("info.cofh.charge") + ": " + var1.stackTagCompound.getInteger("Energy") + " / " + this.maxEnergy + " RF");
		var3.add("§6" + this.energyPerUse + " RF " + StringHelper.localize("info.cofh.perUse") + "§r");
	}

	@Override
	public boolean isDamaged(ItemStack var1)
	{
		return var1.getItemDamage() != 32767;
	}

	@Override
	public int getDisplayDamage(ItemStack var1)
	{
		if (var1.stackTagCompound == null)
			EnergyHelper.setDefaultEnergyTag(var1, 0);

		return 1 + this.maxEnergy - var1.stackTagCompound.getInteger("Energy");
	}

	@Override
	public int getMaxDamage(ItemStack var1)
	{
		return 1 + this.maxEnergy;
	}

	@Override
	public int receiveEnergy(ItemStack stack, int maxRecieve, boolean simulate)
	{
		if (stack.stackTagCompound == null)
			EnergyHelper.setDefaultEnergyTag(stack, 0);

		// TODO gamerforEA code start
		if (maxRecieve <= 0)
			return 0;
		// TODO gamerforEA code end

		int energy = stack.stackTagCompound.getInteger("Energy");
		int recieved = Math.min(maxRecieve, Math.min(this.maxEnergy - energy, this.maxTransfer));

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
			EnergyHelper.setDefaultEnergyTag(stack, 0);

		// TODO gamerforEA code start
		if (maxExtract <= 0)
			return 0;
		// TODO gamerforEA code end

		int energy = stack.stackTagCompound.getInteger("Energy");
		int extracted = Math.min(maxExtract, energy);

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
			EnergyHelper.setDefaultEnergyTag(var1, 0);

		return var1.stackTagCompound.getInteger("Energy");
	}

	@Override
	public int getMaxEnergyStored(ItemStack var1)
	{
		return this.maxEnergy;
	}

	@Override
	public boolean isLastHeldItemEqual(ItemStack var1, ItemStack var2)
	{
		NBTTagCompound var3 = var1.stackTagCompound;
		NBTTagCompound var4 = var2.stackTagCompound;
		if (var3 == var4)
			return true;
		if (var3 != null && var4 != null)
		{
			var3 = (NBTTagCompound) var3.copy();
			var4 = (NBTTagCompound) var4.copy();
			var3.removeTag("Energy");
			var4.removeTag("Energy");
			return var3.equals(var4);
		}
		return false;
	}
}
