package com.gamerforea.eventhelper.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Client-only compatibility stub. Region/plugin protection is authoritative on
 * the server and is intentionally not evaluated on a client without EventHelper.
 */
public final class EventUtils
{
	private EventUtils()
	{
	}

	public static boolean cantBreak(EntityPlayer player, int x, int y, int z)
	{
		return false;
	}

	public static boolean cantBreak(EntityPlayer player, double x, double y, double z)
	{
		return false;
	}

	public static boolean cantDamage(Entity attacker, Entity victim)
	{
		return false;
	}
}
