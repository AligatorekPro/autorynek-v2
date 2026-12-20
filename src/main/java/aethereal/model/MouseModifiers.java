package aethereal.model;

import java.util.Objects;



public final class MouseModifiers {
   public final int mods;

   public MouseModifiers(int i) {
      this.mods = i;
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName() + "[mods=" + this.mods + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.mods);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof MouseModifiers o) ? false : Objects.equals(this.mods, o.mods);
      }
   }

   public int mods() {
      return this.mods;
   }
}
