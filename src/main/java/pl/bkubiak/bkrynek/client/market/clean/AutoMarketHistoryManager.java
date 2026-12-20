package pl.bkubiak.bkrynek.client.market.clean;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;



public class AutoMarketHistoryManager {
   private static AutoMarketHistoryManager instance = new AutoMarketHistoryManager();
   private int boughtCount = 0;
   private int soldCount = 0;
   private int listedCount = 0;
   private double totalProfit = 0.0;
   private double totalSpent = 0.0;
   private double totalRevenue = 0.0;
   private double walletBalance = -1.0;
   private long startTime;
   private final List<AutoMarketHistoryManager.HistoryEntry> history = new CopyOnWriteArrayList<>();
   private final MinestarPacketRouter minestarPackets = new MinestarPacketRouter();

   public static String formatPrice(double value) {
      double absVal = Math.abs(value);
      String suffix = "";
      double displayVal = absVal;
      if (absVal >= 1.0E9) {
         displayVal /= 1.0E9;
         suffix = "MLD";
      } else if (absVal >= 1000000.0) {
         displayVal /= 1000000.0;
         suffix = "M";
      } else if (absVal >= 1000.0) {
         displayVal /= 1000.0;
         suffix = "K";
      }

      String formatted = String.format(Locale.US, "%.2f", displayVal);
      if (formatted.contains(".")) {
         formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
      }

      return (value < 0.0 ? "-" : "") + formatted + suffix;
   }

   public static double parsePrice(String raw) {
      if (raw != null && !raw.isEmpty()) {
         String clean = raw.trim().toLowerCase().replace(",", ".");
         clean = clean.replaceAll("[^0-9.kmld]", "");
         double multiplier = 1.0;
         if (clean.endsWith("mld")) {
            multiplier = 1.0E9;
            clean = clean.substring(0, clean.length() - 3);
         } else if (clean.endsWith("m")) {
            multiplier = 1000000.0;
            clean = clean.substring(0, clean.length() - 1);
         } else if (clean.endsWith("k")) {
            multiplier = 1000.0;
            clean = clean.substring(0, clean.length() - 1);
         }

         clean = clean.replaceAll("[^0-9.]", "");

         try {
            return Double.parseDouble(clean) * multiplier;
         } catch (Exception e) {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   public void addSnipeEntry(String name, double price, int count, ItemStack stack, String wallet) {
      this.addSnipeEntry(name, price, count, stack, wallet, true);
   }

   public void addSnipeEntry(String name, double price, int count, ItemStack stack, String wallet, boolean accountTransaction) {
      if (accountTransaction) {
         PurchaseLog.add(name, price, count, stack);
         this.incrementBought();
         this.addProfit(-price);
      }

      this.history.add(0, new AutoMarketHistoryManager.HistoryEntry(name, price, count, stack.copy(), wallet));
      if (this.history.size() > 5) {
         this.history.remove(this.history.size() - 1);
      }
   }

   public void handleMinestarPacket(Packet<?> packet, Object connection, double tax, Consumer<MinestarPacketRouter.Message> consumer) {
      this.minestarPackets.accept(packet, connection, message -> {
         MinestarMessages.Event event = message.event();
         if (event != null) {
            switch (event.kind()) {
               case PURCHASE:
                  this.incrementBought();
                  this.addProfit(-event.amount());
                  break;
               case LISTING:
                  this.incrementListed();
                  break;
               case SALE:
                  this.incrementSold();
                  this.decrementListed();
                  this.addProfit(event.proceeds(tax));
               case LIMIT:
            }
         }

         consumer.accept(message);
      });
   }

   public void onPacket(Packet<?> p) {
      if (p instanceof GameMessageS2CPacket packet) {
         double balance = ScoreboardUtility.parseBalanceLine(packet.content().getString());
         if (balance >= 0.0) {
            this.walletBalance = balance;
         }
      }
   }

   public AutoMarketHistoryManager() {
      instance = this;
      this.startTime = System.currentTimeMillis();
   }

   public List<AutoMarketHistoryManager.HistoryEntry> getHistory() {
      return this.history;
   }

   public static AutoMarketHistoryManager getInstance() {
      return instance;
   }

   public int getBoughtCount() {
      return this.boughtCount;
   }

   public int getSoldCount() {
      return this.soldCount;
   }

   public int getListedCount() {
      return this.listedCount;
   }

   public double getTotalProfit() {
      return this.totalProfit;
   }

   public double getWalletBalance() {
      if (MinecraftClient.getInstance().world == null) {
         return -1.0;
      }

      double current = ScoreboardUtility.getBalance();
      if (current >= 0.0) {
         this.walletBalance = current;
      }

      return this.walletBalance;
   }

   public void setWalletBalance(double walletBalance) {
      this.walletBalance = walletBalance;
   }

   public void addProfit(double amount) {
      if (Double.isFinite(amount)) {
         this.totalProfit += amount;
         if (amount < 0.0) {
            this.totalSpent -= amount;
         } else {
            this.totalRevenue += amount;
         }
      }
   }

   public double getTotalSpent() {
      return this.totalSpent;
   }

   public double getTotalRevenue() {
      return this.totalRevenue;
   }

   public void incrementBought() {
      this.boughtCount++;
   }

   public void incrementSold() {
      this.soldCount++;
   }

   public void incrementListed() {
      this.listedCount++;
   }

   public void decrementListed() {
      if (this.listedCount > 0) {
         this.listedCount--;
      }
   }

   public void resetStats() {
      this.boughtCount = 0;
      this.soldCount = 0;
      this.listedCount = 0;
      this.totalProfit = 0.0;
      this.totalSpent = 0.0;
      this.totalRevenue = 0.0;
      this.history.clear();
      this.startTime = System.currentTimeMillis();
      MarketNotifications.INSTANCE
         .addNotificationOther(NotificationType.SUCCESS, "Auto-Market", Localizator.translate("modules.notifications.auto_market.stats_reset"));
   }

   public long getStartTime() {
      return this.startTime;
   }

   public record HistoryEntry(String name, double price, int count, ItemStack stack, String wallet) {
   }
}
