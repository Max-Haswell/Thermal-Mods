package cofh.core.render;

import cofh.core.ProxyClient;
import cofh.core.render.customcharrendering.ICustomCharRenderer;
import cofh.core.render.customcharrendering.RenderPlayerFace;
import cofh.core.render.customcharrendering.RenderSprite;
import cofh.lib.util.helpers.SecurityHelper;
import com.google.common.base.Preconditions;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gnu.trove.map.hash.TCharObjectHashMap;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

@SideOnly(Side.CLIENT)
public class CoFHFontRenderer extends FontRenderer
{
	private float r;
	private float g;
	private float b;
	private float a;
	public final TCharObjectHashMap<ICustomCharRenderer> renderOverrides = new TCharObjectHashMap<ICustomCharRenderer>();
	private char n = 888;

	// TODO gamerforEA code start
	private static final Field RENDER_ENGINE_FIELD;
	private static final boolean RENDER_ENGINE_FINAL;
	private final TextureManager cachedRenderEngine;

	private TextureManager getRenderEngine()
	{
		return this.cachedRenderEngine == null ? this.getDirectRenderEngine() : this.cachedRenderEngine;
	}

	private TextureManager getDirectRenderEngine()
	{
		try
		{
			return (TextureManager) RENDER_ENGINE_FIELD.get(this);
		}
		catch (IllegalAccessException e)
		{
			e.printStackTrace();
		}

		return null;
	}

	static
	{
		Field renderEngineField;
		boolean renderEngineFinal;

		try
		{
			renderEngineField = ReflectionHelper.findField(FontRenderer.class, "field_78298_i", "renderEngine");
			renderEngineField.setAccessible(true);
			renderEngineFinal = Modifier.isFinal(renderEngineField.getModifiers());
			Preconditions.checkArgument(TextureManager.class.isAssignableFrom(renderEngineField.getType()), "FontRenderer#renderEngine must be assignable from TextureManager");
		}
		catch (Throwable throwable)
		{
			throwable.printStackTrace();
			renderEngineField = null;
			renderEngineFinal = false;
		}

		RENDER_ENGINE_FIELD = renderEngineField;
		RENDER_ENGINE_FINAL = renderEngineFinal;
	}
	// TODO gamerforEA code end

	public CoFHFontRenderer(GameSettings var1, ResourceLocation var2, TextureManager var3, boolean var4)
	{
		super(var1, var2, var3, var4);

		// TODO gamerforEA code start
		this.cachedRenderEngine = RENDER_ENGINE_FINAL ? this.getDirectRenderEngine() : null;
		// TODO gamerforEA code end
	}

	@Override
	public int getStringWidth(String var1)
	{
		if (var1 == null)
			return 0;
		int var2 = 0;
		boolean var3 = false;

		for (int var4 = 0; var4 < var1.length(); ++var4)
		{
			char var5 = var1.charAt(var4);
			int var6 = this.getCharWidth(var5);
			if (var6 < 0 && var4 < var1.length() - 1)
			{
				++var4;
				var5 = var1.charAt(var4);
				if (var5 != 108 && var5 != 76)
				{
					if (var5 == 114 || var5 == 82)
						var3 = false;
				}
				else
					var3 = true;

				var6 = 0;
			}

			var2 += var6;
			if (var3)
				++var2;
		}

		return var2;
	}

	@Override
	public String trimStringToWidth(String var1, int var2)
	{
		return this.trimStringToWidth(var1, var2, false);
	}

	@Override
	public List<String> listFormattedStringToWidth(String var1, int var2)
	{
		return Arrays.asList(this.wrapFormattedStringToWidth(var1, var2).split("\n"));
	}

	public String wrapFormattedStringToWidth(String var1, int var2)
	{
		int var3 = this.sizeStringToWidth(var1, var2);
		if (var1.length() <= var3)
			return var1;
		String var4 = var1.substring(0, var3);
		char var5 = var1.charAt(var3);
		boolean var6 = var5 == 32 || var5 == 10;
		String var7 = getFormatFromString(var4) + var1.substring(var3 + (var6 ? 1 : 0));
		return var4 + "\n" + this.wrapFormattedStringToWidth(var7, var2);
	}

	public int sizeStringToWidth(String var1, int var2)
	{
		int var3 = var1.length();
		int var4 = 0;
		int var5 = 0;
		int var6 = -1;

		for (boolean var7 = false; var5 < var3; ++var5)
		{
			char var8 = var1.charAt(var5);
			switch (var8)
			{
				case '\n':
					--var5;
					break;
				case ' ':
					var6 = var5;
				default:
					var4 += this.getCharWidth(var8);
					if (var7)
						++var4;
					break;
				case '§':
					if (var5 < var3 - 1)
					{
						++var5;
						char var9 = var1.charAt(var5);
						if (var9 != 108 && var9 != 76)
						{
							if (var9 == 114 || var9 == 82 || isFormatColor(var9))
								var7 = false;
						}
						else
							var7 = true;
					}
			}

			if (var8 == 10)
			{
				++var5;
				var6 = var5;
				break;
			}

			if (var4 > var2)
				break;
		}

		return var5 != var3 && var6 != -1 && var6 < var5 ? var6 : var5;
	}

	public static String getFormatFromString(String var0)
	{
		String var1 = "";
		int var2 = -1;
		int var3 = var0.length();

		while ((var2 = var0.indexOf(167, var2 + 1)) != -1)
		{
			if (var2 < var3 - 1)
			{
				char var4 = var0.charAt(var2 + 1);
				if (isFormatColor(var4))
					var1 = "§" + var4;
				else if (isFormatSpecial(var4))
					var1 = var1 + "§" + var4;
			}
		}

		return var1;
	}

	public static boolean isFormatColor(char var0)
	{
		return var0 >= 48 && var0 <= 57 || var0 >= 97 && var0 <= 102 || var0 >= 65 && var0 <= 70;
	}

	public static boolean isFormatSpecial(char var0)
	{
		return var0 >= 107 && var0 <= 111 || var0 >= 75 && var0 <= 79 || var0 == 114 || var0 == 82;
	}

	public void resetColor()
	{
		super.setColor(this.r, this.g, this.b, this.a);
	}

	@Override
	public void setColor(float var1, float var2, float var3, float var4)
	{
		this.r = var1;
		this.g = var2;
		this.b = var3;
		this.a = var4;
		super.setColor(var1, var2, var3, var4);
	}

	@Override
	public float renderUnicodeChar(char var1, boolean var2)
	{
		ICustomCharRenderer var3 = this.renderOverrides.get(var1);
		if (var3 != null)
		{
			float var4 = var3.renderChar(var1, var2, this.posX, this.posY, this);
			if (var4 != -2.0F)
				return var4;
		}

		return super.renderUnicodeChar(var1, var2);
	}

	@Override
	public int getCharWidth(char var1)
	{
		ICustomCharRenderer var2 = this.renderOverrides.get(var1);
		if (var2 != null)
		{
			int var3 = var2.getCharWidth(var1, this);
			if (var3 != -2)
				return var3;
		}

		return super.getCharWidth(var1);
	}

	public void initSpecialCharacters()
	{
		RenderSprite.addRenderer('♡', Gui.icons, 52, 0, 9, 9, this);
		RenderSprite.addRenderer('♥', Gui.icons, 124, 0, 9, 9, this);
		RenderSprite.addRenderer('⌔', Gui.icons, 34, 9, 9, 9, this);
		RenderSprite.addRenderer('○', Gui.icons, 16, 18, 9, 9, this);
		RenderSprite.addRenderer('◌', Gui.icons, 25, 18, 9, 9, this);
		RenderSprite.addRenderer('⧰', Gui.icons, 52, 27, 9, 9, this);
		RenderSprite.addRenderer('❣', Gui.icons, 52, 45, 9, 9, this);
		ResourceLocation var1 = new ResourceLocation("textures/gui/container/beacon.png");
		RenderSprite.addRenderer('✕', var1, 113, 222, 15, 15, this);
		RenderSprite.addRenderer('✔', var1, 90, 223, 16, 14, this);
		RenderPlayerFace.init(this);
	}

	@Override
	public void bindTexture(ResourceLocation location)
	{
		// TODO gamerforEA code replace, old code:
		// super.bindTexture(location);
		// OptiFine compatibility fix
		TextureManager renderEngine = this.getRenderEngine();
		if (renderEngine == null)
			super.bindTexture(location);
		else
			renderEngine.bindTexture(location);
		// TODO gamerforEA code end
	}

	public static FontRenderer loadFontRendererStack(ItemStack var0)
	{
		return SecurityHelper.isSecure(var0) ? RenderPlayerFace.loadProfile(var0) : ProxyClient.fontRenderer;
	}

	public char getNextBlankChar()
	{
		++this.n;

		while (this.glyphWidth[this.n] != 0 && this.renderOverrides.containsKey(this.n))
		{
			++this.n;
		}

		return this.n;
	}
}
