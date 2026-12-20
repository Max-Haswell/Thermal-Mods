package cofh.asm;

import cofh.mod.ChildMod;
import cofh.mod.ChildModContainer;
import cofh.repack.codechicken.lib.asm.ASMInit;
import cofh.repack.codechicken.lib.asm.ObfMapping;
import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import cpw.mods.fml.common.*;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.event.FMLConstructionEvent;
import cpw.mods.fml.relauncher.FMLInjectionData;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLCallHook;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin.SortingIndex;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin.TransformerExclusions;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.apache.logging.log4j.Level;
import org.objectweb.asm.Type;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;

@IFMLLoadingPlugin.MCVersion("1.7.10")
@TransformerExclusions({ "cofh.asm." })
@SortingIndex(1001)
public class LoadingPlugin implements IFMLLoadingPlugin
{
	public static final String MC_VERSION = "[1.7.10]";
	public static ArrayList<String> transformersList = new ArrayList();
	public static boolean runtimeDeobfEnabled = false;
	public static ASMDataTable ASM_DATA = null;
	public static LaunchClassLoader loader = null;
	public static final String currentMcVersion;
	public static final File minecraftDir;
	public static final boolean obfuscated;
	public File myLocation;

	public static void versionCheck(String var0, String var1)
	{
		/* TODO gamerforEA code clear:
		String var2 = currentMcVersion;
		if (!VersionParser.parseRange(var0).containsVersion(new DefaultArtifactVersion(var2)))
		{
			String var3 = "This version of " + var1 + " does not support Minecraft version " + var2;
			System.err.println(var3);
			JEditorPane var4 = new JEditorPane("text/html", "<html>" + var3 + "<br>Remove it from your mods folder and check <a href=\"http://teamcofh.com/\">here</a> for updates" + "</html>");
			var4.setEditable(false);
			var4.setOpaque(false);
			var4.addHyperlinkListener(new HyperlinkListener()
			{
				@Override
				public void hyperlinkUpdate(HyperlinkEvent var1)
				{
					try
					{
						if (var1.getEventType().equals(EventType.ACTIVATED))
							Desktop.getDesktop().browse(var1.getURL().toURI());
					}
					catch (Exception var3)
					{
						;
					}

				}
			});
			JOptionPane.showMessageDialog((Component) null, var4, "Fatal error", 0);
			System.exit(1);
		}

		if (obfuscated && System.getProperty("java.specification.version").compareTo("1.8") < 0)
			if (FMLLaunchHandler.side() == Side.SERVER)
			{
				FMLLog.log(Level.WARN, "*************************************************************************", new Object[0]);

				for (int var6 = 0; var6 < 5; ++var6)
				{
					FMLLog.log(Level.WARN, "*************************************************************************", new Object[0]);
					FMLLog.log(Level.WARN, "* You are using an old Java version, and should update to 1.8 or newer. *", new Object[0]);
					FMLLog.log(Level.WARN, "*************************************************************************", new Object[0]);
				}

				FMLLog.log(Level.WARN, "*************************************************************************", new Object[0]);

				try
				{
					Thread.sleep(5000L);
				}
				catch (InterruptedException var5)
				{
					;
				}
			}
			else
				new Thread(new Runnable()
				{
					@Override
					public void run()
					{
						JEditorPane var1 = new JEditorPane("text/html", "<html>You are using an old Java version, and should update to 1.8 or newer.</html>");
						var1.setEditable(false);
						var1.setOpaque(false);
						JFrame var2 = new JFrame();
						var2.setFocusable(false);
						var2.setUndecorated(true);
						var2.setAlwaysOnTop(true);
						Rectangle var3 = var2.getRootPane().getGraphicsConfiguration().getBounds();
						var2.setLocation((int) var3.getCenterX(), (int) var3.getCenterY());
						var2.setTitle("Warning");
						var2.setVisible(true);
						JOptionPane.showMessageDialog(var2, var1, "Warning", 2);
						var2.setVisible(false);
					}
				}, "Message Thread").start(); */
	}

	public static void attemptClassLoad(String var0, String var1)
	{
		try
		{
			Class.forName(var0, false, LoadingPlugin.class.getClassLoader());
			transformersList.add(var0);
		}
		catch (Throwable var3)
		{
			FMLLog.warning(var1);
		}

	}

	@Override
	public String getAccessTransformerClass()
	{
		return CoFHAccessTransformer.class.getName();
	}

	@Override
	public String[] getASMTransformerClass()
	{
		return transformersList.toArray(new String[1]);
	}

	@Override
	public String getModContainerClass()
	{
		return LoadingPlugin.CoFHDummyContainer.class.getName();
	}

	@Override
	public String getSetupClass()
	{
		return LoadingPlugin.CoFHDummyContainer.class.getName();
	}

	private static boolean shouldInitializeMcpMappings()
	{
		if (CodeChickenCoreCompatibility.isMcpRemapperOverrideEnabled())
			return true;

		if (FMLLaunchHandler.side() == Side.SERVER)
		{
			if (!runtimeDeobfEnabled)
				FMLLog.log(Level.WARN, "[CoFHCore] Suppressed MCP remapper on a dedicated server despite runtimeDeobfuscationEnabled=false. Set -Dcofh.enableCodeChickenMcpRemapper=true to opt in.", new Object[0]);
			return false;
		}

		return !runtimeDeobfEnabled && !obfuscated;
	}

	@Override
	public void injectData(Map<String, Object> var1)
	{
		runtimeDeobfEnabled = Boolean.TRUE.equals(var1.get("runtimeDeobfuscationEnabled"));
		if (shouldInitializeMcpMappings())
		{
			try
			{
				ObfMapping.loadMCPRemapper();
				CoFHAccessTransformer.initForDeobf();
			}
			catch (IOException ignored)
			{
			}
		}
		if (var1.containsKey("coremodLocation"))
			this.myLocation = (File) var1.get("coremodLocation");

	}

	static
	{
		obfuscated = !Boolean.TRUE.equals(Launch.blackboard.get("fml.deobfuscatedEnvironment"));

		currentMcVersion = (String) FMLInjectionData.data()[4];
		versionCheck("[1.7.10]", "CoFHCore");
		minecraftDir = (File) FMLInjectionData.data()[6];
		loader = Launch.classLoader;
		// FML discovers the sorted CodeChickenCore JAR first, so its queued plugin is present here.
		CodeChickenCoreCompatibility.suppressMcpPluginOnDedicatedServer();
		attemptClassLoad("cofh.asm.CoFHClassTransformer", "Failed to find Class Transformer! Critical Issue!");
		ASMInit.init();
	}

	public static class CoFHDummyContainer extends DummyModContainer implements IFMLCallHook
	{
		public CoFHDummyContainer()
		{
			super(new ModMetadata());
			ModMetadata var1 = this.getMetadata();
			var1.autogenerated = true;
			var1.modId = "<CoFH ASM>";
			var1.name = var1.description = "CoFH ASM";
			var1.parent = "CoFHCore";
			var1.version = "000";
		}

		@Override
		public boolean registerBus(EventBus var1, LoadController var2)
		{
			var1.register(this);
			return true;
		}

		@Subscribe
		public void construction(FMLConstructionEvent var1)
		{
			LoadingPlugin.ASM_DATA = var1.getASMHarvestedData();
			CoFHClassTransformer.scrapeData(LoadingPlugin.ASM_DATA);
		}

		@Override
		public void injectData(Map<String, Object> var1)
		{
			LoadingPlugin.loader = (LaunchClassLoader) var1.get("classLoader");
		}

		@Override
		public Void call()
		{
			this.scanMods();
			ModContainerFactory.instance().registerContainerType(Type.getType(ChildMod.class), ChildModContainer.class);
			return null;
		}

		private void scanMods()
		{
			File var1 = new File(LoadingPlugin.minecraftDir, "mods");

			for (File var5 : var1.listFiles())
			{
				this.scanMod(var5);
			}

			File var7 = new File(LoadingPlugin.minecraftDir, "mods/" + LoadingPlugin.currentMcVersion);
			if (var7.exists())
				for (File var6 : var7.listFiles())
				{
					this.scanMod(var6);
				}

		}

		private void scanMod(File var1)
		{
			String var2 = var1.getName().toLowerCase();
			if (!var1.isDirectory() && (var2.endsWith(".jar") || var2.endsWith(".zip")))
				try
				{
					JarFile var16 = new JarFile(var1);

					try
					{
						Manifest var3 = var16.getManifest();
						if (var3 != null)
						{
							Attributes var4 = var3.getMainAttributes();
							if (var4 != null)
							{
								String var5 = var4.getValue("CoFHAT");
								if (var5 != null)
									for (String var9 : var5.split(" "))
									{
										ZipEntry var10 = var16.getEntry("META-INF/" + var9);
										if (var10 != null)
										{
											FMLLog.log("CoFHASM", Level.DEBUG, "Adding CoFHAT: " + var9 + " from: " + var1.getName());
											CoFHAccessTransformer.processATFile(new InputStreamReader(var16.getInputStream(var10)));
										}
									}
							}
						}
					}
					finally
					{
						var16.close();
					}
				}
				catch (Exception ignored)
				{
				}
		}
	}
}
