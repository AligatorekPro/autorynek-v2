package aethereal.model;

import aethereal.event.InputEvent;
import aethereal.type.InputType;
import java.util.Objects;



public final class CursorMoveInput implements InputEvent {
   public final PixelPoint mousePosition;

   public CursorMoveInput(PixelPoint class708Var) {
      this.mousePosition = class708Var;
   }

   @Override
   public InputType type() {
      return InputType.CURSOR;
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName() + "[mousePosition=" + this.mousePosition + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.mousePosition);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof CursorMoveInput o) ? false : Objects.equals(this.mousePosition, o.mousePosition);
      }
   }

   public PixelPoint mousePosition() {
      return this.mousePosition;
   }
}
