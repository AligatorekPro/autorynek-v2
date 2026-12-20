package aethereal.render;

import aethereal.util.MathUtil;
import java.util.concurrent.ThreadLocalRandom;



public class ColorStack {
   public static final int stackCapacity = 128;
   public final float[] alphaStack = new float[128];
   public int stackPointer;

   public ColorStack() {
      float[] fArr = this.alphaStack;
      this.stackPointer = 0;
      fArr[0] = 1.0F;
   }

   public void begin() {
      float[] fArr = this.alphaStack;
      this.stackPointer = 0;
      fArr[0] = 1.0F;
   }

   public void end() {
      if (this.stackPointer > 0) {
         this.overflow();
      }
   }

   public void push() {
      int i = this.stackPointer + 1;
      if (i >= 128) {
         this.overflow();
      }

      this.alphaStack[i] = this.alphaStack[this.stackPointer];
      this.stackPointer = i;
   }

   public void pop() {
      if (this.stackPointer == 0) {
         this.underflow();
      }

      this.stackPointer--;
   }

   public void alpha(float f) {
      float[] fArr = this.alphaStack;
      int i = this.stackPointer;
      fArr[i] *= f;
   }

   public void alpha(int i) {
      this.alpha(i / 255.0F);
   }

   public void alphaAnimation(ToggleAnimator class323Var) {
      this.alpha(class323Var.smoothAnimation());
   }

   public float alphaMultiplier() {
      return this.alphaStack[this.stackPointer];
   }

   public int brightenedInterpolatedColor(int i, float f, ToggleAnimator class323Var, ToggleAnimator class323Var2) {
      return this.interpolate(i, this.brighten(i, f), class323Var, class323Var2);
   }

   public int darkenedInterpolatedColor(int i, float f, ToggleAnimator class323Var, ToggleAnimator class323Var2) {
      return this.interpolate(i, this.darken(i, f), class323Var, class323Var2);
   }

   public int darkenedInterpolatedColor(int i, float f, ToggleAnimator class323Var) {
      return this.interpolate(i, this.autoBrightenDarken(i, f), class323Var);
   }

   public int brightenedInterpolatedColor(int i, float f, ToggleAnimator class323Var) {
      return this.interpolate(i, this.brighten(i, f), class323Var);
   }

   public int interpolate(int i, int i2, ToggleAnimator class323Var) {
      float fSmoothAnimation = class323Var.smoothAnimation();
      int i3 = i >> 16 & 0xFF;
      int i4 = i >> 8 & 0xFF;
      int i5 = i & 0xFF;
      int i6 = i >> 24 & 0xFF;
      int i7 = i2 >> 16 & 0xFF;
      int i8 = i2 >> 8 & 0xFF;
      int i9 = i2 & 0xFF;
      int i10 = i2 >> 24 & 0xFF;
      return this.computeColor(
         MathUtil.interpolate(i6, i10, fSmoothAnimation),
         MathUtil.interpolate(i3, i7, fSmoothAnimation),
         MathUtil.interpolate(i4, i8, fSmoothAnimation),
         MathUtil.interpolate(i5, i9, fSmoothAnimation)
      );
   }

   public int interpolate(int i, int i2, float f) {
      int i3 = i >> 16 & 0xFF;
      int i4 = i >> 8 & 0xFF;
      int i5 = i & 0xFF;
      int i6 = i >> 24 & 0xFF;
      int i7 = i2 >> 16 & 0xFF;
      int i8 = i2 >> 8 & 0xFF;
      int i9 = i2 & 0xFF;
      int i10 = i2 >> 24 & 0xFF;
      return this.computeColor(
         MathUtil.interpolate(i6, i10, f), MathUtil.interpolate(i3, i7, f), MathUtil.interpolate(i4, i8, f), MathUtil.interpolate(i5, i9, f)
      );
   }

   public int interpolate(int i, int i2, ToggleAnimator class323Var, ToggleAnimator class323Var2) {
      float fSmoothAnimation = (class323Var.smoothAnimation() + class323Var2.smoothAnimation()) / 2.0F;
      int i3 = i >> 16 & 0xFF;
      int i4 = i >> 8 & 0xFF;
      int i5 = i & 0xFF;
      int i6 = i >> 24 & 0xFF;
      int i7 = i2 >> 16 & 0xFF;
      int i8 = i2 >> 8 & 0xFF;
      int i9 = i2 & 0xFF;
      int i10 = i2 >> 24 & 0xFF;
      return this.computeColor(
         MathUtil.interpolate(i6, i10, fSmoothAnimation),
         MathUtil.interpolate(i3, i7, fSmoothAnimation),
         MathUtil.interpolate(i4, i8, fSmoothAnimation),
         MathUtil.interpolate(i5, i9, fSmoothAnimation)
      );
   }

   public int computeColor(int i, int i2, int i3, int i4) {
      return this.argb(this.adjustAlpha(i), i2, i3, i4);
   }

   public int computeColor(float f, int i, int i2, int i3) {
      return this.argb((int)(MathUtil.clamp(f, 0.0F, 1.0F) * this.alphaMultiplier() * 255.0F), i, i2, i3);
   }

   public int computeColor(int i, int i2, int i3) {
      return this.computeColor(255, i, i2, i3);
   }

   public int computeColor(int i, int i2) {
      return this.argb((int)MathUtil.clamp(i2 * this.alphaMultiplier(), 0.0F, 255.0F), i >> 16 & 0xFF, i >> 8 & 0xFF, i & 0xFF);
   }

   public int computeColor(int i, float f) {
      return this.argb((int)(MathUtil.clamp(f, 0.0F, 1.0F) * this.alphaMultiplier() * 255.0F), i >> 16 & 0xFF, i >> 8 & 0xFF, i & 0xFF);
   }

   public int toggleInterpolateColor(int i, int i2, float f, ToggleAnimator class323Var, ToggleAnimator class323Var2, ToggleAnimator class323Var3) {
      return this.interpolate(
         this.brightenedInterpolatedColor(i, f, class323Var, class323Var2), this.brightenedInterpolatedColor(i2, f, class323Var, class323Var2), class323Var3
      );
   }

   public int toggleDarkenedInterpolateColor(int i, int i2, float f, ToggleAnimator class323Var, ToggleAnimator class323Var2, ToggleAnimator class323Var3) {
      return this.interpolate(
         this.brightenedInterpolatedColor(i, f, class323Var, class323Var2),
         this.darkenedInterpolatedColor(i2, f * 3.0F, class323Var, class323Var2),
         class323Var3
      );
   }

   public int toggleDarkenedInterpolateColor(int i, int i2, float f, ToggleAnimator class323Var, ToggleAnimator class323Var2) {
      return this.interpolate(this.brightenedInterpolatedColor(i, f, class323Var), this.darkenedInterpolatedColor(i2, f, class323Var), class323Var2);
   }

   public int toggleInterpolateColor(int i, int i2, float f, ToggleAnimator class323Var, ToggleAnimator class323Var2) {
      return this.interpolate(this.brightenedInterpolatedColor(i, f, class323Var), this.darkenedInterpolatedColor(i2, f, class323Var), class323Var2);
   }

   public int computeColor(int i) {
      return this.computeColor(i, 255);
   }

   public int brighten(int i, float f) {
      int i2 = i >> 24 & 0xFF;
      int i3 = i >> 16 & 0xFF;
      int i4 = i >> 8 & 0xFF;
      int i5 = i & 0xFF;
      return this.computeColor(
         i2, Math.min((int)(i3 + (255 - i3) * f), 255), Math.min((int)(i4 + (255 - i4) * f), 255), Math.min((int)(i5 + (255 - i5) * f), 255)
      );
   }

   public int autoBrightenDarken(int i, float f) {
      return (0.2126F * (i >> 16 & 0xFF) + 0.7152F * (i >> 8 & 0xFF) + 0.0722F * (i & 0xFF)) / 255.0F > 0.4F ? this.darken(i, f) : this.brighten(i, f);
   }

   public int darken(int i, float f) {
      return this.computeColor(
         i >> 24 & 0xFF,
         Math.max((int)((i >> 16 & 0xFF) * (1.0F - f)), 0),
         Math.max((int)((i >> 8 & 0xFF) * (1.0F - f)), 0),
         Math.max((int)((i & 0xFF) * (1.0F - f)), 0)
      );
   }

   public int transparent() {
      return this.computeColor(0, 0, 0, 0);
   }

   public int white() {
      return this.computeColor(16777215);
   }

   public int black() {
      return this.computeColor(0);
   }

   public int darkAlpha(int i) {
      return this.adjustAlpha(i) << 24;
   }

   public int adjustAlpha(int i) {
      return MathUtil.clamp(Math.round(i * this.alphaStack[this.stackPointer]), 0, 255);
   }

   public int randomColor() {
      return this.computeColor(
         255, ThreadLocalRandom.current().nextInt(0, 255), ThreadLocalRandom.current().nextInt(0, 255), ThreadLocalRandom.current().nextInt(0, 255)
      );
   }

   public int getHSBColor(float f, float f2, float f3) {
      return this.getHSBColor(f, f2, f3, 1.0F);
   }

   public int getHSBColor(float f, float f2, float f3, float f4) {
      return this.computeColor(this.HSBtoRGB(f, f2, f3), f4);
   }

   public int HSBtoRGB(float f, float f2, float f3) {
      float fFloor = f - (float)Math.floor(f);
      float f4 = 0.0F;
      float f5 = 0.0F;
      float f6 = 0.0F;
      if (f2 != 0.0F) {
         float fFloor2 = (fFloor - (float)Math.floor(fFloor)) * 6.0F;
         int i = (int)fFloor2;
         float f7 = fFloor2 - i;
         float f8 = f3 * (1.0F - f2);
         float f9 = f3 * (1.0F - f2 * f7);
         float f10 = f3 * (1.0F - f2 * (1.0F - f7));
         switch (i % 6) {
            case 0:
               f4 = f3;
               f5 = f10;
               f6 = f8;
               break;
            case 1:
               f4 = f9;
               f5 = f3;
               f6 = f8;
               break;
            case 2:
               f4 = f8;
               f5 = f3;
               f6 = f10;
               break;
            case 3:
               f4 = f8;
               f5 = f9;
               f6 = f3;
               break;
            case 4:
               f4 = f10;
               f5 = f8;
               f6 = f3;
               break;
            case 5:
               f4 = f3;
               f5 = f8;
               f6 = f9;
         }
      } else {
         f6 = f3;
         f5 = f3;
         f4 = f3;
      }

      return this.argb(
         this.adjustAlpha(255),
         MathUtil.clamp((int)(f4 * 255.0F), 0, 255),
         MathUtil.clamp((int)(f5 * 255.0F), 0, 255),
         MathUtil.clamp((int)(f6 * 255.0F), 0, 255)
      );
   }

   public int argb(int i, int i2, int i3, int i4) {
      return i << 24 | i2 << 16 | i3 << 8 | i4;
   }

   public void overflow() {
      throw new IllegalStateException("Stack overflow");
   }

   public void underflow() {
      throw new IllegalStateException("Stack underflow");
   }
}
