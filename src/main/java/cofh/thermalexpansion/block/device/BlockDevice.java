package cofh.thermalexpansion.block.device;

import cofh.api.tileentity.ISidedTexture;
import cofh.core.render.IconRegistry;
import cofh.core.util.crafting.RecipeAugmentable;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.BlockTEBase;
import cofh.thermalexpansion.block.TileAugmentable;
import cofh.thermalexpansion.item.TEAugments;
import cofh.thermalexpansion.item.TEEquipment;
import cofh.thermalexpansion.item.TEItems;
import cofh.thermalexpansion.util.crafting.TECraftingHandler;
import cofh.thermalexpansion.util.helpers.ReconfigurableHelper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;

public class BlockDevice extends BlockTEBase
{
	public static IIcon deviceSide;
	public static IIcon[] deviceFace = new IIcon[BlockDevice.Types.values().length];
	public static IIcon[] deviceActive = new IIcon[BlockDevice.Types.values().length];
	public static final String[] NAMES = { "workbench", "pump", "activator", "breaker", "collector", "nullifier", "buffer", "extender" };
	public static boolean[] enable = new boolean[BlockDevice.Types.values().length];
	public static ItemStack[] defaultAugments = new ItemStack[4];
	public static boolean defaultRedstoneControl = true;
	public static boolean defaultReconfigSides = true;
	public static ItemStack pump;
	public static ItemStack activator;
	public static ItemStack breaker;
	public static ItemStack collector;
	public static ItemStack nullifier;
	public static ItemStack buffer;
	public static ItemStack extender;

	public BlockDevice()
	{
		super(Material.iron);
		this.setHardness(15.0F);
		this.setResistance(25.0F);
		this.setBlockName("thermalexpansion.device");
	}

	@Override
	public TileEntity createNewTileEntity(World var1, int var2)
	{
		if (var2 >= BlockDevice.Types.values().length)
			return null;
		else
			switch (BlockDevice.Types.values()[var2])
			{
				case WORKBENCH_FALSE:
					return new TileWorkbenchFalse();
				case ACTIVATOR:
					return new TileActivator();
				case BREAKER:
					return new TileBreaker();
				case COLLECTOR:
					return new TileCollector();
				case NULLIFIER:
					return new TileNullifier();
				case BUFFER:
					return new TileBuffer();
				case EXTENDER:
					return new TileExtender();
				default:
					return null;
			}
	}

	@Override
	public void getSubBlocks(Item var1, CreativeTabs var2, List var3)
	{
		for (int var4 = 0; var4 < BlockDevice.Types.values().length; ++var4)
		{
			if (enable[var4])
				var3.add(ItemBlockDevice.setDefaultTag(new ItemStack(var1, 1, var4)));
		}

	}

	@Override
	public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase entity, ItemStack stack)
	{
		TileEntity tile = world.getTileEntity(x, y, z);

		if (stack.stackTagCompound != null)
			if (tile instanceof TileAugmentable)
			{
				TileAugmentable var8 = (TileAugmentable) world.getTileEntity(x, y, z);
				var8.readAugmentsFromNBT(stack.stackTagCompound);
				var8.installAugments();
				var8.setEnergyStored(stack.stackTagCompound.getInteger("Energy"));
				int var9 = BlockHelper.determineXZPlaceFacing(entity);
				byte var10 = ReconfigurableHelper.getFacing(stack);
				byte[] var11 = ReconfigurableHelper.getSideCache(stack, var8.getDefaultSides());
				var8.sideCache[0] = var11[0];
				var8.sideCache[1] = var11[1];
				var8.sideCache[var9] = var11[var10];
				var8.sideCache[BlockHelper.getLeftSide(var9)] = var11[BlockHelper.getLeftSide(var10)];
				var8.sideCache[BlockHelper.getRightSide(var9)] = var11[BlockHelper.getRightSide(var10)];
				var8.sideCache[BlockHelper.getOppositeSide(var9)] = var11[BlockHelper.getOppositeSide(var10)];
			}

		// TODO gamerforEA code start
		if (entity instanceof EntityPlayer)
			if (tile instanceof TileActivator)
				((TileActivator) tile).fake.setProfile(((EntityPlayer) entity).getGameProfile());
			else if (tile instanceof TileBreaker)
				((TileBreaker) tile).fake.setProfile(((EntityPlayer) entity).getGameProfile());
		// TODO gamerforEA code end

		super.onBlockPlacedBy(world, x, y, z, entity, stack);
	}

	@Override
	public void onEntityCollidedWithBlock(World var1, int var2, int var3, int var4, Entity var5)
	{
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
	public boolean isNormalCube(IBlockAccess var1, int var2, int var3, int var4)
	{
		return false;
	}

	@Override
	public boolean isOpaqueCube()
	{
		return true;
	}

	@Override
	public boolean isSideSolid(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5)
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
		return var2 == BlockDevice.Types.WORKBENCH_FALSE.ordinal() ? var1 == 0 ? IconRegistry.getIcon("WorkbenchBottom", 1) : var1 == 1 ? IconRegistry.getIcon("WorkbenchTop", 1) : IconRegistry.getIcon("WorkbenchSide", 1) : var1 != 3 ? deviceSide : deviceFace[var2 % BlockDevice.Types.values().length];
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister var1)
	{
		deviceSide = var1.registerIcon("thermalexpansion:device/Device_Side");

		for (int var2 = 0; var2 < BlockDevice.Types.values().length; ++var2)
		{
			if (var2 != BlockDevice.Types.WORKBENCH_FALSE.ordinal() && var2 != BlockDevice.Types.PUMP.ordinal() && var2 != BlockDevice.Types.EXTENDER.ordinal())
			{
				deviceFace[var2] = var1.registerIcon("thermalexpansion:device/Device_Face_" + StringHelper.titleCase(NAMES[var2]));
				deviceActive[var2] = var1.registerIcon("thermalexpansion:device/Device_Active_" + StringHelper.titleCase(NAMES[var2]));
			}
		}

	}

	@Override
	public NBTTagCompound getItemStackTag(World var1, int var2, int var3, int var4)
	{
		NBTTagCompound var5 = super.getItemStackTag(var1, var2, var3, var4);
		TileEntity var6 = var1.getTileEntity(var2, var3, var4);
		if (var6 instanceof TileAugmentable)
		{
			TileAugmentable var7 = (TileAugmentable) var1.getTileEntity(var2, var3, var4);
			if (var5 == null)
				var5 = new NBTTagCompound();

			ReconfigurableHelper.setItemStackTagReconfig(var5, var7);
			var5.setInteger("Energy", var7.getEnergyStored(ForgeDirection.UNKNOWN));
			var7.writeAugmentsToNBT(var5);
		}

		return var5;
	}

	@Override
	public ArrayList<ItemStack> dismantleBlock(EntityPlayer var1, World var2, int var3, int var4, int var5, boolean var6)
	{
		NBTTagCompound var7 = this.getItemStackTag(var2, var3, var4, var5);
		TileEntity var8 = var2.getTileEntity(var3, var4, var5);
		if (var8 instanceof TileAugmentable)
		{
			if (var7 == null)
				var7 = new NBTTagCompound();

			TileAugmentable var9 = (TileAugmentable) var8;
			ReconfigurableHelper.setItemStackTagReconfig(var7, var9);
			var7.setInteger("Energy", var9.getEnergyStored(ForgeDirection.UNKNOWN));
			var9.writeAugmentsToNBT(var7);
		}

		return this.dismantleBlock(var1, var7, var2, var3, var4, var5, var6, false);
	}

	@Override
	public boolean initialize()
	{
		TileDeviceBase.configure();
		TileWorkbenchFalse.initialize();
		TileActivator.initialize();
		TileBreaker.initialize();
		TileCollector.initialize();
		TileNullifier.initialize();
		TileBuffer.initialize();
		TileExtender.initialize();
		if (defaultRedstoneControl)
			defaultAugments[0] = ItemHelper.cloneStack(TEAugments.generalRedstoneControl);

		if (defaultReconfigSides)
			defaultAugments[1] = ItemHelper.cloneStack(TEAugments.generalReconfigSides);

		activator = ItemBlockDevice.setDefaultTag(new ItemStack(this, 1, BlockDevice.Types.ACTIVATOR.ordinal()));
		breaker = ItemBlockDevice.setDefaultTag(new ItemStack(this, 1, BlockDevice.Types.BREAKER.ordinal()));
		collector = ItemBlockDevice.setDefaultTag(new ItemStack(this, 1, BlockDevice.Types.COLLECTOR.ordinal()));
		nullifier = ItemBlockDevice.setDefaultTag(new ItemStack(this, 1, BlockDevice.Types.NULLIFIER.ordinal()));
		buffer = ItemBlockDevice.setDefaultTag(new ItemStack(this, 1, BlockDevice.Types.BUFFER.ordinal()));
		GameRegistry.registerCustomItemStack("activator", activator);
		GameRegistry.registerCustomItemStack("breaker", breaker);
		GameRegistry.registerCustomItemStack("collector", collector);
		GameRegistry.registerCustomItemStack("nullifier", nullifier);
		GameRegistry.registerCustomItemStack("buffer", buffer);
		return true;
	}

	@Override
	public boolean postInit()
	{
		String var1 = "Device.Breaker";
		String var2 = "If enabled, The Block Breaker will require a Diamond Pickaxe instead of an Invar Pickaxe.";
		boolean var3 = ThermalExpansion.config.get(var1, "Recipe.RequireDiamondPickaxe", false, var2);
		ItemStack var4 = var3 ? new ItemStack(Items.diamond_pickaxe) : TEEquipment.toolInvarPickaxe;
		String var5 = "thermalexpansion:machineTin";
		if (enable[BlockDevice.Types.ACTIVATOR.ordinal()])
			GameRegistry.addRecipe(new RecipeAugmentable(activator, defaultAugments, new Object[] { " X ", "ICI", " P ", 'C', Blocks.piston, 'I', var5, 'P', TEItems.powerCoilGold, 'X', Blocks.chest }));

		if (enable[BlockDevice.Types.BREAKER.ordinal()])
			GameRegistry.addRecipe(new RecipeAugmentable(breaker, defaultAugments, new Object[] { " X ", "ICI", " P ", 'C', Blocks.piston, 'I', var5, 'P', TEItems.pneumaticServo, 'X', var4 }));

		if (enable[BlockDevice.Types.COLLECTOR.ordinal()])
			GameRegistry.addRecipe(new RecipeAugmentable(collector, defaultAugments, new Object[] { " X ", "ICI", " P ", 'C', Blocks.piston, 'I', var5, 'P', TEItems.pneumaticServo, 'X', Blocks.hopper }));

		if (enable[BlockDevice.Types.NULLIFIER.ordinal()])
			GameRegistry.addRecipe(new RecipeAugmentable(nullifier, defaultAugments, new Object[] { " X ", "ICI", " P ", 'C', Items.lava_bucket, 'I', var5, 'P', TEItems.pneumaticServo, 'X', "ingotInvar" }));

		if (enable[BlockDevice.Types.BUFFER.ordinal()])
			GameRegistry.addRecipe(new RecipeAugmentable(buffer, defaultAugments, new Object[] { " X ", "ICI", " P ", 'C', Blocks.hopper, 'I', var5, 'P', TEItems.pneumaticServo, 'X', "gearCopper" }));

		if (enable[BlockDevice.Types.EXTENDER.ordinal()])
			;

		TECraftingHandler.addSecureRecipe(activator);
		TECraftingHandler.addSecureRecipe(breaker);
		TECraftingHandler.addSecureRecipe(collector);
		TECraftingHandler.addSecureRecipe(nullifier);
		TECraftingHandler.addSecureRecipe(buffer);
		return true;
	}

	public static void refreshItemStacks()
	{
		activator = ItemBlockDevice.setDefaultTag(activator);
		breaker = ItemBlockDevice.setDefaultTag(breaker);
		collector = ItemBlockDevice.setDefaultTag(collector);
		nullifier = ItemBlockDevice.setDefaultTag(nullifier);
		buffer = ItemBlockDevice.setDefaultTag(buffer);
	}

	static
	{
		String var0 = "Device.";

		for (int var1 = 0; var1 < BlockDevice.Types.values().length; ++var1)
		{
			enable[var1] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[var1]), "Recipe.Enable", true);
		}

		enable[BlockDevice.Types.WORKBENCH_FALSE.ordinal()] = false;
		enable[BlockDevice.Types.PUMP.ordinal()] = false;
		enable[BlockDevice.Types.EXTENDER.ordinal()] = false;
		ThermalExpansion.config.removeCategory(var0 + StringHelper.titleCase(NAMES[BlockDevice.Types.WORKBENCH_FALSE.ordinal()]));
		ThermalExpansion.config.removeCategory(var0 + StringHelper.titleCase(NAMES[BlockDevice.Types.PUMP.ordinal()]));
		ThermalExpansion.config.removeCategory(var0 + StringHelper.titleCase(NAMES[BlockDevice.Types.EXTENDER.ordinal()]));
	}

	public enum Types
	{
		WORKBENCH_FALSE,
		PUMP,
		ACTIVATOR,
		BREAKER,
		COLLECTOR,
		NULLIFIER,
		BUFFER,
		EXTENDER
	}
}
