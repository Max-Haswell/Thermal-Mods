package com.gamerforea.eventhelper.fake;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** Client-side compatibility wrapper used by CoFH projectile entities. */
public final class FakePlayerContainerEntity extends FakePlayerContainer
{
	private final Entity entity;

	public FakePlayerContainerEntity(GameProfile profile, Entity entity)
	{
		super(profile);
		this.entity = entity;
	}

	@Override
	public World getWorld()
	{
		return this.entity == null ? null : this.entity.worldObj;
	}
}
