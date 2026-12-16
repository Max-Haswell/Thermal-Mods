package cofh.thermaldynamics.duct.light;

import cofh.core.network.PacketCoFHBase;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

public class TileLightDuct extends TileTDBase
{
	public LightGrid gridGlow = null;
	boolean lit = false;
	private static TileLightDuct lightingUpdate = null;

	@Override
	public MultiBlockGrid getNewGrid()
	{
		return new LightGrid(this.worldObj);
	}

	@Override
	public void setGrid(MultiBlockGrid var1)
	{
		super.setGrid(var1);
		this.gridGlow = (LightGrid) var1;
	}

	@Override
	public boolean cachesExist()
	{
		return true;
	}

	@Override
	public void createCaches()
	{
	}

	@Override
	public void cacheImportant(TileEntity var1, int var2)
	{
	}

	@Override
	public void clearCache(int var1)
	{
	}

	@Override
	public int getLightValue()
	{
		return !this.isLit() ? 0 : 15 - (lightingUpdate != null && lightingUpdate != this ? 1 : 0);
	}

	@Override
	protected void updateLighting()
	{
		lightingUpdate = this;
		super.updateLighting();
		lightingUpdate = null;
	}

	public boolean isLit()
	{
		return !ServerHelper.isClientWorld(this.worldObj) && this.gridGlow != null ? this.gridGlow.lit : this.lit;
	}

	@Override
	public void blockPlaced()
	{
		super.blockPlaced();
		if (ServerHelper.isServerWorld(this.worldObj))
			this.lit = this.worldObj.isBlockIndirectlyGettingPowered(this.x(), this.y(), this.z());

	}

	@Override
	public void onNeighborBlockChange()
	{
		super.onNeighborBlockChange();
		if (!ServerHelper.isClientWorld(this.worldObj))
		{
			this.lit = false;
			ForgeDirection[] var1 = ForgeDirection.VALID_DIRECTIONS;

			for (int var2 = 0; !this.lit && var2 < var1.length; ++var2)
			{
				if (this.attachments[var2] == null || !this.attachments[var2].shouldRSConnect())
				{
					ForgeDirection var3 = var1[var2];
					this.lit = this.worldObj.getIndirectPowerOutput(this.x() + var3.offsetX, this.y() + var3.offsetY, this.z() + var3.offsetZ, var2);
				}
			}

			if (this.gridGlow != null && this.gridGlow.lit != this.lit)
				this.gridGlow.upToDate = false;

		}
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addBool(this.lit || this.gridGlow != null && this.gridGlow.lit);
		return var1;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);
		boolean lit = packet.getBool();
		if (lit != this.lit)
		{
			// TODO gamerforEA code start
			if (isServer)
				return;
			// TODO gamerforEA code end

			this.lit = lit;
			this.checkLight();
		}
	}

	@Override
	public IIcon getBaseIcon()
	{
		return super.getBaseIcon();
	}

	public void checkLight()
	{
		this.updateLighting();
	}

	@Override
	public boolean isConnectable(TileEntity var1, int var2)
	{
		return var1 instanceof TileLightDuct;
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setBoolean("isLit", this.lit);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.lit = var1.getBoolean("isLit");
	}
}
