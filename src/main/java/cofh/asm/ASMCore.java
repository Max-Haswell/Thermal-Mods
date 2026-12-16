package cofh.asm;

import cofh.asm.relauncher.Implementable;
import cofh.asm.relauncher.Strippable;
import cofh.asm.relauncher.Substitutable;
import cofh.mod.updater.ModRange;
import cofh.mod.updater.ModVersion;
import com.google.common.base.Throwables;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModAPIManager;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.discovery.ASMDataTable;
import cpw.mods.fml.common.discovery.ASMDataTable.ASMData;
import cpw.mods.fml.common.versioning.InvalidVersionSpecificationException;
import cpw.mods.fml.common.versioning.VersionRange;
import gnu.trove.map.hash.TObjectByteHashMap;
import gnu.trove.set.hash.THashSet;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;

class ASMCore
{
	static Logger log = LogManager.getLogger("CoFH ASM");
	static TObjectByteHashMap<String> hashes = new TObjectByteHashMap(30, 1.0F, (byte) 0);
	static THashSet<String> parsables = new THashSet(30);
	static THashSet<String> implementables = new THashSet(10);
	static THashSet<String> strippables = new THashSet(10);
	static THashSet<String> substitutables = new THashSet(10);
	static final String implementableDesc = Type.getDescriptor(Implementable.class);
	static final String strippableDesc = Type.getDescriptor(Strippable.class);
	static final String substitutableDesc = Type.getDescriptor(Substitutable.class);
	static String side;
	static final ArrayList<String> workingPath;
	private static final String[] emptyList;
	private static Map<String, ModContainer> mods;
	private static Map<String, ModContainer> apis;

	static void init()
	{
	}

	static byte[] parse(String var0, String var1, byte[] var2)
	{
		workingPath.add(var1);
		if (implementables.contains(var0))
		{
			log.debug("Adding runtime interfaces to " + var1);
			ClassReader var3 = new ClassReader(var2);
			ClassNode var4 = new ClassNode();
			var3.accept(var4, 0);
			if (implement(var4))
			{
				ClassWriter var5 = new ClassWriter(0);
				var4.accept(var5);
				var2 = var5.toByteArray();
			}
			else
				log.debug("Nothing implemented on " + var1);
		}

		if (substitutables.contains(var0))
		{
			log.debug("Substituting methods from " + var1);
			ClassReader var6 = new ClassReader(var2);
			ClassNode var8 = new ClassNode();
			var6.accept(var8, 0);
			if (substitute(var8))
			{
				ClassWriter var10 = new ClassWriter(0);
				var8.accept(var10);
				var2 = var10.toByteArray();
			}
			else
				log.debug("Nothing substituted from " + var1);
		}

		if (strippables.contains(var0))
		{
			log.debug("Stripping methods and fields from " + var1);
			ClassReader var7 = new ClassReader(var2);
			ClassNode var9 = new ClassNode();
			var7.accept(var9, 0);
			if (strip(var9))
			{
				ClassWriter var11 = new ClassWriter(0);
				var9.accept(var11);
				var2 = var11.toByteArray();
			}
			else
				log.debug("Nothing stripped from " + var1);
		}

		workingPath.remove(workingPath.size() - 1);
		return var2;
	}

	static byte[] transform(int var0, String var1, String var2, byte[] var3)
	{
		ClassReader var4 = new ClassReader(var3);
		switch (var0)
		{
			case 1:
				return writeWorldServer(var2, var3, var4);
			case 2:
				return writeWorld(var2, var3, var4);
			case 3:
				return writeWorldProxy(var1, var3, var4);
			case 4:
				return writeWorldServerProxy(var1, var3, var4);
			case 5:
				return alterBlockPane(var2, var3, var4);
			case 6:
				return alterBlock(var2, var3, var4);
			case 7:
				return alterController(var2, var3, var4);
			case 8:
				return alterLongHashMap(var2, var3, var4);
			case 9:
				return alterChunk(var2, var3, var4);
			case 10:
				return alterMinecraft(var2, var3, var4);
			case 11:
				return alterRenderBlocks(var2, var3, var4);
			case 12:
				return alterTileEntity(var2, var3, var4);
			case 13:
				return alterContainer(var2, var3, var4);
			case 14:
				return alterEntity(var2, var3, var4);
			case 15:
				return alterEntityItem(var2, var3, var4);
			case 16:
				return alterHooksCore(var1, var3, var4);
			case 17:
				return alterEnchantment(var2, var3, var4);
			case 18:
				return alterItem(var2, var3, var4);
			case 19:
				return alterKeyEntry(var2, var3, var4);
			case 20:
				return alterKeyBinding(var2, var3, var4);
			case 21:
				return alterGameRegistry(var1, var3, var4);
			case 22:
				return alterProfiler(var2, var3, var4);
			default:
				return var3;
		}
	}

	private static byte[] alterGameRegistry(String var0, byte[] var1, ClassReader var2)
	{
		String var3 = "generateWorld";
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 0);
		MethodNode var5 = null;

		for (MethodNode var7 : var4.methods)
		{
			if (var3.equals(var7.name))
			{
				var5 = var7;
				break;
			}
		}

		if (var5 != null)
		{
			AbstractInsnNode var9 = var5.instructions.getFirst();
			VarInsnNode var10;
			var5.instructions.insertBefore(var9, var10 = new VarInsnNode(25, 2));
			VarInsnNode var11;
			var5.instructions.insert(var10, var11 = new VarInsnNode(21, 0));
			VarInsnNode var12;
			var5.instructions.insert(var11, var12 = new VarInsnNode(21, 1));
			var5.instructions.insert(var12, new MethodInsnNode(184, "cofh/asmhooks/HooksCore", "preGenerateWorld", "(Lnet/minecraft/world/World;II)V", false));

			for (AbstractInsnNode var13 = var5.instructions.getFirst(); var13 != null; var13 = var13.getNext())
			{
				if (var13.getOpcode() == 177)
				{
					var5.instructions.insertBefore(var13, new VarInsnNode(25, 2));
					var5.instructions.insertBefore(var13, new VarInsnNode(21, 0));
					var5.instructions.insertBefore(var13, new VarInsnNode(21, 1));
					var5.instructions.insertBefore(var13, new MethodInsnNode(184, "cofh/asmhooks/HooksCore", "postGenerateWorld", "(Lnet/minecraft/world/World;II)V", false));
				}
			}

			ClassWriter var8 = new ClassWriter(0);
			var4.accept(var8);
			var1 = var8.toByteArray();
		}

		return var1;
	}

	private static byte[] alterProfiler(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_76319_b", "func_76320_a", "func_76318_c", "func_76317_a" };
		else
			var3 = new String[] { "endSection", "startSection", "endStartSection", "clearProfiling" };

		var0 = var0.replace('.', '/');
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 0);
		var4.fields.add(new FieldNode(4098, "cofh_stack", "Ljava/util/Deque;", null, null));
		var4.fields.add(new FieldNode(4098, "cofh_endStart", "Z", null, Boolean.FALSE));

		for (MethodNode var6 : var4.methods)
		{
			if ("<init>".equals(var6.name))
			{
				LabelNode var21 = new LabelNode(new Label());

				AbstractInsnNode var60;
				for (var60 = var6.instructions.getFirst(); var60 != null && var60.getOpcode() != 183; var60 = var60.getNext())
				{
				}

				var6.instructions.insert(var60, var21);
				LineNumberNode var61;
				var6.instructions.insert(var21, var61 = new LineNumberNode(-15000, var21));
				VarInsnNode var62;
				var6.instructions.insert(var61, var62 = new VarInsnNode(25, 0));
				TypeInsnNode var63;
				var6.instructions.insert(var62, var63 = new TypeInsnNode(187, "java/util/LinkedList"));
				InsnNode var64;
				var6.instructions.insert(var63, var64 = new InsnNode(89));
				MethodInsnNode var65;
				var6.instructions.insert(var64, var65 = new MethodInsnNode(183, "java/util/LinkedList", "<init>", "()V", false));
				var6.instructions.insert(var65, new FieldInsnNode(181, var0, "cofh_stack", "Ljava/util/Deque;"));
			}
			else if (var3[0].equals(var6.name))
			{
				int var20 = 0;

				for (AbstractInsnNode var33 = var6.instructions.getFirst(); var33 != null; var33 = var33.getNext())
				{
					if (var33.getOpcode() == 25)
					{
						++var20;
						if (var20 > 1)
						{
							LabelNode var66 = new LabelNode(new Label());
							LabelNode var10 = new LabelNode(new Label());
							VarInsnNode var34;
							var6.instructions.insertBefore(var33, var34 = new VarInsnNode(25, 0));
							FieldInsnNode var35;
							var6.instructions.insert(var34, var35 = new FieldInsnNode(180, var0, "cofh_endStart", "Z"));
							JumpInsnNode var36;
							var6.instructions.insert(var35, var36 = new JumpInsnNode(154, var10));
							VarInsnNode var37;
							var6.instructions.insert(var36, var37 = new VarInsnNode(25, 0));
							FieldInsnNode var38;
							var6.instructions.insert(var37, var38 = new FieldInsnNode(180, var0, "cofh_stack", "Ljava/util/Deque;"));
							MethodInsnNode var39;
							var6.instructions.insert(var38, var39 = new MethodInsnNode(185, "java/util/Deque", "pop", "()Ljava/lang/Object;", true));
							TypeInsnNode var40;
							var6.instructions.insert(var39, var40 = new TypeInsnNode(192, "java/lang/Throwable"));
							InsnNode var41;
							var6.instructions.insert(var40, var41 = new InsnNode(89));
							MethodInsnNode var42;
							var6.instructions.insert(var41, var42 = new MethodInsnNode(182, "java/lang/Throwable", "getStackTrace", "()[Ljava/lang/StackTraceElement;", false));
							var6.instructions.insert(var42, var41 = new InsnNode(190));
							TypeInsnNode var44;
							var6.instructions.insert(var41, var44 = new TypeInsnNode(187, "java/lang/Throwable"));
							var6.instructions.insert(var44, var41 = new InsnNode(89));
							MethodInsnNode var46;
							var6.instructions.insert(var41, var46 = new MethodInsnNode(183, "java/lang/Throwable", "<init>", "()V", false));
							MethodInsnNode var47;
							var6.instructions.insert(var46, var47 = new MethodInsnNode(182, "java/lang/Throwable", "getStackTrace", "()[Ljava/lang/StackTraceElement;", false));
							InsnNode var48;
							var6.instructions.insert(var47, var48 = new InsnNode(190));
							JumpInsnNode var49;
							var6.instructions.insert(var48, var49 = new JumpInsnNode(164, var66));
							TypeInsnNode var50;
							var6.instructions.insert(var49, var50 = new TypeInsnNode(187, "java/lang/Error"));
							InsnNode var51;
							var6.instructions.insert(var50, var51 = new InsnNode(89));
							LdcInsnNode var52;
							var6.instructions.insert(var51, var52 = new LdcInsnNode("Detected bad stack depth call to endSection"));
							MethodInsnNode var53;
							var6.instructions.insert(var52, var53 = new MethodInsnNode(183, "java/lang/Error", "<init>", "(Ljava/lang/String;)V", false));
							InsnNode var54;
							var6.instructions.insert(var53, var54 = new InsnNode(95));
							var6.instructions.insert(var54, var53 = new MethodInsnNode(182, "java/lang/Throwable", "initCause", "(Ljava/lang/Throwable;)Ljava/lang/Throwable;", false));
							InsnNode var56;
							var6.instructions.insert(var53, var56 = new InsnNode(191));
							FrameNode var57;
							var6.instructions.insert(var56, var57 = new FrameNode(4, 0, null, 0, new Object[] { "java/lang/Throwable" }));
							var6.instructions.insert(var57, var66);
							InsnNode var58;
							var6.instructions.insert(var66, var58 = new InsnNode(87));
							FrameNode var59;
							var6.instructions.insert(var58, var59 = new FrameNode(3, 0, null, 0, null));
							var6.instructions.insert(var59, var10);
							break;
						}
					}
				}
			}
			else if (var3[1].equals(var6.name))
			{
				int var19 = 0;

				for (AbstractInsnNode var8 = var6.instructions.getFirst(); var8 != null; var8 = var8.getNext())
				{
					if (var8.getOpcode() == 25)
					{
						++var19;
						if (var19 > 1)
						{
							LabelNode var9 = new LabelNode(new Label());
							VarInsnNode var22;
							var6.instructions.insertBefore(var8, var22 = new VarInsnNode(25, 0));
							FieldInsnNode var23;
							var6.instructions.insert(var22, var23 = new FieldInsnNode(180, var0, "cofh_endStart", "Z"));
							JumpInsnNode var24;
							var6.instructions.insert(var23, var24 = new JumpInsnNode(154, var9));
							VarInsnNode var25;
							var6.instructions.insert(var24, var25 = new VarInsnNode(25, 0));
							FieldInsnNode var26;
							var6.instructions.insert(var25, var26 = new FieldInsnNode(180, var0, "cofh_stack", "Ljava/util/Deque;"));
							TypeInsnNode var27;
							var6.instructions.insert(var26, var27 = new TypeInsnNode(187, "java/lang/Error"));
							InsnNode var28;
							var6.instructions.insert(var27, var28 = new InsnNode(89));
							LdcInsnNode var29;
							var6.instructions.insert(var28, var29 = new LdcInsnNode("Failed to call endSection after calling startSection"));
							MethodInsnNode var30;
							var6.instructions.insert(var29, var30 = new MethodInsnNode(183, "java/lang/Error", "<init>", "(Ljava/lang/String;)V", false));
							MethodInsnNode var31;
							var6.instructions.insert(var30, var31 = new MethodInsnNode(185, "java/util/Deque", "push", "(Ljava/lang/Object;)V", true));
							FrameNode var32;
							var6.instructions.insert(var31, var32 = new FrameNode(3, 0, null, 0, null));
							var6.instructions.insert(var32, var9);
							break;
						}
					}
				}
			}
			else if (var3[2].equals(var6.name))
			{
				VarInsnNode var7;
				var6.instructions.insertBefore(var6.instructions.getFirst(), var7 = new VarInsnNode(25, 0));
				InsnNode var14;
				var6.instructions.insert(var7, var14 = new InsnNode(4));
				var6.instructions.insert(var14, new FieldInsnNode(181, var0, "cofh_endStart", "Z"));
				var6.instructions.insertBefore(var6.instructions.getLast(), var7 = new VarInsnNode(25, 0));
				InsnNode var16;
				var6.instructions.insert(var7, var16 = new InsnNode(3));
				var6.instructions.insert(var16, new FieldInsnNode(181, var0, "cofh_endStart", "Z"));
			}
			else if (var3[3].equals(var6.name))
			{
				VarInsnNode var17;
				var6.instructions.insertBefore(var6.instructions.getFirst(), var17 = new VarInsnNode(25, 0));
				FieldInsnNode var18;
				var6.instructions.insert(var17, var18 = new FieldInsnNode(180, var0, "cofh_stack", "Ljava/util/Deque;"));
				var6.instructions.insert(var18, new MethodInsnNode(185, "java/util/Deque", "clear", "()V", true));
			}
		}

		ClassWriter var13 = new ClassWriter(2);
		var4.accept(var13);
		var1 = var13.toByteArray();
		return var1;
	}

	private static void saveTransformedClass(byte[] var0, String var1)
	{
		File var2 = new File(new File("../decompClasses"), var1.replace('.', File.separatorChar) + ".class");
		File var3 = var2.getParentFile();
		if (!var3.exists())
			var3.mkdirs();

		if (var2.exists())
			var2.delete();

		try
		{
			FileOutputStream var4 = new FileOutputStream(var2);
			var4.write(var0);
			var4.close();
		}
		catch (IOException ignored)
		{
		}

	}

	private static byte[] alterContainer(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_75135_a", "field_75151_b" };
		else
			var3 = new String[] { "mergeItemStack", "inventorySlots" };

		var0 = var0.replace('.', '/');
		ClassNode var4 = new ClassNode(262144);
		var2.accept(var4, 8);
		MethodNode var6 = null;

		for (MethodNode var8 : var4.methods)
		{
			if (var3[0].equals(var8.name) && "(Lnet/minecraft/item/ItemStack;IIZ)Z".equals(var8.desc))
			{
				var6 = var8;
				break;
			}
		}

		if (var6 != null)
		{
			var6.instructions.clear();
			var6.instructions.add(new VarInsnNode(25, 0));
			var6.instructions.add(new FieldInsnNode(180, var0, var3[1], "Ljava/util/List;"));
			var6.instructions.add(new VarInsnNode(25, 1));
			var6.instructions.add(new VarInsnNode(21, 2));
			var6.instructions.add(new VarInsnNode(21, 3));
			var6.instructions.add(new VarInsnNode(21, 4));
			var6.instructions.add(new InsnNode(3));
			var6.instructions.add(new MethodInsnNode(184, "cofh/lib/util/helpers/InventoryHelper", "mergeItemStack", "(Ljava/util/List;Lnet/minecraft/item/ItemStack;IIZZ)Z", false));
			var6.instructions.add(new InsnNode(172));
			var6.localVariables = null;
			ClassWriter var10 = new ClassWriter(1);
			var4.accept(var10);
			var1 = var10.toByteArray();
		}

		return var1;
	}

	private static byte[] alterEnchantment(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_92089_a", "func_77973_b", "" };
		else
			var3 = new String[] { "canApply", "getItem", "" };

		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var5 = null;

		for (MethodNode var7 : var4.methods)
		{
			if (var3[0].equals(var7.name))
			{
				var5 = var7;
				break;
			}
		}

		if (var5 != null)
		{
			AbstractInsnNode var10 = var5.instructions.getFirst();
			LabelNode var25 = new LabelNode();
			LabelNode var8 = new LabelNode();
			VarInsnNode var11;
			var5.instructions.insertBefore(var10, var11 = new VarInsnNode(25, 1));
			MethodInsnNode var12;
			var5.instructions.insert(var11, var12 = new MethodInsnNode(182, "net/minecraft/item/ItemStack", var3[1], "()Lnet/minecraft/item/Item;", false));
			VarInsnNode var13;
			var5.instructions.insert(var12, var13 = new VarInsnNode(25, 1));
			VarInsnNode var14;
			var5.instructions.insert(var13, var14 = new VarInsnNode(25, 0));
			MethodInsnNode var15;
			var5.instructions.insert(var14, var15 = new MethodInsnNode(182, "net/minecraft/item/Item", "cofh_canEnchantApply", "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/enchantment/Enchantment;)I", false));
			InsnNode var16;
			var5.instructions.insert(var15, var16 = new InsnNode(89));
			JumpInsnNode var17;
			var5.instructions.insert(var16, var17 = new JumpInsnNode(155, var25));
			JumpInsnNode var18;
			var5.instructions.insert(var17, var18 = new JumpInsnNode(153, var8));
			InsnNode var19;
			var5.instructions.insert(var18, var19 = new InsnNode(4));
			InsnNode var20;
			var5.instructions.insert(var19, var20 = new InsnNode(172));
			var5.instructions.insert(var20, var8);
			FrameNode var21;
			var5.instructions.insert(var8, var21 = new FrameNode(3, 0, null, 0, null));
			InsnNode var22;
			var5.instructions.insert(var21, var22 = new InsnNode(3));
			InsnNode var23;
			var5.instructions.insert(var22, var23 = new InsnNode(172));
			var5.instructions.insert(var23, var25);
			FrameNode var24;
			var5.instructions.insert(var25, var24 = new FrameNode(4, 0, null, 0, new Object[] { Opcodes.INTEGER }));
			var5.instructions.insert(var24, new InsnNode(87));
			ClassWriter var9 = new ClassWriter(0);
			var4.accept(var9);
			var1 = var9.toByteArray();
		}

		return var1;
	}

	private static byte[] alterItem(String var0, byte[] var1, ClassReader var2)
	{
		var0 = var0.replace('.', '/');
		ClassWriter var3 = new ClassWriter(0);
		var2.accept(var3, 0);
		String var4 = "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/enchantment/Enchantment;)I";
		var3.newMethod(var0, "cofh_canEnchantApply", var4, true);
		MethodVisitor var5 = var3.visitMethod(4097, "cofh_canEnchantApply", var4, null, null);
		var5.visitCode();
		var5.visitInsn(2);
		var5.visitInsn(172);
		var5.visitMaxs(1, 2);
		var5.visitEnd();
		var3.visitEnd();
		var1 = var3.toByteArray();
		return var1;
	}

	private static byte[] alterBlock(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_149671_p", "", "" };
		else
			var3 = new String[] { "registerBlocks", "t", "" };

		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var5 = null;

		for (MethodNode var7 : var4.methods)
		{
			if (var3[0].equals(var7.name))
			{
				var5 = var7;
				break;
			}
		}

		if (var5 != null)
		{
			for (AbstractInsnNode var9 = var5.instructions.getFirst(); var9 != null; var9 = var9.getNext())
			{
				if (var9.getOpcode() == 187)
				{
					AbstractInsnNode var11 = var9.getPrevious().getPrevious();
					if (var11.getOpcode() == 16)
					{
						TypeInsnNode var8 = (TypeInsnNode) var9;
						switch (((IntInsnNode) var11).operand)
						{
							case 8:
								var8.desc = "cofh/asmhooks/block/BlockTickingWater";
								break;
							case 9:
								var8.desc = "cofh/asmhooks/block/BlockWater";
								break;
							default:
								var8 = null;
						}

						if (var8 != null)
							((MethodInsnNode) var9.getNext().getNext().getNext()).owner = var8.desc;
					}
				}
			}

			ClassWriter var10 = new ClassWriter(0);
			var4.accept(var10);
			var1 = var10.toByteArray();
		}

		return var1;
	}

	private static byte[] alterEntityItem(String var0, byte[] var1, ClassReader var2)
	{
		/* TODO gamerforEA code clear:
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_85054_d", "", "" };
		else
			var3 = new String[] { "searchForOtherItemsNearby", "", "" };
		
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var5 = null;
		
		for (MethodNode var7 : var4.methods)
			if (var3[0].equals(var7.name))
			{
				var5 = var7;
				break;
			}
		
		if (var5 != null)
		{
			var5.localVariables = null;
			var5.instructions.clear();
			var5.instructions.add(new VarInsnNode(25, 0));
			var5.instructions.add(new MethodInsnNode(184, "cofh/asmhooks/HooksCore", "stackItems", "(Lnet/minecraft/entity/item/EntityItem;)V", false));
			var5.instructions.add(new InsnNode(177));
			ClassWriter var8 = new ClassWriter(1);
			var4.accept(var8);
			var1 = var8.toByteArray();
		} */

		return var1;
	}

	private static byte[] alterEntity(String className, byte[] bytes, ClassReader classReader)
	{
		String[] methodNames;
		if (LoadingPlugin.runtimeDeobfEnabled)
			methodNames = new String[] { "func_70091_d", "func_72945_a", "func_70104_M" };
		else
			methodNames = new String[] { "moveEntity", "getCollidingBoundingBoxes", "canBePushed" };

		className = className.replace('.', '/');
		ClassNode classNode = new ClassNode(327680);
		classReader.accept(classNode, 8);
		String classNameWorld = "net/minecraft/world/World";
		MethodNode targetMethodNode = null;

		for (MethodNode methodNode : classNode.methods)
		{
			if (methodNames[0].equals(methodNode.name))
			{
				targetMethodNode = methodNode;
				break;
			}
		}

		if (targetMethodNode != null)
		{
			for (int i = 0, size = targetMethodNode.instructions.size(); i < size; ++i)
			{
				AbstractInsnNode insnNode = targetMethodNode.instructions.get(i);
				if (insnNode.getOpcode() == Opcodes.INVOKEVIRTUAL)
				{
					MethodInsnNode methodInsnNode = (MethodInsnNode) insnNode;
					if (classNameWorld.equals(methodInsnNode.owner) && methodNames[1].equals(methodInsnNode.name))
					{
						methodInsnNode.setOpcode(Opcodes.INVOKESTATIC);
						methodInsnNode.owner = "cofh/asmhooks/HooksCore";
						methodInsnNode.desc = "(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;Lnet/minecraft/util/AxisAlignedBB;)Ljava/util/List;";
						methodInsnNode.name = "getEntityCollisionBoxes";
					}
				}
			}

			targetMethodNode = new MethodNode(Opcodes.ACC_PUBLIC, "cofh_collideCheck", "()Z", null, null);
			classNode.methods.add(targetMethodNode);
			targetMethodNode.instructions.insert(new InsnNode(Opcodes.IRETURN));
			targetMethodNode.instructions.insert(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, className, methodNames[2], "()Z", false));
			targetMethodNode.instructions.insert(new VarInsnNode(Opcodes.ALOAD, 0));
			ClassWriter classWriter = new ClassWriter(1);
			classNode.accept(classWriter);
			bytes = classWriter.toByteArray();
		}

		return bytes;
	}

	private static byte[] alterHooksCore(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_70104_M" };
		else
			var3 = new String[] { "canBePushed" };

		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var5 = null;

		for (MethodNode var7 : var4.methods)
		{
			if ("getEntityCollisionBoxes".equals(var7.name))
			{
				var5 = var7;
				break;
			}
		}

		int var11 = 0;

		for (int var13 = var5.instructions.size(); var11 < var13; ++var11)
		{
			AbstractInsnNode var8 = var5.instructions.get(var11);
			if (var8.getOpcode() == 182)
			{
				MethodInsnNode var9 = (MethodInsnNode) var8;
				if (var3[0].equals(var9.name))
					var9.name = "cofh_collideCheck";
			}
		}

		ClassWriter var12 = new ClassWriter(1);
		var4.accept(var12);
		var1 = var12.toByteArray();
		return var1;
	}

	private static byte[] alterKeyEntry(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_148279_a", "func_151463_i" };
		else
			var3 = new String[] { "drawEntry", "getKeyCode" };

		var0 = var0.replace('.', '/');
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var5 = null;

		for (MethodNode var7 : var4.methods)
		{
			if (var3[0].equals(var7.name))
			{
				var5 = var7;
				break;
			}
		}

		if (var5 != null)
		{
			int var11 = 0;

			for (int var13 = var5.instructions.size(); var11 < var13; ++var11)
			{
				AbstractInsnNode var8 = var5.instructions.get(var11);
				if (var8.getOpcode() == 182 && var8.getNext().getOpcode() == 153)
				{
					MethodInsnNode var9 = (MethodInsnNode) var8;
					if (var3[1].equals(var9.name))
						var9.name = "cofh_conflictCode";
				}
			}

			ClassWriter var12 = new ClassWriter(1);
			var4.accept(var12);
			var1 = var12.toByteArray();
		}

		return var1;
	}

	private static byte[] alterKeyBinding(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_148279_a", "func_151463_i" };
		else
			var3 = new String[] { "drawEntry", "getKeyCode" };

		var0 = var0.replace('.', '/');
		ClassWriter var4 = new ClassWriter(1);
		var2.accept(var4, 0);
		var4.newMethod(var0, "cofh_conflictCode", "()I", true);
		MethodVisitor var5 = var4.visitMethod(4097, "cofh_conflictCode", "()I", null, null);
		var5.visitCode();
		var5.visitVarInsn(25, 0);
		var5.visitMethodInsn(182, "net/minecraft/client/settings/KeyBinding", var3[1], "()I", false);
		var5.visitInsn(172);
		var5.visitMaxs(2, 1);
		var5.visitEnd();
		var4.visitEnd();
		var1 = var4.toByteArray();
		return var1;
	}

	private static byte[] alterRenderBlocks(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_147733_k", "func_150098_a", "func_147439_a" };
		else
			var3 = new String[] { "renderBlockStainedGlassPane", "canPaneConnectToBlock", "getBlock" };

		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var11 = null;

		for (MethodNode var13 : var4.methods)
		{
			if (var3[0].equals(var13.name) && "(Lnet/minecraft/block/Block;III)Z".equals(var13.desc))
			{
				var11 = var13;
				break;
			}
		}

		if (var11 != null)
		{
			var11.localVariables = null;
			String[] var18 = { "NORTH", "NORTH", "SOUTH", "SOUTH", "WEST", "WEST", "EAST", "EAST" };
			int var19 = 0;
			int var14 = 0;

			for (int var15 = var11.instructions.size(); var14 < var15; ++var14)
			{
				AbstractInsnNode var16 = var11.instructions.get(var14);
				if (var16.getType() == 5)
				{
					MethodInsnNode var17 = (MethodInsnNode) var16;
					if (var16.getOpcode() == 185 && var16.getNext().getOpcode() == 182 && var3[2].equals(var17.name) && "(III)Lnet/minecraft/block/Block;".equals(var17.desc) && "(Lnet/minecraft/block/Block;)Z".equals(((MethodInsnNode) var17.getNext()).desc))
					{
						var11.instructions.insertBefore(var16, new FieldInsnNode(178, "net/minecraftforge/common/util/ForgeDirection", var18[var19++], "Lnet/minecraftforge/common/util/ForgeDirection;"));
						var11.instructions.insertBefore(var16, new MethodInsnNode(182, "net/minecraft/block/BlockPane", "canPaneConnectTo", "(Lnet/minecraft/world/IBlockAccess;IIILnet/minecraftforge/common/util/ForgeDirection;)Z", false));
						var11.instructions.remove(var16.getNext());
						var11.instructions.remove(var16);
					}
				}
			}

			if (var19 != 0)
			{
				ClassWriter var20 = new ClassWriter(1);
				var4.accept(var20);
				var1 = var20.toByteArray();
			}
		}

		return var1;
	}

	private static byte[] alterBlockPane(String var0, byte[] var1, ClassReader var2)
	{
		String var3 = "canPaneConnectTo";
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var6 = null;

		for (MethodNode var8 : var4.methods)
		{
			if (var3.equals(var8.name) && "(Lnet/minecraft/world/IBlockAccess;IIILnet/minecraftforge/common/util/ForgeDirection;)Z".equals(var8.desc))
			{
				var6 = var8;
				break;
			}
		}

		if (var6 != null)
		{
			var6.instructions.clear();
			var6.instructions.add(new VarInsnNode(25, 1));
			var6.instructions.add(new VarInsnNode(21, 2));
			var6.instructions.add(new VarInsnNode(21, 3));
			var6.instructions.add(new VarInsnNode(21, 4));
			var6.instructions.add(new VarInsnNode(25, 5));
			var6.instructions.add(new MethodInsnNode(184, "cofh/asmhooks/HooksCore", "paneConnectsTo", "(Lnet/minecraft/world/IBlockAccess;IIILnet/minecraftforge/common/util/ForgeDirection;)Z", false));
			var6.instructions.add(new InsnNode(172));
			var6.localVariables = null;
			ClassWriter var9 = new ClassWriter(1);
			var4.accept(var9);
			var1 = var9.toByteArray();
		}

		return var1;
	}

	private static byte[] alterMinecraft(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_71407_l", "func_110550_d" };
		else
			var3 = new String[] { "runTick", "tick" };

		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		String var5 = "net/minecraft/client/renderer/texture/TextureManager";
		boolean var6 = false;

		label87:
		for (MethodNode var8 : var4.methods)
		{
			String var9 = var8.name;
			if (var3[0].equals(var9) && "()V".equals(var8.desc))
			{
				var6 = true;
				int var10 = 0;

				for (int var11 = var8.instructions.size(); var10 < var11; ++var10)
				{
					AbstractInsnNode var12 = var8.instructions.get(var10);
					if (var12.getOpcode() == 182)
					{
						MethodInsnNode var13 = (MethodInsnNode) var12;
						if (var5.equals(var13.owner) && var3[1].equals(var13.name) && "()V".equals(var13.desc))
						{
							var8.instructions.set(var13, new MethodInsnNode(184, "cofh/asmhooks/HooksCore", "tickTextures", "(Lnet/minecraft/client/renderer/texture/ITickable;)V", false));
							break label87;
						}
					}
				}
			}
		}

		if (var6)
		{
			ClassWriter var14 = new ClassWriter(1);
			var4.accept(var14);
			var1 = var14.toByteArray();
		}

		return var1;
	}

	private static byte[] alterChunk(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_150803_c", "field_76650_s" };
		else
			var3 = new String[] { "recheckGaps", "isGapLightingUpdated" };

		var0 = var0.replace('.', '/');
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		boolean var5 = false;

		for (MethodNode var7 : var4.methods)
		{
			String var8 = var7.name;
			if (var3[0].equals(var8) && "(Z)V".equals(var7.desc))
			{
				var5 = true;
				int var9 = 0;

				for (int var10 = var7.instructions.size(); var9 < var10; ++var9)
				{
					AbstractInsnNode var11 = var7.instructions.get(var9);
					if (var11.getOpcode() == 177)
					{
						var7.instructions.insertBefore(var11, new VarInsnNode(25, 0));
						var7.instructions.insertBefore(var11, new InsnNode(3));
						var7.instructions.insertBefore(var11, new FieldInsnNode(181, var0, var3[1], "Z"));
						break;
					}
				}
			}
		}

		if (var5)
		{
			ClassWriter var13 = new ClassWriter(1);
			var4.accept(var13);
			var1 = var13.toByteArray();
		}

		return var1;
	}

	private static byte[] alterLongHashMap(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_76155_g", "func_76160_c", "func_76161_b" };
		else
			var3 = new String[] { "getHashedKey", "getEntry", "containsItem" };

		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 0);
		boolean var5 = false;
		MethodNode var6 = null;
		MethodNode var7 = null;

		for (MethodNode var9 : var4.methods)
		{
			String var10 = var9.name;
			if (var3[0].equals(var10) && "(J)I".equals(var9.desc))
			{
				var5 = true;
				int var11 = 0;

				for (int var12 = var9.instructions.size(); var11 < var12; ++var11)
				{
					AbstractInsnNode var13 = var9.instructions.get(var11);
					if (var13.getOpcode() == 131)
					{
						var9.instructions.insertBefore(var13, new LdcInsnNode(13L));
						var9.instructions.insertBefore(var13, new InsnNode(105));
						break;
					}
				}

				if (var7 != null)
					break;
			}
			else if (var3[2].equals(var10) && "(J)Z".equals(var9.desc))
			{
				var7 = var9;
				if (var5)
					break;
			}
		}

		if (var7 != null)
		{
			ClassNode var14 = new ClassNode(327680);
			var2.accept(var14, 8);
			String var16 = "(J)Lnet/minecraft/util/LongHashMap$Entry;";

			for (MethodNode var19 : var14.methods)
			{
				String var21 = var19.name;
				if (var3[1].equals(var21) && var16.equals(var19.desc))
				{
					var6 = var19;
					break;
				}
			}

			if (var6 != null)
			{
				var5 = true;
				var7.instructions.clear();
				var7.instructions.add(var6.instructions);

				for (AbstractInsnNode var18 = var7.instructions.get(0); var18 != null; var18 = var18.getNext())
				{
					if (var18.getOpcode() == 176)
					{
						AbstractInsnNode var20 = var18.getPrevious();
						if (var20.getOpcode() == 1)
							var7.instructions.set(var20, new InsnNode(3));
						else
							var7.instructions.set(var20, new InsnNode(4));

						var7.instructions.set(var18, var18 = new InsnNode(172));
					}
				}
			}
		}

		if (var5)
		{
			ClassWriter var15 = new ClassWriter(1);
			var4.accept(var15);
			var1 = var15.toByteArray();
		}

		return var1;
	}

	private static byte[] alterController(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "func_85182_a", "field_85183_f" };
		else
			var3 = new String[] { "sameToolAndBlock", "currentItemHittingBlock" };

		var0 = var0.replace('.', '/');
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 0);
		MethodNode var7 = null;

		for (MethodNode var9 : var4.methods)
		{
			if (var3[0].equals(var9.name) && "(III)Z".equals(var9.desc))
			{
				var7 = var9;
				break;
			}
		}

		if (var7 != null)
		{
			int var18 = 0;

			for (int var20 = var7.instructions.size(); var18 < var20; ++var18)
			{
				AbstractInsnNode var10 = var7.instructions.get(var18);
				if (var10.getOpcode() == 182)
				{
					MethodInsnNode var11 = (MethodInsnNode) var10;
					if ("net/minecraft/item/ItemStack".equals(var11.owner))
					{
						LabelNode var12 = null;
						LabelNode var13 = null;

						label233:
						for (int var14 = var18; var14 < var20; ++var14)
						{
							var10 = var7.instructions.get(var14);
							if (var10.getOpcode() == 4)
							{
								for (int var15 = var14; var15 > var18; --var15)
								{
									var10 = var7.instructions.get(var15);
									if (var10.getType() == 8)
									{
										var12 = (LabelNode) var10;
										break;
									}
								}

								for (int var24 = var14; var24 < var20; ++var24)
								{
									var10 = var7.instructions.get(var24);
									if (var10.getType() == 8)
									{
										var13 = (LabelNode) var10;
										break label233;
									}
								}
							}
						}

						if (var12 == null || var13 == null)
							return var1;

						var7.instructions.insertBefore(var11, new VarInsnNode(25, 0));
						var7.instructions.insertBefore(var11, new FieldInsnNode(180, var0, var3[1], "Lnet/minecraft/item/ItemStack;"));
						var7.instructions.insertBefore(var11, new MethodInsnNode(184, "cofh/asmhooks/HooksCore", "areItemsEqualHook", "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z", false));
						var7.instructions.insertBefore(var11, new JumpInsnNode(153, var13));
						var7.instructions.insertBefore(var11, new JumpInsnNode(167, var12));
						break;
					}
				}
			}

			ClassWriter var19 = new ClassWriter(2);
			var4.accept(var19);
			var1 = var19.toByteArray();
		}

		return var1;
	}

	private static byte[] alterTileEntity(String var0, byte[] var1, ClassReader var2)
	{
		var0 = var0.replace('.', '/');
		ClassWriter var3 = new ClassWriter(1);
		var2.accept(var3, 0);
		var3.newMethod(var0, "cofh_validate", "()V", true);
		MethodVisitor var4 = var3.visitMethod(4097, "cofh_validate", "()V", null, null);
		var4.visitCode();
		var4.visitInsn(177);
		var4.visitMaxs(0, 1);
		var4.visitEnd();
		var3.visitEnd();
		var3.newMethod(var0, "cofh_invalidate", "()V", true);
		var4 = var3.visitMethod(4097, "cofh_invalidate", "()V", null, null);
		var4.visitCode();
		var4.visitInsn(177);
		var4.visitMaxs(0, 1);
		var4.visitEnd();
		var3.visitEnd();
		return var3.toByteArray();
	}

	private static byte[] writeWorld(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "field_73019_z", "field_72986_A", "field_73011_w", "field_72984_F", "func_147448_a", "func_147455_a", "func_72939_s", "func_145830_o", "field_147481_N", "func_147457_a" };
		else
			var3 = new String[] { "saveHandler", "worldInfo", "provider", "theProfiler", "func_147448_a", "setTileEntity", "updateEntities", "hasWorldObj", "field_147481_N", "func_147457_a" };

		var0 = var0.replace('.', '/');
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		MethodNode var6 = null;
		MethodNode var7 = null;
		MethodNode var8 = null;
		MethodNode var9 = null;
		MethodNode var10 = null;
		boolean var11 = false;

		for (MethodNode var13 : var4.methods)
		{
			if ("<init>".equals(var13.name))
			{
				if ("(Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;)V".equals(var13.desc))
					var11 = true;

				LabelNode var14 = new LabelNode(new Label());

				AbstractInsnNode var15;
				for (var15 = var13.instructions.getFirst(); var15.getOpcode() != 183 || !((MethodInsnNode) var15).name.equals("<init>"); var15 = var15.getNext())
				{
				}

				var13.instructions.insert(var15, var14);
				LineNumberNode var70;
				var13.instructions.insert(var14, var70 = new LineNumberNode(-15000, var14));
				VarInsnNode var71;
				var13.instructions.insert(var70, var71 = new VarInsnNode(25, 0));
				TypeInsnNode var72;
				var13.instructions.insert(var71, var72 = new TypeInsnNode(187, "cofh/lib/util/IdentityLinkedHashList"));
				InsnNode var73;
				var13.instructions.insert(var72, var73 = new InsnNode(89));
				MethodInsnNode var74;
				var13.instructions.insert(var73, var74 = new MethodInsnNode(183, "cofh/lib/util/IdentityLinkedHashList", "<init>", "()V", false));
				var13.instructions.insert(var74, new FieldInsnNode(181, "net/minecraft/world/World", "cofh_recentTiles", "Lcofh/lib/util/LinkedHashList;"));
			}
			else if ("addTileEntity".equals(var13.name) && "(Lnet/minecraft/tileentity/TileEntity;)V".equals(var13.desc))
				var6 = var13;
			else if (var3[4].equals(var13.name) && "(Ljava/util/Collection;)V".equals(var13.desc))
				var7 = var13;
			else if (var3[5].equals(var13.name) && "(IIILnet/minecraft/tileentity/TileEntity;)V".equals(var13.desc))
				var8 = var13;
			else if (var3[6].equals(var13.name) && "()V".equals(var13.desc))
				var9 = var13;
			else if (var3[9].equals(var13.name) && "(Lnet/minecraft/tileentity/TileEntity;)V".equals(var13.desc))
				var10 = var13;
		}

		var4.fields.add(new FieldNode(4098, "cofh_recentTiles", "Lcofh/lib/util/LinkedHashList;", null, null));
		if (var10 != null)
		{
			LabelNode var19 = new LabelNode(new Label());
			var10.instructions.insert(var19);
			LineNumberNode var46;
			var10.instructions.insert(var19, var46 = new LineNumberNode(-15005, var19));
			VarInsnNode var47;
			var10.instructions.insert(var46, var47 = new VarInsnNode(25, 1));
			var10.instructions.insert(var47, new MethodInsnNode(182, "net/minecraft/tileentity/TileEntity", "cofh_invalidate", "()V", false));
		}

		if (var6 != null)
		{
			LabelNode var20 = new LabelNode(new Label());
			var6.instructions.insert(var20);
			LineNumberNode var48;
			var6.instructions.insert(var20, var48 = new LineNumberNode(-15001, var20));
			VarInsnNode var49;
			var6.instructions.insert(var48, var49 = new VarInsnNode(25, 0));
			FieldInsnNode var50;
			var6.instructions.insert(var49, var50 = new FieldInsnNode(180, "net/minecraft/world/World", "cofh_recentTiles", "Lcofh/lib/util/LinkedHashList;"));
			VarInsnNode var51;
			var6.instructions.insert(var50, var51 = new VarInsnNode(25, 1));
			MethodInsnNode var52;
			var6.instructions.insert(var51, var52 = new MethodInsnNode(182, "cofh/lib/util/LinkedHashList", "push", "(Ljava/lang/Object;)Z", false));
			var6.instructions.insert(var52, new InsnNode(87));
		}

		if (var8 != null)
		{
			LabelNode var21 = new LabelNode(new Label());

			AbstractInsnNode var53;
			for (var53 = var8.instructions.getLast(); var53.getOpcode() != 177; var53 = var53.getPrevious())
			{
			}

			var53 = var53.getPrevious();
			var8.instructions.insert(var21);
			LineNumberNode var55;
			var8.instructions.insert(var21, var55 = new LineNumberNode(-15002, var21));
			VarInsnNode var56;
			var8.instructions.insert(var55, var56 = new VarInsnNode(25, 0));
			FieldInsnNode var57;
			var8.instructions.insert(var56, var57 = new FieldInsnNode(180, "net/minecraft/world/World", "cofh_recentTiles", "Lcofh/lib/util/LinkedHashList;"));
			VarInsnNode var58;
			var8.instructions.insert(var57, var58 = new VarInsnNode(25, 4));
			MethodInsnNode var59;
			var8.instructions.insert(var58, var59 = new MethodInsnNode(182, "cofh/lib/util/LinkedHashList", "push", "(Ljava/lang/Object;)Z", false));
			var8.instructions.insert(var59, new InsnNode(87));
		}

		if (var7 != null)
		{
			LabelNode var22 = new LabelNode(new Label());
			AbstractInsnNode var60 = var7.instructions.getFirst();

			label1287:
			while (true)
			{
				while (var60.getOpcode() == 192)
				{
					if (((TypeInsnNode) var60).desc.equals("net/minecraft/tileentity/TileEntity"))
					{
						var7.instructions.insert(var60, var22);
						LineNumberNode var61;
						var7.instructions.insert(var22, var61 = new LineNumberNode(-15003, var22));
						InsnNode var62;
						var7.instructions.insert(var61, var62 = new InsnNode(89));
						VarInsnNode var63;
						var7.instructions.insert(var62, var63 = new VarInsnNode(25, 0));
						FieldInsnNode var64;
						var7.instructions.insert(var63, var64 = new FieldInsnNode(180, "net/minecraft/world/World", "cofh_recentTiles", "Lcofh/lib/util/LinkedHashList;"));
						InsnNode var65;
						var7.instructions.insert(var64, var65 = new InsnNode(95));
						MethodInsnNode var66;
						var7.instructions.insert(var65, var66 = new MethodInsnNode(182, "cofh/lib/util/LinkedHashList", "push", "(Ljava/lang/Object;)Z", false));
						var7.instructions.insert(var66, new InsnNode(87));
						break label1287;
					}
				}

				var60 = var60.getNext();
			}
		}

		if (var9 != null)
		{
			AbstractInsnNode var23;
			for (var23 = var9.instructions.getFirst(); var23.getOpcode() != 182 || !"onChunkUnload".equals(((MethodInsnNode) var23).name) || !"()V".equals(((MethodInsnNode) var23).desc); var23 = var23.getNext())
			{
			}

			while (var23.getOpcode() != 181 || !var3[8].equals(((FieldInsnNode) var23).name))
			{
				var23 = var23.getPrevious();
			}

			var23 = var23.getNext();
			LabelNode var67 = new LabelNode(new Label());
			LabelNode var69 = new LabelNode(new Label());
			LabelNode var75 = new LabelNode(new Label());
			LabelNode var16 = new LabelNode(new Label());
			var9.instructions.insertBefore(var23, var16);
			LineNumberNode var25;
			var9.instructions.insert(var16, var25 = new LineNumberNode(-15004, var16));
			JumpInsnNode var26;
			var9.instructions.insert(var25, var26 = new JumpInsnNode(167, var69));
			var9.instructions.insert(var26, var67);
			FrameNode var27;
			var9.instructions.insert(var67, var27 = new FrameNode(3, 0, null, 0, null));
			VarInsnNode var28;
			var9.instructions.insert(var27, var28 = new VarInsnNode(25, 0));
			FieldInsnNode var29;
			var9.instructions.insert(var28, var29 = new FieldInsnNode(180, "net/minecraft/world/World", "cofh_recentTiles", "Lcofh/lib/util/LinkedHashList;"));
			MethodInsnNode var30;
			var9.instructions.insert(var29, var30 = new MethodInsnNode(182, "cofh/lib/util/LinkedHashList", "shift", "()Ljava/lang/Object;", false));
			TypeInsnNode var31;
			var9.instructions.insert(var30, var31 = new TypeInsnNode(192, "net/minecraft/tileentity/TileEntity"));
			InsnNode var32;
			var9.instructions.insert(var31, var32 = new InsnNode(89));
			JumpInsnNode var33;
			var9.instructions.insert(var32, var33 = new JumpInsnNode(198, var75));
			InsnNode var34;
			var9.instructions.insert(var33, var34 = new InsnNode(89));
			MethodInsnNode var35;
			var9.instructions.insert(var34, var35 = new MethodInsnNode(182, "net/minecraft/tileentity/TileEntity", var3[7], "()Z", false));
			JumpInsnNode var36;
			var9.instructions.insert(var35, var36 = new JumpInsnNode(153, var75));
			var9.instructions.insert(var36, var35 = new MethodInsnNode(182, "net/minecraft/tileentity/TileEntity", "cofh_validate", "()V", false));
			InsnNode var38;
			var9.instructions.insert(var35, var38 = new InsnNode(1));
			var9.instructions.insert(var38, var75);
			FrameNode var39;
			var9.instructions.insert(var75, var39 = new FrameNode(4, 0, null, 0, new Object[] { "Lnet/minecraft/tileentity/TileEntity;" }));
			InsnNode var40;
			var9.instructions.insert(var39, var40 = new InsnNode(87));
			var9.instructions.insert(var40, var69);
			var9.instructions.insert(var69, var39 = new FrameNode(3, 0, null, 0, null));
			VarInsnNode var42;
			var9.instructions.insert(var39, var42 = new VarInsnNode(25, 0));
			FieldInsnNode var43;
			var9.instructions.insert(var42, var43 = new FieldInsnNode(180, "net/minecraft/world/World", "cofh_recentTiles", "Lcofh/lib/util/LinkedHashList;"));
			MethodInsnNode var44;
			var9.instructions.insert(var43, var44 = new MethodInsnNode(182, "cofh/lib/util/LinkedHashList", "size", "()I", false));
			var9.instructions.insert(var44, new JumpInsnNode(154, var67));
		}

		ClassWriter var45 = new ClassWriter(2);
		var4.accept(var45);
		if (!var11)
		{
			var45.newMethod(var0, "<init>", "(Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;)V", true);
			MethodVisitor var68 = var45.visitMethod(1, "<init>", "(Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;)V", null, null);
			var68.visitCode();
			var68.visitVarInsn(25, 0);
			var68.visitInsn(89);
			var68.visitInsn(89);
			var68.visitInsn(89);
			var68.visitInsn(89);
			var68.visitInsn(89);
			var68.visitMethodInsn(183, "java/lang/Object", "<init>", "()V", false);
			var68.visitVarInsn(25, 1);
			var68.visitFieldInsn(181, var0, var3[0], "Lnet/minecraft/world/storage/ISaveHandler;");
			var68.visitTypeInsn(187, "net/minecraft/world/storage/WorldInfo");
			var68.visitInsn(89);
			var68.visitVarInsn(25, 4);
			var68.visitVarInsn(25, 2);
			var68.visitMethodInsn(183, "net/minecraft/world/storage/WorldInfo", "<init>", "(Lnet/minecraft/world/WorldSettings;Ljava/lang/String;)V", false);
			var68.visitFieldInsn(181, var0, var3[1], "Lnet/minecraft/world/storage/WorldInfo;");
			var68.visitVarInsn(25, 3);
			var68.visitFieldInsn(181, var0, var3[2], "Lnet/minecraft/world/WorldProvider;");
			var68.visitVarInsn(25, 5);
			var68.visitFieldInsn(181, var0, var3[3], "Lnet/minecraft/profiler/Profiler;");
			var68.visitInsn(177);
			var68.visitMaxs(11, 10);
			var68.visitEnd();
			var45.visitEnd();
		}

		var1 = var45.toByteArray();
		return var1;
	}

	private static byte[] writeWorldServer(String var0, byte[] var1, ClassReader var2)
	{
		String[] var3;
		if (LoadingPlugin.runtimeDeobfEnabled)
			var3 = new String[] { "field_73061_a", "field_73062_L", "field_73063_M", "field_85177_Q" };
		else
			var3 = new String[] { "mcServer", "theEntityTracker", "thePlayerManager", "worldTeleporter" };

		var0 = var0.replace('.', '/');
		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 8);
		Iterator var6 = var4.methods.iterator();

		while (true)
		{
			if (!var6.hasNext())
			{
				ClassWriter var9 = new ClassWriter(2);
				var4.accept(var9);
				var9.newMethod(var0, "<init>", "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;)V", true);
				MethodVisitor var10 = var9.visitMethod(1, "<init>", "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;)V", null, null);
				var10.visitCode();
				var10.visitVarInsn(25, 0);
				var10.visitInsn(89);
				var10.visitInsn(89);
				var10.visitInsn(89);
				var10.visitInsn(89);
				var10.visitVarInsn(25, 2);
				var10.visitVarInsn(25, 3);
				var10.visitVarInsn(25, 4);
				var10.visitVarInsn(25, 5);
				var10.visitVarInsn(25, 6);
				var10.visitMethodInsn(183, "net/minecraft/world/World", "<init>", "(Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;)V", false);
				var10.visitVarInsn(25, 1);
				var10.visitFieldInsn(181, var0, var3[0], "Lnet/minecraft/server/MinecraftServer;");
				var10.visitInsn(1);
				var10.visitFieldInsn(181, var0, var3[1], "Lnet/minecraft/entity/EntityTracker;");
				var10.visitInsn(1);
				var10.visitFieldInsn(181, var0, var3[2], "Lnet/minecraft/server/management/PlayerManager;");
				var10.visitInsn(1);
				var10.visitFieldInsn(181, var0, var3[3], "Lnet/minecraft/world/Teleporter;");
				var10.visitInsn(177);
				var10.visitMaxs(11, 10);
				var10.visitEnd();
				var9.visitEnd();
				var1 = var9.toByteArray();
				break;
			}

			MethodNode var7 = (MethodNode) var6.next();
			if ("<init>".equals(var7.name) && "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/world/storage/ISaveHandler;Ljava/lang/String;Lnet/minecraft/world/WorldProvider;Lnet/minecraft/world/WorldSettings;Lnet/minecraft/profiler/Profiler;)V".equals(var7.desc))
				break;
		}

		return var1;
	}

	private static byte[] writeWorldProxy(String var0, byte[] var1, ClassReader var2)
	{
		Method[] var3 = null;

		try
		{
			var3 = World.class.getDeclaredMethods();
		}
		catch (Throwable var15)
		{
			Throwables.propagate(var15);
		}

		ClassNode var4 = new ClassNode(327680);
		var2.accept(var4, 4);

		for (Method var8 : var3)
		{
			if (!Modifier.isStatic(var8.getModifiers()))
			{
				String var9 = Type.getMethodDescriptor(var8);
				Iterator var10 = var4.methods.iterator();

				while (var10.hasNext())
				{
					MethodNode var11 = (MethodNode) var10.next();
					if (var11.name.equals(var8.getName()) && var11.desc.equals(var9))
						var10.remove();
				}

				MethodVisitor var17 = var4.visitMethod(getAccess(var8), var8.getName(), var9, null, getExceptions(var8));
				var17.visitCode();
				var17.visitVarInsn(25, 0);
				var17.visitFieldInsn(180, "skyboy/core/world/WorldProxy", "proxiedWorld", "Lnet/minecraft/world/World;");
				Type[] var18 = Type.getArgumentTypes(var8);
				int var12 = 0;
				int var13 = 1;

				for (int var14 = var18.length; var12 < var14; ++var12)
				{
					var17.visitVarInsn(var18[var12].getOpcode(21), var13);
					var13 += var18[var12].getSize();
				}

				var17.visitMethodInsn(182, "net/minecraft/world/World", var8.getName(), var9, false);
				var17.visitInsn(Type.getReturnType(var8).getOpcode(172));
				var17.visitMaxs(1, 1);
				var17.visitEnd();
			}
		}

		ClassWriter var16 = new ClassWriter(2);
		var4.accept(var16);
		return var16.toByteArray();
	}

	private static byte[] writeWorldServerProxy(String var0, byte[] var1, ClassReader var2)
	{
		Method[] var3 = null;

		try
		{
			var3 = WorldServer.class.getDeclaredMethods();
		}
		catch (Throwable var17)
		{
			Throwables.propagate(var17);
		}

		Method[] var4 = null;

		try
		{
			var4 = World.class.getDeclaredMethods();
		}
		catch (Throwable var16)
		{
			Throwables.propagate(var16);
		}

		ClassNode var5 = new ClassNode(327680);
		var2.accept(var5, 4);
		var5.superName = "net/minecraft/world/WorldServer";

		for (MethodNode var7 : var5.methods)
		{
			if ("<init>".equals(var7.name))
			{
				InsnList var8 = var7.instructions;
				int var9 = 0;

				for (int var10 = var8.size(); var9 < var10; ++var9)
				{
					AbstractInsnNode var11 = var8.get(var9);
					if (var11 instanceof MethodInsnNode)
					{
						MethodInsnNode var12 = (MethodInsnNode) var11;
						if (var12.getOpcode() == 183)
						{
							var12.owner = var5.superName;
							break;
						}
					}
				}
			}
		}

		for (Method var26 : var4)
		{
			if (!Modifier.isStatic(var26.getModifiers()))
			{
				String var28 = Type.getMethodDescriptor(var26);
				Iterator var30 = var5.methods.iterator();

				while (var30.hasNext())
				{
					MethodNode var34 = (MethodNode) var30.next();
					if (var34.name.equals(var26.getName()) && var34.desc.equals(var28))
						var30.remove();
				}

				MethodVisitor var31 = var5.visitMethod(getAccess(var26), var26.getName(), var28, null, getExceptions(var26));
				var31.visitCode();
				var31.visitVarInsn(25, 0);
				var31.visitFieldInsn(180, "skyboy/core/world/WorldServerProxy", "proxiedWorld", "Lnet/minecraft/world/WorldServer;");
				Type[] var35 = Type.getArgumentTypes(var26);
				int var13 = 0;
				int var14 = 1;

				for (int var15 = var35.length; var13 < var15; ++var13)
				{
					var31.visitVarInsn(var35[var13].getOpcode(21), var14);
					var14 += var35[var13].getSize();
				}

				var31.visitMethodInsn(182, "net/minecraft/world/World", var26.getName(), var28, false);
				var31.visitInsn(Type.getReturnType(var26).getOpcode(172));
				var31.visitMaxs(1, 1);
				var31.visitEnd();
			}
		}

		for (Method var27 : var3)
		{
			if (!Modifier.isStatic(var27.getModifiers()))
			{
				String var29 = Type.getMethodDescriptor(var27);
				Iterator var32 = var5.methods.iterator();

				while (var32.hasNext())
				{
					MethodNode var36 = (MethodNode) var32.next();
					if (var36.name.equals(var27.getName()) && var36.desc.equals(var29))
						var32.remove();
				}

				MethodVisitor var33 = var5.visitMethod(getAccess(var27), var27.getName(), var29, null, getExceptions(var27));
				var33.visitCode();
				var33.visitVarInsn(25, 0);
				var33.visitFieldInsn(180, "skyboy/core/world/WorldServerProxy", "proxiedWorld", "Lnet/minecraft/world/WorldServer;");
				Type[] var37 = Type.getArgumentTypes(var27);
				int var38 = 0;
				int var39 = 1;

				for (int var40 = var37.length; var38 < var40; ++var38)
				{
					var33.visitVarInsn(var37[var38].getOpcode(21), var39);
					var39 += var37[var38].getSize();
				}

				var33.visitMethodInsn(182, "net/minecraft/world/WorldServer", var27.getName(), var29, false);
				var33.visitInsn(Type.getReturnType(var27).getOpcode(172));
				var33.visitMaxs(1, 1);
				var33.visitEnd();
			}
		}

		ClassWriter var21 = new ClassWriter(2);
		var5.accept(var21);
		var1 = var21.toByteArray();
		return var1;
	}

	private static int getAccess(Method var0)
	{
		int var1 = var0.getModifiers();
		var1 = var1 & -1112;
		var1 = var1 | 4097;
		return var1;
	}

	private static String[] getExceptions(Method var0)
	{
		Class[] var1 = var0.getExceptionTypes();
		if (var1 == null)
			return null;
		else
		{
			String[] var2 = new String[var1.length];

			for (int var3 = 0; var3 < var1.length; ++var3)
			{
				var2[var3] = Type.getInternalName(var1[var3]);
			}

			return var2;
		}
	}

	static boolean implement(ClassNode var0)
	{
		if (var0.visibleAnnotations == null)
			return false;
		else
		{
			boolean var1 = false;

			for (AnnotationNode var3 : var0.visibleAnnotations)
			{
				ASMCore.AnnotationInfo var4 = parseAnnotation(var3, implementableDesc);
				if (var4 != null && (var4.side == "NONE" || side == var4.side))
				{
					String[] var5 = var4.values;
					int var6 = 0;

					for (int var7 = var5.length; var6 < var7; ++var6)
					{
						String var8 = var5[var6].trim();
						String var9 = var8.replace('.', '/');
						if (!var0.interfaces.contains(var9))
							try
							{
								if (!workingPath.contains(var8))
									Class.forName(var8, false, ASMCore.class.getClassLoader());

								var0.interfaces.add(var9);
								var1 = true;
							}
							catch (Throwable ignored)
							{
							}
					}
				}
			}

			return var1;
		}
	}

	static boolean substitute(ClassNode var0)
	{
		boolean var1 = false;
		if (var0.methods != null)
			for (MethodNode var3 : var0.methods)
			{
				if (var3.visibleAnnotations != null)
					label66:for (AnnotationNode var5 : var3.visibleAnnotations)
					{
						ASMCore.AnnotationInfo var6 = parseAnnotation(var5, substitutableDesc);
						if (checkSub(var6, var3))
						{
							var1 = true;
							var3.instructions.clear();
							var3.localVariables = null;

							for (MethodNode var8 : var0.methods)
							{
								if (var6.method.equals(var8.name) && var3.desc.equals(var8.desc))
								{
									var3.instructions.add(var8.instructions);
									continue label66;
								}
							}

							Type var9;
							var9 = Type.getReturnType(var3.desc);
							label0:
							switch (var9.getSort())
							{
								case 0:
									break;
								case 1:
								case 2:
								case 3:
								case 4:
								case 5:
								default:
									var3.instructions.add(new InsnNode(3));
									switch (var9.getSort())
									{
										case 2:
											var3.instructions.add(new InsnNode(146));
											break label0;
										case 3:
											var3.instructions.add(new InsnNode(145));
											break label0;
										case 4:
											var3.instructions.add(new InsnNode(147));
										default:
											break label0;
									}
								case 6:
									var3.instructions.add(new InsnNode(11));
									break;
								case 7:
									var3.instructions.add(new InsnNode(9));
									break;
								case 8:
									var3.instructions.add(new InsnNode(14));
									break;
								case 9:
								case 10:
								case 11:
									var3.instructions.add(new InsnNode(1));
							}

							var3.instructions.add(new InsnNode(var9.getOpcode(172)));
						}
					}
			}

		return var1;
	}

	static boolean checkSub(ASMCore.AnnotationInfo var0, MethodNode var1)
	{
		if (var0 != null)
		{
			boolean var2 = var0.side == side;
			if (!var2)
			{
				String[] var3 = var0.values;
				int var4 = 0;

				for (int var5 = var3.length; var4 < var5; ++var4)
				{
					var2 = parseValue(var3[var4]);
					if (var2)
						break;
				}
			}

			if (var2)
			{
				return !var0.method.equals(var1.name);
			}
		}

		return false;
	}

	static boolean strip(ClassNode var0)
	{
		boolean var1 = false;
		if (var0.visibleAnnotations != null)
			for (AnnotationNode var3 : var0.visibleAnnotations)
			{
				ASMCore.AnnotationInfo var4 = parseAnnotation(var3, strippableDesc);
				if (var4 != null)
				{
					String[] var5 = var4.values;
					boolean var6 = side == var4.side;
					int var7 = 0;

					for (int var8 = var5.length; var7 < var8; ++var7)
					{
						String var9 = var5[var7];
						String var10 = var9.replace('.', '/');
						if (var0.interfaces.contains(var10))
						{
							boolean var11 = true;

							try
							{
								if (!var6 && !workingPath.contains(var9))
								{
									Class.forName(var9, false, ASMCore.class.getClassLoader());
									var11 = false;
								}
							}
							catch (Throwable ignored)
							{
							}

							if (var11)
							{
								var0.interfaces.remove(var10);
								var1 = true;
							}
						}
					}
				}
			}

		if (var0.methods != null)
		{
			Iterator var14 = var0.methods.iterator();

			label218:
			while (var14.hasNext())
			{
				MethodNode var16 = (MethodNode) var14.next();
				if (var16.visibleAnnotations != null)
				{
					Iterator var18 = var16.visibleAnnotations.iterator();

					while (true)
					{
						if (!var18.hasNext())
							continue label218;

						AnnotationNode var20 = (AnnotationNode) var18.next();
						if (checkRemove(parseAnnotation(var20, strippableDesc), var14))
							break;
					}

					var1 = true;
				}
			}
		}

		if (var0.fields != null)
		{
			Iterator var15 = var0.fields.iterator();

			label320:
			while (var15.hasNext())
			{
				FieldNode var17 = (FieldNode) var15.next();
				if (var17.visibleAnnotations != null)
				{
					Iterator var19 = var17.visibleAnnotations.iterator();

					while (true)
					{
						if (!var19.hasNext())
							continue label320;

						AnnotationNode var21 = (AnnotationNode) var19.next();
						if (checkRemove(parseAnnotation(var21, strippableDesc), var15))
							break;
					}

					var1 = true;
				}
			}
		}

		return var1;
	}

	static boolean checkRemove(ASMCore.AnnotationInfo var0, Iterator<? extends Object> var1)
	{
		if (var0 != null)
		{
			boolean var2 = var0.side == side;
			if (!var2)
			{
				String[] var3 = var0.values;
				int var4 = 0;

				for (int var5 = var3.length; var4 < var5; ++var4)
				{
					var2 = parseValue(var3[var4]);
					if (var2)
						break;
				}
			}

			if (var2)
			{
				var1.remove();
				return true;
			}
		}

		return false;
	}

	static boolean parseValue(String var0)
	{
		boolean var1 = false;
		String var2 = var0.length() > 4 ? var0.substring(4) : var0;
		if (var0.startsWith("mod:"))
		{
			int var3 = var2.indexOf(64);
			if (var3 > 0)
			{
				var0 = var2.substring(var3 + 1);
				var2 = var2.substring(0, var3);
			}

			var1 = !Loader.isModLoaded(var2);
			if (!var1 && var3 > 0)
			{
				ModContainer var4 = getLoadedMods().get(var2);

				try
				{
					if (Boolean.parseBoolean(var4.getCustomModProperties().get("cofhversion")))
						var1 = !ModRange.createFromVersionSpec(var2, var0).containsVersion(new ModVersion(var2, var4.getVersion()));
					else
						var1 = !VersionRange.createFromVersionSpec(var0).containsVersion(var4.getProcessedVersion());
				}
				catch (InvalidVersionSpecificationException var8)
				{
					var1 = true;
				}
			}
		}
		else if (var0.startsWith("api:"))
		{
			int var9 = var2.indexOf(64);
			if (var9 > 0)
			{
				var0 = var2.substring(var9 + 1);
				var2 = var2.substring(0, var9);
			}

			var1 = !ModAPIManager.INSTANCE.hasAPI(var2);
			if (!var1 && var9 > 0)
			{
				ModContainer var10 = getLoadedAPIs().get(var2);

				try
				{
					var1 = !VersionRange.createFromVersionSpec(var0).containsVersion(var10.getProcessedVersion());
				}
				catch (InvalidVersionSpecificationException var7)
				{
					var1 = true;
				}
			}
		}
		else
			try
			{
				if (!workingPath.contains(var0))
					Class.forName(var0, false, ASMCore.class.getClassLoader());
			}
			catch (Throwable var6)
			{
				var1 = true;
			}

		return var1;
	}

	static Map<String, ModContainer> getLoadedMods()
	{
		if (mods == null)
		{
			mods = new HashMap();

			for (ModContainer var1 : Loader.instance().getModList())
			{
				mods.put(var1.getModId(), var1);
			}
		}

		return mods;
	}

	static Map<String, ModContainer> getLoadedAPIs()
	{
		if (apis == null)
		{
			apis = new HashMap();

			for (ModContainer var1 : ModAPIManager.INSTANCE.getAPIList())
			{
				apis.put(var1.getModId(), var1);
			}
		}

		return apis;
	}

	static ASMCore.AnnotationInfo parseAnnotation(AnnotationNode var0, String var1)
	{
		ASMCore.AnnotationInfo var2 = null;
		if (var0.desc.equals(var1))
		{
			var2 = new ASMCore.AnnotationInfo();
			if (var0.values != null)
			{
				List var3 = var0.values;
				int var4 = 0;
				int var5 = var3.size();

				while (var4 < var5)
				{
					Object var6 = var3.get(var4++);
					Object var7 = var3.get(var4++);
					if ("value".equals(var6))
					{
						if (var7 instanceof List && ((List) var7).size() > 0 && ((List) var7).get(0) instanceof String)
							var2.values = (String[]) ((List) var7).toArray(emptyList);
					}
					else if ("side".equals(var6) && var7 instanceof String)
						var2.side = ((String) var7).toUpperCase().intern();
					else if ("method".equals(var6) && var7 instanceof String)
						var2.method = (String) var7;
				}
			}
		}

		return var2;
	}

	static void scrapeData(ASMDataTable var0)
	{
		log.debug("Scraping RULES");
		side = FMLCommonHandler.instance().getSide().toString().toUpperCase(Locale.US).intern();

		for (ASMData var2 : var0.getAll(Implementable.class.getName()))
		{
			String var3 = var2.getClassName();
			parsables.add(var3);
			parsables.add(var3 + "$class");
			implementables.add(var3);
			implementables.add(var3 + "$class");
		}

		for (ASMData var6 : var0.getAll(Strippable.class.getName()))
		{
			String var8 = var6.getClassName();
			parsables.add(var8);
			parsables.add(var8 + "$class");
			strippables.add(var8);
			strippables.add(var8 + "$class");
		}

		for (ASMData var7 : var0.getAll(Substitutable.class.getName()))
		{
			String var9 = var7.getClassName();
			parsables.add(var9);
			parsables.add(var9 + "$class");
			substitutables.add(var9);
			substitutables.add(var9 + "$class");
		}

		log.debug("Found " + implementables.size() / 2 + " @Implementable; " + strippables.size() / 2 + " @Strippable; " + substitutables.size() / 2 + " @Substitutable");
	}

	static
	{
		hashes.put("net.minecraft.world.WorldServer", (byte) 1);
		hashes.put("net.minecraft.world.World", (byte) 2);
		hashes.put("skyboy.core.world.WorldProxy", (byte) 3);
		hashes.put("skyboy.core.world.WorldServerProxy", (byte) 4);
		hashes.put("net.minecraft.block.BlockPane", (byte) 5);
		hashes.put("net.minecraft.block.Block", (byte) 6);
		hashes.put("net.minecraft.client.multiplayer.PlayerControllerMP", (byte) 7);
		hashes.put("net.minecraft.util.LongHashMap", (byte) 8);
		if (Boolean.parseBoolean(System.getProperty("cofh.lightedit", "true")))
			hashes.put("net.minecraft.world.chunk.Chunk", (byte) 9);

		hashes.put("net.minecraft.client.Minecraft", (byte) 10);
		hashes.put("net.minecraft.client.renderer.RenderBlocks", (byte) 11);
		hashes.put("net.minecraft.tileentity.TileEntity", (byte) 12);
		hashes.put("net.minecraft.inventory.Container", (byte) 13);
		hashes.put("net.minecraft.entity.Entity", (byte) 14);
		hashes.put("net.minecraft.entity.item.EntityItem", (byte) 15);
		hashes.put("cofh.asmhooks.HooksCore", (byte) 16);
		hashes.put("net.minecraft.enchantment.Enchantment", (byte) 17);
		hashes.put("net.minecraft.item.Item", (byte) 18);
		hashes.put("net.minecraft.client.gui.GuiKeyBindingList$KeyEntry", (byte) 19);
		hashes.put("net.minecraft.client.settings.KeyBinding", (byte) 20);
		hashes.put("cpw.mods.fml.common.registry.GameRegistry", (byte) 21);
		if (Boolean.parseBoolean(System.getProperty("cofh.profiler.debug", "false")))
			hashes.put("net.minecraft.profiler.Profiler", (byte) 22);

		workingPath = new ArrayList();
		emptyList = new String[0];
	}

	static class AnnotationInfo
	{
		public String side = "NONE";
		public String[] values = ASMCore.emptyList;
		public String method = "!unmatchable!";
	}
}
