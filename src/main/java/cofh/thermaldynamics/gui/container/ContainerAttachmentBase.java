package cofh.thermaldynamics.gui.container;

import cofh.thermaldynamics.block.Attachment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ICrafting;

public class ContainerAttachmentBase extends ContainerTDBase
{
	// TODO gamerforEA code replace, old code:
	// Attachment baseTile;
	public Attachment baseTile;
	// TODO gamerforEA code end

	public ContainerAttachmentBase()
	{
	}

	public ContainerAttachmentBase(Attachment var1)
	{
		this.baseTile = var1;
	}

	public ContainerAttachmentBase(InventoryPlayer var1, Attachment var2)
	{
		this.baseTile = var2;
		this.addPlayerInventory(var1);
	}

	@Override
	public boolean canInteractWith(EntityPlayer var1)
	{
		return this.baseTile == null || this.baseTile.isUseable(var1);
	}

	@Override
	public void detectAndSendChanges()
	{
		super.detectAndSendChanges();
		if (this.baseTile != null)
			this.baseTile.sendGuiNetworkData(this, this.crafters, false);
	}

	@Override
	public void addCraftingToCrafters(ICrafting var1)
	{
		super.addCraftingToCrafters(var1);
		this.baseTile.sendGuiNetworkData(this, this.crafters, true);
	}

	@Override
	public void updateProgressBar(int var1, int var2)
	{
		if (this.baseTile != null)
			this.baseTile.receiveGuiNetworkData(var1, var2);
	}

	@Override
	public int numTileSlots()
	{
		return this.baseTile == null ? 0 : this.baseTile.getInvSlotCount();
	}
}
