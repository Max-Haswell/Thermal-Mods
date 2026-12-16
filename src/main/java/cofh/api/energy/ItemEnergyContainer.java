package cofh.api.energy;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class ItemEnergyContainer extends Item implements IEnergyContainerItem
{
	protected int capacity;
	protected int maxReceive;
	protected int maxExtract;

	public ItemEnergyContainer()
	{
	}

	public ItemEnergyContainer(int var1)
	{
		this(var1, var1, var1);
	}

	public ItemEnergyContainer(int var1, int var2)
	{
		this(var1, var2, var2);
	}

	public ItemEnergyContainer(int var1, int var2, int var3)
	{
		this.capacity = var1;
		this.maxReceive = var2;
		this.maxExtract = var3;
	}

	public ItemEnergyContainer setCapacity(int var1)
	{
		this.capacity = var1;
		return this;
	}

	public void setMaxTransfer(int var1)
	{
		this.setMaxReceive(var1);
		this.setMaxExtract(var1);
	}

	public void setMaxReceive(int var1)
	{
		this.maxReceive = var1;
	}

	public void setMaxExtract(int var1)
	{
		this.maxExtract = var1;
	}

	@Override
	public int receiveEnergy(ItemStack stack, int maxRecieve, boolean simulate)
	{
		if (stack.stackTagCompound == null)
			stack.stackTagCompound = new NBTTagCompound();

		// TODO gamerforEA code start
		if (maxRecieve <= 0)
			return 0;
		// TODO gamerforEA code end

		int energy = stack.stackTagCompound.getInteger("Energy");
		int recieved = Math.min(this.capacity - energy, Math.min(this.maxReceive, maxRecieve));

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
		// TODO gamerforEA code start
		if (maxExtract <= 0)
			return 0;
		// TODO gamerforEA code end

		if (stack.stackTagCompound != null && stack.stackTagCompound.hasKey("Energy"))
		{
			int energy = stack.stackTagCompound.getInteger("Energy");
			int extracted = Math.min(energy, Math.min(this.maxExtract, maxExtract));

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
		return 0;
	}

	@Override
	public int getEnergyStored(ItemStack var1)
	{
		return var1.stackTagCompound != null && var1.stackTagCompound.hasKey("Energy") ? var1.stackTagCompound.getInteger("Energy") : 0;
	}

	@Override
	public int getMaxEnergyStored(ItemStack var1)
	{
		return this.capacity;
	}
}
