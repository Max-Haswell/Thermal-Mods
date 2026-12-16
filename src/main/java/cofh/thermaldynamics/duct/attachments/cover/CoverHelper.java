package cofh.thermaldynamics.duct.attachments.cover;

import cofh.thermaldynamics.ThermalDynamics;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.*;

import java.util.HashMap;

public class CoverHelper
{
	public static HashMap<Fluid, Block> fluidToBlockMap;

	public static void initFluids()
	{
		fluidToBlockMap = new HashMap<>();
		fluidToBlockMap.put(FluidRegistry.WATER, Blocks.water);
		fluidToBlockMap.put(FluidRegistry.LAVA, Blocks.lava);

		for (Object block : Block.blockRegistry)
		{
			if (block instanceof IFluidBlock)
			{
				Fluid fluid = ((IFluidBlock) block).getFluid();
				if (fluid != null)
					fluidToBlockMap.put(fluid, (Block) block);
			}
		}
	}

	public static Block getFluidBlock(FluidStack fluidStack)
	{
		if (fluidStack == null)
			return null;
		if (fluidToBlockMap == null)
			initFluids();
		return fluidToBlockMap.get(fluidStack.getFluid());
	}

	public static boolean isValid(ItemStack stack)
	{
		// TODO gamerforEA code start
		if (stack == null)
			return false;
		// TODO gamerforEA code end

		Item item = stack.getItem();

		// TODO gamerforEA code start
		if (item == null)
			return false;
		// TODO gamerforEA code end

		return item instanceof ItemBlock && isValid(((ItemBlock) item).field_150939_a, item.getMetadata(stack.getItemDamage())) || getFluidBlock(FluidContainerRegistry.getFluidForFilledItem(stack)) != null;
	}

	public static boolean isValid(Block block, int meta)
	{
		return block != null && !block.hasTileEntity(meta) && !block.hasTileEntity();
	}

	public static ItemStack getCoverStack(ItemStack stack)
	{
		// TODO gamerforEA code start
		if (stack == null)
			return null;
		// TODO gamerforEA code end

		Item item = stack.getItem();

		// TODO gamerforEA code start
		if (item == null)
			return null;
		// TODO gamerforEA code end

		if (item instanceof ItemBlock)
			return getCoverStack(((ItemBlock) item).field_150939_a, item.getMetadata(stack.getItemDamage()));
		Block fluidBlock = getFluidBlock(FluidContainerRegistry.getFluidForFilledItem(stack));
		return fluidBlock != null ? getCoverStack(fluidBlock, 0) : null;
	}

	public static ItemStack getCoverStack(Block block, int meta)
	{
		ItemStack stack = new ItemStack(ThermalDynamics.itemCover, 1);

		// TODO gamerforEA code start
		if (block == null)
			return stack;
		// TODO gamerforEA code end

		String blockName = Block.blockRegistry.getNameForObject(block);

		// TODO gamerforEA code start
		if (blockName == null)
			return stack;
		// TODO gamerforEA code end

		NBTTagCompound nbt = new NBTTagCompound();
		nbt.setString("Block", blockName);
		nbt.setByte("Meta", (byte) meta);
		stack.setTagCompound(nbt);
		return stack;
	}

	public static ItemStack getCoverItemStack(ItemStack stack, boolean removeInvalidTags)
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

			if (block != Blocks.air && meta >= 0 && meta < 16 && isValid(block, meta))
				return new ItemStack(block, 1, meta);

			if (removeInvalidTags)
			{
				nbt.removeTag("Meta");
				nbt.removeTag("Block");
				if (nbt.hasNoTags())
					stack.setTagCompound(null);
			}

			return null;
		}
		return null;
	}
}
