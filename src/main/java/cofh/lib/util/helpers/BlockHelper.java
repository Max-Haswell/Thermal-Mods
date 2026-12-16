package cofh.lib.util.helpers;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.LinkedList;
import java.util.List;

public final class BlockHelper
{
	public static int MAX_ID = 1024;
	public static byte[] rotateType = new byte[MAX_ID];
	public static final int[][] SIDE_COORD_MOD = { { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { -1, 0, 0 }, { 1, 0, 0 } };
	public static float[][] SIDE_COORD_AABB = { { 1.0F, -2.0F, 1.0F }, { 1.0F, 2.0F, 1.0F }, { 1.0F, 1.0F, 1.0F }, { 1.0F, 1.0F, 2.0F }, { 1.0F, 1.0F, 1.0F }, { 2.0F, 1.0F, 1.0F } };
	public static final byte[] SIDE_LEFT = { (byte) 4, (byte) 5, (byte) 5, (byte) 4, (byte) 2, (byte) 3 };
	public static final byte[] SIDE_RIGHT = { (byte) 5, (byte) 4, (byte) 4, (byte) 5, (byte) 3, (byte) 2 };
	public static final byte[] SIDE_OPPOSITE = { (byte) 1, (byte) 0, (byte) 3, (byte) 2, (byte) 5, (byte) 4 };
	public static final byte[] SIDE_ABOVE = { (byte) 3, (byte) 2, (byte) 1, (byte) 1, (byte) 1, (byte) 1 };
	public static final byte[] SIDE_BELOW = { (byte) 2, (byte) 3, (byte) 0, (byte) 0, (byte) 0, (byte) 0 };
	public static final byte[] ROTATE_CLOCK_Y = { (byte) 0, (byte) 1, (byte) 4, (byte) 5, (byte) 3, (byte) 2 };
	public static final byte[] ROTATE_CLOCK_Z = { (byte) 5, (byte) 4, (byte) 2, (byte) 3, (byte) 0, (byte) 1 };
	public static final byte[] ROTATE_CLOCK_X = { (byte) 2, (byte) 3, (byte) 1, (byte) 0, (byte) 4, (byte) 5 };
	public static final byte[] ROTATE_COUNTER_Y = { (byte) 0, (byte) 1, (byte) 5, (byte) 4, (byte) 2, (byte) 3 };
	public static final byte[] ROTATE_COUNTER_Z = { (byte) 4, (byte) 5, (byte) 2, (byte) 3, (byte) 1, (byte) 0 };
	public static final byte[] ROTATE_COUNTER_X = { (byte) 3, (byte) 2, (byte) 0, (byte) 1, (byte) 4, (byte) 5 };
	public static final byte[] INVERT_AROUND_Y = { (byte) 0, (byte) 1, (byte) 3, (byte) 2, (byte) 5, (byte) 4 };
	public static final byte[] INVERT_AROUND_Z = { (byte) 1, (byte) 0, (byte) 2, (byte) 3, (byte) 5, (byte) 4 };
	public static final byte[] INVERT_AROUND_X = { (byte) 1, (byte) 0, (byte) 3, (byte) 2, (byte) 4, (byte) 5 };
	public static final byte[][] ICON_ROTATION_MAP = new byte[6][];

	public static int getMicroBlockAngle(int var0, float var1, float var2, float var3)
	{
		int var4 = var0 ^ 1;
		float var5 = 0.16F;
		float var6 = 0.0F;
		float var7 = 0.0F;
		switch (var0 >> 1)
		{
			case 0:
				var6 = var1;
				var7 = var3;
				break;
			case 1:
				var6 = var1;
				var7 = var2;
				break;
			case 2:
				var6 = var2;
				var7 = var3;
		}

		var6 = var6 - 0.5F;
		var7 = var7 - 0.5F;
		if (var6 * var6 + var7 * var7 > var5 * var5)
		{
			int var8 = (int) ((Math.atan2((double) var6, (double) var7) + 3.141592653589793D) * 4.0D / 3.141592653589793D);
			++var8;
			var8 = var8 & 7;
			switch (var8 >> 1)
			{
				case 0:
				case 4:
					var4 = 2;
					break;
				case 1:
					var4 = 4;
					break;
				case 2:
					var4 = 3;
					break;
				case 3:
					var4 = 5;
			}
		}

		return var4;
	}

	public static ForgeDirection getMicroBlockAngle(ForgeDirection var0, float var1, float var2, float var3)
	{
		return ForgeDirection.VALID_DIRECTIONS[getMicroBlockAngle(var0.ordinal(), var1, var2, var3)];
	}

	public static int getHighestY(World var0, int var1, int var2)
	{
		return var0.getChunkFromBlockCoords(var1, var2).getTopFilledSegment() + 16;
	}

	public static int getSurfaceBlockY(World world, int x, int z)
	{
		// TODO gamerforEA code start
		if (world == null)
			return 0;
		// TODO gamerforEA code end

		Chunk chunk = world.getChunkFromBlockCoords(x, z);

		// TODO gamerforEA code start
		if (chunk == null)
			return 0;
		// TODO gamerforEA code end

		int y = chunk.getTopFilledSegment() + 16;

		while (true)
		{
			--y;
			if (y < 0)
				break;

			Block block = world.getBlock(x, y, z);
			if (!block.isAir(world, x, y, z) && !block.isReplaceable(world, x, y, z) && !block.isLeaves(world, x, y, z) && !block.isFoliage(world, x, y, z) && !block.canBeReplacedByLeaves(world, x, y, z))
				break;
		}

		return y;
	}

	public static int getTopBlockY(World var0, int var1, int var2)
	{
		int var3 = var0.getChunkFromBlockCoords(var1, var2).getTopFilledSegment() + 16;

		while (true)
		{
			--var3;
			if (var3 < 0)
				break;

			Block var4 = var0.getBlock(var1, var3, var2);
			if (!var4.isAir(var0, var1, var3, var2))
				break;
		}

		return var3;
	}

	public static MovingObjectPosition getCurrentMovingObjectPosition(EntityPlayer var0, double var1, boolean var3)
	{
		Vec3 var4 = Vec3.createVectorHelper(var0.posX, var0.posY, var0.posZ);
		Vec3 var5 = var0.getLook(1.0F);
		var4.yCoord += (double) var0.getEyeHeight();
		var5 = var4.addVector(var5.xCoord * var1, var5.yCoord * var1, var5.zCoord * var1);
		return var0.worldObj.rayTraceBlocks(var4, var5, var3);
	}

	public static MovingObjectPosition getCurrentMovingObjectPosition(EntityPlayer var0, double var1)
	{
		return getCurrentMovingObjectPosition(var0, var1, false);
	}

	public static MovingObjectPosition getCurrentMovingObjectPosition(EntityPlayer var0, boolean var1)
	{
		return getCurrentMovingObjectPosition(var0, var0.capabilities.isCreativeMode ? 5.0D : 4.5D, var1);
	}

	public static MovingObjectPosition getCurrentMovingObjectPosition(EntityPlayer var0)
	{
		return getCurrentMovingObjectPosition(var0, var0.capabilities.isCreativeMode ? 5.0D : 4.5D, false);
	}

	public static int getCurrentMousedOverSide(EntityPlayer var0)
	{
		MovingObjectPosition var1 = getCurrentMovingObjectPosition(var0);
		return var1 == null ? 0 : var1.sideHit;
	}

	public static int determineXZPlaceFacing(EntityLivingBase var0)
	{
		int var1 = net.minecraft.util.MathHelper.floor_double((double) (var0.rotationYaw * 4.0F / 360.0F) + 0.5D) & 3;
		switch (var1)
		{
			case 0:
				return 2;
			case 1:
				return 5;
			case 2:
				return 3;
			case 3:
				return 4;
			default:
				return 3;
		}
	}

	public static boolean isEqual(Block var0, Block var1)
	{
		return var0 == var1 || !(var0 == null | var1 == null) && (var0.equals(var1) || var0.isAssociatedBlock(var1));
	}

	public static Block getAdjacentBlock(World var0, int var1, int var2, int var3, ForgeDirection var4)
	{
		var1 = var1 + var4.offsetX;
		var2 = var2 + var4.offsetY;
		var3 = var3 + var4.offsetZ;
		return var0 != null && var0.blockExists(var1, var2, var3) ? var0.getBlock(var1, var2, var3) : Blocks.air;
	}

	public static Block getAdjacentBlock(World var0, int var1, int var2, int var3, int var4)
	{
		return var0 == null ? Blocks.air : getAdjacentBlock(var0, var1, var2, var3, ForgeDirection.getOrientation(var4));
	}

	public static TileEntity getAdjacentTileEntity(World world, int x, int y, int z, ForgeDirection direction)
	{
		x = x + direction.offsetX;
		y = y + direction.offsetY;
		z = z + direction.offsetZ;
		return world != null && world.blockExists(x, y, z) ? world.getTileEntity(x, y, z) : null;
	}

	public static TileEntity getAdjacentTileEntity(World world, int x, int y, int z, int side)
	{
		return world == null ? null : getAdjacentTileEntity(world, x, y, z, ForgeDirection.getOrientation(side));
	}

	public static TileEntity getAdjacentTileEntity(TileEntity origin, ForgeDirection direction)
	{
		return origin == null ? null : getAdjacentTileEntity(origin.getWorldObj(), origin.xCoord, origin.yCoord, origin.zCoord, direction);
	}

	public static TileEntity getAdjacentTileEntity(TileEntity origin, int side)
	{
		return origin == null ? null : getAdjacentTileEntity(origin.getWorldObj(), origin.xCoord, origin.yCoord, origin.zCoord, ForgeDirection.values()[side]);
	}

	public static int determineAdjacentSide(TileEntity var0, int var1, int var2, int var3)
	{
		return var2 > var0.yCoord ? 1 : var2 < var0.yCoord ? 0 : var3 > var0.zCoord ? 3 : var3 < var0.zCoord ? 2 : var1 > var0.xCoord ? 5 : 4;
	}

	public static int[] getAdjacentCoordinatesForSide(MovingObjectPosition var0)
	{
		return getAdjacentCoordinatesForSide(var0.blockX, var0.blockY, var0.blockZ, var0.sideHit);
	}

	public static int[] getAdjacentCoordinatesForSide(int var0, int var1, int var2, int var3)
	{
		return new int[] { var0 + SIDE_COORD_MOD[var3][0], var1 + SIDE_COORD_MOD[var3][1], var2 + SIDE_COORD_MOD[var3][2] };
	}

	public static AxisAlignedBB getAdjacentAABBForSide(MovingObjectPosition var0)
	{
		return getAdjacentAABBForSide(var0.blockX, var0.blockY, var0.blockZ, var0.sideHit);
	}

	public static AxisAlignedBB getAdjacentAABBForSide(int var0, int var1, int var2, int var3)
	{
		return AxisAlignedBB.getBoundingBox((double) (var0 + SIDE_COORD_MOD[var3][0]), (double) (var1 + SIDE_COORD_MOD[var3][1]), (double) (var2 + SIDE_COORD_MOD[var3][2]), (double) ((float) var0 + SIDE_COORD_AABB[var3][0]), (double) ((float) var1 + SIDE_COORD_AABB[var3][1]), (double) ((float) var2 + SIDE_COORD_AABB[var3][2]));
	}

	public static int getLeftSide(int var0)
	{
		return SIDE_LEFT[var0];
	}

	public static int getRightSide(int var0)
	{
		return SIDE_RIGHT[var0];
	}

	public static int getOppositeSide(int var0)
	{
		return SIDE_OPPOSITE[var0];
	}

	public static int getAboveSide(int var0)
	{
		return SIDE_ABOVE[var0];
	}

	public static int getBelowSide(int var0)
	{
		return SIDE_BELOW[var0];
	}

	public static boolean canRotate(Block var0)
	{
		int var1 = Block.getIdFromBlock(var0);
		return var1 < MAX_ID && rotateType[Block.getIdFromBlock(var0)] != 0;
	}

	public static int rotateVanillaBlock(World var0, Block var1, int var2, int var3, int var4)
	{
		int var5 = Block.getIdFromBlock(var1);
		int var6 = var0.getBlockMetadata(var2, var3, var4);
		switch (rotateType[var5])
		{
			case -1:
			case 0:
			default:
				return var6;
			case 1:
				return SIDE_LEFT[var6];
			case 2:
				if (var6 < 6)
				{
					++var6;
					return var6 % 6;
				}

				return var6;
			case 3:
				if (var6 < 2)
				{
					++var6;
					return var6 % 2;
				}

				return var6;
			case 4:
				++var6;
				return var6 % 4;
			case 5:
				++var6;
				return var6 % 8;
			case 6:
				int var7 = var6 & 12;
				int var8 = var6 & 3;
				++var8;
				return var7 + var8 % 4;
			case 7:
				return (var6 + 4) % 12;
			case 8:
				return (var6 + 8) % 16;
			case 9:
				int[] var9 = new int[3];

				for (int var18 = 2; var18 < 6; ++var18)
				{
					var9 = getAdjacentCoordinatesForSide(var2, var3, var4, var18);
					if (isEqual(var0.getBlock(var9[0], var9[1], var9[2]), var1))
					{
						var0.setBlockMetadataWithNotify(var9[0], var9[1], var9[2], SIDE_OPPOSITE[var6], 1);
						return SIDE_OPPOSITE[var6];
					}
				}

				return SIDE_LEFT[var6];
			case 10:
				byte var10 = 0;
				if (var6 > 7)
				{
					var6 -= 8;
					var10 = 8;
				}

				if (var6 == 5)
					return 6 + var10;
				if (var6 == 6)
					return 5 + var10;
				if (var6 == 7)
					return 0 + var10;
				if (var6 == 0)
					return 7 + var10;

				return var6 + var10;
			case 11:
				++var6;
				return var6 % 16;
		}
	}

	public static int rotateVanillaBlockAlt(World var0, Block var1, int var2, int var3, int var4)
	{
		int var5 = Block.getIdFromBlock(var1);
		int var6 = var0.getBlockMetadata(var2, var3, var4);
		switch (rotateType[var5])
		{
			case -1:
			case 0:
			default:
				return var6;
			case 1:
				return SIDE_RIGHT[var6];
			case 2:
				if (var6 < 6)
					return (var6 + 5) % 6;

				return var6;
			case 3:
				if (var6 < 2)
				{
					++var6;
					return var6 % 2;
				}

				return var6;
			case 4:
				return (var6 + 3) % 4;
			case 5:
				return (var6 + 7) % 8;
			case 6:
				int var7 = var6 & 12;
				int var8 = var6 & 3;
				return var7 + (var8 + 3) % 4;
			case 7:
				return (var6 + 8) % 12;
			case 8:
				return (var6 + 8) % 16;
			case 9:
				int[] var9 = new int[3];

				for (int var14 = 2; var14 < 6; ++var14)
				{
					var9 = getAdjacentCoordinatesForSide(var2, var3, var4, var14);
					if (isEqual(var0.getBlock(var9[0], var9[1], var9[2]), var1))
					{
						var0.setBlockMetadataWithNotify(var9[0], var9[1], var9[2], SIDE_OPPOSITE[var6], 1);
						return SIDE_OPPOSITE[var6];
					}
				}

				return SIDE_RIGHT[var6];
			case 10:
				byte var10 = 0;
				if (var6 > 7)
				{
					var6 -= 8;
					var10 = 8;
				}

				if (var6 == 5)
					return 6 + var10;
				if (var6 == 6)
					return 5 + var10;
				if (var6 == 7)
					return 0 + var10;
				if (var6 == 0)
					return 7 + var10;
			case 11:
				++var6;
				return var6 % 16;
		}
	}

	public static List<ItemStack> breakBlock(World world, int x, int y, int z, Block block, int fortune, boolean doBreak, boolean silktouch)
	{
		return breakBlock(world, null, x, y, z, block, fortune, doBreak, silktouch);
	}

	public static List<ItemStack> breakBlock(World world, EntityPlayer player, int x, int y, int z, Block block, int fortune, boolean doBreak, boolean silktouch)
	{
		if (block.getBlockHardness(world, x, y, z) == -1.0F)
			return new LinkedList<>();

		int meta = world.getBlockMetadata(x, y, z);
		List<ItemStack> drops;
		if (silktouch && block.canSilkHarvest(world, player, x, y, z, meta))
		{
			drops = new LinkedList<>();
			drops.add(createStackedBlock(block, meta));
		}
		else
			drops = block.getDrops(world, x, y, z, meta, fortune);

		if (!doBreak)
			return drops;

		world.playAuxSFXAtEntity(player, 2001, x, y, z, Block.getIdFromBlock(block) + (meta << 12));
		world.setBlockToAir(x, y, z);

		List<EntityItem> entities = world.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox((double) (x - 2), (double) (y - 2), (double) (z - 2), (double) (x + 3), (double) (y + 3), (double) (z + 3)));
		for (int i = 0; i < entities.size(); ++i)
		{
			EntityItem entityItem = entities.get(i);
			if (!entityItem.isDead && entityItem.getEntityItem().stackSize > 0)
			{
				drops.add(entityItem.getEntityItem());
				entityItem.worldObj.removeEntity(entityItem);
			}
		}

		return drops;
	}

	public static ItemStack createStackedBlock(Block block, int meta)
	{
		Item item = Item.getItemFromBlock(block);
		return item != null && item.getHasSubtypes() ? new ItemStack(item, 1, meta) : new ItemStack(item, 1, 0);
	}

	static
	{
		ICON_ROTATION_MAP[0] = new byte[] { (byte) 0, (byte) 1, (byte) 2, (byte) 3, (byte) 4, (byte) 5 };
		ICON_ROTATION_MAP[1] = new byte[] { (byte) 1, (byte) 0, (byte) 2, (byte) 3, (byte) 4, (byte) 5 };
		ICON_ROTATION_MAP[2] = new byte[] { (byte) 3, (byte) 2, (byte) 0, (byte) 1, (byte) 4, (byte) 5 };
		ICON_ROTATION_MAP[3] = new byte[] { (byte) 3, (byte) 2, (byte) 1, (byte) 0, (byte) 5, (byte) 4 };
		ICON_ROTATION_MAP[4] = new byte[] { (byte) 3, (byte) 2, (byte) 5, (byte) 4, (byte) 0, (byte) 1 };
		ICON_ROTATION_MAP[5] = new byte[] { (byte) 3, (byte) 2, (byte) 4, (byte) 5, (byte) 1, (byte) 0 };
		rotateType[Block.getIdFromBlock(Blocks.bed)] = -1;
		rotateType[Block.getIdFromBlock(Blocks.stone_slab)] = 8;
		rotateType[Block.getIdFromBlock(Blocks.wooden_slab)] = 8;
		rotateType[Block.getIdFromBlock(Blocks.rail)] = 3;
		rotateType[Block.getIdFromBlock(Blocks.golden_rail)] = 3;
		rotateType[Block.getIdFromBlock(Blocks.detector_rail)] = 3;
		rotateType[Block.getIdFromBlock(Blocks.activator_rail)] = 3;
		rotateType[Block.getIdFromBlock(Blocks.pumpkin)] = 4;
		rotateType[Block.getIdFromBlock(Blocks.lit_pumpkin)] = 4;
		rotateType[Block.getIdFromBlock(Blocks.furnace)] = 1;
		rotateType[Block.getIdFromBlock(Blocks.lit_furnace)] = 1;
		rotateType[Block.getIdFromBlock(Blocks.ender_chest)] = 1;
		rotateType[Block.getIdFromBlock(Blocks.trapped_chest)] = 9;
		rotateType[Block.getIdFromBlock(Blocks.chest)] = 9;
		rotateType[Block.getIdFromBlock(Blocks.dispenser)] = 2;
		rotateType[Block.getIdFromBlock(Blocks.sticky_piston)] = 2;
		rotateType[Block.getIdFromBlock(Blocks.piston)] = 2;
		rotateType[Block.getIdFromBlock(Blocks.hopper)] = 2;
		rotateType[Block.getIdFromBlock(Blocks.dropper)] = 2;
		rotateType[Block.getIdFromBlock(Blocks.unpowered_repeater)] = 6;
		rotateType[Block.getIdFromBlock(Blocks.unpowered_comparator)] = 6;
		rotateType[Block.getIdFromBlock(Blocks.powered_repeater)] = 6;
		rotateType[Block.getIdFromBlock(Blocks.powered_comparator)] = 6;
		rotateType[Block.getIdFromBlock(Blocks.lever)] = 10;
		rotateType[Block.getIdFromBlock(Blocks.standing_sign)] = 11;
		rotateType[Block.getIdFromBlock(Blocks.oak_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.stone_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.brick_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.stone_brick_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.nether_brick_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.sandstone_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.spruce_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.birch_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.jungle_stairs)] = 5;
		rotateType[Block.getIdFromBlock(Blocks.quartz_stairs)] = 5;
	}

	public static final class RotationType
	{
		public static final int PREVENT = -1;
		public static final int FOUR_WAY = 1;
		public static final int SIX_WAY = 2;
		public static final int RAIL = 3;
		public static final int PUMPKIN = 4;
		public static final int STAIRS = 5;
		public static final int REDSTONE = 6;
		public static final int LOG = 7;
		public static final int SLAB = 8;
		public static final int CHEST = 9;
		public static final int LEVER = 10;
		public static final int SIGN = 11;
	}
}
