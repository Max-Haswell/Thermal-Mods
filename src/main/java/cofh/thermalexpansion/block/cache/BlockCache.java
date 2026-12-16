package cofh.thermalexpansion.block.cache;

import cofh.api.tileentity.ISidedTexture;
import cofh.core.render.IconRegistry;
import cofh.core.util.crafting.RecipeUpgrade;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.BlockTEBase;
import cofh.thermalexpansion.util.Utils;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;

public class BlockCache extends BlockTEBase
{
	public static final String[] NAMES = { "creative", "basic", "hardened", "reinforced", "resonant" };
	public static boolean[] enable = new boolean[Types.values().length];
	public static ItemStack cacheCreative;
	public static ItemStack cacheBasic;
	public static ItemStack cacheHardened;
	public static ItemStack cacheReinforced;
	public static ItemStack cacheResonant;

	public BlockCache()
	{
		super(Material.iron);
		this.setHardness(15.0F);
		this.setResistance(25.0F);
		this.setBlockName("thermalexpansion.cache");
		this.setHarvestLevel("pickaxe", 1);
	}

	@Override
	public TileEntity createNewTileEntity(World var1, int var2)
	{
		return var2 >= Types.values().length ? null : var2 == Types.CREATIVE.ordinal() && !enable[Types.CREATIVE.ordinal()] ? null : new TileCache(var2);
	}

	@Override
	public void getSubBlocks(Item var1, CreativeTabs var2, List var3)
	{
		if (enable[0])
			var3.add(new ItemStack(var1, 1, 0));

		for (int var4 = 1; var4 < Types.values().length; ++var4)
		{
			var3.add(new ItemStack(var1, 1, var4));
		}
	}

	@Override
	public boolean hasComparatorInputOverride()
	{
		return true;
	}

	@Override
	public void onBlockPlacedBy(World var1, int var2, int var3, int var4, EntityLivingBase var5, ItemStack var6)
	{
		if (var1.getBlockMetadata(var2, var3, var4) == 0 && !enable[0])
			var1.setBlockToAir(var2, var3, var4);
		else
		{
			if (var6.stackTagCompound != null)
			{
				TileCache var7 = (TileCache) var1.getTileEntity(var2, var3, var4);
				var7.locked = var6.stackTagCompound.getBoolean("Lock");
				if (var6.stackTagCompound.hasKey("Item"))
				{
					ItemStack var8 = ItemHelper.readItemStackFromNBT(var6.stackTagCompound.getCompoundTag("Item"));
					var7.setStoredItemType(var8, var8.stackSize);
				}
			}

			super.onBlockPlacedBy(var1, var2, var3, var4, var5, var6);
		}
	}

	@Override
	public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float var7, float var8, float var9)
	{
		if (super.onBlockActivated(world, x, y, z, player, side, var7, var8, var9) && Utils.isHoldingUsableWrench(player, x, y, z))
			return true;
		TileCache tile = (TileCache) world.getTileEntity(x, y, z);
		boolean success = false;
		if (ItemHelper.isPlayerHoldingNothing(player))
		{
			if (player.isSneaking())
			{
				tile.toggleLock();
				if (tile.locked)
					world.playSoundEffect((double) x + 0.5D, (double) y + 0.5D, (double) z + 0.5D, "random.click", 0.2F, 0.8F);
				else
					world.playSoundEffect((double) x + 0.5D, (double) y + 0.5D, (double) z + 0.5D, "random.click", 0.3F, 0.5F);

				return true;
			}
			if (tile.getStoredItemType() != null)
				insertAllItemsFromPlayer(tile, player);

			return true;
		}
		ItemStack stack = player.getCurrentEquippedItem();
		ItemStack resultStack = tile.insertItem(ForgeDirection.UNKNOWN, stack, false);
		long prevTime = player.getEntityData().getLong("TE:lastCacheClick");
		long time = world.getTotalWorldTime();
		player.getEntityData().setLong("TE:lastCacheClick", time);
		if (!player.capabilities.isCreativeMode)
		{
			if (resultStack != stack)
			{
				player.inventory.setInventorySlotContents(player.inventory.currentItem, resultStack);
				success = true;
			}

			if (tile.getStoredItemType() != null && time - prevTime < 15L)
				success &= !insertAllItemsFromPlayer(tile, player);
		}

		if (success)
			world.playSoundEffect((double) x + 0.5D, (double) y + 0.5D, (double) z + 0.5D, "random.orb", 0.1F, 0.7F);

		return true;
	}

	private static boolean insertAllItemsFromPlayer(TileCache tile, EntityPlayer player)
	{
		boolean success = false;

		for (int i = 0; i < player.inventory.getSizeInventory(); ++i)
		{
			if (tile.insertItem(ForgeDirection.UNKNOWN, player.inventory.getStackInSlot(i), true) != player.inventory.getStackInSlot(i))
			{
				player.inventory.setInventorySlotContents(i, tile.insertItem(ForgeDirection.UNKNOWN, player.inventory.getStackInSlot(i), false));
				success = true;
			}
		}

		if (success)
			player.worldObj.playSoundEffect((double) tile.xCoord + 0.5D, (double) tile.yCoord + 0.5D, (double) tile.zCoord + 0.5D, "random.orb", 0.1F, 0.7F);

		return success;
	}

	@Override
	public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player)
	{
		if (!ServerHelper.isClientWorld(world))
		{
			boolean success = false;
			TileCache tile = (TileCache) world.getTileEntity(x, y, z);
			int amount = !player.isSneaking() ? 1 : 64;
			ItemStack stack = tile.extractItem(ForgeDirection.UNKNOWN, amount, true);
			if (stack != null)
			{
				// TODO gamerforEA code start
				amount = stack.stackSize;
				// TODO gamerforEA code end

				if (!player.capabilities.isCreativeMode)
				{
					if (!player.inventory.addItemStackToInventory(stack))
					{
						if (stack.stackSize == amount)
							return;
						amount -= stack.stackSize;
					}

					success = true;
					tile.extractItem(ForgeDirection.UNKNOWN, amount, false);
				}
				else
					tile.extractItem(ForgeDirection.UNKNOWN, amount, false);

				if (success)
					world.playSoundEffect((double) x + 0.5D, (double) y + 0.5D, (double) z + 0.5D, "random.pop", 0.4F, 0.8F);

			}
		}
	}

	@Override
	public boolean removedByPlayer(World var1, EntityPlayer var2, int var3, int var4, int var5)
	{
		if (var2.capabilities.isCreativeMode && !var2.isSneaking())
		{
			this.onBlockClicked(var1, var3, var4, var5, var2);
			return false;
		}
		return var1.setBlockToAir(var3, var4, var5);
	}

	@Override
	public float getPlayerRelativeBlockHardness(EntityPlayer var1, World var2, int var3, int var4, int var5)
	{
		ItemStack var6 = var1.getCurrentEquippedItem();
		return var6 != null && ForgeHooks.isToolEffective(var6, var2.getBlock(var3, var4, var5), var2.getBlockMetadata(var3, var4, var5)) ? super.getPlayerRelativeBlockHardness(var1, var2, var3, var4, var5) : -1.0F;
	}

	@Override
	public int getRenderBlockPass()
	{
		return 1;
	}

	@Override
	public boolean canRenderInPass(int var1)
	{
		renderPass = var1;
		return var1 < 2;
	}

	@Override
	public boolean isOpaqueCube()
	{
		return true;
	}

	@Override
	public boolean renderAsNormalBlock()
	{
		return true;
	}

	@Override
	public IIcon getIcon(IBlockAccess var1, int var2, int var3, int var4, int var5)
	{
		ISidedTexture var6 = (ISidedTexture) var1.getTileEntity(var2, var3, var4);
		return var6 == null ? null : var6.getTexture(var5, renderPass);
	}

	@Override
	public IIcon getIcon(int var1, int var2)
	{
		return var1 == 0 ? IconRegistry.getIcon("CacheBottom", var2) : var1 == 1 ? IconRegistry.getIcon("CacheTop", var2) : var1 != 3 ? IconRegistry.getIcon("CacheSide", var2) : IconRegistry.getIcon("CacheFace", var2);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister var1)
	{
		for (int var2 = 0; var2 < 9; ++var2)
		{
			IconRegistry.addIcon("CacheMeter" + var2, "thermalexpansion:cache/Cache_Meter_" + var2, var1);
		}

		for (int var3 = 0; var3 < Types.values().length; ++var3)
		{
			IconRegistry.addIcon("CacheBottom" + var3, "thermalexpansion:cache/Cache_" + StringHelper.titleCase(NAMES[var3]) + "_Bottom", var1);
			IconRegistry.addIcon("CacheTop" + var3, "thermalexpansion:cache/Cache_" + StringHelper.titleCase(NAMES[var3]) + "_Top", var1);
			IconRegistry.addIcon("CacheSide" + var3, "thermalexpansion:cache/Cache_" + StringHelper.titleCase(NAMES[var3]) + "_Side", var1);
			IconRegistry.addIcon("CacheFace" + var3, "thermalexpansion:cache/Cache_" + StringHelper.titleCase(NAMES[var3]) + "_Face", var1);
		}

		IconRegistry.addIcon("CacheBlank", "thermalexpansion:config/Config_None", var1);
	}

	@Override
	public NBTTagCompound getItemStackTag(World var1, int var2, int var3, int var4)
	{
		NBTTagCompound var5 = super.getItemStackTag(var1, var2, var3, var4);
		TileCache var6 = (TileCache) var1.getTileEntity(var2, var3, var4);
		if (var6 != null && var6.storedStack != null)
		{
			var5 = new NBTTagCompound();
			var5.setBoolean("Lock", var6.locked);
			var5.setTag("Item", ItemHelper.writeItemStackToNBT(var6.storedStack, var6.getStoredCount(), new NBTTagCompound()));
		}

		return var5;
	}

	@Override
	public ArrayList<ItemStack> dismantleBlock(EntityPlayer var1, World var2, int var3, int var4, int var5, boolean var6)
	{
		NBTTagCompound var7 = this.getItemStackTag(var2, var3, var4, var5);
		TileEntity var8 = var2.getTileEntity(var3, var4, var5);
		if (var8 instanceof TileCache)
			((TileCache) var8).inventory = new ItemStack[((TileCache) var8).inventory.length];

		return this.dismantleBlock(var1, var7, var2, var3, var4, var5, var6, false);
	}

	@Override
	public boolean canDismantle(EntityPlayer player, World world, int x, int y, int z)
	{
		// TODO gamerforEA code replace, old code:
		// return (world.getBlockMetadata(x, y, z) != Types.CREATIVE.ordinal() || CoreUtils.isOp(player)) && super.canDismantle(player, world, x, y, z);
		return (world.getBlockMetadata(x, y, z) != Types.CREATIVE.ordinal() || this.canCreativeDismantle(player)) && super.canDismantle(player, world, x, y, z);
		// TODO gamerforEA code end
	}

	@Override
	public boolean initialize()
	{
		TileCache.initialize();
		cacheCreative = new ItemStack(this, 1, Types.CREATIVE.ordinal());
		cacheBasic = new ItemStack(this, 1, Types.BASIC.ordinal());
		cacheHardened = new ItemStack(this, 1, Types.HARDENED.ordinal());
		cacheReinforced = new ItemStack(this, 1, Types.REINFORCED.ordinal());
		cacheResonant = new ItemStack(this, 1, Types.RESONANT.ordinal());
		return true;
	}

	@Override
	public boolean postInit()
	{
		if (enable[Types.BASIC.ordinal()])
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(cacheBasic, " I ", "IXI", " I ", 'I', "ingotTin", 'X', "logWood"));

		if (enable[Types.HARDENED.ordinal()])
		{
			GameRegistry.addRecipe(new RecipeUpgrade(cacheHardened, new Object[] { " I ", "IXI", " I ", 'I', "ingotInvar", 'X', cacheBasic }));
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(cacheHardened, "IYI", "YXY", "IYI", 'I', "ingotInvar", 'X', "logWood", 'Y', "ingotTin"));
		}

		if (enable[Types.REINFORCED.ordinal()])
			GameRegistry.addRecipe(new RecipeUpgrade(cacheReinforced, new Object[] { " G ", "GXG", " G ", 'X', cacheHardened, 'G', "blockGlassHardened" }));

		if (enable[Types.RESONANT.ordinal()])
			GameRegistry.addRecipe(new RecipeUpgrade(cacheResonant, new Object[] { " I ", "IXI", " I ", 'I', "ingotEnderium", 'X', cacheReinforced }));

		return true;
	}

	static
	{
		String var0 = "Cache.";
		enable[0] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[0]), "Enable", true);

		for (int var1 = 1; var1 < Types.values().length; ++var1)
		{
			enable[var1] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[var1]), "Recipe.Enable", true);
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
