package cofh.core.item;

import cofh.core.util.fluid.BucketHandler;
import cofh.lib.render.IFluidOverlayItem;
import cofh.lib.util.RegistryUtils;
import cofh.lib.util.helpers.StringHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.MovingObjectPosition.MovingObjectType;
import net.minecraft.world.World;

public class ItemBucket extends ItemBase implements IFluidOverlayItem
{
	Item container = Items.bucket;

	public ItemBucket()
	{
		this.setMaxStackSize(1);
		this.setContainerItem(this.container);
		this.itemMap.put(-1000, new ItemBase.ItemEntry("OverlayIcon"));
	}

	public ItemBucket(String var1)
	{
		super(var1);
		this.setMaxStackSize(1);
		this.setContainerItem(this.container);
		this.itemMap.put(-1000, new ItemBase.ItemEntry("OverlayIcon"));
	}

	public ItemBucket(String var1, Item var2)
	{
		super(var1);
		this.setMaxStackSize(1);
		this.container = var2;
		this.setContainerItem(var2);
		this.itemMap.put(-1000, new ItemBase.ItemEntry("OverlayIcon"));
	}

	@Override
	public void registerIcons(IIconRegister var1)
	{
		if (this.hasTextures)
		{
			ItemBase.ItemEntry var2 = this.itemMap.get(-1000);
			var2.icon = this.registerIcon(var1, var2);

			for (int var4 = 0; var4 < this.itemList.size(); ++var4)
			{
				ItemBase.ItemEntry var3 = this.itemMap.get(this.itemList.get(var4));
				var3.icon = this.registerIcon(var1, var3);
			}

		}
	}

	@Override
	protected IIcon registerIcon(IIconRegister var1, ItemBase.ItemEntry var2)
	{
		String var3 = this.modName + ":" + this.getUnlocalizedName().replace("item." + this.modName + ".", "") + "/" + StringHelper.titleCase(var2.name);
		if (RegistryUtils.itemTextureExists(var3))
		{
			var2.maxDamage = 1;
			return var1.registerIcon(var3);
		}
		else
		{
			var2.maxDamage = 2;
			return var1.registerIcon("minecraft:bucket_empty");
		}
	}

	@Override
	public int getRenderPasses(int var1)
	{
		return this.itemMap.get(var1).maxDamage;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public IIcon getIconFromDamageForRenderPass(int var1, int var2)
	{
		return var2 == 1 ? this.itemMap.get(-1000).icon : super.getIconFromDamageForRenderPass(var1, var2);
	}

	@Override
	public ItemStack onItemRightClick(ItemStack var1, World var2, EntityPlayer var3)
	{
		MovingObjectPosition var4 = this.getMovingObjectPositionFromPlayer(var2, var3, false);
		if (var4 != null && var4.typeOfHit == MovingObjectType.BLOCK)
		{
			int var5 = var4.blockX;
			int var6 = var4.blockY;
			int var7 = var4.blockZ;
			switch (var4.sideHit)
			{
				case 0:
					--var6;
					break;
				case 1:
					++var6;
					break;
				case 2:
					--var7;
					break;
				case 3:
					++var7;
					break;
				case 4:
					--var5;
					break;
				case 5:
					++var5;
			}

			// TODO gamerforEA code start
			if (EventUtils.cantBreak(var3, var5, var6, var7))
				return var1;
			// TODO gamerforEA code end

			return var3.canPlayerEdit(var5, var6, var7, var4.sideHit, var1) && (var2.isAirBlock(var5, var6, var7) || !var2.getBlock(var5, var6, var7).getMaterial().isSolid()) ? BucketHandler.emptyBucket(var2, var5, var6, var7, var1) && !var3.capabilities.isCreativeMode ? new ItemStack(this.container) : var1 : var1;
		}
		else
			return var1;
	}
}
