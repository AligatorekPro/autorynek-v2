package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;



public final class MarketNotifications {
   public static final MarketNotifications INSTANCE = new MarketNotifications();

   public void addNotification(NotificationType type, String message) {
      this.addNotificationOther(type, "AutoMarket", message);
   }

   public void addNotificationOther(NotificationType type, String title, String message) {
      MinecraftClient mc = MinecraftClient.getInstance();
      mc.execute(() -> {
         if (mc.player != null) {
            mc.player.sendMessage(Text.literal(title + ": " + message), true);
         }
      });
   }
}
