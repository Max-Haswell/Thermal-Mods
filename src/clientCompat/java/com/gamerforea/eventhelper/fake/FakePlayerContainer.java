package com.gamerforea.eventhelper.fake;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Client-side stand-in for EventHelper's server-only protection context. */
public abstract class FakePlayerContainer
{
	public GameProfile profile;

	protected FakePlayerContainer(GameProfile profile)
	{
		this.profile = profile;
	}

	public abstract World getWorld();

	public final GameProfile getProfile()
	{
		return this.profile;
	}

	public final void setProfile(Entity entity)
	{
		this.profile = entity instanceof EntityPlayer ? ((EntityPlayer) entity).getGameProfile() : null;
	}

	public final void setProfile(GameProfile profile)
	{
		this.profile = profile;
	}

	public final void setRealPlayer(Entity entity)
	{
		this.setProfile(entity);
	}

	public final boolean cantBreak(int x, int y, int z)
	{
		return false;
	}

	public final boolean cantBreak(double x, double y, double z)
	{
		return false;
	}

	public final boolean cantDamage(Entity target)
	{
		return false;
	}

	public final void writeToNBT(NBTTagCompound nbt)
	{
	}

	public final void readFromNBT(NBTTagCompound nbt)
	{
	}
}
