package com.gamerforea.eventhelper.fake;

import com.mojang.authlib.GameProfile;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Client-side compatibility wrapper used by CoFH tile entities. */
public final class FakePlayerContainerTileEntity extends FakePlayerContainer
{
	private final TileEntity tile;

	public FakePlayerContainerTileEntity(GameProfile profile, TileEntity tile)
	{
		super(profile);
		this.tile = tile;
	}

	@Override
	public World getWorld()
	{
		return this.tile == null ? null : this.tile.getWorldObj();
	}
}
