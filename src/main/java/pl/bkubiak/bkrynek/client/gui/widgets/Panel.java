package pl.bkubiak.bkrynek.client.gui.widgets;

import aethereal.render.DrawCtx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import pl.bkubiak.bkrynek.client.gui.RynekUiContext;



public final class Panel {
   public static void drawRoundedRect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      draw(ctx, x, y, w, h, r, color, false);
   }

   public static void drawRoundedRectOutline(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
      draw(ctx, x, y, w, h, r, color, true);
   }

   private static void draw(DrawContext ctx, int x, int y, int w, int h, int r, int color, boolean outline) {
      RynekUiContext ui = RynekUiContext.get();
      float scale = (float)MinecraftClient.getInstance().getWindow().getScaleFactor();
      DrawCtx d = ui.begin(ctx, scale, 0.0, 0.0, false);

      try {
         if (outline) {
            d.fillOutlinedRoundedRect(x, y, w, h, r, 1.0F, color, 0);
         } else {
            d.fillRoundedRect(x, y, w, h, r, color);
         }
      } finally {
         ui.end();
      }
   }
}
