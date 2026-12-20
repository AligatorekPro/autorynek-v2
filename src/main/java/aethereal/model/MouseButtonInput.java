package aethereal.model;

import aethereal.event.InputEvent;
import aethereal.type.InputType;
import aethereal.type.MouseButtonAction;
import java.util.Objects;



public final class MouseButtonInput implements InputEvent {
   public final int button;
   public final MouseButtonAction action;
   public final MouseModifiers mods;

   public MouseButtonInput(int i, MouseButtonAction class706Var, MouseModifiers class707Var) {
      this.button = i;
      this.action = class706Var;
      this.mods = class707Var;
   }

   @Override
   public InputType type() {
      return InputType.BUTTON;
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName() + "[button=" + this.button + ", action=" + this.action + ", mods=" + this.mods + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.button, this.action, this.mods);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof MouseButtonInput o)
            ? false
            : Objects.equals(this.button, o.button) && Objects.equals(this.action, o.action) && Objects.equals(this.mods, o.mods);
      }
   }

   public int button() {
      return this.button;
   }

   public MouseButtonAction action() {
      return this.action;
   }

   public MouseModifiers mods() {
      return this.mods;
   }
}
