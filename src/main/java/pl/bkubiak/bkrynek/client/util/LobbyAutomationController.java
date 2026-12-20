package pl.bkubiak.bkrynek.client.util;

import java.util.List;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.market.clean.LobbyController;



public final class LobbyAutomationController {
   private static final LobbyController CLEAN = new LobbyController();
   public static boolean isAutoReconnectedContext;

   public static void onAutoReconnectComplete() {
      CLEAN.onAutoReconnectComplete();
      isAutoReconnectedContext = CLEAN.isAutoReconnectedContext;
   }

   public static void startLobbyFlow() {
      CLEAN.isAutoReconnectedContext = isAutoReconnectedContext;
      CLEAN.startLobbyFlow();
   }

   public static void onTick() {
      CLEAN.isAutoReconnectedContext = isAutoReconnectedContext;
      CLEAN.onTick();
      isAutoReconnectedContext = CLEAN.isAutoReconnectedContext;
   }

   public static void onChatMessage(Text text, boolean overlay) {
      CLEAN.isAutoReconnectedContext = isAutoReconnectedContext;
      CLEAN.onChatMessage(text, overlay);
      isAutoReconnectedContext = CLEAN.isAutoReconnectedContext;
   }

   public static void onScreenRender(Text title, ScreenHandler handler, List<Slot> slots) {
      CLEAN.onScreenRender(title, handler, slots);
      isAutoReconnectedContext = CLEAN.isAutoReconnectedContext;
   }

   public static boolean shouldForceForward() {
      return CLEAN.shouldForceForward();
   }

   public static void stopAll() {
      CLEAN.reset();
      isAutoReconnectedContext = false;
   }

   static {
      CLEAN.setOnFlowComplete(() -> {
         SearchAutomationController.start(-1);
         SearchAutomationController.forceMarketOpen();
      });
   }
}
