package cofh.core.item.tool;

import cofh.lib.util.helpers.ItemHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import gnu.trove.set.hash.THashSet;
import gnu.trove.set.hash.TLinkedHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemTool;
import net.minecraft.network.play.client.C07PacketPlayerDigging;
import net.minecraft.network.play.server.S23PacketBlockChange;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.world.BlockEvent.BreakEvent;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public abstract class ItemToolAdv extends ItemTool
{
	public String repairIngot;
	private final TLinkedHashSet<String> toolClasses;
	private final Set<String> immutableClasses;
	protected THashSet<Block> effectiveBlocks;
	protected THashSet<Material> effectiveMaterials;
	protected int harvestLevel;
	protected boolean showInCreative;

	public ItemToolAdv(float var1, ToolMaterial var2)
	{
		super(var1, var2, null);
		this.repairIngot = "";
		this.toolClasses = new TLinkedHashSet();
		this.immutableClasses = Collections.unmodifiableSet(this.toolClasses);
		this.effectiveBlocks = new THashSet();
		this.effectiveMaterials = new THashSet();
		this.harvestLevel = -1;
		this.showInCreative = true;
	}

	public ItemToolAdv(float var1, ToolMaterial var2, int var3)
	{
		this(var1, var2);
		this.harvestLevel = var3;
	}

	public ItemToolAdv setRepairIngot(String var1)
	{
		this.repairIngot = var1;
		return this;
	}

	public ItemToolAdv setShowInCreative(boolean var1)
	{
		this.showInCreative = var1;
		return this;
	}

	@Override
	public void getSubItems(Item var1, CreativeTabs var2, List var3)
	{
		if (this.showInCreative)
			var3.add(new ItemStack(var1, 1, 0));

	}

	protected void addToolClass(String var1)
	{
		this.toolClasses.add(var1);
	}

	protected THashSet<Block> getEffectiveBlocks(ItemStack var1)
	{
		return this.effectiveBlocks;
	}

	protected THashSet<Material> getEffectiveMaterials(ItemStack var1)
	{
		return this.effectiveMaterials;
	}

	protected boolean harvestBlock(World var1, int var2, int var3, int var4, EntityPlayer var5)
	{
		if (var1.isAirBlock(var2, var3, var4))
			return false;
		else
		{
			// TODO gamerforEA code start
			if (EventUtils.cantBreak(var5, var2, var3, var4))
				return false;
			// TODO gamerforEA code end

			EntityPlayerMP var6 = null;
			if (var5 instanceof EntityPlayerMP)
				var6 = (EntityPlayerMP) var5;

			Block var7 = var1.getBlock(var2, var3, var4);
			int var8 = var1.getBlockMetadata(var2, var3, var4);
			if (!this.toolClasses.contains(var7.getHarvestTool(var8)) && !this.canHarvestBlock(var7, var5.getCurrentEquippedItem()))
				return false;
			else if (!ForgeHooks.canHarvestBlock(var7, var5, var8))
				return false;
			else
			{
				BreakEvent var9 = null;
				if (var6 != null)
				{
					var9 = ForgeHooks.onBlockBreakEvent(var1, var6.theItemInWorldManager.getGameType(), var6, var2, var3, var4);
					if (var9.isCanceled())
						return false;
				}

				if (var5.capabilities.isCreativeMode)
				{
					if (!var1.isRemote)
						var7.onBlockHarvested(var1, var2, var3, var4, var8, var5);
					else
						var1.playAuxSFX(2001, var2, var3, var4, Block.getIdFromBlock(var7) | var8 << 12);

					if (var7.removedByPlayer(var1, var5, var2, var3, var4, false))
						var7.onBlockDestroyedByPlayer(var1, var2, var3, var4, var8);

					if (!var1.isRemote)
						var6.playerNetServerHandler.sendPacket(new S23PacketBlockChange(var2, var3, var4, var1));
					else
						Minecraft.getMinecraft().getNetHandler().addToSendQueue(new C07PacketPlayerDigging(2, var2, var3, var4, Minecraft.getMinecraft().objectMouseOver.sideHit));

					return true;
				}
				else
				{
					var1.playAuxSFXAtEntity(var5, 2001, var2, var3, var4, Block.getIdFromBlock(var7) | var8 << 12);
					if (!var1.isRemote)
					{
						var7.onBlockHarvested(var1, var2, var3, var4, var8, var5);
						if (var7.removedByPlayer(var1, var5, var2, var3, var4, true))
						{
							var7.onBlockDestroyedByPlayer(var1, var2, var3, var4, var8);
							var7.harvestBlock(var1, var5, var2, var3, var4, var8);
							if (var9 != null)
								var7.dropXpOnBlockBreak(var1, var2, var3, var4, var9.getExpToDrop());
						}

						var6.playerNetServerHandler.sendPacket(new S23PacketBlockChange(var2, var3, var4, var1));
					}
					else
					{
						if (var7.removedByPlayer(var1, var5, var2, var3, var4, true))
							var7.onBlockDestroyedByPlayer(var1, var2, var3, var4, var8);

						Minecraft.getMinecraft().getNetHandler().addToSendQueue(new C07PacketPlayerDigging(2, var2, var3, var4, Minecraft.getMinecraft().objectMouseOver.sideHit));
					}

					return true;
				}
			}
		}
	}

	protected boolean isClassValid(String var1, ItemStack var2)
	{
		return true;
	}

	protected boolean isValidHarvestMaterial(ItemStack var1, World var2, int var3, int var4, int var5)
	{
		return this.getEffectiveMaterials(var1).contains(var2.getBlock(var3, var4, var5).getMaterial());
	}

	protected int getHarvestLevel(ItemStack var1, int var2)
	{
		return var2;
	}

	protected float getEfficiency(ItemStack var1)
	{
		return this.efficiencyOnProperMaterial;
	}

	@Override
	public String getToolMaterialName()
	{
		return super.getToolMaterialName().contains(":") ? super.getToolMaterialName().split(":", 2)[1] : super.getToolMaterialName();
	}

	@Override
	public boolean canHarvestBlock(Block var1, ItemStack var2)
	{
		return this.func_150893_a(var2, var1) > 1.0F;
	}

	@Override
	public boolean getIsRepairable(ItemStack var1, ItemStack var2)
	{
		return ItemHelper.isOreNameEqual(var2, this.repairIngot);
	}

	@Override
	public boolean isItemTool(ItemStack var1)
	{
		return true;
	}

	@Override
	public int getHarvestLevel(ItemStack var1, String var2)
	{
		if (this.harvestLevel != -1)
			return this.harvestLevel;
		else
		{
			int var3 = super.getHarvestLevel(var1, var2);
			if (var3 == -1 && this.isClassValid(var2, var1) && this.toolClasses.contains(var2))
				var3 = this.toolMaterial.getHarvestLevel();

			return this.getHarvestLevel(var1, var3);
		}
	}

	@Override
	public float func_150893_a(ItemStack var1, Block var2)
	{
		return !this.getEffectiveMaterials(var1).contains(var2.getMaterial()) && !this.getEffectiveBlocks(var1).contains(var2) ? 1.0F : this.getEfficiency(var1);
	}

	@Override
	public float getDigSpeed(ItemStack var1, Block var2, int var3)
	{
		for (String var5 : this.getToolClasses(var1))
		{
			int var6 = this.getHarvestLevel(var1, var5);
			if (var5.equals(var2.getHarvestTool(var3)) && var2.getHarvestLevel(var3) < var6)
				return this.getEfficiency(var1);
		}

		return super.getDigSpeed(var1, var2, var3);
	}

	@Override
	public Set<String> getToolClasses(ItemStack var1)
	{
		return this.toolClasses.isEmpty() ? super.getToolClasses(var1) : this.immutableClasses;
	}
}
