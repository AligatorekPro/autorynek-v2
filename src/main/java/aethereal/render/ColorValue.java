package aethereal.render;

import java.util.Objects;



public final class ColorValue {
   public final int argb;

   public ColorValue(int i) {
      this.argb = i;
   }

   public static ColorValue fromRGBA(int i, int i2, int i3, int i4) {
      return new ColorValue((i4 & 0xFF) << 24 | (i & 0xFF) << 16 | (i2 & 0xFF) << 8 | i3 & 0xFF);
   }

   public static ColorValue fromHex(String str) {
      if (str == null) {
         throw new IllegalArgumentException("Hex string cannot be null");
      }

      if (str.length() == 6) {
         str = "FF" + str;
      } else if (str.length() != 8) {
         throw new IllegalArgumentException("Hex string must be 6 or 8 hex characters");
      }

      return new ColorValue((int)Long.parseLong(str, 16));
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName() + "[argb=" + this.argb + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.argb);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof ColorValue o) ? false : Objects.equals(this.argb, o.argb);
      }
   }

   public int argb() {
      return this.argb;
   }
}
