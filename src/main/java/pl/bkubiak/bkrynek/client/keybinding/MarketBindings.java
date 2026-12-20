package pl.bkubiak.bkrynek.client.keybinding;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import org.lwjgl.glfw.GLFW;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.gui.BkRynekScreen;
import pl.bkubiak.bkrynek.client.gui.QuickAddScreen;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;



public final class MarketBindings {
   private static boolean openDown;
   private static boolean scanDown;
   private static boolean quickDown;

   private static boolean down(MinecraftClient mc, Integer key) {
      return key != null && key >= 32 && key <= 348 && GLFW.glfwGetKey(mc.getWindow().getHandle(), key) == 1;
   }

   public static void tick(MinecraftClient mc) {
      if (BkRynekClient.serversConfig != null) {
         ServerEntry p = BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
         if (p != null) {
            boolean open = down(mc, p.openBind);
            boolean scan = down(mc, p.scanKey);
            boolean quick = down(mc, p.quickAddBind);
            if (quick && !quickDown && mc.currentScreen == null && mc.player != null && !mc.player.getMainHandStack().isEmpty()) {
               mc.setScreen(new QuickAddScreen(null, mc.player.getMainHandStack()));
            }

            if (open && !openDown && mc.currentScreen == null) {
               mc.setScreen(new BkRynekScreen());
            }

            if (scan && !scanDown && mc.player != null && (mc.currentScreen == null || mc.currentScreen instanceof HandledScreen)) {
               if (SearchAutomationController.isActive()) {
                  SearchAutomationController.cancel();
               } else {
                  SearchAutomationController.start(-1);
               }
            }

            openDown = open;
            scanDown = scan;
            quickDown = quick;
         }
      }
   }
}
