package cofh.thermaldynamics.core;

import cofh.lib.util.helpers.ServerHelper;
import cofh.thermaldynamics.multiblock.IMultiBlock;
import cofh.thermaldynamics.util.EventConfigCompat;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent.Phase;
import cpw.mods.fml.common.gameevent.TickEvent.ServerTickEvent;
import cpw.mods.fml.common.gameevent.TickEvent.WorldTickEvent;
import gnu.trove.map.TIntLongMap;
import gnu.trove.map.hash.TIntLongHashMap;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent.Unload;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.WeakHashMap;

public class TickHandler
{
	public static final TickHandler instance = new TickHandler();
	public static final WeakHashMap<World, WorldGridList> handlers = new WeakHashMap();
	public static final LinkedHashSet<WeakReference<IMultiBlock>> multiBlocksToCalculate = new LinkedHashSet();

	public static void addMultiBlockToCalculate(IMultiBlock var0)
	{
		if (var0.world() != null)
		{
			if (ServerHelper.isServerWorld(var0.world()))
				getTickHandler(var0.world()).tickingBlocks.add(var0);
		}
		else
			synchronized (multiBlocksToCalculate)
			{
				multiBlocksToCalculate.add(new WeakReference(var0));
			}

	}

	public static WorldGridList getTickHandler(World var0)
	{
		if (ServerHelper.isClientWorld(var0))
			throw new IllegalStateException("World Grid called client-side");
		else
			synchronized (handlers)
			{
				WorldGridList var2 = handlers.get(var0);
				if (var2 != null)
					return var2;
				else
				{
					var2 = new WorldGridList(var0);
					handlers.put(var0, var2);
					return var2;
				}
			}
	}

	@SubscribeEvent
	public void onServerTick(ServerTickEvent var1)
	{
		if (var1.phase == Phase.END)
			synchronized (multiBlocksToCalculate)
			{
				if (!multiBlocksToCalculate.isEmpty())
				{
					Iterator var3 = multiBlocksToCalculate.iterator();

					while (var3.hasNext())
					{
						IMultiBlock var4 = (IMultiBlock) ((WeakReference) var3.next()).get();
						if (var4 == null)
							var3.remove();
						else if (var4.world() != null)
						{
							if (ServerHelper.isServerWorld(var4.world()))
								getTickHandler(var4.world()).tickingBlocks.add(var4);

							var3.remove();
						}
					}
				}

			}
	}

	// TODO gamerforEA code start
	private final TIntLongMap tickTimes = new TIntLongHashMap();
	// TODO gamerforEA code end

	@SubscribeEvent
	public void tick(WorldTickEvent event)
	{
		synchronized (handlers)
		{
			WorldGridList worldGridList = handlers.get(event.world);
			if (worldGridList != null)
			{
				// TODO gamerforEA code start
				int dimensionId = event.world.provider.dimensionId;
				long currentTime = event.world.getTotalWorldTime();
				int skipTicks = EventConfigCompat.getSkipDuctTicksAmount();
				if (skipTicks > 0)
				{
					long prevTime = this.tickTimes.get(dimensionId);
					long delta = currentTime - prevTime;
					if (prevTime != this.tickTimes.getNoEntryValue() && delta <= skipTicks)
						return;
				}
				// TODO gamerforEA code end

				if (event.phase == Phase.START)
					worldGridList.tickStart();
				else
				{
					worldGridList.tickEnd();

					// TODO gamerforEA code start
					if (skipTicks > 0)
						this.tickTimes.put(dimensionId, currentTime);
					// TODO gamerforEA code end
				}
			}
		}
	}

	@SubscribeEvent
	public void worldUnload(Unload var1)
	{
		World var2 = var1.world;
		if (!var2.isRemote)
		{
			synchronized (handlers)
			{
				handlers.remove(var2);
				handlers.isEmpty();
			}

			synchronized (multiBlocksToCalculate)
			{
				if (!multiBlocksToCalculate.isEmpty())
				{
					Iterator var4 = multiBlocksToCalculate.iterator();

					while (var4.hasNext())
					{
						IMultiBlock var5 = (IMultiBlock) ((WeakReference) var4.next()).get();
						if (var5 == null || var5.world() == var2)
							var4.remove();
					}
				}

			}
		}
	}
}
