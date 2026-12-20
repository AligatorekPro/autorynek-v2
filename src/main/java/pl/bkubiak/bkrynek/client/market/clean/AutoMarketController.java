package pl.bkubiak.bkrynek.client.market.clean;

import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.client.market.PriceScanner;
import pl.bkubiak.bkrynek.client.market.CleanMarketEngine;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.text.Normalizer.Form;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.slf4j.LoggerFactory;
import pl.bkubiak.bkrynek.client.mixin.ScreenHandlerAccessor;



public final class AutoMarketController {
   private static final Pattern PAGE_PATTERN = Pattern.compile("(\\d+)/(\\d+)");
   private static final long MODE_FIRST_SCAN_WINDOW_MS = 220L;
   private volatile boolean sumMode;
   public volatile boolean debugMode = false;
   private long lastDebugMs = 0L;
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(2, r -> {
      Thread t = new Thread(r, "automarket-scheduler");
      t.setDaemon(true);
      return t;
   });
   private ScheduledFuture<?> SCAN_FUTURE = null;
   private volatile boolean active = false;
   private volatile boolean buyingItem = false;
   private volatile boolean purchasePending = false;
   private volatile boolean isRestarting = false;
   private volatile boolean isInsideConfirmScreen = false;
   private volatile long refreshBlockedUntil = 0L;
   private volatile boolean isAnarchia = false;
   private volatile boolean aggressiveMode = false;
   private volatile long purchaseSucceededUntil = 0L;
   private final AtomicBoolean buyLock = new AtomicBoolean(false);
   private final AtomicLong purchaseGeneration = new AtomicLong();
   private long buyingStartTime = 0L;
   private String startBuyTitle = "";
   private volatile long lastActionMs;
   private volatile long lastClickMs;
   private String lastPageSignature = "";
   private boolean waitingForConfirmMsg = false;
   private int confirmClickCount = 0;
   private String lastMatchedItemName = "";
   private String lastMatchedPrice = "";
   private double lastMatchedPriceDouble = 0.0;
   private int lastMatchedSlotId = -1;
   private int lastMatchedAmount = 0;
   private String lastMatchedLore = "";
   private String lastMatchedEnchants = "";
   private String webhookUrl = "";
   private volatile boolean webhookScreenshot = false;
   private String customMarketTitle = "";
   private volatile boolean ignoreMarketTitle = false;
   private volatile boolean minestarMode = false;
   private volatile boolean rapyMode = false;
   private volatile int minestarNextSlot = 53;
   private volatile int minestarPrevSlot = 52;
   private boolean minestarOnNextPage = true;
   private long marketFirstSeenTime = 0L;
   private long marketContinuousOpenTime = 0L;
   private boolean marketDetectedLogged = false;
   private long lastSyncId = -1L;
   private int lastSyncIdWhenBought = -1;
   private int cachedMarketItemCount = 0;
   private int cachedConfirmSlotFound = -1;
   private long cachedSlotAnalysisSyncId = -2L;
   private long screenFirstSeenTime = 0L;
   private boolean sortingConfirmed = false;
   public long sortingPauseUntil = 0L;
   private boolean waitingForMarketOpen = false;
   private int openAttemptsLeft = 0;
   private long lastOpenAttemptMs = 0L;
   private long stuckInConfirmStartTime = 0L;
   private long lastFrozenCheckMs = 0L;
   private String idleMarketSignature = "";
   private long idleMarketSinceMs = 0L;
   private long lastIdleMarketResetMs = 0L;
   private static final long IDLE_MARKET_RESET_MS = 10000L;
   private long restartStartTime = 0L;
   private int extraRestartDelay = 0;
   private volatile long initialScanPauseUntil = 0L;
   private volatile long modeFirstScanWindowUntil = 0L;
   private final Map<Integer, Long> purchasedCache = new ConcurrentHashMap<>();
   private int consecutivePurchaseFailures = 0;
   private final Map<String, Long> tooExpensiveCache = new ConcurrentHashMap<>();
   private final Map<Integer, Long> invalidSlots = new ConcurrentHashMap<>();
   private final Set<Integer> currentMatches = ConcurrentHashMap.newKeySet();
   private ItemStack lastMatchedItemStack = ItemStack.EMPTY;
   private String lastKnownItem = "None";
   private String lastKnownPrice = "---";
   private final List<AutoMarketController.SnipeEntry> snipeHistory = new ArrayList<>();
   private volatile boolean isThreadedBuyActive = false;
   private volatile boolean isThreadedInitialClickActive = false;
   private String confirmItemName = "";
   private volatile String marketCommand = "/rynek";
   private volatile int sortingSlot = 53;
   private volatile int nextPageSlot = 51;
   private volatile int refreshSlot = 0;
   private volatile int confirmSlot = 11;
   private final AutoSellController autoSellController;
   private final AutoMarketScanner scanner;
   private volatile List<PriceEntry> entries = new ArrayList<>();
   private volatile Map<String, List<PriceEntry>> entryMap = new HashMap<>();
   private volatile int refreshDelayMs = 25;
   private volatile int confirmDelayMs = 50;
   private volatile int restartDelayMs = 800;
   private volatile int confirmAttempts = 5;
   private volatile int autoScanMinutes = 0;
   private volatile boolean fullScanActive = false;
   private volatile long fullScanStartMs = 0L;
   private volatile long lastFullScanMs = 0L;
   private volatile int fullScanFails = 0;
   private volatile int fullScanPages = 0;
   private volatile long fullScanStatMs = 0L;
   private volatile int autoPriceMinutes = 30;
   private volatile boolean forcePriceUpdate = false;
   private volatile long lastPriceUpdateMs = 0L;
   private volatile boolean ahLookupEnabled = true;
   private volatile boolean pageFlip = true;
   private volatile int flipDelayMs = 50;
   private volatile int flipPage = 1;
   private volatile int flipAwaitPage = -1;
   private volatile long flipClickMs = 0L;
   private volatile double ahLookupThreshold = 10000.0;
   private volatile boolean lookupActive = false;
   private volatile boolean lookupDirty = false;
   private PriceLookup.Request lookupReq = null;
   private int lookupStage = 0;
   private int lookupClicks = 0;
   private int lookupFix = 0;
   private int lookupSyncBefore = -1;
   private int lookupPages = 0;
   private long lookupNextMs = 0L;
   private long lookupStartMs = 0L;
   private volatile long lastPageTimeMs = 0L;
   private volatile long lastPageDurationMs = 0L;
   private volatile long pagesWindowStartMs = 0L;
   private volatile int pagesWindowCount = 0;
   private volatile double pagesPerSecond = 0.0;
   private volatile long lastRefreshTimeMs = 0L;
   private volatile long lastRefreshDurationMs = 0L;
   private volatile long refreshWindowStartMs = 0L;
   private volatile int refreshWindowCount = 0;
   private volatile double refreshPerSecond = 0.0;
   private volatile String sortingKeyword = "najnowsz";
   private volatile long priceVersion = 0L;
   private boolean processingChatMessage;
   private BooleanSupplier pauseGate = () -> false;

   public void setSumMode(boolean value) {
      this.sumMode = value;
   }

   public long getMarketContinuousOpenTime() {
      return this.marketContinuousOpenTime;
   }

   public void setScannerDebug(boolean enabled) {
      if (this.scanner != null) {
         this.scanner.debugMatch = enabled;
      }
   }

   public void setLoreRegex(String regex) {
      if (this.scanner != null) {
         this.scanner.setLoreRegex(regex);
      }
   }

   public void setLoreSellerRegex(String regex) {
      if (this.scanner != null) {
         this.scanner.setLoreSellerRegex(regex);
      }
   }

   public Set<Integer> getCurrentMatches() {
      return this.currentMatches;
   }

   public List<PriceEntry> getEntries() {
      return this.entries;
   }

   public Map<String, List<PriceEntry>> getEntryMap() {
      return this.entryMap;
   }

   public AutoMarketController(AutoSellController autoSellController) {
      this.autoSellController = autoSellController;
      this.scanner = new AutoMarketScanner();
      this.autoSellController.setController(this);
   }

   public void notifyRegistryChanged() {
      this.priceVersion++;
   }

   public long getPriceVersion() {
      return this.priceVersion;
   }

   public AutoMarketScanner getScanner() {
      return this.scanner;
   }

   public void setEntries(List<PriceEntry> entries) {
      this.entries = entries;
      Map<String, List<PriceEntry>> map = new HashMap<>();
      if (entries != null) {
         for (PriceEntry e : entries) {
            String mat = e.getMaterial() != null && !e.getMaterial().isBlank() ? e.getMaterial().toLowerCase(Locale.ROOT) : "*";
            if (mat.startsWith("minecraft:")) {
               mat = mat.substring("minecraft:".length());
            }

            map.computeIfAbsent(mat, k -> new ArrayList<>()).add(e);
         }
      }

      this.entryMap = map;
   }

   public void setAggressiveMode(boolean v) {
      this.aggressiveMode = v && !this.isSortingDisabledForMode();
   }

   public void setMarketCommand(String v) {
      this.marketCommand = v;
   }

   public void setSortingKeyword(String v) {
      if (!this.rapyMode) {
         this.sortingKeyword = v;
      }
   }

   public void setIsAnarchia(boolean v) {
      this.isAnarchia = v;
      if (v && !this.isSortingDisabledForMode()) {
         this.aggressiveMode = true;
         this.sortingKeyword = "nowsze";
      }
   }

   public void setSortingSlot(int v) {
      if (!this.rapyMode) {
         this.sortingSlot = v;
      }
   }

   public void setNextPageSlot(int v) {
      this.nextPageSlot = v;
   }

   public void setConfirmDelayMs(int v) {
      this.confirmDelayMs = v;
   }

   public void setConfirmAttempts(int v) {
      this.confirmAttempts = v;
   }

   public void setAutoScanMinutes(int v) {
      this.autoScanMinutes = Math.max(0, v);
   }

   private void recordPurchaseCost(ItemStack stack, double totalPrice, int amount) {
      if (stack != null && !stack.isEmpty() && amount > 0 && totalPrice > 0.0 && this.entries != null) {
         String query = this.ahLookupEnabled && this.isAnarchia && totalPrice >= this.ahLookupThreshold
            ? net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getPath()
            : null;

         for (PriceEntry e : this.entries) {
            if (this.scanner.matchesForSell(stack, e)) {
               PurchaseCost.record(e, totalPrice / amount);
               PurchaseLog.tagLatest(MarketReference.key(e));
               if (query != null && e.isSellDynamic()) {
                  PriceLookup.enqueue(e, query);
               }
            }
         }
      }
   }

   public boolean isIdleForExpired() {
      return !this.buyingItem && !this.purchasePending && !this.isRestarting && !this.lookupActive && !this.fullScanActive;
   }

   public void keepAlive() {
      long n = System.currentTimeMillis();
      this.lastActionMs = n;
      this.lastClickMs = n;
   }

   public void requestRestart() {
      this.restartScan(System.currentTimeMillis());
   }

   public void markRelistFor(ItemStack stack) {
      if (stack != null && !stack.isEmpty() && this.entries != null) {
         for (PriceEntry e : this.entries) {
            if (this.scanner.matchesForSell(stack, e)) {
               PriceLookup.markRelist(e);
            }
         }
      }
   }

   public void notifyExpired(int count) {
      this.sendFeedback("§aOdebrano wygasłe przedmioty (" + count + ") - wystawiam ponownie ze zniżką");
   }

   public void setExpiredRelist(boolean v) {
      ExpiredCollector.setEnabled(v);
   }

   public void setExpiredCheckMinutes(int minutes) {
      ExpiredCollector.setMinutes(minutes);
   }

   public void setPageFlip(boolean v) {
      this.pageFlip = v;
   }

   public void setFlipDelayMs(int v) {
      this.flipDelayMs = Math.max(10, v);
   }

   public void setAhLookup(boolean v) {
      this.ahLookupEnabled = v;
   }

   public void setAhLookupThreshold(double v) {
      this.ahLookupThreshold = Math.max(0.0, v);
   }

   private String underlinedLine(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return null;
      }

      LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.LORE);
      if (lore == null || lore.lines() == null) {
         return null;
      }

      for (Text line : lore.lines()) {
         java.util.Optional<String> r = line.<String>visit(
            (style, str) -> style.isUnderlined() && str.trim().length() > 2 && Character.isLetter(str.trim().charAt(0))
               ? java.util.Optional.of(str.trim())
               : java.util.Optional.empty(),
            Style.EMPTY
         );
         if (r.isPresent()) {
            return r.get();
         }
      }

      return null;
   }

   private boolean tryStartLookup(long now) {
      if (this.lookupActive || this.fullScanActive || this.buyingItem || this.purchasePending || this.isRestarting || !this.isAnarchia) {
         return false;
      } else if (this.lookupDirty) {
         this.lookupReq = null;
         this.lookupActive = true;
         this.lookupStage = 8;
         this.lookupClicks = 0;
         this.lookupNextMs = now;
         this.lookupStartMs = now;
         return true;
      } else if (!this.ahLookupEnabled) {
         return false;
      } else {
         PriceLookup.Request r = PriceLookup.peek();
         if (r == null) {
            return false;
         } else {
            r.attempts++;
            this.lookupReq = r;
            this.lookupActive = true;
            this.lookupStage = 0;
            this.lookupClicks = 0;
            this.lookupFix = 0;
            this.lookupPages = 0;
            this.lookupStartMs = now;
            this.lookupNextMs = now + 150L;
            this.sendFeedback("§eSprawdzam cenę: §f/ah " + r.query);
            return true;
         }
      }
   }

   private void abortLookup(long now, boolean keepRequest) {
      MarketReference.endLookup();
      if (!keepRequest && this.lookupReq != null) {
         PriceLookup.done(this.lookupReq);
      }

      this.lookupReq = null;
      this.lookupActive = false;
      this.lookupDirty = true;
   }

   private void finishLookup(long now) {
      PriceLookup.Request req = this.lookupReq;
      double price = MarketReference.endLookup();
      if (req != null) {
         PriceLookup.done(req);
         if (price > 0.0) {
            this.sendFeedback("§aCena w /ah: §f" + formatPrice(price) + " §7za sztukę");
         } else {
            this.sendFeedback("§7Nie znaleziono w /ah - biorę cenę ze skanu");
         }
      }

      this.lookupStage = 8;
      this.lookupClicks = 0;
      this.lookupNextMs = now + 200L;
      this.lookupDirty = true;
   }

   private void handleLookup(ScreenHandler handler, long now) {
      if (this.lookupStage < 8
         && (this.buyingItem || this.purchasePending || this.isRestarting || now - this.lookupStartMs > 30000L)) {
         this.abortLookup(now, this.buyingItem || this.purchasePending);
      } else if (this.lookupStage == 8 && (this.buyingItem || this.purchasePending)) {
      } else if (now >= this.lookupNextMs) {
         PriceLookup.Request req = this.lookupReq;
         if (req == null && this.lookupStage != 8) {
            this.abortLookup(now, false);
         } else {
            switch (this.lookupStage) {
               case 0:
                  if (this.mc.getNetworkHandler() != null) {
                     this.lookupSyncBefore = handler.syncId;
                     this.mc.getNetworkHandler().sendChatCommand("ah " + req.query);
                     this.lookupStage = 1;
                     this.lookupNextMs = now + 500L;
                  } else {
                     this.abortLookup(now, false);
                  }
                  break;
               case 1:
                  if (handler.syncId != this.lookupSyncBefore || now - this.lookupStartMs > 2500L) {
                     this.lookupStage = 3;
                     this.lookupFix = 0;
                     this.lookupNextMs = now + 500L;
                  }
                  break;
               case 3: {
                  String cur = this.underlinedLine(handler.getSlot(this.sortingSlot).getStack());
                  if (cur != null && AhCategories.norm(cur).contains("najnizszej")) {
                     this.lookupStage = 4;
                     this.lookupNextMs = now + 500L;
                  } else if (this.lookupFix < 8) {
                     this.lookupFix++;
                     this.clickSlot(handler, this.sortingSlot, 1);
                     this.lookupNextMs = now + 300L;
                  } else {
                     this.sendFeedback("§cNie udało się ustawić sortowania - biorę cenę ze skanu");
                     this.finishLookup(now);
                  }
                  break;
               }
               case 4:
                  MarketReference.beginLookup(req.entry);
                  this.lookupStage = 5;
                  this.lookupPages = 0;
                  this.lookupNextMs = now + 700L;
                  break;
               case 5:
                  if (!MarketReference.lookupFound() && this.lookupPages < 4) {
                     this.clickSlot(handler, 50, 0);
                     this.lookupPages++;
                     this.lookupNextMs = now + 600L;
                  } else {
                     this.finishLookup(now);
                  }
                  break;
               case 8:
                  this.lookupDirty = false;
                  this.lookupActive = false;
                  this.lookupReq = null;
                  if (this.mc.player != null) {
                     this.mc.player.closeHandledScreen();
                  }

                  this.sortingConfirmed = false;
                  this.sortingPauseUntil = 0L;
                  this.restartScan(now);
                  break;
               default:
                  this.lookupActive = false;
                  this.lookupDirty = false;
            }
         }
      }
   }

   private void recordPage(long now) {
      long last = this.lastPageTimeMs;
      if (last > 0L && now - last < 5000L) {
         this.lastPageDurationMs = now - last;
      }

      this.lastPageTimeMs = now;
      if (this.fullScanActive) {
         this.fullScanPages++;
      }

      this.pagesWindowCount++;
      if (this.pagesWindowStartMs == 0L) {
         this.pagesWindowStartMs = now;
      } else if (now - this.pagesWindowStartMs >= 1000L) {
         this.pagesPerSecond = this.pagesWindowCount * 1000.0 / (now - this.pagesWindowStartMs);
         this.pagesWindowCount = 0;
         this.pagesWindowStartMs = now;
      }
   }

   private void recordRefresh(long now) {
      long last = this.lastRefreshTimeMs;
      if (last > 0L && now - last < 5000L) {
         this.lastRefreshDurationMs = now - last;
      }

      this.lastRefreshTimeMs = now;
      this.refreshWindowCount++;
      if (this.refreshWindowStartMs == 0L) {
         this.refreshWindowStartMs = now;
      } else if (now - this.refreshWindowStartMs >= 1000L) {
         this.refreshPerSecond = this.refreshWindowCount * 1000.0 / (now - this.refreshWindowStartMs);
         this.refreshWindowCount = 0;
         this.refreshWindowStartMs = now;
      }
   }

   /** Tekst na HUD: ms skanowania i liczba stron (albo odswiezen) na sekunde, jak w Rynku. */
   public String speedText() {
      long now = System.currentTimeMillis();
      if (this.fullScanActive) {
         double pps = now - this.lastPageTimeMs > 2000L ? 0.0 : this.pagesPerSecond;
         return String.format("Skan: %d ms/str · %.1f str/s", this.lastPageDurationMs, pps);
      } else if (this.lastRefreshTimeMs > 0L || this.lastPageTimeMs > 0L) {
         boolean pages = this.lastPageTimeMs > this.lastRefreshTimeMs;
         long ms = pages ? this.lastPageDurationMs : this.lastRefreshDurationMs;
         double rate = pages ? this.pagesPerSecond : this.refreshPerSecond;
         long lastT = pages ? this.lastPageTimeMs : this.lastRefreshTimeMs;
         if (now - lastT > 2000L) {
            rate = 0.0;
         }

         return String.format("%s: %d ms · %.1f/s", pages ? "Strony" : "Skanuje", ms, rate);
      } else {
         return null;
      }
   }

   public void setAutoPriceMinutes(int v) {
      this.autoPriceMinutes = Math.max(1, v);
   }

   public void requestPriceScan() {
      this.forcePriceUpdate = true;
      this.lastFullScanMs = 0L;
   }

   private boolean wantsAutoPrices() {
      java.util.List<PriceEntry> list = this.entries;
      if (list == null) {
         return false;
      }

      for (PriceEntry e : list) {
         if (e.isApAuto() && !e.isApLocked()) {
            return true;
         }
      }

      return false;
   }

   /** Co autoPriceMinutes (np. co 6. skan przy skanie co 5 min) przelicza ceny autocen z danych ze skanu. */
   private void maybeApplyAutoPrices(long now) {
      if (this.wantsAutoPrices()
         && (this.forcePriceUpdate || this.lastPriceUpdateMs == 0L || now - this.lastPriceUpdateMs >= this.autoPriceMinutes * 60000L - 60000L)) {
         this.applyAutoPrices(now);
      }
   }

   private void applyAutoPrices(long now) {
      java.util.List<PriceEntry> src = this.entries;
      if (src != null) {
         String profile = ClientPriceListManager.getActiveProfile();
         pl.bkubiak.bkrynek.core.config.ServerEntry p = BkRynekClient.findServerEntryByProfile(profile);
         boolean profileUnit = p != null && Boolean.TRUE.equals(p.unitMode);
         int updated = 0;
         int noData = 0;
         int jumped = 0;

         for (PriceEntry e : new java.util.ArrayList<>(src)) {
            if (e.isApAuto() && !e.isApLocked()) {
               pl.bkubiak.bkrynek.core.config.PriceEntry core = CleanMarketEngine.original(e);
               double ref = MarketReference.referencePrice(e);
               if (core != null && !(ref <= 0.0)) {
                  if (PriceScanner.applyRef(core, ref, profileUnit, now)) {
                     updated++;
                  } else {
                     jumped++;
                  }
               } else {
                  noData++;
               }
            }
         }

         this.forcePriceUpdate = false;
         this.lastPriceUpdateMs = now;
         if (updated > 0) {
            try {
               ClientPriceListManager.addProfile(profile, ClientPriceListManager.getPriceListForProfile(profile));
               ClientPriceListManager.syncMemoryToConfig(BkRynekClient.serversConfig);
               ConfigLoader.saveAllConfigs(BkRynekClient.serversConfig);
               SearchAutomationController.refreshSettings();
            } catch (Exception ignored) {
            }
         }

         this.sendFeedback("§aAutoceny: zaktualizowano " + updated + ", bez danych " + noData + (jumped > 0 ? ", duży skok ceny " + jumped : ""));
      }
   }

   private boolean wantsReferenceScan() {
      List<PriceEntry> list = this.entries;
      if (list == null) {
         return false;
      }

      for (PriceEntry e : list) {
         if (e.isBuyEnabled() && (e.getBelowMarketAmount() > 0.0 || e.isSellDynamic())) {
            return true;
         }
      }

      return false;
   }

   private void tickAutoScan(long now) {
      if (this.fullScanActive) {
         if (now - this.fullScanStartMs > 300000L || !this.wantsReferenceScan()) {
            this.finishFullScan(now);
         }
      } else if ((this.autoScanMinutes > 0 || this.forcePriceUpdate)
         && !this.isSortingDisabledForMode()
         && this.wantsReferenceScan()
         && !this.buyingItem
         && !this.purchasePending
         && !this.isRestarting
         && !this.lookupActive
         && now - this.lastFullScanMs >= this.autoScanMinutes * 60000L) {
         this.fullScanActive = true;
         this.fullScanStartMs = now;
         this.fullScanStatMs = now;
         this.fullScanPages = 0;
         MarketReference.beginCycle();
         this.sendFeedback("§eAuto-skan: odświeżam ceny rynkowe...");
      }
   }

   private void finishFullScan(long now) {
      this.fullScanActive = false;
      this.fullScanFails = 0;
      this.lastFullScanMs = now;
      MarketReference.finishCycle();
      if (this.fullScanPages > 0) {
         int pages = this.fullScanPages;
         double sec = Math.max(0.001, (now - this.fullScanStatMs) / 1000.0);
         int total = 0;
         int have = 0;
         java.util.List<PriceEntry> src = this.entries;
         if (src != null) {
            for (PriceEntry e : src) {
               if (e.isApAuto() || e.isBuyEnabled() && (e.getBelowMarketAmount() > 0.0 || e.isSellDynamic())) {
                  total++;
                  if (MarketReference.referencePrice(e) > 0.0) {
                     have++;
                  }
               }
            }
         }

         this.sendFeedback(String.format("§7Auto-skan: %d stron w %.0f s (%.1f str/s)%s", pages, sec, pages / sec, total > 0 ? ", ceny rynkowe " + have + "/" + total : ""));
         this.fullScanPages = 0;
      }
   }

   public void setRefreshDelayMs(int v) {
      this.refreshDelayMs = v;
   }

   public void setRestartDelayMs(int v) {
      this.restartDelayMs = v;
   }

   public void setCustomMarketTitle(String v) {
      this.customMarketTitle = v;
   }

   public void setIgnoreMarketTitle(boolean v) {
      this.ignoreMarketTitle = (this.minestarMode || this.rapyMode) && v;
   }

   public void setMinestarMode(boolean v) {
      if (this.minestarMode != v) {
         this.minestarOnNextPage = true;
         this.lastPageSignature = "";
      }

      this.minestarMode = v;
      this.ignoreMarketTitle = this.minestarMode || this.rapyMode;
      if (v) {
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
      }
   }

   public void setRapyMode(boolean v) {
      if (this.rapyMode != v) {
         this.lastPageSignature = "";
      }

      this.rapyMode = v;
      this.ignoreMarketTitle = this.minestarMode || this.rapyMode;
      if (v) {
         this.aggressiveMode = false;
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
      }
   }

   private boolean isSortingDisabledForMode() {
      return this.minestarMode || this.rapyMode;
   }

   public void setMinestarSlots(int nextSlot, int prevSlot) {
      this.minestarNextSlot = nextSlot;
      this.minestarPrevSlot = prevSlot;
   }

   public void setConfirmSlot(int v) {
      this.confirmSlot = v;
   }

   public void setRefreshSlot(int v) {
      this.refreshSlot = v;
   }

   public void setWebhookUrl(String v) {
      this.webhookUrl = v;
   }

   public void setWebhookScreenshot(boolean v) {
      this.webhookScreenshot = v;
   }

   public void setConfirmItemName(String v) {
      this.confirmItemName = v;
   }

   public boolean isActive() {
      return this.active;
   }

   public boolean isBuyingItem() {
      return this.buyingItem;
   }

   public boolean isInsideConfirmScreen() {
      return this.isInsideConfirmScreen;
   }

   public int getSessionBought() {
      return AutoMarketHistoryManager.getInstance().getBoughtCount();
   }

   public double getSessionProfit() {
      return AutoMarketHistoryManager.getInstance().getTotalProfit();
   }

   public long getSessionStartTime() {
      return AutoMarketHistoryManager.getInstance().getStartTime();
   }

   public String getLastKnownItem() {
      return this.lastKnownItem;
   }

   public String getLastKnownPrice() {
      return this.lastKnownPrice;
   }

   public List<AutoMarketController.SnipeEntry> getSnipeHistory() {
      return this.snipeHistory;
   }

   public String getCurrentStatus() {
      return this.active ? (this.buyingItem ? "§eBUYING" : "§aSCANNING") : "§7IDLE";
   }

   public void start() {
      this.fullScanActive = false;
      this.lastFullScanMs = 0L;
      this.reset();
      if (this.autoSellController != null) {
         this.autoSellController.reset();
      }

      if (this.isSortingDisabledForMode()) {
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
         this.initialScanPauseUntil = 0L;
      }

      this.active = true;
      this.sendFeedback(
         "§aSkaner uruchomiony! Tryb: " + (this.rapyMode ? "Rapy" : (this.minestarMode ? "Minestar" : (this.aggressiveMode ? "Anarchia" : "Standardowy")))
      );
   }

   public void cancel() {
      if (this.active) {
         this.active = false;
      }

      this.stopThreadedScanner();
      this.reset();
      if (this.autoSellController != null) {
         this.autoSellController.reset();
      }
   }

   public void onScreenRender(Text title, ScreenHandler handler, List<Slot> slots) {
      if (this.active && this.mc.player != null && this.mc.currentScreen != null) {
         if (slots != null && handler != null) {
            long now = System.currentTimeMillis();
            String currentTitle = title.getString().toLowerCase();
            int syncId = handler.syncId;
            boolean titleIsMarket = currentTitle.contains("rynek")
               || currentTitle.contains("aukcj")
               || currentTitle.contains("auction")
               || currentTitle.contains("itemy")
               || currentTitle.contains("aukcje")
               || currentTitle.contains("aukcja")
               || !this.customMarketTitle.isEmpty() && currentTitle.contains(this.customMarketTitle.toLowerCase());
            if (titleIsMarket) {
               Matcher pageMatcher = PAGE_PATTERN.matcher(currentTitle);
               if (pageMatcher.find()) {
                  try {
                     this.flipPage = Integer.parseInt(pageMatcher.group(1));
                  } catch (Exception ignored) {
                  }
               }
            }
            int marketItemCount;
            int confirmSlotFound;
            if (syncId == this.cachedSlotAnalysisSyncId) {
               marketItemCount = this.cachedMarketItemCount;
               confirmSlotFound = this.cachedConfirmSlotFound;
            } else {
               marketItemCount = 0;
               confirmSlotFound = -1;

               for (int i = 0; i < Math.min(slots.size(), 54); i++) {
                  boolean needSeller = marketItemCount < 5;
                  boolean needConfirm = confirmSlotFound == -1;
                  if (!needSeller && !needConfirm) {
                     break;
                  }

                  Slot s = slots.get(i);
                  if (s != null && s.hasStack()) {
                     long invalidUntil = this.invalidSlots.getOrDefault(i, 0L);
                     if (now >= invalidUntil) {
                        ItemStack stack = s.getStack();
                        String name = stack.getName().getString().toLowerCase();

                        List<Text> tooltip;
                        try {
                           tooltip = stack.getTooltip(TooltipContext.DEFAULT, null, TooltipType.BASIC);
                        } catch (Exception ignored) {
                           continue;
                        }

                        boolean hasSellerLore = false;
                        boolean hasPriceLore = false;
                        if (needSeller || needConfirm) {
                           for (Text t : tooltip) {
                              String line = t.getString().toLowerCase();
                              if (line.contains("wystawi") || line.contains("seller")) {
                                 hasSellerLore = true;
                              }

                              if (line.contains("cena")
                                 || line.contains("koszt")
                                 || line.contains("$")
                                 || line.contains("waluta")
                                 || line.contains("monet")
                                 || line.contains("kredyt")
                                 || line.contains("price")) {
                                 hasPriceLore = true;
                              }

                              if (hasSellerLore && hasPriceLore) {
                                 break;
                              }
                           }
                        }

                        if (needSeller && hasSellerLore) {
                           marketItemCount++;
                        }

                        if (needConfirm && !hasSellerLore) {
                           boolean isConfirm = this.confirmItemName != null && !this.confirmItemName.isEmpty()
                              ? name.contains(this.confirmItemName.toLowerCase())
                              : name.contains("potwierdz")
                                 || name.contains("potwierdź")
                                 || name.contains("confirm")
                                 || name.contains("zakup produkt")
                                 || name.contains("potwierdzanie")
                                 || name.contains("na pewno")
                                 || name.contains("sure")
                                 || currentTitle.contains("zakup") && name.contains("produkt");
                           boolean isCancelOnly = !isConfirm && (name.contains("anuluj") || name.contains("cancel"));
                           if (isConfirm) {
                              confirmSlotFound = i;
                           } else if (isCancelOnly && confirmSlotFound == -1) {
                              confirmSlotFound = -2;
                           }
                        }
                     }
                  }
               }

               this.cachedMarketItemCount = marketItemCount;
               this.cachedConfirmSlotFound = confirmSlotFound;
               this.cachedSlotAnalysisSyncId = syncId;
            }

            boolean confirmKeywords = confirmSlotFound >= 0
               || confirmSlotFound == -2
               || currentTitle.contains("na pewno")
               || currentTitle.contains("sure")
               || currentTitle.contains("potwierdz")
               || currentTitle.contains("potwierdź")
               || currentTitle.contains("confirm")
               || currentTitle.contains("zakup") && marketItemCount <= 1;
            boolean looksLikeMarket = (this.minestarMode || this.rapyMode) && this.ignoreMarketTitle || titleIsMarket || marketItemCount >= 2;
            if (this.lastSyncId != syncId) {
               this.screenFirstSeenTime = now;
               this.lastSyncId = syncId;
               this.stuckInConfirmStartTime = 0L;
               this.isThreadedBuyActive = false;
               this.isThreadedInitialClickActive = false;
               String address = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address.toLowerCase() : "";
               boolean isAn = address.contains("anarchia.gg") || address.contains("anarchia.pl");
               if (isAn && !this.isSortingDisabledForMode()) {
                  this.setSortingSlot(53);
                  this.setNextPageSlot(51);
                  this.setSortingKeyword("nowsze");
                  this.setAggressiveMode(true);
                  this.isAnarchia = true;
               }

               if (this.active && looksLikeMarket && !confirmKeywords) {
                  if (this.isSortingDisabledForMode()) {
                     this.modeFirstScanWindowUntil = now + 220L;
                  }

                  this.startThreadedScanner(handler);
               } else {
                  this.stopThreadedScanner();
               }
            }

            if (!this.buyingItem && !this.purchasePending) {
               if (looksLikeMarket && !this.marketDetectedLogged) {
                  this.sendFeedback(Localizator.translate("modules.notifications.auto_market.market_detected"));
                  this.marketDetectedLogged = true;
               }

               if (this.active && !this.buyingItem) {
                  int emptySlots = 0;
                  PlayerInventory inv = this.mc.player.getInventory();

                  for (int i = 0; i < 36; i++) {
                     if (inv.getStack(i).isEmpty()) {
                        emptySlots++;
                     }
                  }

                  if (emptySlots < 1) {
                     String msg = Localizator.translate("modules.notifications.auto_market.inventory_full");
                     this.sendFeedback("§c" + msg);
                     MarketNotifications.INSTANCE.addNotification(NotificationType.ERROR, msg);
                     this.active = false;
                     if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                        String serverAddr = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address : "local";
                        DiscordWebhook.sendFullInventoryNotification(this.webhookUrl, serverAddr);
                     }

                     return;
                  }
               }

               boolean isMarket = marketItemCount > 1 || looksLikeMarket && !confirmKeywords;
               if (this.marketContinuousOpenTime > 0L && looksLikeMarket && !confirmKeywords) {
                  isMarket = true;
               }

               this.isInsideConfirmScreen = confirmKeywords && !isMarket;
               if (isMarket && !this.isRestarting && !this.purchasePending) {
                  if (this.minestarMode || this.rapyMode) {
                     this.sortingConfirmed = true;
                     this.sortingPauseUntil = 0L;
                  }

                  if (this.buyingItem && now - this.buyingStartTime > 1000L) {
                     this.buyingItem = false;
                     this.buyLock.set(false);
                     this.isInsideConfirmScreen = false;
                  }

                  if (this.marketFirstSeenTime == 0L) {
                     this.marketFirstSeenTime = now;
                  }

                  if (this.marketContinuousOpenTime == 0L) {
                     this.marketContinuousOpenTime = now;
                  }

                  String currentMarketSignature = this.buildPageSignature(slots);
                  if (!currentMarketSignature.equals(this.idleMarketSignature)) {
                     this.idleMarketSignature = currentMarketSignature;
                     this.idleMarketSinceMs = now;
                  } else if (!this.buyingItem
                     && !this.purchasePending
                     && this.idleMarketSinceMs > 0L
                     && now - this.idleMarketSinceMs >= 10000L
                     && now - this.lastIdleMarketResetMs >= 10000L) {
                     this.lastIdleMarketResetMs = now;
                     this.sendFeedback("§c[Watchdog] /ah bez zmian przez 10 s — hard reset rynku");
                     this.restartScan(now, 500, true);
                     return;
                  }

                  if (this.lookupActive || this.tryStartLookup(now)) {
                     this.handleLookup(handler, now);
                  } else if (this.aggressiveMode && !this.isSortingDisabledForMode() && !this.fullScanActive) {
                     if (this.handleSortingOnly(handler, slots, syncId, now, this.sortingKeyword)) {
                        if (!this.buyingItem && !this.purchasePending) {
                           this.currentMatches.clear();
                        }

                        return;
                     }
                  } else {
                     if (!this.isSortingDisabledForMode() && now < this.initialScanPauseUntil) {
                        this.currentMatches.clear();
                        return;
                     }

                     this.handlePageNavigation(handler, slots, title, now);
                  }

                  if (this.autoSellController != null
                     && !this.autoSellController.isPauseActive()
                     && this.entries != null
                     && this.autoSellController.shouldTriggerPause(this.marketContinuousOpenTime, this.lastActionMs)
                     && this.autoSellController.hasItemsToSell(this.entries)) {
                     this.autoSellController.startPause();
                     this.sendFeedback("§e[Auto-Sell] Zamykanie rynku...");
                     this.closeScreen();
                     return;
                  }
               } else {
                  this.marketFirstSeenTime = 0L;
                  this.stopThreadedScanner();
               }

               if (this.active && !this.isRestarting) {
                  if (confirmKeywords && (this.buyingItem || this.purchasePending)) {
                     String cleanTitle = currentTitle.toLowerCase();
                     boolean isSuccess = cleanTitle.contains("zakupion") || cleanTitle.contains("sukces");
                     boolean isFail = cleanTitle.contains("error") || cleanTitle.contains("błąd");
                     this.handleConfirmScreen(handler, syncId, currentTitle, now, confirmKeywords, isSuccess, isFail);
                  }
               }
            } else {
               String cleanTitle = currentTitle.toLowerCase();
               boolean isSuccess = cleanTitle.contains("zakupion")
                  || cleanTitle.contains("sukces")
                  || cleanTitle.contains("pomysln")
                  || cleanTitle.contains("bought item")
                  || cleanTitle.contains("gratulacj");
               boolean isFail = cleanTitle.contains("nie posiadasz")
                  || cleanTitle.contains("brak środków")
                  || cleanTitle.contains("juz sprzedan")
                  || cleanTitle.contains("usunięt")
                  || cleanTitle.contains("prawdopodobnie")
                  || cleanTitle.contains("error")
                  || cleanTitle.contains("błąd");
               this.handleConfirmScreen(handler, syncId, currentTitle, now, confirmKeywords, isSuccess, isFail);
            }
         }
      }
   }

   private void handleConfirmScreen(ScreenHandler handler, int syncId, String currentTitle, long now, boolean confirmKeywords, boolean isSuccess, boolean isFail) {
      if (now >= this.purchaseSucceededUntil) {
         if (confirmKeywords) {
            this.isInsideConfirmScreen = true;
         }

         if (!this.buyingItem && !this.purchasePending) {
            if (this.stuckInConfirmStartTime == 0L) {
               this.stuckInConfirmStartTime = now;
            } else if (now - this.stuckInConfirmStartTime > 2000L) {
               this.stuckInConfirmStartTime = 0L;
               this.isInsideConfirmScreen = false;
               this.sendFeedback("§cZacięcie na ekranie potwierdzenia — restart!");
               this.restartScan(now, 500);
            }
         } else {
            this.stuckInConfirmStartTime = 0L;
            if (this.buyingItem && now - this.buyingStartTime > 6000L) {
               this.buyingItem = false;
               this.buyLock.set(false);
               this.isInsideConfirmScreen = false;
               this.isThreadedBuyActive = false;
               this.sendFeedback("§cTimeout zakupu — restart!");
               this.restartScan(now, 1000);
            } else {
               int confirmDelay = this.confirmDelayMs > 0 ? this.confirmDelayMs : 10;
               int targetSlot = this.findConfirmSlotID(handler.slots, currentTitle);
               if (targetSlot == -1) {
                  targetSlot = this.confirmSlot;
               }

               boolean windowDelayPassed = now - this.screenFirstSeenTime >= confirmDelay;
               boolean confirmSlotDetected = this.findConfirmSlotID(handler.slots, currentTitle) != -1;
               boolean confirmVisible = confirmKeywords || confirmSlotDetected;
               if (confirmVisible && windowDelayPassed) {
                  if (!this.aggressiveMode && !this.isAnarchia) {
                     if (now - this.lastActionMs > confirmDelay) {
                        if (this.confirmClickCount < this.confirmAttempts) {
                           this.clickSlot(handler, targetSlot, 0);
                           this.confirmClickCount++;
                           this.lastActionMs = now;
                           this.sendFeedback("§ePotwierdzanie: slot " + targetSlot + " (próba " + this.confirmClickCount + "/" + this.confirmAttempts + ")");
                        } else {
                           this.buyingItem = false;
                           this.buyLock.set(false);
                           this.sendFeedback("§cMax attempts reached.");
                           this.restartScan(now, 1000);
                        }
                     }
                  } else if (!this.isThreadedBuyActive) {
                     this.startThreadedBuy(syncId, targetSlot, confirmDelay);
                  }
               }
            }
         }
      }
   }

   private boolean handleSortingOnly(ScreenHandler handler, List<Slot> slots, int syncId, long now, String keyword) {
      if (this.isSortingDisabledForMode()) {
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
         return false;
      }

      if (!this.buyingItem && !this.purchasePending) {
         if (this.sortingSlot >= 0 && this.sortingSlot < handler.slots.size()) {
            Slot sortSlot = handler.getSlot(this.sortingSlot);
            if (sortSlot == null || !sortSlot.hasStack()) {
               this.sortingConfirmed = true;
               return false;
            }

            if (this.sortingConfirmed && now < this.sortingPauseUntil) {
               return false;
            }

            boolean isSorted = this.isNajnowszeSelected(sortSlot.getStack(), keyword);
            if (now < this.sortingPauseUntil && this.sortingConfirmed) {
               isSorted = true;
            }

            if (!isSorted) {
               this.sortingConfirmed = false;
               if (now - this.lastClickMs > 50L) {
                  int fSyncId = syncId;
                  this.mc
                     .execute(
                        () -> {
                           if (this.active
                              && this.mc.player != null
                              && this.mc.player.currentScreenHandler != null
                              && this.mc.player.currentScreenHandler.syncId == fSyncId) {
                              int button = this.isAnarchia ? 1 : 0;
                              this.sendClickPacket(fSyncId, this.sortingSlot, button);
                           }
                        }
                     );
                  this.lastClickMs = now;
                  this.lastActionMs = now;
                  this.sortingPauseUntil = now + (this.aggressiveMode ? Math.max(550, Math.min(900, this.refreshDelayMs + 200)) : 1500);
               }

               return true;
            } else {
               if (!this.sortingConfirmed) {
                  this.sortingConfirmed = true;
                  MarketNotifications.INSTANCE.addNotificationOther(NotificationType.SUCCESS, "Auto-Market", "§aWykryto sortowanie: Najnowsze");
                  if (this.mc.player != null && this.mc.player.currentScreenHandler != null) {
                     this.startThreadedScanner(this.mc.player.currentScreenHandler);
                  }
               }

               return false;
            }
         } else {
            this.sortingConfirmed = true;
            return false;
         }
      } else {
         return !this.isInsideConfirmScreen;
      }
   }

   private void handlePageNavigation(ScreenHandler handler, List<Slot> slots, Text title, long now) {
      if (!this.isSortingDisabledForMode() || now >= this.modeFirstScanWindowUntil) {
         if (this.minestarMode) {
            this.handleMinestarNavigation(handler, slots, now);
         } else if (this.rapyMode) {
            this.handleRapyRefresh(handler, now);
         } else {
            int walkSlot = this.fullScanActive && this.isAnarchia ? 50 : this.nextPageSlot;
            Slot nextSlot = this.findSlot(slots, walkSlot);
            String nextSlotName = nextSlot != null ? nextSlot.getStack().getName().getString() : "";
            int[] pages = this.extractPageNumbers(nextSlotName);
            if (pages == null) {
               pages = this.extractPageNumbers(title.getString());
            }

            if (pages != null && pages[0] >= pages[1] && pages[1] > 0) {
               if (this.fullScanActive) {
                  this.finishFullScan(now);
               } else {
                  MarketReference.finishCycle();
               }

               this.restartScan(now);
            } else {
               String currentSignature = this.buildPageSignature(slots);
               if (nextSlot == null || nextSlot.getStack().isEmpty()) {
                  if (now - this.marketFirstSeenTime > 1500L) {
                     this.restartScan(now);
                  }
               } else if (currentSignature.equals(this.lastPageSignature)) {
                  if (now - this.lastClickMs > 800L) {
                     this.restartScan(now);
                  }
               } else {
                  this.purchasedCache.clear();
                  this.invalidSlots.clear();
                  this.clickSlot(handler, walkSlot, 0);
                  this.recordPage(now);
                  this.lastClickMs = now;
                  this.lastActionMs = now;
                  this.lastPageSignature = currentSignature;
               }
            }
         }
      }
   }

   private void handleMinestarNavigation(ScreenHandler handler, List<Slot> slots, long now) {
      if (this.currentMatches.isEmpty()) {
         if (now - this.lastClickMs >= this.refreshDelayMs) {
            String currentSignature = this.buildPageSignature(slots);
            if (!currentSignature.equals(this.lastPageSignature)) {
               this.purchasedCache.clear();
               this.invalidSlots.clear();
               this.lastPageSignature = currentSignature;
            }

            int clickTarget = this.minestarOnNextPage ? this.minestarNextSlot : this.minestarPrevSlot;
            Slot targetSlot = this.findSlot(slots, clickTarget);
            if (targetSlot != null && !targetSlot.getStack().isEmpty()) {
               this.clickSlot(handler, clickTarget, 0);
               this.recordRefresh(now);
               this.lastClickMs = now;
               this.lastActionMs = now;
               this.minestarOnNextPage = !this.minestarOnNextPage;
            } else {
               this.minestarOnNextPage = !this.minestarOnNextPage;
            }
         }
      }
   }

   private void handleRapyRefresh(ScreenHandler handler, long now) {
      if (now >= this.refreshBlockedUntil) {
         if (this.currentMatches.isEmpty()) {
            if (now - this.lastClickMs >= this.refreshDelayMs) {
               if (this.refreshSlot >= 0 && this.refreshSlot < handler.slots.size()) {
                  this.clickSlot(handler, this.refreshSlot, 1);
                  this.recordRefresh(now);
                  this.lastClickMs = now;
                  this.lastActionMs = now;
               }
            }
         }
      }
   }

   public void executePurchase(Slot slot, double price, PriceEntry priceEntry, int syncId) {
      if (!this.mc.isOnThread()) {
         this.mc.execute(() -> this.executePurchase(slot, price, priceEntry, syncId));
      } else if (this.mc.player != null && this.mc.player.currentScreenHandler != null) {
         if (slot.id <= 53) {
            ItemStack stack = slot.getStack();
            this.lastMatchedItemName = this.resolveMatchedItemName(stack, priceEntry);
            this.lastMatchedAmount = stack.getCount();
            this.lastMatchedPriceDouble = price;
            this.lastMatchedPrice = formatPrice(price);
            this.captureMatchedDetails(stack);
            long now = System.currentTimeMillis();
            this.lastActionMs = now;
            this.confirmClickCount = 0;
            this.startBuyTitle = this.mc.currentScreen != null ? this.mc.currentScreen.getTitle().getString().toLowerCase() : "";
            this.lastMatchedSlotId = slot.id;
            this.lastMatchedItemStack = stack.copy();
            this.purchasePending = false;
            this.lastSyncIdWhenBought = this.mc.player.currentScreenHandler.syncId;
            this.currentMatches.clear();
            this.sendFeedback("§eMATCH FOUND: §f" + this.lastMatchedItemName + " §7(§a" + this.lastMatchedPrice + "§7)");
         }
      }
   }

   private String resolveMatchedItemName(ItemStack stack, PriceEntry priceEntry) {
      String entryName = this.readableEntryName(priceEntry);
      if (!entryName.isEmpty()) {
         return entryName;
      }

      String stackName = this.readableItemName(stack);
      return !stackName.isEmpty() ? stackName : "???";
   }

   private String readableItemName(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? ItemStackExtractor.toReadablePlain(stack.getName()) : "";
   }

   private String readableEntryName(PriceEntry priceEntry) {
      return priceEntry != null && priceEntry.getName() != null ? ItemStackExtractor.toReadablePlain(priceEntry.getName()) : "";
   }

   private String replacePolishLetters(String text) {
      return text == null
         ? ""
         : text.replace('ł', 'l')
            .replace('Ł', 'L')
            .replace('ą', 'a')
            .replace('Ą', 'A')
            .replace('ć', 'c')
            .replace('Ć', 'C')
            .replace('ę', 'e')
            .replace('Ę', 'E')
            .replace('ń', 'n')
            .replace('Ń', 'N')
            .replace('ó', 'o')
            .replace('Ó', 'O')
            .replace('ś', 's')
            .replace('Ś', 'S')
            .replace('ź', 'z')
            .replace('Ź', 'Z')
            .replace('ż', 'z')
            .replace('Ż', 'Z');
   }

   public void onTitleMessage(String cleanTextLower) {
      if (!this.minestarMode) {
         if (cleanTextLower != null && !cleanTextLower.isEmpty()) {
            if (this.active && (this.buyingItem || this.waitingForConfirmMsg || this.purchasePending)) {
               String normalizedTitle = Normalizer.normalize(cleanTextLower, Form.NFD).replaceAll("\\p{M}", "");
               normalizedTitle = this.replacePolishLetters(normalizedTitle);
               boolean looksLikePurchaseResult = cleanTextLower.contains("kupiles przedmiot")
                  || cleanTextLower.contains("kupiłeś przedmiot")
                  || cleanTextLower.contains("pomyslnie zakupiles")
                  || cleanTextLower.contains("pomyślnie zakupiłeś")
                  || cleanTextLower.contains("zakupiono przedmiot")
                  || cleanTextLower.contains("zakupiono produkt")
                  || cleanTextLower.contains("bought item")
                  || cleanTextLower.contains("sukces")
                  || cleanTextLower.contains("kupiłeś przedmiot")
                  || cleanTextLower.contains("kupiles przedmiot")
                  || normalizedTitle.contains("kupiles przedmiot za");
               boolean looksLikePurchaseFailure = cleanTextLower.contains("prawdopodobnie")
                  || cleanTextLower.contains("nie jest juz dostepny")
                  || cleanTextLower.contains("nie jest już dostępny")
                  || cleanTextLower.contains("juz sprzedany")
                  || cleanTextLower.contains("już sprzedany")
                  || cleanTextLower.contains("sprzedany")
                  || cleanTextLower.contains("juz kupiony")
                  || cleanTextLower.contains("już kupiony")
                  || cleanTextLower.contains("already sold")
                  || cleanTextLower.contains("already bought")
                  || cleanTextLower.contains("usunięt")
                  || cleanTextLower.contains("expired");
               boolean looksLikeNoMoney = cleanTextLower.contains("nie masz tyle")
                  || cleanTextLower.contains("brak środków")
                  || cleanTextLower.contains("nie posiadasz")
                  || cleanTextLower.contains("nie stac cie")
                  || cleanTextLower.contains("nie stać cię")
                  || cleanTextLower.contains("no money")
                  || cleanTextLower.contains("insufficient funds");
               if (looksLikePurchaseResult || looksLikePurchaseFailure || looksLikeNoMoney) {
                  this.onChatMessage(Text.literal("§a" + cleanTextLower), true);
               }
            }
         }
      }
   }

   public void onChatMessage(Text message, boolean overlay) {
      if (!this.minestarMode) {
         if (message != null && !this.processingChatMessage && !MarketFeedback.isLocal(message.getString())) {
            this.processingChatMessage = true;

            try {
               this.handleChatMessage(message, overlay, null, false);
            } finally {
               this.processingChatMessage = false;
            }
         }
      }
   }

   public void onMinestarChatMessage(Text message, MinestarMessages.Event event) {
      if (this.minestarMode && message != null && !this.processingChatMessage && !MarketFeedback.isLocal(message.getString())) {
         if (event == null || event.kind() == MinestarMessages.Kind.PURCHASE) {
            this.processingChatMessage = true;

            try {
               this.handleChatMessage(message, false, event, true);
            } finally {
               this.processingChatMessage = false;
            }
         }
      }
   }

   private void handleChatMessage(Text message, boolean overlay, MinestarMessages.Event minestarEvent, boolean minestarDispatch) {
      String rawText = ItemStackExtractor.toLegacy(message);
      String cleanText = rawText.replaceAll("§[0-9a-fk-or]", "").trim();
      String cleanTextLower = cleanText.toLowerCase();
      long now = System.currentTimeMillis();
      if (!MarketFeedback.isLocal(rawText)) {
         if (!minestarDispatch && this.autoSellController != null) {
            this.autoSellController.onChatMessage(cleanTextLower);
         }

         if (this.active) {
            boolean hasFormatting = rawText.contains("§")
               || !message.getStyle().isEmpty()
               || message.getSiblings().stream().anyMatch(s -> !s.getStyle().isEmpty());
            boolean looksLikePlayerChat = cleanText.contains(" » ");
            if ((hasFormatting || minestarDispatch) && !looksLikePlayerChat) {
               boolean hasSuccess = minestarDispatch
                  ? minestarEvent != null
                  : cleanTextLower.contains("kupiles przedmiot")
                     || cleanTextLower.contains("kupiłeś przedmiot")
                     || cleanTextLower.contains("pomyslnie zakupiles")
                     || cleanTextLower.contains("pomyślnie zakupiłeś")
                     || cleanTextLower.contains("zakupiono przedmiot")
                     || cleanTextLower.contains("sukces")
                     || cleanTextLower.contains("zakupiono produkt")
                     || cleanTextLower.contains("bought item")
                     || cleanTextLower.contains("gratulacj");
               boolean hasError = cleanTextLower.contains("prawdopodobnie")
                  || cleanTextLower.contains("nie jest juz dostepny")
                  || cleanTextLower.contains("nie jest już dostępny")
                  || cleanTextLower.contains("juz sprzedany")
                  || cleanTextLower.contains("już sprzedany")
                  || cleanTextLower.contains("sprzedany")
                  || cleanTextLower.contains("juz kupiony")
                  || cleanTextLower.contains("już kupiony")
                  || cleanTextLower.contains("already sold")
                  || cleanTextLower.contains("already bought")
                  || cleanTextLower.contains("produkt ten zostal juz")
                  || cleanTextLower.contains("produkt ten został już")
                  || cleanTextLower.contains("przedmiot zostal juz sprzedany")
                  || cleanTextLower.contains("przedmiot został już sprzedany")
                  || cleanTextLower.contains("usunięt")
                  || cleanTextLower.contains("wygasl")
                  || cleanTextLower.contains("wygasł")
                  || cleanTextLower.contains("expired");
               boolean hasNoMoney = cleanTextLower.contains("nie masz tyle")
                  || cleanTextLower.contains("brak środków")
                  || cleanTextLower.contains("nie posiadasz")
                  || cleanTextLower.contains("nie stac cie")
                  || cleanTextLower.contains("nie stać cię")
                  || cleanTextLower.contains("no money")
                  || cleanTextLower.contains("insufficient funds");
               if (minestarDispatch && hasSuccess) {
                  hasError = false;
                  hasNoMoney = false;
               }

               if (!hasError || hasNoMoney || !this.buyingItem && !this.waitingForConfirmMsg && !this.purchasePending) {
                  if (!hasNoMoney || !this.buyingItem && !this.waitingForConfirmMsg && !this.purchasePending) {
                     if (hasSuccess && (this.buyingItem || this.waitingForConfirmMsg || this.purchasePending)) {
                        if (minestarDispatch) {
                           this.lastMatchedPriceDouble = minestarEvent.amount();
                           this.lastMatchedPrice = minestarEvent.displayPrice();
                        }

                        this.sortingPauseUntil = now + 2000L;
                        this.marketContinuousOpenTime = 0L;
                        this.consecutivePurchaseFailures = 0;
                        if (this.lastMatchedSlotId != -1) {
                           this.markItemPurchasedRecent(this.lastMatchedSlotId);
                        }

                        this.buyingItem = false;
                        this.purchasePending = false;
                        this.buyLock.set(false);
                        this.waitingForConfirmMsg = false;
                        this.isInsideConfirmScreen = false;
                        this.purchaseSucceededUntil = now + 1000L;
                        this.lastActionMs = now - this.refreshDelayMs;
                        this.refreshBlockedUntil = now + 10L;
                        this.currentMatches.clear();
                        String boughtMsg = this.Local_translate_bought(this.lastMatchedItemName, this.lastMatchedPrice);
                        this.sendFeedback("§a" + boughtMsg);
                        MarketNotifications.INSTANCE.addNotificationOther(NotificationType.SUCCESS, "Auto-Market", boughtMsg);
                        if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                           String serverAddr = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address : "local";
                           String _webhookUrl = this.webhookUrl;
                           String _itemName = this.lastMatchedItemName;
                           String _price = this.lastMatchedPrice;
                           String _server = serverAddr;
                           int _amount = this.lastMatchedAmount;
                           String _enchants = this.lastMatchedEnchants;
                           String _lore = this.lastMatchedLore;
                           boolean _screenshot = this.webhookScreenshot;
                           this.SCHEDULER.schedule(() -> this.mc.execute(() -> {
                              byte[] shot = _screenshot ? ScreenshotHelper.takeScreenshotBytes() : null;
                              DiscordWebhook.sendPurchaseNotificationWithScreenshot(_webhookUrl, _itemName, _price, _server, _amount, _enchants, _lore, shot);
                           }), 1500L, TimeUnit.MILLISECONDS);
                        }

                        this.snipeHistory
                           .add(0, new AutoMarketController.SnipeEntry(this.lastMatchedItemName, this.lastMatchedPriceDouble, this.lastMatchedAmount));
                        if (this.snipeHistory.size() > 5) {
                           this.snipeHistory.remove(5);
                        }

                        AutoMarketHistoryManager.getInstance()
                           .addSnipeEntry(
                              this.lastMatchedItemName,
                              this.lastMatchedPriceDouble,
                              this.lastMatchedAmount,
                              this.lastMatchedItemStack,
                              ScoreboardUtility.getFormattedBalance(),
                              !minestarDispatch
                           );
                        this.recordPurchaseCost(this.lastMatchedItemStack, this.lastMatchedPriceDouble, this.lastMatchedAmount);
                        if (this.autoSellController != null
                           && this.entries != null
                           && !this.autoSellController.isMarketLimitReached()
                           && this.autoSellController.hasItemsToSell(this.entries)) {
                           this.autoSellController.startPause();
                           this.closeScreen();
                        }
                     }
                  } else {
                     String noMoneyMsg = Localizator.translate(
                        "modules.notifications.auto_market.no_money", this.lastMatchedItemName != null ? this.lastMatchedItemName : "???"
                     );
                     this.sendFeedback("§c" + noMoneyMsg);
                     if (this.lastMatchedItemName != null && !this.lastMatchedItemName.isEmpty()) {
                        this.markItemTooExpensive(this.lastMatchedItemStack.getName().getString(), this.lastMatchedPriceDouble);
                        this.sendFeedback("§e[Lock 120s] " + this.lastMatchedItemName + " (" + (int)this.lastMatchedPriceDouble + "$)");
                     }

                     if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                        String serverAddr = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address : "local";
                        DiscordWebhook.sendErrorNotification(this.webhookUrl, noMoneyMsg, serverAddr, this.lastMatchedItemName, this.lastMatchedPrice);
                     }

                     this.purchaseGeneration.incrementAndGet();
                     this.isThreadedBuyActive = false;
                     this.isThreadedInitialClickActive = false;
                     this.waitingForConfirmMsg = false;
                     this.purchasePending = false;
                     this.isInsideConfirmScreen = this.mc.player != null
                        && this.mc.player.currentScreenHandler != null
                        && this.mc.player.currentScreenHandler.syncId != this.lastSyncIdWhenBought;
                     this.buyingStartTime = 0L;
                     this.confirmClickCount = 0;
                     this.sortingPauseUntil = 0L;
                     this.currentMatches.clear();
                     this.lastActionMs = now;
                     this.lastClickMs = now;
                     this.refreshBlockedUntil = now + this.refreshDelayMs;
                     this.idleMarketSinceMs = now;
                     this.buyLock.set(false);
                     this.buyingItem = false;
                  }
               } else {
                  this.sortingPauseUntil = now + 2000L;
                  if (this.lastMatchedSlotId != -1) {
                     this.invalidSlots.put(this.lastMatchedSlotId, now + 10000L);
                  }

                  this.consecutivePurchaseFailures++;
                  this.buyingItem = false;
                  this.purchasePending = false;
                  this.buyLock.set(false);
                  this.waitingForConfirmMsg = false;
                  this.isInsideConfirmScreen = false;
                  String msgStr = Localizator.translate("modules.notifications.auto_market.already_sold");
                  this.sendFeedback("§c" + msgStr + " (Fail " + this.consecutivePurchaseFailures + "/3)");
                  if (this.consecutivePurchaseFailures >= 3) {
                     this.sendFeedback("§cToo many failures! Hard restarting market...");
                     this.consecutivePurchaseFailures = 0;
                     this.restartScan(now, 500, true);
                  } else {
                     this.refreshBlockedUntil = now + 10L;
                     this.currentMatches.clear();
                     this.lastActionMs = now - this.refreshDelayMs;
                  }
               }
            }
         }
      }
   }

   private String Local_translate_bought(String name, String price) {
      try {
         return Localizator.translate("modules.notifications.auto_market.bought", name, price);
      } catch (Exception e) {
         return "Zakupiono " + name + " za " + price;
      }
   }

   public void setPauseGate(BooleanSupplier gate) {
      this.pauseGate = gate == null ? () -> false : gate;
   }

   public void onTick() {
      if (this.active) {
         if (!this.pauseGate.getAsBoolean()) {
            long now = System.currentTimeMillis();
            this.tickAutoScan(now);
            if (this.autoSellController == null || this.entries == null || !this.autoSellController.onTick(this.entries)) {
               if (this.isRestarting) {
                  long delay = this.restartDelayMs + this.extraRestartDelay;
                  if (now - this.restartStartTime > delay && now > this.lastActionMs) {
                     this.isRestarting = false;
                     this.buyingItem = false;
                     this.waitingForConfirmMsg = false;
                     this.purchasePending = false;
                     if (this.active) {
                        this.sendMarketCommand();
                        this.waitingForMarketOpen = true;
                        this.lastOpenAttemptMs = now;
                        this.openAttemptsLeft = 3;
                     }
                  }
               } else {
                  if (this.waitingForMarketOpen && MinecraftClient.getInstance().currentScreen == null && now - this.lastOpenAttemptMs > 2800L) {
                     if (this.openAttemptsLeft > 0) {
                        this.openAttemptsLeft--;
                        this.lastOpenAttemptMs = now;
                        this.sendMarketCommand();
                     } else {
                        this.waitingForMarketOpen = false;
                        this.sendFeedback("§cNie udało się otworzyć rynku — hard restart!");
                        this.lastFrozenCheckMs = now;
                        this.restartScan(now, 2000, true);
                     }
                  }

                  if (!this.isRestarting
                     && !this.waitingForMarketOpen
                     && !this.buyingItem
                     && !this.purchasePending
                     && MinecraftClient.getInstance().currentScreen != null
                     && this.lastActionMs > 0L
                     && now - this.lastActionMs > 7000L
                     && now - this.lastFrozenCheckMs > 7000L) {
                     this.lastFrozenCheckMs = now;
                     this.sendFeedback("§c[Watchdog] Ekran zamrożony — force restart!");
                     this.restartScan(now, 500, true);
                  }
               }
            }
         }
      }
   }

   public void restartScan(long now) {
      this.restartScan(now, 0, false);
   }

   private void restartScan(long now, int extraDelay) {
      this.restartScan(now, extraDelay, false);
   }

   public void restartScan(long now, int extraDelay, boolean forceHard) {
      if (this.fullScanActive && !this.isRestarting) {
         this.fullScanFails++;
         if (this.fullScanFails >= 2) {
            this.fullScanActive = false;
            this.fullScanFails = 0;
            this.lastFullScanMs = now;
            this.sendFeedback("§cAuto-skan nie przeszedł rynku - wracam do snajpowania");
         }
      }

      if (!this.isRestarting) {
         this.isRestarting = true;
         this.purchaseGeneration.incrementAndGet();
         this.isThreadedBuyActive = false;
         this.isThreadedInitialClickActive = false;
         this.stopThreadedScanner();
         this.currentMatches.clear();
         this.restartStartTime = now;
         this.extraRestartDelay = extraDelay;
         this.buyingItem = false;
         this.purchasePending = false;
         this.buyLock.set(false);
         this.waitingForConfirmMsg = false;
         this.isInsideConfirmScreen = false;
         this.sortingConfirmed = this.minestarMode || this.rapyMode;
         this.sortingPauseUntil = !this.minestarMode && !this.rapyMode ? now + (this.isAnarchia ? 2000 : 500) : 0L;
         this.lastActionMs = now + extraDelay;
         this.lastPageSignature = "";
         this.idleMarketSignature = "";
         this.idleMarketSinceMs = 0L;
         this.refreshBlockedUntil = 0L;
         this.modeFirstScanWindowUntil = 0L;
         String msg = forceHard
            ? Localizator.translate("modules.notifications.auto_market.force_restart")
            : Localizator.translate("modules.notifications.auto_market.restart");
         this.sendFeedback("§e" + msg);
         MinecraftClient.getInstance().execute(() -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null && client.currentScreen != null) {
               client.player.closeHandledScreen();
               client.setScreen(null);
            }
         });
      }
   }

   public void startThreadedScanner(ScreenHandler handler) {
      this.stopThreadedScanner();
      int syncId = handler.syncId;
      this.SCAN_FUTURE = this.SCHEDULER
         .scheduleWithFixedDelay(
            () -> {
               try {
                  if (!this.active || this.isRestarting || this.mc.player == null) {
                     return;
                  }

                  int emptySlots = 0;
                  PlayerInventory inv = this.mc.player.getInventory();

                  for (int i = 0; i < 36; i++) {
                     if (inv.getStack(i).isEmpty()) {
                        emptySlots++;
                     }
                  }

                  if (emptySlots < 1) {
                     this.active = false;
                     return;
                  }

                  ScreenHandler currentHandler = this.mc.player.currentScreenHandler;
                  if (currentHandler == null || currentHandler.syncId != syncId) {
                     return;
                  }

                  if (this.buyingItem || this.purchasePending) {
                     return;
                  }

                  long now = System.currentTimeMillis();
                  if (this.minestarMode || this.rapyMode) {
                     this.sortingConfirmed = true;
                     this.sortingPauseUntil = 0L;
                  }

                  if (!this.sortingConfirmed && !this.minestarMode && !this.rapyMode
                     || !this.minestarMode && !this.rapyMode && now < this.sortingPauseUntil
                     || this.isInsideConfirmScreen) {
                     return;
                  }

                  List<Slot> slots = null;
                  if (currentHandler instanceof ScreenHandlerAccessor accessor) {
                     slots = accessor.getSlots();
                  }

                  if (slots == null) {
                     return;
                  }

                  this.invalidSlots.entrySet().removeIf(ex -> now > (Long)ex.getValue());
                  this.currentMatches.clear();
                  boolean matchFoundThisTick = false;

                  for (int i : this.buyOrder(slots)) {
                     long invalidUntil = this.invalidSlots.getOrDefault(i, 0L);
                     if (now >= invalidUntil) {
                        Slot slot = slots.get(i);
                        if (slot != null && slot.hasStack()) {
                           AutoMarketScanner.ScanResult result = this.scanner.evaluateSlot(slot, this.entryMap, this.sumMode);
                           if (result.matched
                              && !this.isItemPurchasedRecent(slot.id)
                              && !this.isItemTooExpensive(slot.getStack().getName().getString(), result.foundPrice)) {
                              matchFoundThisTick = true;
                              this.currentMatches.add(slot.id);
                              if (this.buyLock.compareAndSet(false, true)) {
                                 AutoMarketScanner.ScanResult verify = this.scanner.evaluateSlot(slot, this.entryMap, this.sumMode);
                                 if (verify.matched
                                    && this.active
                                    && !this.isRestarting
                                    && !this.purchasePending
                                    && !this.buyingItem
                                    && !this.isItemTooExpensive(slot.getStack().getName().getString(), verify.foundPrice)) {
                                    this.buyingItem = true;
                                    long generation = this.purchaseGeneration.incrementAndGet();
                                    this.buyingStartTime = System.currentTimeMillis();
                                    this.lastMatchedSlotId = slot.id;
                                    this.markItemPurchasedRecent(slot.id);
                                    Slot matchedSlot = slot;
                                    double foundPrice = verify.foundPrice;
                                    PriceEntry matchedEntryObj = verify.entry;
                                    int finalSyncId = syncId;
                                    this.mc
                                       .execute(
                                          () -> {
                                             if (generation == this.purchaseGeneration.get() && this.active && !this.isRestarting && this.buyingItem) {
                                                if (this.mc.player != null && this.mc.player.currentScreenHandler == currentHandler) {
                                                   AutoMarketScanner.ScanResult latest = this.scanner.evaluateSlot(matchedSlot, this.entryMap, this.sumMode);
                                                   if (latest.matched
                                                      && latest.entry == matchedEntryObj
                                                      && Double.compare(latest.foundPrice, foundPrice) == 0
                                                      && !this.isItemTooExpensive(matchedSlot.getStack().getName().getString(), latest.foundPrice)) {
                                                      this.executePurchase(matchedSlot, foundPrice, matchedEntryObj, finalSyncId);
                                                      this.sendClickPacket(finalSyncId, matchedSlot.id, 0);
                                                      this.startInitialClickFallback(
                                                         finalSyncId, matchedSlot.id, this.lastMatchedItemStack.getName().getString()
                                                      );
                                                      this.startThreadedInitialClick(
                                                         finalSyncId, matchedSlot.id, 20, this.lastMatchedItemStack.getName().getString()
                                                      );
                                                   } else {
                                                      this.currentMatches.clear();
                                                      this.buyingItem = false;
                                                      this.buyLock.set(false);
                                                   }
                                                } else {
                                                   this.buyingItem = false;
                                                   this.buyLock.set(false);
                                                }
                                             }
                                          }
                                       );
                                    break;
                                 }

                                 this.buyLock.set(false);
                              }
                           }
                        }
                     }
                  }

                  if (!matchFoundThisTick
                     && !this.buyingItem
                     && !this.purchasePending
                     && this.aggressiveMode
                     && !this.fullScanActive
                     && !this.lookupActive
                     && !this.rapyMode
                     && now > this.refreshBlockedUntil
                     && now - this.lastActionMs > (this.pageFlip ? this.flipDelayMs : this.refreshDelayMs)
                     && (!this.pageFlip || this.flipPage != this.flipAwaitPage || now - this.flipClickMs > 300L)) {
                     if (this.pageFlip) {
                        int page = this.flipPage;
                        this.flipAwaitPage = page;
                        this.flipClickMs = now;
                        this.sendClickPacket(syncId, page <= 1 ? 50 : 48, 0);
                     } else {
                        this.sendClickPacket(syncId, this.refreshSlot, 1);
                     }

                     this.recordRefresh(now);
                     this.lastActionMs = now;
                  }
               } catch (Exception e) {
                  LoggerFactory.getLogger("AK-Rynek").error("AutoMarket scanner iteration failed", e);
               }
            },
            0L,
            5L,
            TimeUnit.MILLISECONDS
         );
   }

   public void stopThreadedScanner() {
      if (this.SCAN_FUTURE != null) {
         this.SCAN_FUTURE.cancel(false);
         this.SCAN_FUTURE = null;
      }
   }

   public void shutdown() {
      this.active = false;
      this.stopThreadedScanner();
      this.SCHEDULER.shutdownNow();
   }

   private void captureMatchedDetails(ItemStack stack) {
      try {
         StringBuilder loreBuilder = new StringBuilder();
         LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.LORE);
         if (lore != null) {
            for (Text line : lore.lines()) {
               String str = line.getString();
               String cleanStr = str.toLowerCase();
               if (!cleanStr.contains("wystawi")
                  && !cleanStr.contains("cena")
                  && !cleanStr.contains("kliknij")
                  && !cleanStr.contains("koszt")
                  && !cleanStr.contains("wygaś")
                  && !cleanStr.contains("seller")
                  && !cleanStr.contains("price")
                  && !cleanStr.contains("click")
                  && !cleanStr.contains("expired")
                  && !cleanStr.contains("sprzedaj")) {
                  if (loreBuilder.length() > 0) {
                     loreBuilder.append("\n");
                  }

                  loreBuilder.append(str);
               }
            }
         }

         this.lastMatchedLore = loreBuilder.toString();
         StringBuilder enchantsBuilder = new StringBuilder();
         ItemEnchantmentsComponent enchs = (ItemEnchantmentsComponent)stack.get(DataComponentTypes.ENCHANTMENTS);
         if (enchs != null) {
            for (Entry<RegistryEntry<Enchantment>> e : enchs.getEnchantmentEntries()) {
               String name = ((Enchantment)((RegistryEntry<?>)e.getKey()).value()).description().getString();
               int lvl = e.getIntValue();
               if (enchantsBuilder.length() > 0) {
                  enchantsBuilder.append(", ");
               }

               enchantsBuilder.append(name).append(" ").append(lvl);
            }
         }

         this.lastMatchedEnchants = enchantsBuilder.toString();
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   private void sendClickPacket(int syncId, int slotId, int button) {
      if (this.mc.player != null && this.mc.player.networkHandler != null && this.mc.player.currentScreenHandler != null) {
         int revision = 0;
         if (this.mc.player.currentScreenHandler instanceof ScreenHandlerAccessor accessor) {
            revision = accessor.getRevision();
         }

         this.mc
            .player
            .networkHandler
            .sendPacket(new ClickSlotC2SPacket(syncId, revision, slotId, button, SlotActionType.PICKUP, ItemStack.EMPTY, new Int2ObjectOpenHashMap()));
      }
   }

   /** Klikamy dalej tylko, gdy w slocie nadal jest ta sama oferta (ta sama cena), a nie inna o tej samej nazwie. */
   /** Kolejnosc sprawdzania slotow: najdrozsza pasujaca oferta jako pierwsza. */
   private int[] buyOrder(java.util.List<Slot> slots) {
      int n = Math.min(slots.size(), 45);
      double[] price = new double[n];
      java.util.List<Integer> idx = new java.util.ArrayList<>();
      long now = System.currentTimeMillis();

      for (int i = 0; i < n; i++) {
         price[i] = -1.0;
         Slot slot = slots.get(i);
         if (slot != null && slot.hasStack() && now >= this.invalidSlots.getOrDefault(i, 0L)) {
            AutoMarketScanner.ScanResult r = this.scanner.evaluateSlot(slot, this.entryMap, this.sumMode);
            if (r.matched) {
               price[i] = r.foundPrice;
            }
         }

         idx.add(i);
      }

      idx.sort((a, b) -> Double.compare(price[b], price[a]));
      int[] out = new int[idx.size()];

      for (int k = 0; k < out.length; k++) {
         out[k] = idx.get(k);
      }

      return out;
   }

   private boolean slotStillSame(Slot slot, double expectedPrice) {
      AutoMarketScanner.ScanResult r = this.scanner.evaluateSlot(slot, this.entryMap, this.sumMode);
      return r.matched && Double.compare(r.foundPrice, expectedPrice) == 0;
   }

   private void startThreadedInitialClick(int syncId, int slotId, int intervalMs, String expectedItemName) {
      long generation = this.purchaseGeneration.get();
      double expectedPrice = this.lastMatchedPriceDouble;
      this.isThreadedInitialClickActive = true;
      this.SCHEDULER
         .submit(
            () -> {
               try {
                  while (
                     generation == this.purchaseGeneration.get()
                        && this.active
                        && this.buyingItem
                        && !this.isInsideConfirmScreen
                        && !this.isItemTooExpensive(expectedItemName, expectedPrice)
                        && this.mc.player != null
                  ) {
                     ScreenHandler handler = this.mc.player.currentScreenHandler;
                     if (handler != null && handler.syncId == syncId) {
                        Slot slot = handler.getSlot(slotId);
                        if (slot != null
                           && slot.hasStack()
                           && slot.getStack().getName().getString().equals(expectedItemName)
                           && this.slotStillSame(slot, expectedPrice)) {
                           this.sendClickPacket(syncId, slotId, 0);
                           Thread.sleep(intervalMs);
                           continue;
                        }
                     }
                     break;
                  }
               } catch (InterruptedException ignored) {
                  Thread.currentThread().interrupt();
               } finally {
                  if (generation == this.purchaseGeneration.get()) {
                     this.isThreadedInitialClickActive = false;
                  }
               }
            }
         );
   }

   private void startInitialClickFallback(int syncId, int slotId, String expectedItemName) {
      long generation = this.purchaseGeneration.get();
      double expectedPrice = this.lastMatchedPriceDouble;
      this.SCHEDULER
         .schedule(
            () -> this.mc
               .execute(
                  () -> {
                     if (generation == this.purchaseGeneration.get()
                        && !this.isItemTooExpensive(expectedItemName, expectedPrice)
                        && this.active
                        && this.buyingItem
                        && !this.isInsideConfirmScreen
                        && this.mc.player != null
                        && this.mc.interactionManager != null) {
                        ScreenHandler handler = this.mc.player.currentScreenHandler;
                        if (handler != null && handler.syncId == syncId) {
                           Slot slot;
                           try {
                              slot = handler.getSlot(slotId);
                           } catch (Exception ignored) {
                              return;
                           }

                           if (slot != null && slot.hasStack()) {
                              if (slot.getStack().getName().getString().equals(expectedItemName) && this.slotStillSame(slot, expectedPrice)) {
                                 this.clickSlot(handler, slotId, 0);
                              }
                           }
                        }
                     }
                  }
               ),
            120L,
            TimeUnit.MILLISECONDS
         );
   }

   private void startThreadedBuy(int syncId, int fallbackSlotId, int delay) {
      long generation = this.purchaseGeneration.get();
      this.isThreadedBuyActive = true;
      this.SCHEDULER.submit(() -> {
         try {
            long start = System.currentTimeMillis();

            while (generation == this.purchaseGeneration.get() && this.active && this.buyingItem && System.currentTimeMillis() - start < 4000L) {
               if (this.mc.player != null && this.mc.player.currentScreenHandler != null && this.mc.player.currentScreenHandler.syncId == syncId) {
                  this.sendClickPacket(syncId, fallbackSlotId, 0);
               }

               Thread.sleep(delay > 0 ? delay : 20L);
            }
         } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
         } finally {
            if (generation == this.purchaseGeneration.get()) {
               this.isThreadedBuyActive = false;
            }
         }
      });
   }

   public void onScreenClosed() {
      this.stopThreadedScanner();
      this.marketContinuousOpenTime = 0L;
      this.marketFirstSeenTime = 0L;
      this.isInsideConfirmScreen = false;
   }

   private void clickSlot(ScreenHandler handler, int slotId, int button) {
      if (this.mc.player != null && this.mc.interactionManager != null) {
         this.mc.interactionManager.clickSlot(handler.syncId, slotId, button, SlotActionType.PICKUP, this.mc.player);
      }
   }

   private Slot findSlot(List<Slot> slots, int id) {
      for (Slot s : slots) {
         if (s.id == id) {
            return s;
         }
      }

      return null;
   }

   public void forceMarketOpen() {
      if (this.active) {
         this.sortingConfirmed = false;
         String cmd = this.isAnarchia ? "ah" : this.marketCommand;
         if (this.mc.player != null) {
            this.mc.player.networkHandler.sendChatCommand(cmd.replace("/", ""));
         }
      }
   }

   private void sendMarketCommand() {
      if (this.mc.player != null && this.mc.player.networkHandler != null) {
         String cmd = this.marketCommand;
         if (cmd.startsWith("/")) {
            cmd = cmd.substring(1);
         }

         this.mc.player.networkHandler.sendChatCommand(cmd);
      }
   }

   private void closeScreen() {
      this.mc.execute(() -> {
         if (this.mc.player != null) {
            if (this.mc.player.networkHandler != null && this.mc.player.currentScreenHandler != null) {
               this.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(this.mc.player.currentScreenHandler.syncId));
            }

            this.mc.player.closeHandledScreen();
            if (this.mc.currentScreen != null) {
               this.mc.setScreen(null);
            }
         }
      });
   }

   private boolean isItemPurchasedRecent(int slotId) {
      Long expiry = this.purchasedCache.get(slotId);
      if (expiry != null) {
         if (System.currentTimeMillis() < expiry) {
            return true;
         }

         this.purchasedCache.remove(slotId);
      }

      return false;
   }

   private void markItemPurchasedRecent(int slotId) {
      this.purchasedCache.put(slotId, System.currentTimeMillis() + 5000L);
   }

   private boolean isItemTooExpensive(String name, double price) {
      String key = name + ":" + (int)price;
      Long expiry = this.tooExpensiveCache.get(key);
      if (expiry != null) {
         if (System.currentTimeMillis() < expiry) {
            return true;
         }

         this.tooExpensiveCache.remove(key);
      }

      return false;
   }

   private void markItemTooExpensive(String name, double price) {
      String key = name + ":" + (int)price;
      this.tooExpensiveCache.put(key, System.currentTimeMillis() + 120000L);
   }

   private boolean confirmKeywordsDetected(ScreenHandler handler) {
      if (handler == null) {
         return false;
      }

      String title = "";
      if (this.mc.isOnThread() && this.mc.currentScreen != null) {
         title = this.mc.currentScreen.getTitle().getString().toLowerCase();
      }

      return this.findConfirmSlotID(handler.slots, title) != -1;
   }

   private int findConfirmSlotID(List<Slot> slots, String title) {
      long now = System.currentTimeMillis();

      for (int i = 0; i < Math.min(slots.size(), 54); i++) {
         Slot s = slots.get(i);
         if (s != null && s.hasStack()) {
            long invalidUntil = this.invalidSlots.getOrDefault(i, 0L);
            if (now >= invalidUntil) {
               ItemStack stack = s.getStack();
               String name = stack.getName().getString().toLowerCase();

               List<Text> tooltip;
               try {
                  tooltip = stack.getTooltip(TooltipContext.DEFAULT, null, TooltipType.BASIC);
               } catch (Exception ignored) {
                  continue;
               }

               boolean hasSellerLore = false;

               for (Text t : tooltip) {
                  String line = t.getString().toLowerCase();
                  if (line.contains("wystawi") || line.contains("seller")) {
                     hasSellerLore = true;
                     break;
                  }
               }

               if (!hasSellerLore) {
                  boolean isConfirm = this.confirmItemName != null && !this.confirmItemName.isEmpty()
                     ? name.contains(this.confirmItemName.toLowerCase())
                     : name.contains("potwierdz")
                        || name.contains("potwierdź")
                        || name.contains("confirm")
                        || name.contains("zakup produkt")
                        || name.contains("potwierdzanie")
                        || name.contains("na pewno")
                        || name.contains("sure")
                        || title.contains("zakup") && name.contains("produkt");
                  if (isConfirm) {
                     return i;
                  }
               }
            }
         }
      }

      return -1;
   }

   private boolean isNajnowszeSelected(ItemStack stack, String keyword) {
      if (stack != null && !stack.isEmpty()) {
         String kw = keyword.toLowerCase();
         LoreComponent loreComponent = (LoreComponent)stack.get(DataComponentTypes.LORE);
         if (loreComponent != null && loreComponent.lines() != null && !loreComponent.lines().isEmpty()) {
            for (Text line : loreComponent.lines()) {
               String text = line.getString().toLowerCase();
               if (text.contains(kw) || text.contains("nowsze")) {
                  Style style = line.getStyle();
                  if (style != null && style.getColor() != null) {
                     String colorStr = style.getColor().toString().toLowerCase();
                     if (colorStr.contains("yellow") || colorStr.contains("gold") || colorStr.contains("ffff55") || colorStr.contains("ffaa00")) {
                        return true;
                     }
                  }

                  for (Text sibling : line.getSiblings()) {
                     String sibText = sibling.getString().toLowerCase();
                     Style sibStyle = sibling.getStyle();
                     if ((sibText.contains(kw) || sibText.contains("nowsze") || sibText.contains("➤") || sibText.contains("»"))
                        && sibStyle != null
                        && sibStyle.getColor() != null) {
                        String sibColor = sibStyle.getColor().toString().toLowerCase();
                        if (sibColor.contains("yellow") || sibColor.contains("gold") || sibColor.contains("ffff55") || sibColor.contains("ffaa00")) {
                           return true;
                        }
                     }
                  }

                  String rawLine = ItemStackExtractor.toLegacy(line).toLowerCase();
                  if (rawLine.contains("§e") || rawLine.contains("§6")) {
                     return true;
                  }
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private String buildPageSignature(List<Slot> slots) {
      if (slots == null) {
         return "";
      }

      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < Math.min(slots.size(), 45); i++) {
         Slot s = slots.get(i);
         if (s != null && !s.getStack().isEmpty()) {
            sb.append(s.getStack().getName().getString());
         }

         sb.append("|");
      }

      return sb.toString();
   }

   private int[] extractPageNumbers(String text) {
      if (text == null) {
         return null;
      }

      Matcher m = PAGE_PATTERN.matcher(text);
      if (m.find()) {
         try {
            return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
         } catch (Exception e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static String formatPrice(double price) {
      if (price >= 1000000.0) {
         return String.format("%.1fM", price / 1000000.0);
      } else {
         return price >= 1000.0 ? String.format("%.1fk", price / 1000.0) : String.valueOf((int)price);
      }
   }

   public void sendFeedback(String msg) {
      MarketFeedback.show(msg);
   }

   private void reset() {
      this.purchaseGeneration.incrementAndGet();
      this.active = false;
      this.buyingItem = false;
      this.purchasePending = false;
      this.buyLock.set(false);
      this.isRestarting = false;
      this.isInsideConfirmScreen = false;
      this.buyingStartTime = 0L;
      this.startBuyTitle = "";
      this.lastActionMs = 0L;
      this.lastClickMs = 0L;
      this.lastPageSignature = "";
      this.idleMarketSignature = "";
      this.idleMarketSinceMs = 0L;
      this.lastIdleMarketResetMs = 0L;
      this.waitingForConfirmMsg = false;
      this.confirmClickCount = 0;
      this.lastMatchedItemName = "";
      this.lastMatchedPrice = "";
      this.lastMatchedPriceDouble = 0.0;
      this.lastMatchedSlotId = -1;
      this.lastMatchedAmount = 0;
      this.marketFirstSeenTime = 0L;
      this.marketContinuousOpenTime = 0L;
      this.marketDetectedLogged = false;
      this.lastSyncId = -1L;
      this.lastSyncIdWhenBought = -1;
      this.screenFirstSeenTime = 0L;
      this.sortingConfirmed = this.minestarMode || this.rapyMode;
      this.sortingPauseUntil = 0L;
      this.waitingForMarketOpen = false;
      this.openAttemptsLeft = 0;
      this.lastOpenAttemptMs = 0L;
      this.lastFrozenCheckMs = 0L;
      this.initialScanPauseUntil = 0L;
      this.modeFirstScanWindowUntil = 0L;
      this.extraRestartDelay = 0;
      this.refreshBlockedUntil = 0L;
      this.minestarOnNextPage = true;
      this.tooExpensiveCache.clear();
      this.currentMatches.clear();
      this.isThreadedBuyActive = false;
      this.isThreadedInitialClickActive = false;
      this.lastKnownItem = "None";
      this.lastKnownPrice = "---";
      this.consecutivePurchaseFailures = 0;
      this.stopThreadedScanner();
   }

   public void resetSessionStats() {
      AutoMarketHistoryManager.getInstance().resetStats();
      this.snipeHistory.clear();
      if (this.autoSellController != null) {
         this.autoSellController.resetSessionStats();
      }
   }

   public static class SnipeEntry {
      public final String name;
      public final double price;
      public final int count;
      public final long timestamp;

      public SnipeEntry(String name, double price, int count) {
         this.name = name;
         this.price = price;
         this.count = count;
         this.timestamp = System.currentTimeMillis();
      }
   }
}
