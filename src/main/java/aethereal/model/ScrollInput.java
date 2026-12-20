package aethereal.model;

import aethereal.event.InputEvent;
import aethereal.type.InputType;
import java.util.Objects;



public final class ScrollInput implements InputEvent {
   public final double deltaY;

   public ScrollInput(double d) {
      this.deltaY = d;
   }

   @Override
   public InputType type() {
      return InputType.SCROLL;
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName() + "[deltaY=" + this.deltaY + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.deltaY);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof ScrollInput o) ? false : Objects.equals(this.deltaY, o.deltaY);
      }
   }

   public double deltaY() {
      return this.deltaY;
   }
}
