package cofh.thermaldynamics.item;

import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.block.Attachment;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ItemCover extends ItemAttachment
{
	private static float[] hitX = { 0.5F, 0.5F, 0.5F, 0.5F, 0.0F, 1.0F };
	private static float[] hitY = { 0.0F, 1.0F, 0.5F, 0.5F, 0.5F, 0.5F };
	private static float[] hitZ = { 0.5F, 0.5F, 0.0F, 1.0F, 0.5F, 0.5F };
	public static boolean enableCreativeTab = true;
	public static boolean showInNEI = false;
	private static List<ItemStack> coverList;

	public ItemCover()
	{
		this.setCreativeTab(ThermalDynamics.tabCovers);
		this.setUnlocalizedName("thermaldynamics.cover");
		this.setTextureName("thermaldynamics:cover");
	}

	@Override
	public void getSubItems(Item item, CreativeTabs creativeTabs, List list)
	{
		List<ItemStack> stacks = getCoverList();
		list.addAll(stacks);
	}

	@Override
	public Attachment getAttachment(int var1, ItemStack stack, TileTDBase tileDuct)
	{
		NBTTagCompound nbt = stack.getTagCompound();
		if (nbt != null && nbt.hasKey("Meta", 1) && nbt.hasKey("Block", 8))
		{
			byte meta = nbt.getByte("Meta");
			Block block = Block.getBlockFromName(nbt.getString("Block"));

			// TODO gamerforEA code start
			if (block == null)
				block = Blocks.air;
			// TODO gamerforEA code end

			if (block != Blocks.air && meta >= 0 && meta < 16 && CoverHelper.isValid(block, meta))
				return new Cover(tileDuct, (byte) (var1 ^ 1), block, meta);
			nbt.removeTag("Meta");
			nbt.removeTag("Block");
			if (nbt.hasNoTags())
				stack.setTagCompound(null);

			return null;
		}
		return null;
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack)
	{
		ItemStack coverStack = CoverHelper.getCoverItemStack(stack, true);
		String coverDisplayName = "";
		if (coverStack != null)
		{
			String unlocalizedName = this.getUnlocalizedNameInefficiently(stack) + ".";

			// TODO gamerforEA code replace, old code:
			// String coverUnlocalizedName = coverStack.getItem().getUnlocalizedNameInefficiently(coverStack);
			String coverUnlocalizedName = null;
			try
			{
				coverUnlocalizedName = coverStack.getItem().getUnlocalizedNameInefficiently(coverStack);
			}
			catch (NullPointerException e)
			{
				e.printStackTrace();
				return StatCollector.translateToLocalFormatted(this.getUnlocalizedNameInefficiently(stack) + ".name", coverDisplayName);
			}
			// TODO gamerforEA code end

			if (StatCollector.canTranslate(unlocalizedName + coverUnlocalizedName + ".name"))
				return StatCollector.translateToLocal(unlocalizedName + coverUnlocalizedName + ".name");
			coverDisplayName = coverStack.getDisplayName();
		}

		return StatCollector.translateToLocalFormatted(this.getUnlocalizedNameInefficiently(stack) + ".name", coverDisplayName);
	}

	@Override
	public boolean preInit()
	{
		GameRegistry.registerItem(this, "cover");
		return true;
	}

	public static void createCoverList()
	{
		coverList = new ArrayList<>();
		ArrayList<ItemStack> stacks = new ArrayList<>();
		ArrayList<Item> items = new ArrayList<>();

		for (Object o : Item.itemRegistry.getKeys())
		{
			Item item = (Item) Item.itemRegistry.getObject(o);
			items.add(item);
		}

		Collections.sort(items, new Comparator<Item>()
		{
			@Override
			public int compare(Item item1, Item item2)
			{
				return Item.itemRegistry.getIDForObject(item1) - Item.itemRegistry.getIDForObject(item2);
			}
		});

		for (Item item : items)
		{
			if (item instanceof ItemBlock)
				item.getSubItems(item, null, stacks);
		}

		for (ItemStack stack : stacks)
		{
			Item item = stack.getItem();
			if (item instanceof ItemBlock)
			{
				Block block = ((ItemBlock) item).field_150939_a;
				int meta = item.getMetadata(stack.getItemDamage());
				if (CoverHelper.isValid(block, meta))
					coverList.add(CoverHelper.getCoverStack(block, meta));
			}
		}
	}

	public static List<ItemStack> getCoverList()
	{
		if (coverList == null || coverList.size() <= 0)
			createCoverList();
		return coverList;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerIcons(IIconRegister var1)
	{
	}
}
