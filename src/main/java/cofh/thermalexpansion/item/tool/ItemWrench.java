package cofh.thermalexpansion.item.tool;

import cofh.api.block.IDismantleable;
import cofh.api.item.IToolHammer;
import cofh.asm.relauncher.Implementable;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.lib.util.helpers.StringHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import cpw.mods.fml.common.eventhandler.Event.Result;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.Action;

import java.util.List;

@Implementable({ "buildcraft.api.tools.IToolWrench" })
public class ItemWrench extends ItemToolBase implements IToolHammer
{
	public ItemWrench()
	{
		super("wrench");
		this.setHasSubtypes(true);
		this.setHarvestLevel("wrench", 1);
	}

	@Override
	public void addInformation(ItemStack var1, EntityPlayer var2, List var3, boolean var4)
	{
		var3.add(StringHelper.getFlavorText("info.thermalexpansion.tool.wrench.0"));
		var3.add(StringHelper.getFlavorText("info.thermalexpansion.tool.wrench.1"));
		var3.add(StringHelper.getFlavorText("info.thermalexpansion.tool.wrench.2"));
		if (ItemHelper.getItemDamage(var1) == 1)
			var3.add(StringHelper.getInfoText("info.thermalexpansion.tool.wrench.3"));

	}

	@Override
	public boolean onItemUse(ItemStack var1, EntityPlayer var2, World var3, int var4, int var5, int var6, int var7, float var8, float var9, float var10)
	{
		return true;
	}

	@Override
	public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float xOffset, float yOffset, float zOffset)
	{
		Block block = world.getBlock(x, y, z);
		if (block == null)
			return false;

		// TODO gamerforEA code start
		if (EventUtils.cantBreak(player, x, y, z))
			return false;
		// TODO gamerforEA code end

		PlayerInteractEvent event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, x, y, z, side, world);
		if (!MinecraftForge.EVENT_BUS.post(event) && event.getResult() != Result.DENY && event.useBlock != Result.DENY && event.useItem != Result.DENY)
		{
			if (ServerHelper.isServerWorld(world) && player.isSneaking() && block instanceof IDismantleable && ((IDismantleable) block).canDismantle(player, world, x, y, z))
			{
				((IDismantleable) block).dismantleBlock(player, world, x, y, z, false);
				return true;
			}

			if (BlockHelper.canRotate(block))
			{
				if (player.isSneaking())
				{
					world.setBlockMetadataWithNotify(x, y, z, BlockHelper.rotateVanillaBlockAlt(world, block, x, y, z), 3);
					world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, block.stepSound.getBreakSound(), 1.0F, 0.6F);
				}
				else
				{
					world.setBlockMetadataWithNotify(x, y, z, BlockHelper.rotateVanillaBlock(world, block, x, y, z), 3);
					world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, block.stepSound.getBreakSound(), 1.0F, 0.8F);
				}

				return ServerHelper.isServerWorld(world);
			}

			if (!player.isSneaking() && block.rotateBlock(world, x, y, z, ForgeDirection.getOrientation(side)))
			{
				player.swingItem();
				return ServerHelper.isServerWorld(world);
			}

			return false;
		}
		return false;
	}

	@Override
	public boolean doesSneakBypassUse(World var1, int var2, int var3, int var4, EntityPlayer var5)
	{
		return true;
	}

	@Override
	public Multimap getItemAttributeModifiers()
	{
		HashMultimap var1 = HashMultimap.create();
		var1.put(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(), new AttributeModifier(field_111210_e, "Tool modifier", 1.0D, 0));
		return var1;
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
