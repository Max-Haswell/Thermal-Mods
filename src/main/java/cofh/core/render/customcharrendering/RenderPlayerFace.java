package cofh.core.render.customcharrendering;

import cofh.core.ProxyClient;
import cofh.core.render.CoFHFontRenderer;
import cofh.lib.util.helpers.SecurityHelper;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

public class RenderPlayerFace implements ICustomCharRenderer
{
	static GameProfile profile;
	private static final HashMap<GameProfile, GameProfile> textureCache = new HashMap();
	public static final char CHAR_FACE = '\u0378';

	public static char init(CoFHFontRenderer var0)
	{
		RenderPlayerFace var1 = new RenderPlayerFace();
		var0.renderOverrides.put('\u0378', var1);
		return '\u0378';
	}

	public static GameProfile loadTextures(GameProfile var0)
	{
		if (var0 == null)
			return null;
		if (var0.isComplete())
		{
			GameProfile var1 = textureCache.get(var0);
			if (var1 != null)
				return var1;

			/* TODO gamerforEA code clear:
			if (!var0.getProperties().containsKey("textures"))
			{
				Property var2 = (Property) Iterables.getFirst(var0.getProperties().get("textures"), (Object) null);
				if (var2 == null)
				{
					var0 = Minecraft.getMinecraft().func_152347_ac().fillProfileProperties(var0, true);
					textureCache.put(var0, var0);
				}
			} */
		}

		return var0;
	}

	public static CoFHFontRenderer loadProfile(ItemStack var0)
	{
		GameProfile var1 = SecurityHelper.getOwner(var0);
		if (var1 == SecurityHelper.UNKNOWN_GAME_PROFILE)
			var1 = null;

		return setProfile(var1);
	}

	private static CoFHFontRenderer setProfile(GameProfile var0)
	{
		profile = var0 != null ? loadTextures(var0) : null;
		return ProxyClient.fontRenderer;
	}

	@Override
	public float renderChar(char var1, boolean var2, float var3, float var4, CoFHFontRenderer var5)
	{
		ResourceLocation var6 = AbstractClientPlayer.locationStevePng;
		if (profile != null)
		{
			Minecraft var7 = Minecraft.getMinecraft();
			Map var8 = var7.func_152342_ad().func_152788_a(profile);
			if (var8.containsKey(Type.SKIN))
				var6 = var7.func_152342_ad().func_152792_a((MinecraftProfileTexture) var8.get(Type.SKIN), Type.SKIN);
		}

		var5.bindTexture(var6);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		float var11 = var2 ? 1.0F : 0.0F;
		float var12 = 0.0F;
		GL11.glBegin(5);
		GL11.glTexCoord2f(0.125F, 0.25F);
		GL11.glVertex3f(var3 + var12 + var11, var4 + var12, 0.0F);
		GL11.glTexCoord2f(0.125F, 0.5F);
		GL11.glVertex3f(var3 + var12 - var11, var4 + 7.99F - var12, 0.0F);
		GL11.glTexCoord2f(0.25F, 0.25F);
		GL11.glVertex3f(var3 + 7.99F - var12 + var11, var4 + var12, 0.0F);
		GL11.glTexCoord2f(0.25F, 0.5F);
		GL11.glVertex3f(var3 + 7.99F - var12 - var11, var4 + 7.99F - var12, 0.0F);
		GL11.glEnd();
		float var9 = 0.01F;
		float var10 = 0.44444445F;
		GL11.glBegin(5);
		GL11.glTexCoord2f(0.625F, 0.25F);
		GL11.glVertex3f(var3 + var11 - var10, var4 - var10, var9);
		GL11.glTexCoord2f(0.625F, 0.5F);
		GL11.glVertex3f(var3 - var11 - var10, var4 + 7.99F + var10, var9);
		GL11.glTexCoord2f(0.75F, 0.25F);
		GL11.glVertex3f(var3 + 7.99F + var11 + var10, var4 - var10, var9);
		GL11.glTexCoord2f(0.75F, 0.5F);
		GL11.glVertex3f(var3 + 7.99F - var11 + var10, var4 + 7.99F + var10, var9);
		GL11.glEnd();
		var5.resetColor();
		return 8.02F;
	}

	@Override
	public int getCharWidth(char var1, CoFHFontRenderer var2)
	{
		return 8;
	}
}
