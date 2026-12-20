package aethereal.util;

import net.minecraft.util.math.ColorHelper;



public final class ColorUtil {
   static float alphaMultiplier = 1.0F;

   public static int applyOpacity(int i, float f) {
      return ColorHelper.getArgb((int)(alpha(i) * f / 255.0F), red(i), green(i), blue(i));
   }

   public static int argb(int i, int i2, int i3, int i4) {
      return ColorHelper.getArgb(i, i2, i3, i4);
   }

   public static int argb(float f, int i, int i2, int i3) {
      return ColorHelper.getArgb(Math.round(MathUtil.clamp(f, 0.0F, 1.0F) * 255.0F), i, i2, i3);
   }

   public static int red(int i) {
      return i >> 16 & 0xFF;
   }

   public static int green(int i) {
      return i >> 8 & 0xFF;
   }

   public static int blue(int i) {
      return i & 0xFF;
   }

   public static int alpha(int i) {
      return i >> 24 & 0xFF;
   }

   public static int interpolateColor(int i, int i2, float f) {
      float f2 = (i >> 24 & 0xFF) / 255.0F;
      float f3 = (i >> 16 & 0xFF) / 255.0F;
      float f4 = (i >> 8 & 0xFF) / 255.0F;
      float f5 = (i & 0xFF) / 255.0F;
      return (int)((f2 + f * ((i2 >> 24 & 0xFF) / 255.0F - f2)) * 255.0F) << 24
         | (int)((f3 + f * ((i2 >> 16 & 0xFF) / 255.0F - f3)) * 255.0F) << 16
         | (int)((f4 + f * ((i2 >> 8 & 0xFF) / 255.0F - f4)) * 255.0F) << 8
         | (int)((f5 + f * ((i2 & 0xFF) / 255.0F - f5)) * 255.0F);
   }

   public static int replAlpha(int i, int i2) {
      return argb(i2, red(i), green(i), blue(i));
   }

   public static int replAlpha(int i, float f) {
      return argb(f, red(i), green(i), blue(i));
   }

   public static int multBright(int i, float f) {
      return argb(alpha(i), Math.min(255, Math.round(red(i) / f)), Math.min(255, Math.round(green(i) / f)), Math.min(255, Math.round(blue(i) / f)));
   }

   public ColorUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static float getAlphaMultiplier() {
      return alphaMultiplier;
   }
}
