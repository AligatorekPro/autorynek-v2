package pl.bkubiak.bkrynek.system.util;



public final class MathUtil {
   public static int getIntByFloatInt2(float alpha, int color) {
      return color & 16777215 | Math.round((color >>> 24) * Math.clamp(alpha, 0.0F, 1.0F)) << 24;
   }
}
