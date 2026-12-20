package pl.bkubiak.bkrynek.client.util;

import net.minecraft.client.MinecraftClient;



public final class AfkController {
   private static final MinecraftClient mc = MinecraftClient.getInstance();
   private static final AntiAfkJumper jumper = new AntiAfkJumper("AK-Rynek");
   private static boolean enabled;
   private static long reopenTime;

   private AfkController() {
   }

   public static void enable() {
      enabled = true;
   }

   public static void disable() {
      enabled = false;
      resetAntiAfkState();
   }

   public static boolean isEnabled() {
      return enabled;
   }

   public static boolean busy() {
      return enabled && jumper.busy();
   }

   public static boolean shouldJump() {
      return enabled && mc.player != null && jumper.wantsJump();
   }

   public static void onTick(MinecraftClient client) {
      if (enabled && mc.player != null) {
         long now = System.currentTimeMillis();
         if (reopenTime > 0L) {
            if (now >= reopenTime) {
               reopenTime = 0L;
               if (SearchAutomationController.isActive() && mc.currentScreen == null) {
                  SearchAutomationController.forceMarketOpen();
               }
            }
         } else {
            if (jumper.tick(AfkController::closeScreenForJump)) {
               reopenTime = now + 2000L;
            }
         }
      } else {
         resetAntiAfkState();
      }
   }

   private static void closeScreenForJump() {
      if (mc.player != null) {
         mc.player.closeHandledScreen();
      }

      if (mc.currentScreen != null) {
         mc.setScreen(null);
      }
   }

   private static void resetAntiAfkState() {
      jumper.reset();
      reopenTime = 0L;
   }
}
