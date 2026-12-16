package cofh.thermalexpansion.item;

import cofh.api.item.IInventoryContainerItem;
import cofh.api.tileentity.ISecurable.AccessMode;
import cofh.core.CoFHProps;
import cofh.core.RegistrySocial;
import cofh.core.enchantment.CoFHEnchantment;
import cofh.core.item.ItemBase;
import cofh.core.util.CoreUtils;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

public class ItemSatchel extends ItemBase implements IInventoryContainerItem
{
	public static boolean enableSecurity = true;
	IIcon[] latch = new IIcon[3];
	public static final String[] NAMES = { "creative", "basic", "hardened", "reinforced", "resonant" };
	public static boolean[] enable = { true, true, true, true, true };

	public static ItemStack setDefaultInventoryTag(ItemStack var0)
	{
		if (var0.stackTagCompound == null)
			var0.setTagCompound(new NBTTagCompound());

		var0.stackTagCompound.setBoolean("Accessible", true);
		return var0;
	}

	public static boolean needsTag(ItemStack var0)
	{
		return var0.stackTagCompound == null || !var0.stackTagCompound.hasKey("Accessible");
	}

	public static void configure()
	{
		String var0 = "Enable this to allow for Satchels to be securable.";
		enableSecurity = ThermalExpansion.config.get("Security", "Satchel.All.Securable", enableSecurity, var0);
	}

	public ItemSatchel()
	{
		super("thermalexpansion");
		this.setMaxStackSize(1);
		this.setCreativeTab(ThermalExpansion.tabTools);
		this.setNoRepair();
	}

	@Override
	public void getSubItems(Item var1, CreativeTabs var2, List var3)
	{
		if (enable[0])
			var3.add(setDefaultInventoryTag(new ItemStack(var1, 1, 0)));

		for (int var4 = 1; var4 < ItemSatchel.Types.values().length; ++var4)
		{
			var3.add(setDefaultInventoryTag(new ItemStack(var1, 1, var4)));
		}

	}

	@Override
	public String getUnlocalizedName(ItemStack var1)
	{
		return "item.thermalexpansion.satchel." + NAMES[var1.getItemDamage()];
	}

	@Override
	public void addInformation(ItemStack var1, EntityPlayer var2, List var3, boolean var4)
	{
		SecurityHelper.addOwnerInformation(var1, var3);
		if (StringHelper.displayShiftForDetail && !StringHelper.isShiftKeyDown())
		{
			var3.add(StringHelper.shiftForDetails());
			if (!StringHelper.isShiftKeyDown())
				return;
		}

		SecurityHelper.addAccessInformation(var1, var3);
		ItemHelper.addInventoryInformation(var1, var3);
	}

	@Override
	public ItemStack onItemRightClick(ItemStack var1, World var2, EntityPlayer var3)
	{
		if (CoreUtils.isFakePlayer(var3))
			return var1;
		if (needsTag(var1))
			setDefaultInventoryTag(var1);

		if (ServerHelper.isServerWorld(var2))
		{
			if (SecurityHelper.isSecure(var1) && SecurityHelper.isDefaultUUID(SecurityHelper.getOwner(var1).getId()))
			{
				SecurityHelper.setOwner(var1, var3.getGameProfile());
				var3.addChatMessage(new ChatComponentTranslation("chat.cofh.secureItem"));
				return var1;
			}

			if (canPlayerAccess(var1, var3))
				var3.openGui(ThermalExpansion.instance, 1, var2, 0, 0, 0);
			else if (SecurityHelper.isSecure(var1))
				var3.addChatMessage(new ChatComponentTranslation("chat.cofh.secure", SecurityHelper.getOwnerName(var1)));
		}

		return var1;
	}

	@Override
	public boolean onItemUse(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		return false;
	}

	@Override
	public boolean isFull3D()
	{
		return false;
	}

	@Override
	public boolean isItemTool(ItemStack var1)
	{
		return true;
	}

	@Override
	public boolean requiresMultipleRenderPasses()
	{
		return true;
	}

	@Override
	public int getItemEnchantability()
	{
		return 10;
	}

	@Override
	public IIcon getIcon(ItemStack var1, int var2)
	{
		return var2 == 0 ? super.getIcon(var1, var2) : SecurityHelper.isSecure(var1) ? this.latch[SecurityHelper.getAccess(var1).ordinal()] : this.latch[0];
	}

	@Override
	public void registerIcons(IIconRegister var1)
	{
		super.registerIcons(var1);
		this.latch[0] = var1.registerIcon(this.modName + ":" + this.getUnlocalizedName().replace("item." + this.modName + ".", "") + "/" + "LatchPublic");
		this.latch[1] = var1.registerIcon(this.modName + ":" + this.getUnlocalizedName().replace("item." + this.modName + ".", "") + "/" + "LatchFriends");
		this.latch[2] = var1.registerIcon(this.modName + ":" + this.getUnlocalizedName().replace("item." + this.modName + ".", "") + "/" + "LatchPrivate");
	}

	public static boolean canPlayerAccess(ItemStack stack, EntityPlayer player)
	{
		if (!SecurityHelper.isSecure(stack))
			return true;
		String playerName = player.getCommandSenderName();
		AccessMode accessMode = SecurityHelper.getAccess(stack);
		if (!accessMode.isPublic() && (!CoFHProps.enableOpSecureAccess || !CoreUtils.isOp(playerName)))
		{
			GameProfile ownerProfile = SecurityHelper.getOwner(stack);
			UUID ownerId = ownerProfile.getId();
			if (SecurityHelper.isDefaultUUID(ownerId))
				return true;
			UUID playerId = SecurityHelper.getID(player);
			boolean result = ownerId.equals(playerId) || accessMode.isRestricted() && RegistrySocial.playerHasAccess(playerName, ownerProfile);

			// TODO gamerforEA code start
			if (!result && ModUtils.hasPermission(player, EventConfig.bypassSecurityPermission))
				return true;
			// TODO gamerforEA code end

			return result;
		}
		return true;
	}

	public static boolean isEnchanted(ItemStack var0)
	{
		return EnchantmentHelper.getEnchantmentLevel(CoFHEnchantment.holding.effectId, var0) > 0;
	}

	public static int getStorageIndex(int var0, int var1)
	{
		return var0 > 0 ? Math.min(var0 + var1, CoFHProps.STORAGE_SIZE.length - 1) : 0;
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
		return CoFHProps.STORAGE_SIZE[getStorageIndex(var1)];
	}

	static
	{
		String var0 = "Item.Satchel.";
		enable[0] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[0]), "Enable", enable[0]);

		for (int var1 = 1; var1 < ItemSatchel.Types.values().length; ++var1)
		{
			enable[var1] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[var1]), "Recipe", enable[var1]);
		}

	}

	public enum Types
	{
		CREATIVE,
		BASIC,
		HARDENED,
		REINFORCED,
		RESONANT
	}
}
