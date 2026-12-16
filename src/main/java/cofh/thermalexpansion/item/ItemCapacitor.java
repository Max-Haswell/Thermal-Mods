package cofh.thermalexpansion.item;

import cofh.api.energy.IEnergyContainerItem;
import cofh.core.item.ItemBase;
import cofh.core.util.CoreUtils;
import cofh.lib.util.helpers.EnergyHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import com.gamerforea.cofh.EventConfig;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.List;

public class ItemCapacitor extends ItemBase implements IEnergyContainerItem
{
	public static final String[] NAMES = { "creative", "potato", "basic", "hardened", "reinforced", "resonant" };
	public static boolean[] ENABLE = { true, true, true, true, true, true };
	public static int[] SEND = { 100000, 160, 80, 400, 4000, 16000 };
	public static int[] RECEIVE = { 0, 0, 200, 800, 8000, 32000 };
	public static int[] CAPACITY = { 100000, 32000, 80000, 400000, 4000000, 20000000 };

	public ItemCapacitor()
	{
		super("thermalexpansion");

		// TODO gamerforEA code start
		if (EventConfig.fixMaxDamage)
		{
			this.setHasSubtypes(true);
			this.setMaxDamage(0);
		}
		else
			// TODO gamerforEA code end
			this.setMaxDamage(1);

		this.setMaxStackSize(1);
		this.setCreativeTab(ThermalExpansion.tabTools);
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
	public void getSubItems(Item var1, CreativeTabs var2, List var3)
	{
		if (ENABLE[0])
			var3.add(EnergyHelper.setDefaultEnergyTag(new ItemStack(var1, 1, Types.CREATIVE.ordinal()), CAPACITY[Types.CREATIVE.ordinal()]));

		var3.add(EnergyHelper.setDefaultEnergyTag(new ItemStack(var1, 1, ItemCapacitor.Types.POTATO.ordinal()), CAPACITY[ItemCapacitor.Types.POTATO.ordinal()]));

		for (int var4 = 2; var4 < ItemCapacitor.Types.values().length; ++var4)
		{
			var3.add(EnergyHelper.setDefaultEnergyTag(new ItemStack(var1, 1, var4), 0));
			var3.add(EnergyHelper.setDefaultEnergyTag(new ItemStack(var1, 1, var4), CAPACITY[var4]));
		}

	}

	@Override
	public String getUnlocalizedName(ItemStack var1)
	{
		return "item.thermalexpansion.capacitor." + NAMES[ItemHelper.getItemDamage(var1)];
	}

	@Override
	public void addInformation(ItemStack var1, EntityPlayer var2, List var3, boolean var4)
	{
		if (StringHelper.displayShiftForDetail && !StringHelper.isShiftKeyDown())
			var3.add(StringHelper.shiftForDetails());

		if (var1.stackTagCompound == null)
			EnergyHelper.setDefaultEnergyTag(var1, 0);

		if (StringHelper.isShiftKeyDown())
		{
			if (ItemHelper.getItemDamage(var1) == ItemCapacitor.Types.CREATIVE.ordinal())
			{
				var3.add(StringHelper.localize("info.cofh.charge") + ": 1.21G RF");
				var3.add(StringHelper.localize("info.cofh.send") + "/" + StringHelper.localize("info.cofh.receive") + ": " + SEND[ItemCapacitor.Types.CREATIVE.ordinal()] + " RF/t");
			}
			else
			{
				var3.add(StringHelper.localize("info.cofh.charge") + ": " + StringHelper.getScaledNumber((long) var1.stackTagCompound.getInteger("Energy")) + " / " + StringHelper.getScaledNumber((long) CAPACITY[ItemHelper.getItemDamage(var1)]) + " RF");
				var3.add(StringHelper.localize("info.cofh.send") + "/" + StringHelper.localize("info.cofh.receive") + ": " + SEND[ItemHelper.getItemDamage(var1)] + "/" + RECEIVE[ItemHelper.getItemDamage(var1)] + " RF/t");
			}

			if (this.isActive(var1))
			{
				var3.add(StringHelper.getInfoText("info.thermalexpansion.capacitor.2"));
				var3.add(StringHelper.getInfoText("info.thermalexpansion.capacitor.4"));
				var3.add(StringHelper.getDeactivationText("info.thermalexpansion.capacitor.3"));
			}
			else
			{
				var3.add(StringHelper.getInfoText("info.thermalexpansion.capacitor.0"));
				var3.add(StringHelper.getInfoText("info.thermalexpansion.capacitor.4"));
				var3.add(StringHelper.getActivationText("info.thermalexpansion.capacitor.1"));
			}

			if (ItemHelper.getItemDamage(var1) == ItemCapacitor.Types.POTATO.ordinal())
				var3.add(StringHelper.getFlavorText("info.thermalexpansion.capacitor.potato"));

		}
	}

	@Override
	public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean inHand)
	{
		if (slot <= 8 && this.isActive(stack) && !inHand)
		{
			InventoryPlayer inventoryPlayer = ((EntityPlayer) entity).inventory;
			int energy = Math.min(this.getEnergyStored(stack), SEND[ItemHelper.getItemDamage(stack)]);
			ItemStack currentStack = inventoryPlayer.getCurrentItem();
			if (EnergyHelper.isEnergyContainerItem(currentStack))
			{
				IEnergyContainerItem currentEnergyContainerItem = (IEnergyContainerItem) currentStack.getItem();
				this.extractEnergy(stack, currentEnergyContainerItem.receiveEnergy(currentStack, energy, false), false);
			}

		}
	}

	@Override
	public ItemStack onItemRightClick(ItemStack var1, World var2, EntityPlayer var3)
	{
		if (CoreUtils.isFakePlayer(var3))
			return var1;
		if (var3.isSneaking() && this.setActiveState(var1, !this.isActive(var1)))
			if (this.isActive(var1))
				var3.worldObj.playSoundAtEntity(var3, "random.orb", 0.2F, 0.8F);
			else
				var3.worldObj.playSoundAtEntity(var3, "random.orb", 0.2F, 0.5F);

		var3.swingItem();
		return var1;
	}

	@Override
	public boolean hasEffect(ItemStack var1)
	{
		return this.isActive(var1);
	}

	@Override
	public boolean isFull3D()
	{
		return true;
	}

	@Override
	public boolean isItemTool(ItemStack var1)
	{
		return false;
	}

	@Override
	public boolean isDamaged(ItemStack var1)
	{
		return ItemHelper.getItemDamage(var1) != ItemCapacitor.Types.CREATIVE.ordinal();
	}

	@Override
	public boolean onItemUse(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		return false;
	}

	@Override
	public int getDisplayDamage(ItemStack var1)
	{
		return var1.stackTagCompound == null ? CAPACITY[ItemHelper.getItemDamage(var1)] : CAPACITY[ItemHelper.getItemDamage(var1)] - var1.stackTagCompound.getInteger("Energy");
	}

	@Override
	public int getMaxDamage(ItemStack stack)
	{
		// TODO gamerforEA code start
		if (EventConfig.fixMaxDamage)
			return super.getMaxDamage(stack);
		// TODO gamerforEA code end

		return CAPACITY[ItemHelper.getItemDamage(stack)];
	}

	@Override
	public int receiveEnergy(ItemStack stack, int maxRecieve, boolean simulate)
	{
		int type = ItemHelper.getItemDamage(stack);
		if (type <= ItemCapacitor.Types.POTATO.ordinal())
			return 0;
		if (stack.stackTagCompound == null)
			EnergyHelper.setDefaultEnergyTag(stack, 0);

		// TODO gamerforEA code start
		if (maxRecieve <= 0)
			return 0;
		// TODO gamerforEA code end

		int energy = stack.stackTagCompound.getInteger("Energy");
		int recieved = Math.min(maxRecieve, Math.min(CAPACITY[type] - energy, RECEIVE[type]));

		// TODO gamerforEA code start
		if (recieved <= 0)
			return 0;
		// TODO gamerforEA code end

		if (!simulate && stack.getItemDamage() != ItemCapacitor.Types.CREATIVE.ordinal())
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
		int extracted = Math.min(maxExtract, Math.min(energy, SEND[ItemHelper.getItemDamage(stack)]));

		// TODO gamerforEA code start
		if (extracted <= 0)
			return 0;
		// TODO gamerforEA code end

		if (!simulate && stack.getItemDamage() != ItemCapacitor.Types.CREATIVE.ordinal())
		{
			energy = energy - extracted;
			stack.stackTagCompound.setInteger("Energy", energy);
			if (energy == 0 && stack.getItemDamage() == ItemCapacitor.Types.POTATO.ordinal())
				stack.func_150996_a(Items.baked_potato);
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
		return CAPACITY[var1.getItemDamage()];
	}

	public boolean isActive(ItemStack var1)
	{
		return var1.stackTagCompound != null && var1.stackTagCompound.getBoolean("Active");
	}

	public boolean setActiveState(ItemStack var1, boolean var2)
	{
		if (this.getEnergyStored(var1) > 0)
		{
			var1.stackTagCompound.setBoolean("Active", var2);
			return true;
		}
		var1.stackTagCompound.setBoolean("Active", false);
		return false;
	}

	static
	{
		String var0 = "Item.Capacitor.";
		String var1 = var0 + StringHelper.titleCase(NAMES[0]);
		ENABLE[0] = ThermalExpansion.config.get(var1, "Enable", ENABLE[0]);

		for (int var2 = 1; var2 < ItemCapacitor.Types.values().length; ++var2)
		{
			var1 = var0 + StringHelper.titleCase(NAMES[var2]);
			ENABLE[var2] = ThermalExpansion.config.get(var1, "Recipe", ENABLE[var2]);
		}

		var1 = var0 + StringHelper.titleCase(NAMES[5]);
		CAPACITY[5] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Capacity", CAPACITY[5]), CAPACITY[5] / 10, 1000000000);
		SEND[5] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Send", SEND[5]), SEND[5] / 10, SEND[5] * 1000);
		RECEIVE[5] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Receive", RECEIVE[5]), RECEIVE[5] / 10, RECEIVE[4] * 1000);
		var1 = var0 + StringHelper.titleCase(NAMES[4]);
		CAPACITY[4] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Capacity", CAPACITY[4]), CAPACITY[4] / 10, CAPACITY[5]);
		SEND[4] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Send", SEND[4]), SEND[4] / 10, SEND[4] * 1000);
		RECEIVE[4] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Receive", RECEIVE[4]), RECEIVE[4] / 10, RECEIVE[4] * 1000);
		var1 = var0 + StringHelper.titleCase(NAMES[3]);
		CAPACITY[3] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Capacity", CAPACITY[3]), CAPACITY[3] / 10, CAPACITY[4]);
		SEND[3] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Send", SEND[3]), SEND[3] / 10, SEND[3] * 1000);
		RECEIVE[3] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Receive", RECEIVE[3]), RECEIVE[3] / 10, RECEIVE[3] * 1000);
		var1 = var0 + StringHelper.titleCase(NAMES[2]);
		CAPACITY[2] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Capacity", CAPACITY[2]), CAPACITY[2] / 10, CAPACITY[3]);
		RECEIVE[2] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Receive", RECEIVE[2]), RECEIVE[2] / 10, RECEIVE[2] * 1000);
		SEND[2] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Send", SEND[2]), SEND[2] / 10, SEND[2] * 1000);
		var1 = var0 + StringHelper.titleCase(NAMES[1]);
		CAPACITY[1] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Capacity", CAPACITY[1]), CAPACITY[1] / 10, CAPACITY[2]);
		SEND[1] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Send", SEND[1]), SEND[1] / 10, SEND[1] * 1000);
		var1 = var0 + StringHelper.titleCase(NAMES[0]);
		SEND[0] = MathHelper.clamp(ThermalExpansion.config.get(var1, "Send", SEND[0]), SEND[0] / 10, SEND[0] * 1000);
		CAPACITY[0] = SEND[0];
	}

	public enum Types
	{
		CREATIVE,
		POTATO,
		BASIC,
		HARDENED,
		REINFORCED,
		RESONANT
	}
}
