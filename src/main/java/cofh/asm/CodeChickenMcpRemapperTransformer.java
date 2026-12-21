package cofh.asm;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.Level;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Gates CodeChickenCore's own (unrelocated) MCP remapper. Its ObfMapping
 * initializer is separate from both CCCDeobfPlugin and CoFHCore's shaded copy.
 */
public final class CodeChickenMcpRemapperTransformer implements IClassTransformer
{
	private static final String TARGET_CLASS = "codechicken.lib.asm.ObfMapping";
	private static final String TARGET_INTERNAL_NAME = "codechicken/lib/asm/ObfMapping";
	private static final String REMAPPER_METHOD = "loadMCPRemapper";

	private boolean handled;

	@Override
	public byte[] transform(String name, String transformedName, byte[] basicClass)
	{
		if (basicClass == null || handled || (!isTarget(name) && !isTarget(transformedName)))
			return basicClass;

		handled = true;
		if (CodeChickenCoreCompatibility.shouldInitializeCoFHMcpMappings())
		{
			CodeChickenCoreCompatibility.restoreCodeChickenLibTransformerExclusion();
			return basicClass;
		}

		try
		{
			ClassNode classNode = new ClassNode();
			new ClassReader(basicClass).accept(classNode, 0);
			if (!TARGET_INTERNAL_NAME.equals(classNode.name))
				return basicClass;

			int patchedCalls = 0;
			for (MethodNode method : classNode.methods)
			{
				if (!"<clinit>".equals(method.name) || !"()V".equals(method.desc))
					continue;

				for (AbstractInsnNode instruction = method.instructions.getFirst(); instruction != null; instruction = instruction.getNext())
				{
					if (instruction instanceof MethodInsnNode)
					{
						MethodInsnNode invocation = (MethodInsnNode) instruction;
						if (invocation.getOpcode() == Opcodes.INVOKESTATIC
								&& TARGET_INTERNAL_NAME.equals(invocation.owner)
								&& REMAPPER_METHOD.equals(invocation.name)
								&& "()V".equals(invocation.desc))
						{
							// Same stack effect and descriptor; this helper returns immediately on
							// dedicated servers, but preserves the upstream call on client/opt-in.
							invocation.owner = "cofh/asm/CodeChickenCoreCompatibility";
							invocation.name = "initializeCodeChickenMcpMappingsIfAllowed";
							patchedCalls++;
						}
					}
				}
			}

			if (patchedCalls == 0)
			{
				FMLLog.log(Level.WARN, "[CoFHCore] CodeChickenCore ObfMapping has no static loadMCPRemapper call to gate; the MCP chooser may still be opened by this CCC version.", new Object[0]);
				return basicClass;
			}

			ClassWriter writer = new ClassWriter(0);
			classNode.accept(writer);
			FMLLog.log(Level.INFO, "[CoFHCore] Gated CodeChickenCore's own ObfMapping MCP remapper on the dedicated server.", new Object[0]);
			return writer.toByteArray();
		}
		catch (Throwable error)
		{
			FMLLog.log(Level.WARN, "[CoFHCore] Could not patch CodeChickenCore's own ObfMapping MCP remapper: " + error, new Object[0]);
			return basicClass;
		}
		finally
		{
			// CCC normally excludes all of codechicken.lib.asm from transformers.
			// The exclusion is suppressed only until this target has passed through
			// the transformer chain; restore it for later CodeChickenCore classes.
			CodeChickenCoreCompatibility.restoreCodeChickenLibTransformerExclusion();
		}
	}

	private static boolean isTarget(String name)
	{
		return TARGET_CLASS.equals(name) || TARGET_INTERNAL_NAME.equals(name);
	}
}
