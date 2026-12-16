package cofh.thermalexpansion.item.tool;

import cofh.api.block.IDismantleable;
import cofh.api.item.IToolHammer;
import cofh.asm.relauncher.Implementable;
import cofh.core.item.tool.ItemSwordAdv;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import com.gamerforea.eventhelper.util.EventUtils;
import cpw.mods.fml.common.eventhandler.Event.Result;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.Action;

import java.util.List;

@Implementable({ "buildcraft.api.tools.IToolWrench" })
public class ItemWrenchBattle extends ItemSwordAdv implements IToolHammer
{
	public ItemWrenchBattle(ToolMaterial var1)
	{
		super(var1);
		this.setUnlocalizedName("thermalexpansion.tool.battleWrench");
		this.setTextureName("thermalexpansion:tool/BattleWrench");
		this.setCreativeTab(ThermalExpansion.tabTools);
		this.setHarvestLevel("wrench", 1);
	}

	@Override
	public void addInformation(ItemStack var1, EntityPlayer var2, List var3, boolean var4)
	{
		var3.add(StringHelper.getFlavorText("info.thermalexpansion.tool.battleWrench"));
	}

	@Override
	public boolean hitEntity(ItemStack var1, EntityLivingBase var2, EntityLivingBase var3)
	{
		var1.damageItem(1, var3);
		var2.rotationYaw += 90.0F;
		var2.rotationYaw %= 360.0F;
		return true;
	}

	@Override
	public boolean onItemUseFirst(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		Block var11 = var3.getBlock(var4, var5, var6);
		if (var11 == null)
			return false;
		else
		{
			// TODO gamerforEA code start
			if (EventUtils.cantBreak(var2, var4, var5, var6))
				return false;
			// TODO gamerforEA code end

			PlayerInteractEvent var12 = new PlayerInteractEvent(var2, Action.RIGHT_CLICK_BLOCK, var4, var5, var6, var7, var3);
			if (!MinecraftForge.EVENT_BUS.post(var12) && var12.getResult() != Result.DENY && var12.useBlock != Result.DENY && var12.useItem != Result.DENY)
			{
				if (ServerHelper.isServerWorld(var3) && var2.isSneaking() && var11 instanceof IDismantleable && ((IDismantleable) var11).canDismantle(var2, var3, var4, var5, var6))
				{
					((IDismantleable) var11).dismantleBlock(var2, var3, var4, var5, var6, false);
					return true;
				}
				else if (BlockHelper.canRotate(var11))
				{
					if (var2.isSneaking())
					{
						var3.setBlockMetadataWithNotify(var4, var5, var6, BlockHelper.rotateVanillaBlockAlt(var3, var11, var4, var5, var6), 3);
						var3.playSoundEffect(var4 + 0.5D, var5 + 0.5D, var6 + 0.5D, var11.stepSound.getBreakSound(), 1.0F, 0.6F);
					}
					else
					{
						var3.setBlockMetadataWithNotify(var4, var5, var6, BlockHelper.rotateVanillaBlock(var3, var11, var4, var5, var6), 3);
						var3.playSoundEffect(var4 + 0.5D, var5 + 0.5D, var6 + 0.5D, var11.stepSound.getBreakSound(), 1.0F, 0.8F);
					}

					return ServerHelper.isServerWorld(var3);
				}
				else if (!var2.isSneaking() && var11.rotateBlock(var3, var4, var5, var6, ForgeDirection.getOrientation(var7)))
				{
					var2.swingItem();
					return ServerHelper.isServerWorld(var3);
				}
				else
					return false;
			}
			else
				return false;
		}
	}

	@Override
	public boolean doesSneakBypassUse(World var1, int var2, int var3, int var4, EntityPlayer var5)
	{
		return true;
	}

	@Override
	public boolean isUsable(ItemStack var1, EntityLivingBase var2, int var3, int var4, int var5)
	{
		return true;
	}

	@Override
	public void toolUsed(ItemStack var1, EntityLivingBase var2, int var3, int var4, int var5)
	{
	}

	public boolean canWrench(EntityPlayer var1, int var2, int var3, int var4)
	{
		return true;
	}

	public void wrenchUsed(EntityPlayer var1, int var2, int var3, int var4)
	{
	}
}
