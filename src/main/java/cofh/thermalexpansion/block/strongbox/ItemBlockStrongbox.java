package cofh.thermalexpansion.block.strongbox;

import cofh.api.item.IInventoryContainerItem;
import cofh.core.CoFHProps;
import cofh.core.enchantment.CoFHEnchantment;
import cofh.core.item.ItemBlockBase;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.lib.util.helpers.StringHelper;
import com.gamerforea.cofh.EventConfig;
import net.minecraft.block.Block;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;

import java.util.List;

public class ItemBlockStrongbox extends ItemBlockBase implements IInventoryContainerItem
{
	public ItemBlockStrongbox(Block var1)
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

		return stack.stackTagCompound != null && stack.stackTagCompound.hasKey("Inventory", 9) && stack.stackTagCompound.getTagList("Inventory", stack.stackTagCompound.getId()).tagCount() > 0 ? super.getItemStackLimit(stack) : 64;
	}

	@Override
	public String getUnlocalizedName(ItemStack var1)
	{
		return "tile.thermalexpansion.strongbox." + BlockStrongbox.NAMES[ItemHelper.getItemDamage(var1)] + ".name";
	}

	@Override
	public EnumRarity getRarity(ItemStack var1)
	{
		switch (BlockStrongbox.Types.values()[ItemHelper.getItemDamage(var1)])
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
		SecurityHelper.addOwnerInformation(var1, var3);
		if (StringHelper.displayShiftForDetail && !StringHelper.isShiftKeyDown())
			var3.add(StringHelper.shiftForDetails());

		if (StringHelper.isShiftKeyDown())
		{
			SecurityHelper.addAccessInformation(var1, var3);
			ItemHelper.addInventoryInformation(var1, var3);
		}
	}

	@Override
	public int getItemEnchantability()
	{
		return 10;
	}

	@Override
	public boolean isItemTool(ItemStack var1)
	{
		return true;
	}

	public static int getStorageIndex(int var0, int var1)
	{
		return var0 > 0 ? 2 * var0 + var1 : 0;
	}

	public static int getStorageIndex(ItemStack var0)
	{
		int var1 = var0.getItemDamage();
		int var2 = EnchantmentHelper.getEnchantmentLevel(CoFHEnchantment.holding.effectId, var0);
		return getStorageIndex(var1, var2);
	}

	@Override
	public int getSizeInventory(ItemStack var1)
	{
		return CoFHProps.STORAGE_SIZE[Math.min(12, getStorageIndex(var1))];
	}
}
