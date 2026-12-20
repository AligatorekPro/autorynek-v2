package pl.bkubiak.bkrynek.client.market.clean;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.texture.NativeImage;



public final class ScreenshotHelper {
   private ScreenshotHelper() {
   }

   public static byte[] takeScreenshotBytes() {
      File tmp = null;

      byte[] var3;
      try {
         Framebuffer fb = MinecraftClient.getInstance().getFramebuffer();
         if (fb == null || fb.textureWidth <= 0 || fb.textureHeight <= 0) {
            return null;
         }

         NativeImage image = new NativeImage(fb.textureWidth, fb.textureHeight, false);

         try {
            fb.beginRead();

            try {
               image.loadFromTextureImage(0, false);
            } finally {
               fb.endRead();
            }

            tmp = File.createTempFile("bkclient_shot_", ".png");
            var3 = encode(image, tmp);
         } catch (Throwable var18) {
            try {
               image.close();
            } catch (Throwable var16) {
               var18.addSuppressed(var16);
            }

            throw var18;
         }

         image.close();
      } catch (Exception failure) {
         return null;
      } finally {
         if (tmp != null) {
            tmp.delete();
         }
      }

      return var3;
   }

   static byte[] encode(NativeImage source, File output) throws IOException {
      NativeImage var2 = source;

      byte[] var12;
      try {
         NativeImage flipped = new NativeImage(source.getWidth(), source.getHeight(), false);

         try {
            int w = source.getWidth();
            int h = source.getHeight();

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  flipped.setColorArgb(x, h - 1 - y, source.getColorArgb(x, y));
               }
            }

            flipped.writeTo(output);
            var12 = Files.readAllBytes(output.toPath());
         } catch (Throwable var10) {
            try {
               flipped.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         flipped.close();
      } catch (Throwable var11) {
         if (var2 != null) {
            try {
               var2.close();
            } catch (Throwable var8) {
               var11.addSuppressed(var8);
            }
         }

         throw var11;
      }

      if (var2 != null) {
         var2.close();
      }

      return var12;
   }
}
