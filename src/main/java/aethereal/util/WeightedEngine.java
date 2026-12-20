package aethereal.util;

import aethereal.render.AnimationStack2;
import java.util.Objects;



public final class WeightedEngine {
   public final float weight;
   public final AnimationStack2 engine;

   public WeightedEngine(float f, AnimationStack2 class245Var) {
      this.weight = f;
      this.engine = class245Var;
   }

   @Override
   public final String toString() {
      return this.getClass().getSimpleName() + "[weight=" + this.weight + ", engine=" + this.engine + "]";
   }

   @Override
   public final int hashCode() {
      return Objects.hash(this.weight, this.engine);
   }

   @Override
   public final boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return !(obj instanceof WeightedEngine o) ? false : Objects.equals(this.weight, o.weight) && Objects.equals(this.engine, o.engine);
      }
   }

   public float weight() {
      return this.weight;
   }

   public AnimationStack2 engine() {
      return this.engine;
   }
}
