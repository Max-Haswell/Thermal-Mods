package cofh.core.block;

import cofh.api.block.IBlockDebug;
import cofh.api.block.IBlockInfo;
import cofh.api.block.IDismantleable;
import cofh.api.core.IInitializer;
import cofh.api.energy.IEnergyReceiver;
import cofh.api.inventory.IInventoryRetainer;
import cofh.api.tileentity.IReconfigurableFacing;
import cofh.api.tileentity.IRedstoneControl;
import cofh.api.tileentity.ISecurable;
import cofh.api.tileentity.ITileInfo;
import cofh.core.util.CoreUtils;
import cofh.lib.util.helpers.*;
import cofh.lib.util.position.BlockPosition;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;

public abstract class BlockCoFHBase extends Block
		implements ITileEntityProvider, IBlockDebug, IBlockInfo, IDismantleable, IInitializer
{
	public static int renderPass = 0;
	public static final ArrayList<ItemStack> NO_DROP = new ArrayList();

	public BlockCoFHBase(Material var1)
	{
		super(var1);
		this.setStepSound(soundTypeStone);
	}

	@Override
	public TileEntity createTileEntity(World var1, int var2)
	{
		return this.createNewTileEntity(var1, var2);
	}

	@Override
	public void breakBlock(World world, int x, int y, int z, Block block, int meta)
	{
		TileEntity tile = world.getTileEntity(x, y, z);
		if (tile instanceof TileCoFHBase)
		{
			TileCoFHBase var8 = (TileCoFHBase) tile;
			var8.blockBroken();
		}

		if (!(tile instanceof IInventoryRetainer) && tile instanceof IInventory)
		{
			IInventory inventory = (IInventory) tile;

			for (int slot = 0; slot < inventory.getSizeInventory(); ++slot)
			{
				CoreUtils.dropItemStackIntoWorldWithVelocity(inventory.getStackInSlot(slot), world, (double) x, (double) y, (double) z);
			}
		}

		// TODO gamerforEA code start
		if (EventConfig.clearInvOnBreak && tile instanceof IInventory)
		{
			IInventory inventory = (IInventory) tile;
			for (int slot = 0; slot < inventory.getSizeInventory(); ++slot)
			{
				ItemStack stack = inventory.getStackInSlot(slot);
				if (stack != null)
					inventory.setInventorySlotContents(slot, null);
			}
		}
		// TODO gamerforEA code end

		if (tile != null)
			world.removeTileEntity(x, y, z);
	}

	@Override
	public AxisAlignedBB getCollisionBoundingBoxFromPool(World var1, int var2, int var3, int var4)
	{
		return var1.getBlock(var2, var3, var4) != this ? this.getStatelessBoundingBox(var1, var2, var3, var4) : this.getBoundingBox(var1, var2, var3, var4);
	}

	protected AxisAlignedBB getBoundingBox(World var1, int var2, int var3, int var4)
	{
		this.setBlockBoundsBasedOnState(var1, var2, var3, var4);
		return super.getCollisionBoundingBoxFromPool(var1, var2, var3, var4);
	}

	protected AxisAlignedBB getStatelessBoundingBox(World var1, int var2, int var3, int var4)
	{
		return super.getCollisionBoundingBoxFromPool(var1, var2, var3, var4);
	}

	@Override
	public void harvestBlock(World var1, EntityPlayer var2, int var3, int var4, int var5, int var6)
	{
	}

	@Override
	public void onBlockHarvested(World var1, int var2, int var3, int var4, int var5, EntityPlayer var6)
	{
		if (!var6.capabilities.isCreativeMode)
		{
			this.dropBlockAsItem(var1, var2, var3, var4, var5, 0);
			var1.setBlock(var2, var3, var4, Blocks.air, 0, 7);
		}

	}

	@Override
	public void onBlockPlacedBy(World var1, int var2, int var3, int var4, EntityLivingBase var5, ItemStack var6)
	{
		TileEntity var7 = var1.getTileEntity(var2, var3, var4);
		if (ServerHelper.isServerWorld(var1) && var7 instanceof ISecurable && SecurityHelper.isSecure(var6))
		{
			GameProfile var8 = SecurityHelper.getOwner(var6);
			if (!((ISecurable) var7).setOwner(var8) && var5 instanceof ICommandSender)
				((ISecurable) var7).setOwnerName(var5.getCommandSenderName());

			((ISecurable) var7).setAccess(SecurityHelper.getAccess(var6));
		}

		if (var7 instanceof IRedstoneControl && RedstoneControlHelper.hasRSControl(var6))
			((IRedstoneControl) var7).setControl(RedstoneControlHelper.getControl(var6));

		if (var7 instanceof IReconfigurableFacing)
		{
			IReconfigurableFacing var10 = (IReconfigurableFacing) var7;
			int var9 = MathHelper.floor((double) (var5.rotationYaw * 4.0F / 360.0F) + 0.5D) & 3;
			if (var10.allowYAxisFacing())
				var9 = var5.rotationPitch > 60.0F ? 4 : var5.rotationPitch < -60.0F ? 5 : var9;

			switch (var9)
			{
				case 0:
					var10.setFacing(2);
					break;
				case 1:
					var10.setFacing(5);
					break;
				case 2:
					var10.setFacing(3);
					break;
				case 3:
					var10.setFacing(4);
					break;
				case 4:
					var10.setFacing(1);
					break;
				case 5:
					var10.setFacing(0);
			}
		}

		if (var7 instanceof TileCoFHBase)
		{
			((TileCoFHBase) var7).onNeighborBlockChange();
			((TileCoFHBase) var7).blockPlaced();
		}

	}

	@Override
	public void onNeighborBlockChange(World var1, int var2, int var3, int var4, Block var5)
	{
		TileEntity var6 = BlockPosition.getTileEntityRaw(var1, var2, var3, var4);
		if (var6 instanceof TileCoFHBase)
			((TileCoFHBase) var6).onNeighborBlockChange();

	}

	@Override
	public void onNeighborChange(IBlockAccess var1, int var2, int var3, int var4, int var5, int var6, int var7)
	{
		TileEntity var8;
		if (var1 instanceof World)
			var8 = BlockPosition.getTileEntityRaw((World) var1, var2, var3, var4);
		else
			var8 = var1.getTileEntity(var2, var3, var4);

		if (var8 instanceof TileCoFHBase)
			((TileCoFHBase) var8).onNeighborTileChange(var5, var6, var7);

	}

	@Override
	public float getPlayerRelativeBlockHardness(EntityPlayer var1, World var2, int var3, int var4, int var5)
	{
		TileEntity var6 = var2.getTileEntity(var3, var4, var5);
		return var6 instanceof ISecurable && !((ISecurable) var6).canPlayerAccess(var1) ? -1.0F : ForgeHooks.blockStrength(this, var1, var2, var3, var4, var5);
	}

	@Override
	public int damageDropped(int var1)
	{
		return var1;
	}

	@Override
	public int getComparatorInputOverride(World var1, int var2, int var3, int var4, int var5)
	{
		TileEntity var6 = var1.getTileEntity(var2, var3, var4);
		return var6 instanceof TileCoFHBase ? ((TileCoFHBase) var6).getComparatorInput(var5) : 0;
	}

	@Override
	public int getLightValue(IBlockAccess var1, int var2, int var3, int var4)
	{
		TileEntity var5 = var1.getTileEntity(var2, var3, var4);
		return var5 instanceof TileCoFHBase && var5.getWorldObj() != null ? ((TileCoFHBase) var5).getLightValue() : 0;
	}

	@Override
	public boolean canCreatureSpawn(EnumCreatureType var1, IBlockAccess var2, int var3, int var4, int var5)
	{
		return false;
	}

	@Override
	public boolean isOpaqueCube()
	{
		return false;
	}

	@Override
	public boolean onBlockEventReceived(World var1, int var2, int var3, int var4, int var5, int var6)
	{
		TileEntity var7 = var1.getTileEntity(var2, var3, var4);
		return var7 != null && var7.receiveClientEvent(var5, var6);
	}

	@Override
	public boolean renderAsNormalBlock()
	{
		return false;
	}

	@Override
	public boolean rotateBlock(World var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		TileEntity var6 = var1.getTileEntity(var2, var3, var4);
		return var6 instanceof IReconfigurableFacing && ((IReconfigurableFacing) var6).rotateBlock();
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister var1)
	{
	}

	@Override
	public ArrayList<ItemStack> getDrops(World var1, int var2, int var3, int var4, int var5, int var6)
	{
		return this.dismantleBlock(null, this.getItemStackTag(var1, var2, var3, var4), var1, var2, var3, var4, false, true);
	}

	@Override
	public ItemStack getPickBlock(MovingObjectPosition var1, World var2, int var3, int var4, int var5)
	{
		Item var6 = Item.getItemFromBlock(this);
		if (var6 == null)
			return null;
		else
		{
			int var7 = var2.getBlockMetadata(var3, var4, var5);
			ItemStack var8 = new ItemStack(var6, 1, var7);
			var8.setTagCompound(this.getItemStackTag(var2, var3, var4, var5));
			return var8;
		}
	}

	public NBTTagCompound getItemStackTag(World var1, int var2, int var3, int var4)
	{
		return null;
	}

	public abstract ArrayList<ItemStack> dismantleBlock(EntityPlayer var1, NBTTagCompound var2, World var3, int var4, int var5, int var6, boolean var7, boolean var8);

	@Override
	public void debugBlock(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5, EntityPlayer var6)
	{
	}

	@Override
	public void getBlockInfo(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5, EntityPlayer var6, List<IChatComponent> var7, boolean var8)
	{
		TileEntity var9 = var1.getTileEntity(var2, var3, var4);
		if (var9 instanceof ITileInfo)
			((ITileInfo) var9).getTileInfo(var7, var5, var6, var8);
		else if (var9 instanceof IEnergyReceiver)
		{
			IEnergyReceiver var10 = (IEnergyReceiver) var9;
			if (var10.getMaxEnergyStored(var5) <= 0)
				return;

			var7.add(new ChatComponentText(StringHelper.localize("info.cofh.energy") + ": " + var10.getEnergyStored(var5) + "/" + var10.getMaxEnergyStored(var5) + " RF."));
		}

	}

	@Override
	public ArrayList<ItemStack> dismantleBlock(EntityPlayer var1, World var2, int var3, int var4, int var5, boolean var6)
	{
		return this.dismantleBlock(var1, this.getItemStackTag(var2, var3, var4, var5), var2, var3, var4, var5, var6, false);
	}

	@Override
	public boolean canDismantle(EntityPlayer player, World world, int x, int y, int z)
	{
		TileEntity tile = world.getTileEntity(x, y, z);
		return tile instanceof ISecurable ? ((ISecurable) tile).canPlayerAccess(player) : !(tile instanceof TileCoFHBase) || ((TileCoFHBase) tile).canPlayerDismantle(player);
	}

	@Override
	public boolean preInit()
	{
		return true;
	}

	// TODO gamerforEA code start
	protected boolean canCreativeDismantle(EntityPlayer player)
	{
		return CoreUtils.isOp(player) || ModUtils.hasPermission(player, EventConfig.creativeDismantlePermission);
	}
	// TODO gamerforEA code end
}
