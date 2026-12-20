package aethereal.model;

import aethereal.event.InputEvent;
import aethereal.type.InputType;
import aethereal.type.KeyInputAction;
import java.util.Objects;



public final class KeyInput implements InputEvent {
   public final int keyCode;
   public final int scanCode;
   public final KeyInputAction keyAction;
   public final KeyModifiers modifiers;

   public KeyInput(int i, int i2, KeyInputAction class704Var, KeyModifiers class705Var) {
      this.keyCode = i;
      this.scanCode = i2;
      this.keyAction = class704Var;
      this.modifiers = class705Var;
   }

   @Override
   public InputType type() {
      return InputType.KEY;
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName()
         + "[keyCode="
         + this.keyCode
         + ", scanCode="
         + this.scanCode
         + ", keyAction="
         + this.keyAction
         + ", modifiers="
         + this.modifiers
         + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.keyCode, this.scanCode, this.keyAction, this.modifiers);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof KeyInput o)
            ? false
            : Objects.equals(this.keyCode, o.keyCode)
               && Objects.equals(this.scanCode, o.scanCode)
               && Objects.equals(this.keyAction, o.keyAction)
               && Objects.equals(this.modifiers, o.modifiers);
      }
   }

   public int keyCode() {
      return this.keyCode;
   }

   public int scanCode() {
      return this.scanCode;
   }

   public KeyInputAction keyAction() {
      return this.keyAction;
   }

   public KeyModifiers modifiers() {
      return this.modifiers;
   }
}
