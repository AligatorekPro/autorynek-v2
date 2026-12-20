package pl.bkubiak.bkrynek.client.gui;

import aethereal.model.LayoutScaleContext;
import aethereal.model.PixelPoint;
import aethereal.net.InputInterceptor;
import aethereal.render.AnimationStack2;
import aethereal.render.ColorToneScale;
import aethereal.render.ColorValue;
import aethereal.render.DrawCtx;
import aethereal.render.ScreenResolution;
import aethereal.render.Theme;
import aethereal.render.ThemePalette;
import aethereal.type.ConfigOrigin;
import aethereal.type.ThemeMode;
import aethereal.util.DrawEngine;
import aethereal.util.WeightedEngine;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.bkubiak.bkrynek.system.render.BlurEffect;
import pl.bkubiak.bkrynek.system.render.SvgShader;
import pl.bkubiak.bkrynek.system.render.SystemFonts;



public final class RynekUiContext {
   public static final Logger LOGGER = LoggerFactory.getLogger("AK-Rynek/GUI");
   private static RynekUiContext instance;
   public final DrawEngine engine;
   public final InputInterceptor input = new InputInterceptor();
   public final AnimationStack2 animations = new AnimationStack2();
   public final Theme theme;
   private long lastFrame = System.nanoTime();
   public WeightedEngine timing;
   public LayoutScaleContext layout;
   public DrawCtx draw;

   public static RynekUiContext get() {
      if (instance == null) {
         instance = new RynekUiContext();
      }

      return instance;
   }

   private RynekUiContext() {
      this.engine = new DrawEngine();
      ThemePalette palette = new ThemePalette(
         ThemePalette.white,
         ThemePalette.white,
         ThemePalette.white,
         ColorValue.fromHex("0c0c0c"),
         tones(true, false),
         tones(true, false),
         tones(false, true),
         tones(false, false)
      );
      this.theme = new Theme("ak-black", "AK Rynek", "local", ConfigOrigin.values()[0], ThemeMode.DARK, palette, Instant.EPOCH, Instant.EPOCH);
   }

   private static ColorToneScale tones(boolean text, boolean outline) {
      Map<Integer, ColorValue> values = new HashMap<>();

      for (int tone : new int[]{0, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 950, 1000}) {
         int v = text ? Math.max(90, 255 - tone / 6) : (outline ? Math.max(24, 76 - tone / 16) : Math.max(4, 20 - tone / 75));
         values.put(tone, ColorValue.fromRGBA(v, v, v, 255));
      }

      return new ColorToneScale(values);
   }

   public DrawCtx begin(DrawContext minecraft, float scale, double mx, double my) {
      return this.begin(minecraft, scale, mx, my, true);
   }

   public DrawCtx begin(DrawContext minecraft, float scale, double mx, double my, boolean backgroundBlur) {
      minecraft.draw();
      long now = System.nanoTime();
      this.timing = new WeightedEngine(Math.min(0.05F, (float)(now - this.lastFrame) / 1.0E9F), this.animations);
      if (backgroundBlur) {
         this.lastFrame = now;
      }

      this.animations.begin();
      Window window = MinecraftClient.getInstance().getWindow();
      this.layout = new LayoutScaleContext(new ScreenResolution(window.getFramebufferWidth(), window.getFramebufferHeight()), scale);
      this.engine.begin();
      this.draw = new DrawCtx(
         this.input,
         this.layout.screenResolution(),
         new MatrixStack(),
         new PixelPoint(mx, my),
         this.engine,
         this.engine.colorStack,
         new PixelPoint(mx, my),
         this.theme,
         this.layout
      );
      return this.draw;
   }

   public void end() {
      this.engine.end();
      this.input.interceptKeyboard(false);
   }

   public void clip(float x, float y, float w, float h) {
      this.engine.beginScissor(this.layout.toPhysical(x), this.layout.toPhysical(y), this.layout.toPhysical(w), this.layout.toPhysical(h));
   }

   public void unclip() {
      this.engine.endScissor();
   }

   public static void shutdown() {
      reload();
      instance = null;
   }

   public static void reload() {
      SystemFonts.reload();
      BlurEffect.update2();
      SvgShader.reload();
   }
}
