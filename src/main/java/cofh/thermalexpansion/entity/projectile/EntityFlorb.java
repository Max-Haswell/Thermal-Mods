package cofh.thermalexpansion.entity.projectile;

import cofh.core.util.CoreUtils;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.item.ItemFlorb;
import com.gamerforea.cofh.ModUtils;
import com.gamerforea.eventhelper.fake.FakePlayerContainer;
import com.gamerforea.eventhelper.fake.FakePlayerContainerEntity;
import cpw.mods.fml.common.registry.EntityRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

public class EntityFlorb extends EntityThrowable
{
	public static ItemStack blockCheck = new ItemStack(Blocks.stone);
	protected Fluid fluid;
	protected float gravity;

	// TODO gamerforEA code start
	public final FakePlayerContainer fake = new FakePlayerContainerEntity(ModUtils.profile, this);
	// TODO gamerforEA code end

	public static void initialize()
	{
		EntityRegistry.registerModEntity(EntityFlorb.class, "florb", CoreUtils.getEntityId(), ThermalExpansion.instance, 64, 1, true);
	}

	public EntityFlorb(World var1)
	{
		super(var1);
		this.gravity = 0.03F;
	}

	public EntityFlorb(World var1, Fluid var2)
	{
		super(var1);
		this.gravity = 0.03F;
		this.fluid = var2;
		this.setGravity();
		this.setSyncFluid();
	}

	public EntityFlorb(World var1, EntityLivingBase var2, Fluid var3)
	{
		super(var1, var2);
		this.gravity = 0.03F;
		this.fluid = var3;
		this.setGravity();
		this.setSyncFluid();

		// TODO gamerforEA code start
		if (var2 instanceof EntityPlayer)
			this.fake.setRealPlayer((EntityPlayer) var2);
		// TODO gamerforEA code end
	}

	public EntityFlorb(World var1, double var2, double var4, double var6, Fluid var8)
	{
		super(var1, var2, var4, var6);
		this.gravity = 0.03F;
		this.fluid = var8;
		this.setGravity();
		this.setSyncFluid();
	}

	public EntityFlorb(World var1, Fluid var2, int var3)
	{
		this(var1, var2);
		this.setThrowableHeading(this.motionX, this.motionY, this.motionZ, var3, 1.0F);
	}

	public EntityFlorb(World var1, EntityLivingBase var2, Fluid var3, int var4)
	{
		this(var1, var2, var3);
		this.setThrowableHeading(this.motionX, this.motionY, this.motionZ, var4, 1.0F);
	}

	public EntityFlorb(World var1, double var2, double var4, double var6, Fluid var8, int var9)
	{
		this(var1, var2, var4, var6, var8);
		this.setThrowableHeading(this.motionX, this.motionY, this.motionZ, var9, 1.0F);
	}

	protected void setGravity()
	{
		if (this.fluid.getDensity() < 0)
			this.gravity = MathHelper.minF(0.01F, 0.03F + 0.03F * this.fluid.getDensity() / 1000.0F);

	}

	@Override
	protected void entityInit()
	{
		this.dataWatcher.addObject(16, 0);
	}

	public void setSyncFluid()
	{
		this.dataWatcher.updateObject(16, this.fluid.getID());
	}

	public Fluid getSyncFluid()
	{
		return FluidRegistry.getFluid(this.dataWatcher.getWatchableObjectInt(16));
	}

	public Fluid getFluid()
	{
		return this.fluid;
	}

	public void setFluid(Fluid var1)
	{
		this.fluid = var1;
	}

	@Override
	protected float getGravityVelocity()
	{
		return this.gravity;
	}

	@Override
	public void onEntityUpdate()
	{
		if (this.fluid == null && ServerHelper.isClientWorld(this.worldObj))
			this.fluid = this.getSyncFluid();

		super.onEntityUpdate();
	}

	@Override
	protected void func_145775_I()
	{
		int var1 = net.minecraft.util.MathHelper.floor_double(this.boundingBox.minX + 0.001D);
		int var2 = net.minecraft.util.MathHelper.floor_double(this.boundingBox.minY + 0.001D);
		int var3 = net.minecraft.util.MathHelper.floor_double(this.boundingBox.minZ + 0.001D);
		int var4 = net.minecraft.util.MathHelper.floor_double(this.boundingBox.maxX - 0.001D);
		int var5 = net.minecraft.util.MathHelper.floor_double(this.boundingBox.maxY - 0.001D);
		int var6 = net.minecraft.util.MathHelper.floor_double(this.boundingBox.maxZ - 0.001D);
		if (this.worldObj.checkChunksExist(var1, var2, var3, var4, var5, var6))
			for (int var7 = var1; var7 <= var4; ++var7)
			{
				for (int var8 = var2; var8 <= var5; ++var8)
				{
					for (int var9 = var3; var9 <= var6; ++var9)
					{
						Block var10 = this.worldObj.getBlock(var7, var8, var9);
						if (var10 != null)
							var10.onEntityCollidedWithBlock(this.worldObj, var7, var8, var9, this);
					}
				}
			}

	}

	@Override
	protected void onImpact(MovingObjectPosition var1)
	{
		int var2 = var1.blockX;
		int var3 = var1.blockY;
		int var4 = var1.blockZ;

		// TODO gamerforEA add condition
		if (var1.entityHit != null && !this.fake.cantDamage(var1.entityHit))
		{
			var2 = (int) var1.entityHit.posX;
			var3 = (int) var1.entityHit.posY + 1;
			var4 = (int) var1.entityHit.posZ;
			var1.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, this.getThrower()), 0.0F);
		}

		if (this.worldObj.getBlock(var2, var3, var4) != Blocks.snow_layer)
			switch (var1.sideHit)
			{
				case 0:
					--var3;
					break;
				case 1:
					++var3;
					break;
				case 2:
					--var4;
					break;
				case 3:
					++var4;
					break;
				case 4:
					--var2;
					break;
				case 5:
					++var2;
			}

		if (ServerHelper.isServerWorld(this.worldObj))
		{
			if (this.getThrower() instanceof EntityPlayer && !((EntityPlayer) this.getThrower()).canPlayerEdit(var2, var3, var4, var1.sideHit, blockCheck))
			{
				ItemFlorb.dropFlorb(this.getFluid(), this.worldObj, var2, var3, var4);
				this.setDead();
				return;
			}

			Block var5 = this.fluid.getBlock();
			if (this.fluid.getName() == "water")
				var5 = Blocks.flowing_water;
			else if (this.fluid.getName() == "lava")
				var5 = Blocks.flowing_lava;

			if (!this.worldObj.isAirBlock(var2, var3, var4) && this.worldObj.getBlock(var2, var3, var4).getMaterial() != Material.fire && this.worldObj.getBlock(var2, var3, var4) != Blocks.snow_layer)
				ItemFlorb.dropFlorb(this.getFluid(), this.worldObj, var2, var3, var4);
			else
			{
				// TODO gamerforEA code start
				if (this.fake.cantBreak(var2, var3, var4))
				{
					ItemFlorb.dropFlorb(this.getFluid(), this.worldObj, var2, var3, var4);
					this.setDead();
					return;
				}
				// TODO gamerforEA code end

				this.worldObj.setBlock(var2, var3, var4, var5, 0, 3);
				this.worldObj.markBlockForUpdate(var2, var3, var4);
			}
		}

		this.setDead();
	}

	@Override
	public void readEntityFromNBT(NBTTagCompound var1)
	{
		super.readEntityFromNBT(var1);
		this.fluid = FluidRegistry.getFluid(var1.getString("Fluid"));
		if (this.fluid == null)
			this.fluid = FluidRegistry.WATER;

		// TODO gamerforEA code start
		this.fake.readFromNBT(var1);
		// TODO gamerforEA code end
	}

	@Override
	public void writeEntityToNBT(NBTTagCompound var1)
	{
		super.writeEntityToNBT(var1);
		var1.setString("Fluid", this.fluid.getName());

		// TODO gamerforEA code start
		this.fake.writeToNBT(var1);
		// TODO gamerforEA code end
	}
}
