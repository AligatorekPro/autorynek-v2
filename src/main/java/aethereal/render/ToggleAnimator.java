package aethereal.render;

import aethereal.math.EasingFunction;
import aethereal.math.Easings;
import aethereal.util.WeightedEngine;
import pl.bkubiak.bkrynek.system.data.Tween;



public class ToggleAnimator {
   public static final int defaultDuration = 220;
   public final EasingFunction easeIn;
   public final EasingFunction easeOut;
   public final float speed;
   private final Tween tween;
   public boolean state;
   public float animation;
   public float smoothAnimation;
   public float maxValueScale = 1.0F;

   public ToggleAnimator(EasingFunction class356Var) {
      this(220, class356Var, class356Var);
   }

   public ToggleAnimator(int i, EasingFunction class356Var) {
      this(i, class356Var, class356Var);
   }

   public ToggleAnimator(int i, EasingFunction class356Var, EasingFunction class356Var2) {
      this.easeIn = class356Var;
      this.easeOut = class356Var2;
      this.speed = 1000.0F / i;
      this.tween = new Tween(0.0F, i / 1000.0F).getTweenByFunction(v -> this.easeIn.ease(v));
   }

   public void animate(WeightedEngine class141Var) {
      this.tween.setFloat2(this.state ? 1.0F : 0.0F);
      this.animation = this.tween.getFloat();
      this.smoothAnimation = this.animation * class141Var.engine().animationMultiplier() * this.maxValueScale;
   }

   public void fill() {
      this.animation = 1.0F;
      this.tween.setFloat(1.0F);
   }

   public void force(boolean z) {
      this.state = z;
      this.animation = z ? 1.0F : 0.0F;
      this.tween.setFloat(this.animation);
      this.smoothAnimation = (z ? 1.0F : 0.0F) * this.maxValueScale;
   }

   public void invert() {
      this.state = !this.state;
   }

   public float interpolate(float f, float f2) {
      return f + (f2 - f) * this.smoothAnimation;
   }

   public boolean finished() {
      return this.isZero() || this.isOne();
   }

   public boolean isZero() {
      return this.animation == 0.0F;
   }

   public boolean isOne() {
      return this.animation == 1.0F;
   }

   public static ToggleAnimator times(int i) {
      return times(i, Easings.EASE_IN_OUT_CUBIC);
   }

   public static ToggleAnimator times(int i, int i2) {
      return times(i, i2, Easings.EASE_IN_OUT_CUBIC);
   }

   public static ToggleAnimator times(int i, EasingFunction class356Var) {
      return new ToggleAnimator(220 / i * i, class356Var).maxValue(i);
   }

   public static ToggleAnimator times(int i, int i2, EasingFunction class356Var) {
      return new ToggleAnimator(i2 * i, class356Var).maxValue(i);
   }

   public static ToggleAnimator times(int i, int i2, EasingFunction class356Var, EasingFunction class356Var2) {
      return new ToggleAnimator(i2 * i, class356Var, class356Var2).maxValue(i);
   }

   public ToggleAnimator state(boolean z) {
      this.state = z;
      return this;
   }

   public boolean state() {
      return this.state;
   }

   public ToggleAnimator animation(float f) {
      this.animation = f;
      this.tween.setFloat(f);
      return this;
   }

   public float animation() {
      return this.animation;
   }

   public float smoothAnimation() {
      return this.smoothAnimation;
   }

   public ToggleAnimator maxValue(float f) {
      this.maxValueScale = f;
      return this;
   }
}
