package pl.bkubiak.bkrynek.system.render;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import pl.bkubiak.bkrynek.system.data.AtlasInfo;
import pl.bkubiak.bkrynek.system.data.FontData;
import pl.bkubiak.bkrynek.system.data.GlyphInfo;



public final class SystemFonts {
   private static final Map<String, IconAtlas> atlases = new HashMap<>();

   public static IconAtlas atlas(String name) {
      return atlases.computeIfAbsent(name, SystemFonts::load);
   }

   private static IconAtlas load(String name) {
      ResourceManager resources = MinecraftClient.getInstance().getResourceManager();

      try (
         InputStream json = resources.open(Identifier.of("bkrynek", "fonts/" + name + ".json"));
         InputStream png = resources.open(Identifier.of("bkrynek", "fonts/" + name + ".png"));
      ) {
         FontData data = (FontData)new Gson().fromJson(new InputStreamReader(json, StandardCharsets.UTF_8), FontData.class);
         NativeImageBackedTexture texture = new NativeImageBackedTexture(NativeImage.read(png));
         texture.upload();
         texture.setFilter(true, false);
         HashMap<Integer, AtlasSprite> glyphs = new HashMap<>();
         HashMap<Integer, Map<Integer, Float>> kern = new HashMap<>();

         for (GlyphInfo glyph : data.getList()) {
            glyphs.put(glyph.getValue(), new AtlasSprite(glyph, data.getGlyphMetrics().getValue2(), data.getGlyphMetrics().getValue3()));
         }

         if (data.getList2() != null) {
            for (AtlasInfo k : data.getList2()) {
               kern.computeIfAbsent(k.getValue(), i -> new HashMap<>()).put(k.getValue2(), k.getValue3());
            }
         }

         return new IconAtlas(texture, data.getGlyphMetrics(), data.getFontMetrics(), glyphs, kern);
      } catch (IOException e) {
         throw new IllegalStateException("Nie można wczytać fontu " + name, e);
      }
   }

   private static IconAtlas select(String weight, String text) {
      return atlas(weight.contains("medium") ? "inter-medium" : "inter-semi");
   }

   public static float width(String weight, String text, float size) {
      float width = 0.0F;
      IconAtlas font = select(weight, text);

      for (String line : text.split("\n", -1)) {
         width = Math.max(width, font.getFloatByStringFloat(line, size));
      }

      return width;
   }

   public static void draw(Matrix4f matrix, String weight, String text, float x, float y, float size, int color) {
      IconAtlas font = select(weight, text);

      for (String line : text.split("\n", -1)) {
         TextShader.onIconAtlasFloatStringIntMatrix4fFloatFloatFloat(font, x, line, color, matrix, size, y, 1.0F);
         y += size * 1.2F;
      }
   }

   public static void reload() {
      TextShader.reload();
      atlases.values().forEach(IconAtlas::close);
      atlases.clear();
   }
}
