package cofh.core.entity;

import com.gamerforea.eventhelper.util.EventUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.FishingHooks;

import java.util.List;

public class EntityCoFHFishHook extends EntityFishHook
{
	int luckModifier = 0;
	int speedModifier = 0;

	public EntityCoFHFishHook(World var1)
	{
		super(var1);
	}

	@SideOnly(Side.CLIENT)
	public EntityCoFHFishHook(World var1, double var2, double var4, double var6, EntityPlayer var8)
	{
		super(var1, var2, var4, var6, var8);
	}

	public EntityCoFHFishHook(World var1, EntityPlayer var2, int var3, int var4)
	{
		super(var1, var2);
		this.luckModifier = var3;
		this.speedModifier = var4;
	}

	@Override
	public void onUpdate()
	{
		this.onEntityUpdate();
		if (this.field_146055_aB > 0)
		{
			double var1 = this.posX + (this.field_146056_aC - this.posX) / this.field_146055_aB;
			double var3 = this.posY + (this.field_146057_aD - this.posY) / this.field_146055_aB;
			double var5 = this.posZ + (this.field_146058_aE - this.posZ) / this.field_146055_aB;
			double var7 = MathHelper.wrapAngleTo180_double(this.field_146059_aF - this.rotationYaw);
			this.rotationYaw = (float) (this.rotationYaw + var7 / this.field_146055_aB);
			this.rotationPitch = (float) (this.rotationPitch + (this.field_146060_aG - this.rotationPitch) / this.field_146055_aB);
			--this.field_146055_aB;
			this.setPosition(var1, var3, var5);
			this.setRotation(this.rotationYaw, this.rotationPitch);
		}
		else
		{
			if (!this.worldObj.isRemote)
			{
				ItemStack var28 = this.field_146042_b.getCurrentEquippedItem();
				if (this.field_146042_b.isDead || !this.field_146042_b.isEntityAlive() || var28 == null || !(var28.getItem() instanceof ItemFishingRod) || this.getDistanceSqToEntity(this.field_146042_b) > 1024.0D)
				{
					this.setDead();
					this.field_146042_b.fishEntity = null;
					return;
				}

				if (this.field_146043_c != null)
				{
					if (!this.field_146043_c.isDead)
					{
						this.posX = this.field_146043_c.posX;
						this.posY = this.field_146043_c.boundingBox.minY + this.field_146043_c.height * 0.8D;
						this.posZ = this.field_146043_c.posZ;
						return;
					}

					this.field_146043_c = null;
				}
			}

			if (this.field_146044_a > 0)
				--this.field_146044_a;

			if (this.field_146051_au)
			{
				if (this.worldObj.getBlock(this.field_146037_g, this.field_146048_h, this.field_146050_i) == this.field_146046_j)
				{
					++this.field_146049_av;
					if (this.field_146049_av == 1200)
						this.setDead();

					return;
				}

				this.field_146051_au = false;
				this.motionX *= this.rand.nextFloat() * 0.2F;
				this.motionY *= this.rand.nextFloat() * 0.2F;
				this.motionZ *= this.rand.nextFloat() * 0.2F;
				this.field_146049_av = 0;
				this.field_146047_aw = 0;
			}
			else
				++this.field_146047_aw;

			Vec3 var29 = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
			Vec3 var2 = Vec3.createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
			MovingObjectPosition var32 = this.worldObj.rayTraceBlocks(var29, var2);
			var29 = Vec3.createVectorHelper(this.posX, this.posY, this.posZ);
			var2 = Vec3.createVectorHelper(this.posX + this.motionX, this.posY + this.motionY, this.posZ + this.motionZ);
			if (var32 != null)
				var2 = Vec3.createVectorHelper(var32.hitVec.xCoord, var32.hitVec.yCoord, var32.hitVec.zCoord);

			Entity var4 = null;
			List var33 = this.worldObj.getEntitiesWithinAABBExcludingEntity(this, this.boundingBox.addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0D, 1.0D, 1.0D));
			double var6 = 0.0D;

			for (int var10 = 0; var10 < var33.size(); ++var10)
			{
				Entity var11 = (Entity) var33.get(var10);
				if (var11.canBeCollidedWith() && (var11 != this.field_146042_b || this.field_146047_aw >= 5))
				{
					float var12 = 0.3F;
					AxisAlignedBB var13 = var11.boundingBox.expand(var12, var12, var12);
					MovingObjectPosition var14 = var13.calculateIntercept(var29, var2);
					if (var14 != null)
					{
						double var8 = var29.distanceTo(var14.hitVec);
						if (var8 < var6 || var6 == 0.0D)
						{
							var4 = var11;
							var6 = var8;
						}
					}
				}
			}

			if (var4 != null)
				var32 = new MovingObjectPosition(var4);

			if (var32 != null)
				if (var32.entityHit != null)
				{
					// TODO gamerforEA code start
					if (!EventUtils.cantDamage(this.field_146042_b, var32.entityHit))
						// TODO gamerforEA code end
						if (var32.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, this.field_146042_b), 0.0F))
							this.field_146043_c = var32.entityHit;
				}
				else
					this.field_146051_au = true;

			if (!this.field_146051_au)
			{
				this.moveEntity(this.motionX, this.motionY, this.motionZ);
				float var35 = MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
				this.rotationYaw = (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / 3.141592653589793D);

				for (this.rotationPitch = (float) (Math.atan2(this.motionY, var35) * 180.0D / 3.141592653589793D); this.rotationPitch - this.prevRotationPitch < -180.0F; this.prevRotationPitch -= 360.0F)
				{
				}

				while (this.rotationPitch - this.prevRotationPitch >= 180.0F)
				{
					this.prevRotationPitch += 360.0F;
				}

				while (this.rotationYaw - this.prevRotationYaw < -180.0F)
				{
					this.prevRotationYaw -= 360.0F;
				}

				while (this.rotationYaw - this.prevRotationYaw >= 180.0F)
				{
					this.prevRotationYaw += 360.0F;
				}

				this.rotationPitch = this.prevRotationPitch + (this.rotationPitch - this.prevRotationPitch) * 0.2F;
				this.rotationYaw = this.prevRotationYaw + (this.rotationYaw - this.prevRotationYaw) * 0.2F;
				float var36 = 0.92F;
				if (this.onGround || this.isCollidedHorizontally)
					var36 = 0.5F;

				byte var37 = 5;
				double var38 = 0.0D;

				for (int var15 = 0; var15 < var37; ++var15)
				{
					double var16 = this.boundingBox.minY + (this.boundingBox.maxY - this.boundingBox.minY) * (var15 + 0) / var37 - 0.125D + 0.125D;
					double var18 = this.boundingBox.minY + (this.boundingBox.maxY - this.boundingBox.minY) * (var15 + 1) / var37 - 0.125D + 0.125D;
					AxisAlignedBB var20 = AxisAlignedBB.getBoundingBox(this.boundingBox.minX, var16, this.boundingBox.minZ, this.boundingBox.maxX, var18, this.boundingBox.maxZ);
					if (this.worldObj.isAABBInMaterial(var20, Material.water))
						var38 += 1.0D / var37;
				}

				if (!this.worldObj.isRemote && var38 > 0.0D)
				{
					WorldServer var39 = (WorldServer) this.worldObj;
					int var40 = 1;
					if (this.rand.nextFloat() < 0.25F && this.worldObj.canLightningStrikeAt(MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY) + 1, MathHelper.floor_double(this.posZ)))
						var40 = 2;

					if (this.rand.nextFloat() < 0.5F && !this.worldObj.canBlockSeeTheSky(MathHelper.floor_double(this.posX), MathHelper.floor_double(this.posY) + 1, MathHelper.floor_double(this.posZ)))
						--var40;

					if (this.field_146045_ax > 0)
					{
						--this.field_146045_ax;
						if (this.field_146045_ax <= 0)
						{
							this.field_146040_ay = 0;
							this.field_146038_az = 0;
						}
					}
					else if (this.field_146038_az > 0)
					{
						this.field_146038_az -= var40;
						if (this.field_146038_az <= 0)
						{
							this.motionY -= 0.20000000298023224D;
							this.playSound("random.splash", 0.25F, 1.0F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.4F);
							float var17 = MathHelper.floor_double(this.boundingBox.minY);
							var39.func_147487_a("bubble", this.posX, var17 + 1.0F, this.posZ, (int) (1.0F + this.width * 20.0F), this.width, 0.0D, this.width, 0.20000000298023224D);
							var39.func_147487_a("wake", this.posX, var17 + 1.0F, this.posZ, (int) (1.0F + this.width * 20.0F), this.width, 0.0D, this.width, 0.20000000298023224D);
							this.field_146045_ax = MathHelper.getRandomIntegerInRange(this.rand, 10, 30);
						}
						else
						{
							this.field_146054_aA = (float) (this.field_146054_aA + this.rand.nextGaussian() * 4.0D);
							float var41 = this.field_146054_aA * 0.017453292F;
							float var23 = MathHelper.sin(var41);
							float var43 = MathHelper.cos(var41);
							double var24 = this.posX + var23 * this.field_146038_az * 0.1F;
							double var19 = MathHelper.floor_double(this.boundingBox.minY) + 1.0F;
							double var21 = this.posZ + var43 * this.field_146038_az * 0.1F;
							if (this.rand.nextFloat() < 0.15F)
								var39.func_147487_a("bubble", var24, var19 - 0.10000000149011612D, var21, 1, var23, 0.1D, var43, 0.0D);

							float var26 = var23 * 0.04F;
							float var27 = var43 * 0.04F;
							var39.func_147487_a("wake", var24, var19, var21, 0, var27, 0.01D, -var26, 1.0D);
							var39.func_147487_a("wake", var24, var19, var21, 0, -var27, 0.01D, var26, 1.0D);
						}
					}
					else if (this.field_146040_ay != 0)
					{
						this.field_146040_ay -= var40;
						float var42 = 0.15F;
						if (this.field_146040_ay < 20)
							var42 = (float) (var42 + (20 - this.field_146040_ay) * 0.05D);
						else if (this.field_146040_ay < 40)
							var42 = (float) (var42 + (40 - this.field_146040_ay) * 0.02D);
						else if (this.field_146040_ay < 60)
							var42 = (float) (var42 + (60 - this.field_146040_ay) * 0.01D);

						if (this.rand.nextFloat() < var42)
						{
							float var47 = MathHelper.randomFloatClamp(this.rand, 0.0F, 360.0F) * 0.017453292F;
							float var44 = MathHelper.randomFloatClamp(this.rand, 25.0F, 60.0F);
							double var48 = this.posX + MathHelper.sin(var47) * var44 * 0.1F;
							double var45 = MathHelper.floor_double(this.boundingBox.minY) + 1.0F;
							double var46 = this.posZ + MathHelper.cos(var47) * var44 * 0.1F;
							var39.func_147487_a("splash", var48, var45, var46, 2 + this.rand.nextInt(2), 0.10000000149011612D, 0.0D, 0.10000000149011612D, 0.0D);
						}

						if (this.field_146040_ay <= 0)
						{
							this.field_146054_aA = MathHelper.randomFloatClamp(this.rand, 0.0F, 360.0F);
							this.field_146038_az = MathHelper.getRandomIntegerInRange(this.rand, 20, 80);
						}
					}
					else
					{
						this.field_146040_ay = MathHelper.getRandomIntegerInRange(this.rand, 100, 900);
						this.field_146040_ay -= (EnchantmentHelper.func_151387_h(this.field_146042_b) + this.speedModifier) * 20 * 5;
					}

					if (this.field_146045_ax > 0)
						this.motionY -= this.rand.nextFloat() * this.rand.nextFloat() * this.rand.nextFloat() * 0.2D;
				}

				double var34 = var38 * 2.0D - 1.0D;
				this.motionY += 0.03999999910593033D * var34;
				if (var38 > 0.0D)
				{
					var36 = (float) (var36 * 0.9D);
					this.motionY *= 0.8D;
				}

				this.motionX *= var36;
				this.motionY *= var36;
				this.motionZ *= var36;
				this.setPosition(this.posX, this.posY, this.posZ);
			}
		}

	}

	@Override
	public void writeEntityToNBT(NBTTagCompound var1)
	{
		super.writeEntityToNBT(var1);
	}

	@Override
	public void readEntityFromNBT(NBTTagCompound var1)
	{
		super.readEntityFromNBT(var1);
	}

	@Override
	public int func_146034_e()
	{
		if (this.worldObj.isRemote)
			return 0;
		else
		{
			byte var1 = 0;
			if (this.field_146043_c != null)
			{
				double var2 = this.field_146042_b.posX - this.posX;
				double var4 = this.field_146042_b.posY - this.posY;
				double var6 = this.field_146042_b.posZ - this.posZ;
				double var8 = MathHelper.sqrt_double(var2 * var2 + var4 * var4 + var6 * var6);
				double var10 = 0.1D;
				this.field_146043_c.motionX += var2 * var10;
				this.field_146043_c.motionY += var4 * var10 + MathHelper.sqrt_double(var8) * 0.08D;
				this.field_146043_c.motionZ += var6 * var10;
				var1 = 3;
			}
			else if (this.field_146045_ax > 0)
			{
				EntityItem var13 = new EntityItem(this.worldObj, this.posX, this.posY, this.posZ, this.func_146033_f());
				double var3 = this.field_146042_b.posX - this.posX;
				double var5 = this.field_146042_b.posY - this.posY;
				double var7 = this.field_146042_b.posZ - this.posZ;
				double var9 = MathHelper.sqrt_double(var3 * var3 + var5 * var5 + var7 * var7);
				double var11 = 0.1D;
				var13.motionX = var3 * var11;
				var13.motionY = var5 * var11 + MathHelper.sqrt_double(var9) * 0.08D;
				var13.motionZ = var7 * var11;
				this.worldObj.spawnEntityInWorld(var13);
				this.field_146042_b.worldObj.spawnEntityInWorld(new EntityXPOrb(this.field_146042_b.worldObj, this.field_146042_b.posX, this.field_146042_b.posY + 0.5D, this.field_146042_b.posZ + 0.5D, this.rand.nextInt(6) + 1));
				var1 = 1;
			}

			if (this.field_146051_au)
				var1 = 2;

			this.setDead();
			this.field_146042_b.fishEntity = null;
			return var1;
		}
	}

	protected ItemStack func_146033_f()
	{
		float var1 = this.worldObj.rand.nextFloat();
		int var2 = EnchantmentHelper.func_151386_g(this.field_146042_b) + this.luckModifier;
		int var3 = EnchantmentHelper.func_151387_h(this.field_146042_b) + this.speedModifier;
		this.field_146042_b.addStat(FishingHooks.getFishableCategory(var1, var2, var3).stat, 1);
		return FishingHooks.getRandomFishable(this.rand, var1, var2, var3);
	}
}
