package cofh.thermalexpansion.block.tank;

import cofh.core.item.ItemBlockBase;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import com.gamerforea.cofh.EventConfig;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.util.List;

public class ItemBlockTank extends ItemBlockBase implements IFluidContainerItem
{
	public ItemBlockTank(Block var1)
	{
		super(var1);
		this.setHasSubtypes(true);
		this.setMaxDamage(0);
		this.setMaxStackSize(1);
		this.setNoRepair();
	}

	@Override
	public int getItemStackLimit(ItemStack stack)
	{
		// TODO gamerforEA code start
		if (EventConfig.fixMaxStackSize)
			return super.getItemStackLimit(stack);
		// TODO gamerforEA code end

		return stack.stackTagCompound != null && stack.stackTagCompound.hasKey("Fluid") ? super.getItemStackLimit(stack) : 64;
	}

	@Override
	public String getUnlocalizedName(ItemStack var1)
	{
		return "tile.thermalexpansion.tank." + BlockTank.NAMES[ItemHelper.getItemDamage(var1)] + ".name";
	}

	@Override
	public EnumRarity getRarity(ItemStack var1)
	{
		switch (BlockTank.Types.values()[ItemHelper.getItemDamage(var1)])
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
		if (StringHelper.displayShiftForDetail && !StringHelper.isShiftKeyDown())
			var3.add(StringHelper.shiftForDetails());

		if (StringHelper.isShiftKeyDown())
			if (var1.stackTagCompound != null && var1.stackTagCompound.hasKey("Fluid"))
			{
				FluidStack var5 = FluidStack.loadFluidStackFromNBT(var1.stackTagCompound.getCompoundTag("Fluid"));
				if (var5 != null)
				{
					String var6 = "§7";
					if (var5.getFluid().getRarity() == EnumRarity.uncommon)
						var6 = "§e";
					else if (var5.getFluid().getRarity() == EnumRarity.rare)
						var6 = "§b";
					else if (var5.getFluid().getRarity() == EnumRarity.epic)
						var6 = "§d";

					var3.add(StringHelper.localize("info.cofh.fluid") + ": " + var6 + var5.getFluid().getLocalizedName(var5) + "§7");
					if (ItemHelper.getItemDamage(var1) == BlockTank.Types.CREATIVE.ordinal())
						var3.add(StringHelper.localize("info.cofh.infinite") + " " + StringHelper.localize("info.cofh.source"));
					else
						var3.add(StringHelper.localize("info.cofh.level") + ": " + var5.amount + " / " + TileTank.CAPACITY[ItemHelper.getItemDamage(var1)] + " mB");
				}
				else
				{
					var3.add(StringHelper.localize("info.cofh.fluid") + ": " + StringHelper.localize("info.cofh.empty"));
					if (ItemHelper.getItemDamage(var1) == BlockTank.Types.CREATIVE.ordinal())
						var3.add(StringHelper.localize("info.cofh.infinite") + " " + StringHelper.localize("info.cofh.source"));
					else
						var3.add(StringHelper.localize("info.cofh.level") + ": 0 / " + TileTank.CAPACITY[ItemHelper.getItemDamage(var1)] + " mB");
				}

			}
			else
			{
				var3.add(StringHelper.localize("info.cofh.fluid") + ": " + StringHelper.localize("info.cofh.empty"));
				if (ItemHelper.getItemDamage(var1) == BlockTank.Types.CREATIVE.ordinal())
					var3.add(StringHelper.localize("info.cofh.infinite") + " " + StringHelper.localize("info.cofh.source"));
				else
					var3.add(StringHelper.localize("info.cofh.level") + ": 0 / " + TileTank.CAPACITY[ItemHelper.getItemDamage(var1)] + " mB");

			}
	}

	@Override
	public FluidStack getFluid(ItemStack var1)
	{
		return var1.stackTagCompound != null && var1.stackTagCompound.hasKey("Fluid") ? FluidStack.loadFluidStackFromNBT(var1.stackTagCompound.getCompoundTag("Fluid")) : null;
	}

	@Override
	public int getCapacity(ItemStack var1)
	{
		return TileTank.CAPACITY[ItemHelper.getItemDamage(var1)];
	}

	@Override
	public int fill(ItemStack var1, FluidStack var2, boolean var3)
	{
		if (var2 != null && var1.stackSize <= 1)
		{
			int var4 = this.getCapacity(var1);
			if (!var3)
			{
				if (var1.stackTagCompound != null && var1.stackTagCompound.hasKey("Fluid"))
				{
					FluidStack var9 = FluidStack.loadFluidStackFromNBT(var1.stackTagCompound.getCompoundTag("Fluid"));
					return var9 == null ? Math.min(var4, var2.amount) : !var9.isFluidEqual(var2) ? 0 : Math.min(var4 - var9.amount, var2.amount);
				}
				return Math.min(var4, var2.amount);
			}
			if (var1.stackTagCompound == null)
				var1.stackTagCompound = new NBTTagCompound();

			if (!var1.stackTagCompound.hasKey("Fluid"))
			{
				NBTTagCompound var8 = var2.writeToNBT(new NBTTagCompound());
				if (var4 < var2.amount)
				{
					var8.setInteger("Amount", var4);
					var1.stackTagCompound.setTag("Fluid", var8);
					return var4;
				}
				var8.setInteger("Amount", var2.amount);
				var1.stackTagCompound.setTag("Fluid", var8);
				return var2.amount;
			}
			NBTTagCompound var5 = var1.stackTagCompound.getCompoundTag("Fluid");
			FluidStack var6 = FluidStack.loadFluidStackFromNBT(var5);
			if (!var6.isFluidEqual(var2))
				return 0;
			int var7 = var4 - var6.amount;
			if (var2.amount < var7)
			{
				var6.amount += var2.amount;
				var7 = var2.amount;
			}
			else
				var6.amount = var4;

			var1.stackTagCompound.setTag("Fluid", var6.writeToNBT(var5));
			return var7;
		}
		return 0;
	}

	@Override
	public FluidStack drain(ItemStack var1, int var2, boolean var3)
	{
		if (var1.stackTagCompound != null && var1.stackTagCompound.hasKey("Fluid") && var2 != 0 && var1.stackSize <= 1)
		{
			FluidStack var4 = FluidStack.loadFluidStackFromNBT(var1.stackTagCompound.getCompoundTag("Fluid"));
			if (var4 == null)
				return null;
			int var5 = Math.min(var4.amount, var2);
			if (var3 && ItemHelper.getItemDamage(var1) != BlockTank.Types.CREATIVE.ordinal())
			{
				if (var2 >= var4.amount)
				{
					var1.stackTagCompound.removeTag("Fluid");
					if (var1.stackTagCompound.hasNoTags())
						var1.stackTagCompound = null;

					return var4;
				}

				NBTTagCompound var6 = var1.stackTagCompound.getCompoundTag("Fluid");
				var6.setInteger("Amount", var6.getInteger("Amount") - var5);
				var1.stackTagCompound.setTag("Fluid", var6);
			}

			var4.amount = var5;
			return var4;
		}
		return null;
	}
}
