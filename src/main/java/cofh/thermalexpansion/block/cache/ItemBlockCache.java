package cofh.thermalexpansion.block.cache;

import cofh.core.item.ItemBlockBase;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import com.gamerforea.cofh.EventConfig;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;

import java.util.List;

public class ItemBlockCache extends ItemBlockBase
{
	public ItemBlockCache(Block var1)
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

		return stack.stackTagCompound != null && stack.stackTagCompound.hasKey("Item") ? super.getItemStackLimit(stack) : 64;
	}

	@Override
	public String getUnlocalizedName(ItemStack var1)
	{
		return "tile.thermalexpansion.cache." + BlockCache.NAMES[ItemHelper.getItemDamage(var1)] + ".name";
	}

	@Override
	public EnumRarity getRarity(ItemStack var1)
	{
		switch (BlockCache.Types.values()[ItemHelper.getItemDamage(var1)])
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
		{
			var3.add(StringHelper.localize("info.cofh.capacity") + ": " + TileCache.CAPACITY[ItemHelper.getItemDamage(var1)]);
			if (var1.stackTagCompound == null)
				var3.add(StringHelper.localize("info.cofh.empty"));
			else
			{
				boolean var5 = var1.stackTagCompound.getBoolean("Lock");
				if (var5)
					var3.add(StringHelper.localize("info.cofh.locked"));
				else
					var3.add(StringHelper.localize("info.cofh.unlocked"));

				var3.add(StringHelper.localize("info.cofh.contents") + ":");
				if (var1.stackTagCompound.hasKey("Item"))
				{
					ItemStack var6 = ItemHelper.readItemStackFromNBT(var1.stackTagCompound.getCompoundTag("Item"));
					var3.add("    §a" + var6.stackSize + " " + StringHelper.getItemName(var6));
				}

			}
		}
	}
}
