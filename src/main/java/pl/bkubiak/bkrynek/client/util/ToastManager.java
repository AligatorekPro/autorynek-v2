package pl.bkubiak.bkrynek.client.util;

import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.gui.RynekUiContext;



public final class ToastManager {
   private static final List<ToastManager.Toast> toasts = new ArrayList<>();

   public static void show(String message, int color) {
      show(ColorUtils.translateColorCodes(message), color);
   }

   public static void show(Text text, int color) {
      MinecraftClient.getInstance().execute(() -> {
         if (toasts.size() >= 4) {
            toasts.removeFirst();
         }

         toasts.add(new ToastManager.Toast(text.getString(), System.currentTimeMillis()));
      });
   }

   public static void render(DrawContext context) {
      long now = System.currentTimeMillis();
      toasts.removeIf(tx -> now - tx.time > 4500L);
      if (!toasts.isEmpty()) {
         MinecraftClient client = MinecraftClient.getInstance();
         RynekUiContext ui = RynekUiContext.get();
         DrawCtx d = ui.begin(context, 1.0F, 0.0, 0.0, false);

         try {
            float y = client.getWindow().getFramebufferHeight() - 32;

            for (int i = toasts.size() - 1; i >= 0; i--) {
               ToastManager.Toast t = toasts.get(i);
               float alpha = Math.min(1.0F, Math.min((float)(now - t.time) / 180.0F, (float)(4500L - now + t.time) / 250.0F));
               float x = client.getWindow().getFramebufferWidth() - 338 + (1.0F - alpha) * 20.0F;
               y -= 56.0F;
               String text = t.text;

               while (text.length() > 3 && Fonts.INTER_MEDIUM.get().getWidth(text, 12.0F) > 282.0F) {
                  text = text.substring(0, Math.max(0, text.length() - 4)) + "...";
               }

               d.fillOutlinedRoundedRect(x, y, 310.0F, 46.0F, 9.0F, 1.0F, (int)(alpha * 65.0F) << 24 | 5592405, (int)(alpha * 240.0F) << 24 | 855309);
               d.text(Fonts.INTER_MEDIUM.get(), text, 12, x + 14.0F, y + 16.0F, (int)(alpha * 255.0F) << 24 | 16777215);
            }
         } finally {
            ui.end();
         }
      }
   }

   private record Toast(String text, long time) {
   }
}
