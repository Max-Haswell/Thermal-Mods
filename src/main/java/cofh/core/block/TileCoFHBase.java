package cofh.core.block;

import cofh.api.tileentity.ISecurable;
import cofh.core.CoFHProps;
import cofh.core.RegistrySocial;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTile;
import cofh.core.util.CoreUtils;
import cofh.lib.util.helpers.SecurityHelper;
import cofh.lib.util.helpers.ServerHelper;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.network.Packet;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.EnumSkyBlock;

import java.util.UUID;

public abstract class TileCoFHBase extends TileEntity
{
	@Override
	public void onChunkUnload()
	{
		if (!this.tileEntityInvalid)
			this.invalidate();

	}

	public abstract String getName();

	public abstract int getType();

	public void blockBroken()
	{
	}

	public void blockDismantled()
	{
		this.blockBroken();
	}

	public void blockPlaced()
	{
	}

	public void markChunkDirty()
	{
		this.worldObj.markTileEntityChunkModified(this.xCoord, this.yCoord, this.zCoord, this);
	}

	public void callNeighborBlockChange()
	{
		this.worldObj.notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
	}

	public void callNeighborTileChange()
	{
		this.worldObj.func_147453_f(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
	}

	public void onNeighborBlockChange()
	{
	}

	public void onNeighborTileChange(int neighborX, int neighborY, int neighborZ)
	{
	}

	public int getComparatorInput(int var1)
	{
		return 0;
	}

	public int getLightValue()
	{
		return 0;
	}

	public boolean canPlayerAccess(EntityPlayer player)
	{
		if (!(this instanceof ISecurable))
			return true;

		ISecurable.AccessMode accessMode = ((ISecurable) this).getAccess();
		String playerName = player.getCommandSenderName();
		if (!accessMode.isPublic() && (!CoFHProps.enableOpSecureAccess || !CoreUtils.isOp(playerName)))
		{
			GameProfile ownerProfile = ((ISecurable) this).getOwner();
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

	public boolean canPlayerDismantle(EntityPlayer var1)
	{
		return true;
	}

	public boolean isUseable(EntityPlayer var1)
	{
		return var1.getDistanceSq((double) this.xCoord, (double) this.yCoord, (double) this.zCoord) <= 64.0D && this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) == this;
	}

	public boolean onWrench(EntityPlayer var1, int var2)
	{
		return false;
	}

	protected final boolean timeCheck()
	{
		return this.worldObj.getTotalWorldTime() % 32L == 0L;
	}

	protected final boolean timeCheckEighth()
	{
		return this.worldObj.getTotalWorldTime() % 4L == 0L;
	}

	@Override
	public Packet getDescriptionPacket()
	{
		return PacketHandler.toMCPacket(this.getPacket());
	}

	public PacketCoFHBase getPacket()
	{
		return new PacketTile(this);
	}

	public void sendDescPacket()
	{
		PacketHandler.sendToAllAround(this.getPacket(), this);
	}

	protected void updateLighting()
	{
		int var1 = this.worldObj.getSavedLightValue(EnumSkyBlock.Block, this.xCoord, this.yCoord, this.zCoord);
		int var2 = this.getLightValue();
		if (var2 != var1 && this.worldObj.updateLightByType(EnumSkyBlock.Block, this.xCoord, this.yCoord, this.zCoord))
			this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);

	}

	public void sendUpdatePacket(Side var1)
	{
		if (this.worldObj != null)
			if (var1 == Side.CLIENT && ServerHelper.isServerWorld(this.worldObj))
				PacketHandler.sendToAllAround(this.getPacket(), this);
			else if (var1 == Side.SERVER && ServerHelper.isClientWorld(this.worldObj))
				PacketHandler.sendToServer(this.getPacket());
	}

	public Object getGuiClient(InventoryPlayer var1)
	{
		return null;
	}

	public Object getGuiServer(InventoryPlayer var1)
	{
		return null;
	}

	public int getInvSlotCount()
	{
		return 0;
	}

	public boolean openGui(EntityPlayer var1)
	{
		return false;
	}

	public void receiveGuiNetworkData(int var1, int var2)
	{
	}

	public void sendGuiNetworkData(Container var1, ICrafting var2)
	{
	}
}
