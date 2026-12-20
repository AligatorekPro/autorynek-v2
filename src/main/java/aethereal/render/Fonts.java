package aethereal.render;

import java.util.function.Supplier;



public final class Fonts {
   private static final MsdfFont MEDIUM = new MsdfFont("inter-medium");
   private static final MsdfFont SEMIBOLD = new MsdfFont("inter-semi");
   public static final Supplier<MsdfFont> INTER_MEDIUM = () -> MEDIUM;
   public static final Supplier<MsdfFont> INTER_SEMIBOLD = () -> SEMIBOLD;
}
