package pl.bkubiak.bkrynek.client.gui.cloud;

import aethereal.render.DrawCtx;
import pl.bkubiak.bkrynek.system.render.UiIcons;



public final class CloudIcons {
   private CloudIcons() {
   }

   public static void draw(DrawCtx d, String icon, float x, float y, float size, int color) {
      float u = size / 20.0F;
      switch (icon) {
         case "items":
            outline(d, x + 2.0F * u, y + 4.0F * u, 16.0F * u, 13.0F * u, 2.0F * u, 1.5F * u, color);
            d.fillRoundedRect(x + 2.0F * u, y + 9.0F * u, 16.0F * u, 1.5F * u, 0.7F * u, color);
            d.fillRoundedRect(x + 8.0F * u, y + 11.0F * u, 4.0F * u, 2.5F * u, u, color);
            break;
         case "buttons":
            d.fillRoundedRect(x + 2.0F * u, y + 5.0F * u, 16.0F * u, 1.5F * u, 0.75F * u, color);
            d.fillRoundedRect(x + 2.0F * u, y + 14.0F * u, 16.0F * u, 1.5F * u, 0.75F * u, color);
            ring(d, x + 7.0F * u, y + 5.75F * u, 2.4F * u, 1.4F * u, color);
            ring(d, x + 14.0F * u, y + 14.75F * u, 2.4F * u, 1.4F * u, color);
            break;
         case "cloud":
         case "folder_fill":
            d.circle(x + 6.5F * u, y + 10.5F * u, 4.1F * u, color);
            d.circle(x + 10.8F * u, y + 8.2F * u, 5.2F * u, color);
            d.circle(x + 15.2F * u, y + 11.0F * u, 3.4F * u, color);
            d.fillRoundedRect(x + 5.0F * u, y + 10.2F * u, 11.5F * u, 4.5F * u, 2.25F * u, color);
            break;
         default:
            UiIcons.draw(d, icon, x, y, size, color);
      }
   }

   private static void outline(DrawCtx d, float x, float y, float w, float h, float r, float edge, int c) {
      d.fillOutlinedRoundedRect(x, y, w, h, r, edge, c, 0);
   }

   private static void ring(DrawCtx d, float x, float y, float r, float edge, int c) {
      outline(d, x - r, y - r, r * 2.0F, r * 2.0F, r, edge, c);
   }
}
