package cofh.thermaldynamics.render.item;

import cofh.core.render.RenderUtils;
import cofh.lib.render.RenderHelper;
import cofh.repack.codechicken.lib.render.CCRenderState;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.cover.CoverHelper;
import cofh.thermaldynamics.duct.attachments.cover.CoverRenderer;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

public class RenderItemCover implements IItemRenderer
{
	public static IItemRenderer instance = new RenderItemCover();

	@Override
	public boolean handleRenderType(ItemStack var1, ItemRenderType var2)
	{
		return true;
	}

	@Override
	public boolean shouldUseRenderHelper(ItemRenderType var1, ItemStack var2, ItemRendererHelper var3)
	{
		return true;
	}

	@Override
	public void renderItem(ItemRenderType renderType, ItemStack stack, Object... args)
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

			if (block == Blocks.air || meta < 0 || meta >= 16 || !CoverHelper.isValid(block, meta))
			{
				nbt.removeTag("Meta");
				nbt.removeTag("Block");
				if (nbt.hasNoTags())
					stack.setTagCompound(null);
			}

			GL11.glPushMatrix();
			double d = -0.5D;
			if (renderType != ItemRenderType.EQUIPPED && renderType != ItemRenderType.EQUIPPED_FIRST_PERSON)
			{
				if (renderType == ItemRenderType.ENTITY)
					GL11.glScaled(0.5D, 0.5D, 0.5D);
			}
			else
				d = 0.0D;

			RenderHelper.setBlockTextureSheet();
			RenderUtils.preItemRender();
			RenderHelper.enableGUIStandardItemLighting();
			CCRenderState.startDrawing();
			GL11.glTranslated(d, d - 128.0D, d);
			RenderItemCover.SingleBlockAccess.instance.block = block;
			RenderItemCover.SingleBlockAccess.instance.meta = meta;
			CoverRenderer.renderBlocks.blockAccess = RenderItemCover.SingleBlockAccess.instance;
			Tessellator.instance.setNormal(0.0F, 1.0F, 0.0F);
			ForgeDirection direction = renderType == ItemRenderType.EQUIPPED_FIRST_PERSON ? ForgeDirection.WEST : ForgeDirection.SOUTH;
			GL11.glTranslated((double) -direction.offsetX * 0.5D, (double) -direction.offsetY * 0.5D, (double) -direction.offsetZ * 0.5D);

			for (int pass = 0; pass < 2; ++pass)
			{
				if (block.canRenderInPass(pass))
					CoverRenderer.renderCover(CoverRenderer.renderBlocks, 0, 128, 0, direction.ordinal(), block, meta, Cover.bounds[direction.ordinal()], true, false, null);
			}

			CCRenderState.draw();
			CCRenderState.useNormals = false;
			RenderHelper.setItemTextureSheet();
			RenderUtils.postItemRender();
			net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();
			GL11.glPopMatrix();
		}
	}

	public static class SingleBlockAccess implements IBlockAccess
	{
		public static RenderItemCover.SingleBlockAccess instance = new RenderItemCover.SingleBlockAccess();
		public Block block;
		public int meta;

		public boolean isLoc(int var1, int var2, int var3)
		{
			return var1 == 0 && var2 == 128 && var3 == 0;
		}

		public SingleBlockAccess()
		{
		}

		public SingleBlockAccess(Block var1, int var2)
		{
			this.block = var1;
			this.meta = var2;
		}

		@Override
		public Block getBlock(int var1, int var2, int var3)
		{
			return this.isLoc(var1, var2, var3) ? this.block : Blocks.air;
		}

		@Override
		public TileEntity getTileEntity(int var1, int var2, int var3)
		{
			return null;
		}

		@Override
		public int getLightBrightnessForSkyBlocks(int var1, int var2, int var3, int var4)
		{
			return 15728880;
		}

		@Override
		public int getBlockMetadata(int var1, int var2, int var3)
		{
			return this.isLoc(var1, var2, var3) ? this.meta : 0;
		}

		@Override
		public int isBlockProvidingPowerTo(int var1, int var2, int var3, int var4)
		{
			return 0;
		}

		@Override
		public boolean isAirBlock(int var1, int var2, int var3)
		{
			return this.isLoc(var1, var2, var3);
		}

		@Override
		public BiomeGenBase getBiomeGenForCoords(int var1, int var2)
		{
			return BiomeGenBase.plains;
		}

		@Override
		public int getHeight()
		{
			return 140;
		}

		@Override
		public boolean extendedLevelsInChunkCache()
		{
			return false;
		}

		@Override
		public boolean isSideSolid(int var1, int var2, int var3, ForgeDirection var4, boolean var5)
		{
			return this.isLoc(var1, var2, var3) && this.block.isSideSolid(this, var1, var2, var3, var4);
		}
	}
}
