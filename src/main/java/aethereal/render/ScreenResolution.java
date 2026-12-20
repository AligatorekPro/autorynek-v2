package aethereal.render;

import aethereal.type.Mc;
import java.util.Objects;
import net.minecraft.client.util.Window;



public final class ScreenResolution {
   public final int screenWidth;
   public final int screenHeight;
   private float posX;
   private float posY;

   public ScreenResolution(int i, int i2) {
      this.screenWidth = i;
      this.screenHeight = i2;
   }

   public ScreenResolution scale(int i) {
      return new ScreenResolution(i * this.screenWidth, i * this.screenHeight);
   }

   public boolean isExceeding(float f, float f2) {
      return this.screenWidth > f && this.screenHeight > f2;
   }

   public static ScreenResolution resolution() {
      Window window = Mc.INSTANCE.getWindow();
      int framebufferWidth = window.getFramebufferWidth();
      int framebufferHeight = window.getFramebufferHeight();
      return new ScreenResolution(framebufferWidth, framebufferHeight);
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName() + "[screenWidth=" + this.screenWidth + ", screenHeight=" + this.screenHeight + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.screenWidth, this.screenHeight);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof ScreenResolution o)
            ? false
            : Objects.equals(this.screenWidth, o.screenWidth) && Objects.equals(this.screenHeight, o.screenHeight);
      }
   }

   public int screenWidth() {
      return this.screenWidth;
   }

   public int screenHeight() {
      return this.screenHeight;
   }

   public float x() {
      return this.posX;
   }

   public float y() {
      return this.posY;
   }

   public int width() {
      return this.screenWidth;
   }

   public int height() {
      return this.screenHeight;
   }

   public void setPosition(float x, float y) {
      this.posX = x;
      this.posY = y;
   }
}
