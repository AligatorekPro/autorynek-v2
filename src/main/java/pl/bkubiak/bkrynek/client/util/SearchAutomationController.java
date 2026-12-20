package pl.bkubiak.bkrynek.client.util;

import pl.bkubiak.bkrynek.core.util.AutoPricer;
import pl.bkubiak.bkrynek.client.market.PriceScanner;
import pl.bkubiak.bkrynek.client.market.clean.PriceLookup;
import pl.bkubiak.bkrynek.client.market.clean.ExpiredCollector;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.keybinding.ToggleScanner;
import pl.bkubiak.bkrynek.client.market.CleanMarketEngine;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketController;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager;
import pl.bkubiak.bkrynek.client.market.clean.AutoSellController;
import pl.bkubiak.bkrynek.client.market.clean.ClientAsyncExecutor;
import pl.bkubiak.bkrynek.client.market.clean.ItemStackExtractor;
import pl.bkubiak.bkrynek.client.market.clean.MarketFeedback;
import pl.bkubiak.bkrynek.client.market.clean.MinestarMessages;
import pl.bkubiak.bkrynek.client.market.clean.ScoreboardUtility;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;



public final class SearchAutomationController {
   private static final AutoSellController SELL = new AutoSellController();
   private static final AutoMarketController BUY = new AutoMarketController(SELL);
   private static long lastSync;
   private static long generation;

   public static long generation() {
      return generation;
   }

   public static void forceMarketOpen() {
      BUY.forceMarketOpen();
   }

   private static ServerEntry profile() {
      return BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
   }

   private static int n(Integer n, int fallback) {
      return n == null ? fallback : n;
   }

   private static int fast(ServerEntry p, int value, int cap) {
      return !Boolean.FALSE.equals(p.fastMode) ? Math.min(value, cap) : value;
   }

   private static boolean yes(Boolean value) {
      return Boolean.TRUE.equals(value);
   }

   private static void sync() {
      ServerEntry p = profile();
      if (p != null) {
         BUY.setEntries(CleanMarketEngine.allEntries());
         BUY.setSumMode(!yes(p.unitMode));
         BUY.setLoreRegex(p.loreRegex);
         BUY.setLoreSellerRegex(p.loreSellerRegex);
         BUY.setMarketCommand(p.marketCommands != null && !p.marketCommands.isEmpty() ? p.marketCommands.getFirst() : "/ah");
         boolean special = yes(p.rapyMode) || yes(p.minestarMode);
         BUY.setRapyMode(yes(p.rapyMode));
         BUY.setMinestarMode(yes(p.minestarMode));
         BUY.setIgnoreMarketTitle(special || yes(p.ignoreMarketTitle));
         String address = BkRynekClient.getServerAddress().toLowerCase(Locale.ROOT);
         boolean anarchia = !special && (address.contains("anarchia.gg") || address.contains("anarchia.pl"));
         BUY.setIsAnarchia(anarchia);
         BUY.setSortingSlot(anarchia ? 53 : n(p.sortingSlot, -1));
         BUY.setNextPageSlot(anarchia ? 51 : n(p.marketNextPageSlot, 53));
         BUY.setSortingKeyword(anarchia ? "nowsze" : p.sortingKeyword);
         BUY.setAggressiveMode(anarchia || yes(p.aggressiveAnarchiaMode));
         BUY.setConfirmDelayMs(fast(p, n(p.marketConfirmDelayMs, 173), 40));
         BUY.setConfirmAttempts(n(p.confirmAttempts, 1));
         BUY.setRefreshDelayMs(fast(p, n(p.marketNextDelayMs, 77), 20));
         BUY.setRestartDelayMs(fast(p, n(p.marketRestartDelayMs, 1500), 200));
         BUY.setAutoScanMinutes(n(p.autoScanMinutes, 5));
         BUY.setAhLookup(!Boolean.FALSE.equals(p.ahLookup));
         BUY.setPageFlip(!Boolean.FALSE.equals(p.pageFlip));
         BUY.setFlipDelayMs(n(p.flipDelayMs, 50));
         AutoPricer.staleMs = n(p.apStaleMinutes, 120) * 60000L;
         AutoPricer.jumpPercent = n(p.apJumpPercent, 30);
         AutoPricer.jumpWindowMs = n(p.apJumpWindowMinutes, 600) * 60000L;
         BUY.setAutoPriceMinutes(n(p.apUpdateMinutes, 30));
         BUY.setAhLookupThreshold(n(p.ahLookupThreshold, 10000));
         BUY.setExpiredRelist(!Boolean.FALSE.equals(p.expiredRelist));
         BUY.setExpiredCheckMinutes(n(p.expiredCheckMinutes, 3));
         PriceLookup.setRelistPercent(n(p.relistDiscountPercent, 3));
         BUY.setRefreshSlot(n(p.refreshSlot, 51));
         BUY.setConfirmSlot(n(p.confirmSlot, 10));
         BUY.setConfirmItemName(p.confirmItemName);
         BUY.setCustomMarketTitle(p.marketGuiTitle);
         BUY.setMinestarSlots(n(p.minestarNextSlot, 53), n(p.minestarPrevSlot, 52));
         BUY.setScannerDebug(yes(p.debugScreenInfo));
         BUY.debugMode = yes(p.debugScreenInfo);
         String webhook = p.webhookUrl != null && !p.webhookUrl.isBlank() ? p.webhookUrl : BkRynekClient.serversConfig.discordWebhookUrl;
         BUY.setWebhookUrl(webhook);
         BUY.setWebhookScreenshot(yes(p.webhookScreenshot));
         SELL.setWebhookUrl(webhook);
         SELL.setAutoSellEnabled(yes(p.autoSellEnabled));
         SELL.setAutoRepairEnabled(yes(p.autoRepair));
         SELL.setRepairCommand(p.repairCommand);
         SELL.setMinestarSellMode(special);
         SELL.setMinestarConfirmationMode(yes(p.minestarMode));
         SELL.setSellIntervalMs((long)(p.sellInterval * 1000.0));
         SELL.setSellTaxPercent(p.sellTax);
         SELL.setSellCommandTemplate(p.sellCommand);
         SELL.setScanner(BUY.getScanner());
         lastSync = System.currentTimeMillis();
      }
   }

   public static void refreshSettings() {
      sync();
      BUY.notifyRegistryChanged();
      if (isActive() && profile() != null) {
         if (yes(profile().autoJump)) {
            AfkController.enable();
         } else {
            AfkController.disable();
         }
      }
   }

   public static void start(int pages) {
      sync();
      BUY.start();
      MinecraftClient mc = MinecraftClient.getInstance();
      ServerEntry p = profile();
      if (!(mc.currentScreen instanceof HandledScreen) && mc.player != null && p != null && !yes(p.rapyMode) && !yes(p.minestarMode)) {
         BUY.forceMarketOpen();
      }

      if (p != null && yes(p.autoJump)) {
         AfkController.enable();
      }

      ToggleScanner.scanningEnabled = true;
   }

   public static void cancel() {
      generation++;
      LobbyAutomationController.stopAll();
      ReconnectController.cancel();
      BUY.cancel();
      ToggleScanner.scanningEnabled = false;
      AfkController.disable();
   }

   public static void requestPriceScan() {
      MinecraftClient mc = MinecraftClient.getInstance();
      BUY.requestPriceScan();
      if (mc.player != null) {
         mc.player
            .sendMessage(
               Text.literal(
                  isActive()
                     ? "§eSkan cen: zaraz pełny skan rynku, ceny zaktualizują się po jego końcu"
                     : "§eBot wyłączony - ceny zaktualizują się przy pierwszym skanie po włączeniu (Start)"
               ),
               false
            );
      }
   }

   public static boolean isActive() {
      return BUY.isActive();
   }

   public static boolean isInsideConfirmScreen() {
      return BUY.isInsideConfirmScreen();
   }

   public static void onScreenRender(Text title, ScreenHandler handler, List<Slot> slots) {
      if (!PriceScanner.onScreenRender(title, handler, slots) && !ExpiredCollector.onScreenRender(BUY, title, handler, slots)) {
         BUY.onScreenRender(title, handler, slots);
      }
   }

   public static boolean isMinestarMode() {
      ServerEntry p = profile();
      return p != null && yes(p.minestarMode);
   }

   public static void onServerPacket(Packet<?> packet, Object connection) {
      MinecraftClient mc = MinecraftClient.getInstance();
      mc.execute(() -> {
         if (connection == mc.getNetworkHandler() && connection != null && isMinestarMode()) {
            sync();
            AutoMarketHistoryManager history = AutoMarketHistoryManager.getInstance();
            history.onPacket(packet);
            history.handleMinestarPacket(packet, connection, profile().sellTax, message -> {
               SELL.onMinestarEvent(message.event());
               if (message.chat()) {
                  BUY.onMinestarChatMessage(message.text(), message.event());
               }
            });
         }
      });
   }

   public static void onChatMessage(Text text, boolean overlay) {
      if (!isMinestarMode()) {
         if (text != null && !MarketFeedback.isLocal(text.getString())) {
            AutoMarketHistoryManager.getInstance().onPacket(new GameMessageS2CPacket(text, overlay));
            BUY.onChatMessage(text, overlay);
         }
      }
   }

   public static void onTitleMessage(Text text) {
      if (text != null) {
         if (isMinestarMode()) {
            MinestarMessages.Event event = MinestarMessages.parse(text.getString());
            if (event != null && event.kind() == MinestarMessages.Kind.LIMIT) {
               sync();
               SELL.onMinestarEvent(event);
            }
         } else {
            String clean = ItemStackExtractor.toReadablePlain(text).trim().toLowerCase(Locale.ROOT);
            if (!clean.isEmpty()) {
               SELL.onTitleMessage(clean);
               BUY.onTitleMessage(clean);
            }
         }
      }
   }

   public static void onTick() {
      if (BkRynekClient.serversConfig != null) {
         if (System.currentTimeMillis() - lastSync > 500L) {
            sync();
         }

         BUY.onTick();
      }
   }

   public static void onScreenClosed() {
      BUY.onScreenClosed();
   }

   public static void restartScan(long now, int delay, boolean hard) {
      BUY.restartScan(now, delay, hard);
   }

   public static void resetSessionStats() {
      BUY.resetSessionStats();
      SELL.resetSessionStats();
   }

   public static void shutdown() {
      BUY.shutdown();
      ClientAsyncExecutor.shutdown();
   }

   public static boolean isItemFailed(int slot) {
      return false;
   }

   public static void sendFeedback(String message, int color) {
      BUY.sendFeedback(message);
   }

   public static long getMarketContinuousOpenTime() {
      return BUY.getMarketContinuousOpenTime();
   }

   public static int getSessionBought() {
      return BUY.getSessionBought();
   }

   public static int getSessionSold() {
      return AutoMarketHistoryManager.getInstance().getSoldCount();
   }

   public static int getSessionListed() {
      return AutoMarketHistoryManager.getInstance().getListedCount();
   }

   public static double getSessionProfit() {
      return BUY.getSessionProfit();
   }

   public static double getCurrentBalance() {
      return ScoreboardUtility.getBalance();
   }

   public static long getSessionStartTime() {
      return BUY.getSessionStartTime();
   }

   public static String getLastKnownItem() {
      return BUY.getLastKnownItem();
   }

   public static String getLastKnownPrice() {
      return BUY.getLastKnownPrice();
   }

   public static String speedRow() {
      return BUY.speedText();
   }

   public static String getCurrentStatus() {
      return BUY.getCurrentStatus();
   }

   public static List<SearchAutomationController.SnipeEntry> getSnipeHistory() {
      return BUY.getSnipeHistory().stream().map(SearchAutomationController.SnipeEntry::new).toList();
   }

   static {
      BUY.setPauseGate(AfkController::busy);
   }

   public static class SnipeEntry {
      public final String name;
      public final double price;
      public final int count;
      public final long timestamp;

      SnipeEntry(AutoMarketController.SnipeEntry e) {
         this.name = e.name;
         this.price = e.price;
         this.count = e.count;
         this.timestamp = e.timestamp;
      }
   }
}
