package aethereal.math;

import aethereal.util.MathUtil;



public final class Easings {
   public static final EasingFunction LINEAR = f -> f;
   public static final EasingFunction EASE_IN_QUAD = f -> f * f;
   public static final EasingFunction EASE_OUT_QUAD = f -> 1.0F - (1.0F - f) * (1.0F - f);
   public static final EasingFunction EASE_IN_OUT_QUAD = f -> f < 0.5F ? 2.0F * f * f : 1.0F - MathUtil.fastPow(-2.0F * f + 2.0F, 2.0F) / 2.0F;
   public static final EasingFunction EASE_IN_CUBIC = f -> f * f * f;
   public static final EasingFunction EASE_OUT_CUBIC = f -> 1.0F - MathUtil.fastPow(1.0F - f, 3.0F);
   public static final EasingFunction EASE_IN_OUT_CUBIC = f -> f < 0.5F ? 4.0F * f * f * f : 1.0F - MathUtil.fastPow(-2.0F * f + 2.0F, 3.0F) / 2.0F;
   public static final EasingFunction EASE_IN_QUART = f -> f * f * f * f;
   public static final EasingFunction EASE_OUT_QUART = f -> 1.0F - MathUtil.fastPow(1.0F - f, 4.0F);
   public static final EasingFunction EASE_IN_OUT_QUART = f -> f < 0.5F
      ? 8.0F * MathUtil.fastPow(f, 4.0F)
      : 1.0F - MathUtil.fastPow(-2.0F * f + 2.0F, 4.0F) / 2.0F;
   public static final EasingFunction EASE_IN_QUINT = f -> MathUtil.fastPow(f, 5.0F);
   public static final EasingFunction EASE_OUT_QUINT = f -> 1.0F - MathUtil.fastPow(1.0F - f, 5.0F);
   public static final EasingFunction EASE_IN_OUT_QUINT = f -> f < 0.5F
      ? 16.0F * MathUtil.fastPow(f, 5.0F)
      : 1.0F - MathUtil.fastPow(-2.0F * f + 2.0F, 5.0F) / 2.0F;
}
