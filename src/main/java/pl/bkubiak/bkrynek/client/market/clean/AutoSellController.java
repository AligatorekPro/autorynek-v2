package pl.bkubiak.bkrynek.client.market.clean;

import java.text.Normalizer.Form;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;



public final class AutoSellController {
   private boolean pauseActive = false;
   private long lastPauseMs = 0L;
   private long lastInventoryScanMs = 0L;
   private boolean marketLimitReached = false;
   private AutoMarketController controller;
   private List<PriceEntry> lastKnownEntries = new ArrayList<>();
   private String pendingSellCommand = null;
   private long pendingSellDelay = 150L;
   private long lastActionMs = 0L;
   private int pendingSlotId = -1;
   private String pendingExpectedName = null;
   private AutoSellController.SplitState splitState = AutoSellController.SplitState.IDLE;
   private long splitStateMs = 0L;
   private int splitSourceIndex = -1;
   private int splitHotbarSlot = -1;
   private int splitKeepCount = 0;
   private String splitItemName = null;
   private double splitSellPrice = 0.0;
   private boolean splitNeedsRepair = false;
   private String lastListingItemName = "";
   private double lastListingPrice = 0.0;
   private int lastListingAmount = 0;
   private int sessionListed = 0;
   private int sessionSold = 0;
   private double sessionProfit = 0.0;
   private static final String DEFAULT_SELL_COMMAND = "wystaw {quantity} {price}";
   private String sellCommandTemplate = "wystaw {quantity} {price}";
   private boolean minestarSellMode = false;
   private boolean minestarConfirmationMode = false;
   private int minestarMarketLimit;
   private boolean autoRepairEnabled = false;
   private String repairCommand = "repair";
   private String webhookUrl = "";
   private long sellIntervalMs = 1000L;
   private boolean autoSellEnabled = false;
   private double sellTaxPercent = 2.0;
   private AutoMarketScanner scanner = new AutoMarketScanner();
   private static final long PAUSE_INTERVAL_MS = 10000L;
   private static final long MINESTAR_SPLIT_OPEN_DELAY_MS = 350L;

   public void setSellCommandTemplate(String template) {
      this.sellCommandTemplate = template;
   }

   /**
    * Cena wystawienia (za sellCount sztuk): stala sellPrice albo dynamicznie X% / X$ taniej od rynku.
    * Nigdy nie schodzi ponizej minSellPrice ani ponizej ceny, za ktora przedmiot kupiono.
    */
   private double taxPercent() {
      var server = MinecraftClient.getInstance().getCurrentServerEntry();
      String address = server != null ? server.address.toLowerCase() : "";
      double t = this.sellTaxPercent;
      return address.contains("anarchia.gg") || address.contains("anarchia.pl") ? Math.max(t, 3.0) : t;
   }

   private double sellPriceFor(PriceEntry entry) {
      if (PriceLookup.pending(entry)) {
         return 0.0;
      }

      int qty = Math.max(1, entry.getMinSellCount());
      double base = entry.getSellPrice();
      if (entry.isSellDynamic()) {
         double ref = MarketReference.sellReference(entry);
         if (ref > 0.0) {
            double unit = ref - entry.getSellBelowMarketAmount();
            base = unit * qty;
         }
      }

      if (base <= 0.0) {
         return 0.0;
      }

      base *= 1.0 - PriceLookup.relistDiscount(entry) / 100.0;
      base = Math.max(base, entry.getSellPrice());
      double cost = PurchaseCost.unit(entry) * qty;
      if (cost > 0.0) {
         double minPrice = cost / Math.max(0.01, 1.0 - this.taxPercent() / 100.0);
         if (base < minPrice) {
            base = minPrice;
         }
      }

      return entry.isSellDynamic() || entry.isApAuto() ? Math.ceil(base / 10.0) * 10.0 : Math.ceil(base);
   }

   private String effectiveSellCommandTemplate() {
      String template = this.sellCommandTemplate == null ? "" : this.sellCommandTemplate.trim();
      return template.isEmpty() ? "wystaw {quantity} {price}" : template;
   }

   public void setMinestarSellMode(boolean enabled) {
      this.minestarSellMode = enabled;
   }

   public void setMinestarConfirmationMode(boolean enabled) {
      this.minestarConfirmationMode = enabled;
   }

   public void setAutoSellEnabled(boolean enabled) {
      this.autoSellEnabled = enabled;
   }

   public boolean isAutoSellEnabled() {
      return this.autoSellEnabled;
   }

   public void setAutoRepairEnabled(boolean enabled) {
      this.autoRepairEnabled = enabled;
   }

   public void setRepairCommand(String cmd) {
      this.repairCommand = cmd;
   }

   public void setWebhookUrl(String v) {
      this.webhookUrl = v;
   }

   public void setSellIntervalMs(long ms) {
      this.sellIntervalMs = ms;
   }

   public void setSellTaxPercent(double percent) {
      this.sellTaxPercent = Math.max(0.0, Math.min(100.0, percent));
   }

   public void setController(AutoMarketController controller) {
      this.controller = controller;
   }

   public void setScanner(AutoMarketScanner scanner) {
      this.scanner = scanner;
   }

   public boolean isPauseActive() {
      return this.pauseActive;
   }

   public boolean isMarketLimitReached() {
      return this.marketLimitReached;
   }

   public String getPendingSellCommand() {
      return this.pendingSellCommand;
   }

   public int getSessionListed() {
      return this.minestarConfirmationMode ? AutoMarketHistoryManager.getInstance().getListedCount() : this.sessionListed;
   }

   public int getSessionSold() {
      return this.minestarConfirmationMode ? AutoMarketHistoryManager.getInstance().getSoldCount() : this.sessionSold;
   }

   public double getSessionProfit() {
      return this.minestarConfirmationMode ? AutoMarketHistoryManager.getInstance().getTotalProfit() : this.sessionProfit;
   }

   public boolean onTick(List<PriceEntry> entries) {
      this.lastKnownEntries = entries;
      long now = System.currentTimeMillis();
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player == null) {
         return false;
      }

      if (this.splitState != AutoSellController.SplitState.IDLE) {
         this.tickSplitStateMachine(client, now);
         return true;
      }

      if (this.pendingSellCommand != null) {
         if (now - this.lastActionMs > this.pendingSellDelay) {
            if (client.currentScreen != null) {
               return true;
            }

            if (this.pendingSlotId >= 0 && this.pendingExpectedName != null) {
               ItemStack currentStack = client.player.getInventory().getStack(this.pendingSlotId);
               String currentName = currentStack.isEmpty() ? "" : currentStack.getName().getString();
               if (!currentName.equals(this.pendingExpectedName)) {
                  this.pendingSellCommand = null;
                  this.pendingSlotId = -1;
                  this.pendingExpectedName = null;
                  this.lastInventoryScanMs = 0L;
                  return true;
               }

               if (this.pendingSlotId < 9) {
                  client.player.getInventory().selectedSlot = this.pendingSlotId;
               }
            }

            if (client.player.networkHandler != null) {
               String cmd = this.pendingSellCommand;
               if (cmd.startsWith("/")) {
                  cmd = cmd.substring(1);
               }

               client.player.networkHandler.sendChatCommand(cmd);
            }

            this.pendingSellCommand = null;
            this.pendingSlotId = -1;
            this.pendingExpectedName = null;
            this.pendingSellDelay = 500L;
            this.lastActionMs = now;
         }

         return true;
      } else if (this.pauseActive) {
         if (this.marketLimitReached) {
            this.pauseActive = false;
            this.sendFeedback("&cOsiągnięto limit wystawionych produktów! Wznawiam kupowanie...");
            if (this.controller != null) {
               this.controller.restartScan(now, 0, true);
            }

            return false;
         } else {
            long pauseElapsed = now - this.lastPauseMs;
            if (client.currentScreen != null) {
               if (pauseElapsed > 500L && pauseElapsed % 500L < 50L) {
                  client.execute(() -> {
                     if (client.player != null) {
                        client.player.closeHandledScreen();
                        client.setScreen(null);
                     }
                  });
               }

               if (pauseElapsed > 3000L) {
                  this.pauseActive = false;
                  if (this.controller != null) {
                     this.controller.restartScan(now);
                  }
               }

               return true;
            } else {
               if (now >= this.lastInventoryScanMs && pauseElapsed > this.sellIntervalMs) {
                  this.scanInventoryAndSell(entries);
               }

               boolean hasMore = this.hasItemsToSell(entries);
               if (!hasMore && this.pendingSellCommand == null && pauseElapsed > this.sellIntervalMs + 500L || pauseElapsed > 30000L) {
                  this.pauseActive = false;
                  if (this.controller != null) {
                     this.controller.restartScan(now);
                  }
               }

               return true;
            }
         }
      } else {
         if (client.currentScreen == null && now >= this.lastInventoryScanMs + this.sellIntervalMs && !this.marketLimitReached) {
            this.scanInventoryAndSell(entries);
         }

         return false;
      }
   }

   public boolean shouldTriggerPause(long marketContinuousOpenTime, long lastActionMs) {
      long now = System.currentTimeMillis();
      return !this.pauseActive && !this.marketLimitReached && now - marketContinuousOpenTime > 5000L && now - this.lastPauseMs > 10000L;
   }

   public void startPause() {
      this.pauseActive = true;
      this.lastPauseMs = System.currentTimeMillis();
   }

   /** Kolejnosc sprzedazy: najdrozsze przedmioty (wedlug ceny wystawienia) idą pierwsze. */
   private int[] sellOrder(PlayerInventory inv, List<PriceEntry> entries) {
      double[] value = new double[36];
      java.util.List<Integer> idx = new java.util.ArrayList<>();

      for (int i = 0; i < 36; i++) {
         ItemStack stack = inv.getStack(i);
         if (!stack.isEmpty()) {
            double best = 0.0;

            for (PriceEntry entry : entries) {
               if (entry.isSellEnabled() && this.scanner.matchesForSell(stack, entry)) {
                  best = Math.max(best, this.sellPriceFor(entry));
               }
            }

            value[i] = best;
            idx.add(i);
         }
      }

      idx.sort((a, b) -> Double.compare(value[b], value[a]));
      int[] out = new int[idx.size()];

      for (int k = 0; k < out.length; k++) {
         out[k] = idx.get(k);
      }

      return out;
   }

   private void scanInventoryAndSell(List<PriceEntry> entries) {
      if (!this.marketLimitReached) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.player != null) {
            PlayerInventory inv = client.player.getInventory();

            for (int i : this.sellOrder(inv, entries)) {
               ItemStack stack = inv.getStack(i);
               if (!stack.isEmpty()) {
                  for (PriceEntry entry : entries) {
                     if (entry.isSellEnabled() && !(this.sellPriceFor(entry) <= 0.0) && this.scanner.matchesForSell(stack, entry)) {
                        int sellQuantity = Math.max(1, entry.getMinSellCount());
                        if (stack.getCount() >= sellQuantity) {
                           boolean needsRepair = this.autoRepairEnabled && stack.isDamageable() && stack.getDamage() > 0;
                           this.lastListingItemName = stack.getName().getString();
                           this.lastListingPrice = this.sellPriceFor(entry);
                           SaleLedger.onListing(MarketReference.key(entry), this.lastListingPrice, sellQuantity);
                           this.lastListingAmount = sellQuantity;
                           if (this.minestarSellMode && stack.getCount() > sellQuantity) {
                              this.splitState = AutoSellController.SplitState.OPENING;
                              this.splitStateMs = System.currentTimeMillis();
                              this.splitSourceIndex = i;
                              this.splitHotbarSlot = i < 9 ? i : 0;
                              this.splitKeepCount = sellQuantity;
                              this.splitItemName = stack.getName().getString();
                              this.splitSellPrice = this.sellPriceFor(entry);
                              this.splitNeedsRepair = needsRepair;
                              return;
                           }

                           int hotbarSlot = i < 9 ? i : 0;
                           if (i < 9) {
                              client.player.getInventory().selectedSlot = i;
                           } else {
                              client.player.getInventory().selectedSlot = 0;
                              if (client.interactionManager != null) {
                                 int syncId = client.player.playerScreenHandler.syncId;
                                 client.interactionManager.clickSlot(syncId, i, 0, SlotActionType.SWAP, client.player);
                              }
                           }

                           String template = this.effectiveSellCommandTemplate();
                           String cmd = template.replace("{quantity}", String.valueOf(sellQuantity))
                              .replace("{price}", String.valueOf((long)this.sellPriceFor(entry)));
                           if (cmd.startsWith("/")) {
                              cmd = cmd.substring(1);
                           }

                           if (needsRepair) {
                              String repCmd = this.repairCommand;
                              if (repCmd.startsWith("/")) {
                                 repCmd = repCmd.substring(1);
                              }

                              client.player.networkHandler.sendChatCommand(repCmd);
                              this.pendingSellCommand = cmd;
                              this.pendingSellDelay = this.sellIntervalMs + 300L;
                           } else {
                              this.pendingSellCommand = cmd;
                              this.pendingSellDelay = this.sellIntervalMs;
                           }

                           this.lastActionMs = System.currentTimeMillis();
                           this.lastInventoryScanMs = this.lastActionMs + this.sellIntervalMs;
                           this.pendingSlotId = i < 9 ? i : 0;
                           this.pendingExpectedName = stack.getName().getString();
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void tickSplitStateMachine(MinecraftClient client, long now) {
      if (client.player == null) {
         this.resetSplit();
      } else if (now - this.splitStateMs > 4000L && this.splitState != AutoSellController.SplitState.OPENING) {
         this.sendFeedback("&cSplit timeout — anuluję sprzedaż tej partii.");
         if (client.currentScreen instanceof InventoryScreen) {
            client.player.closeHandledScreen();
         }

         this.resetSplit();
         this.lastInventoryScanMs = now + this.sellIntervalMs;
      } else {
         switch (this.splitState) {
            case OPENING:
               if (!(client.currentScreen instanceof InventoryScreen)) {
                  client.setScreen(new InventoryScreen(client.player));
                  this.splitStateMs = now;
               } else {
                  if (now - this.splitStateMs < 350L) {
                     return;
                  }

                  this.splitState = AutoSellController.SplitState.SPLITTING;
                  this.splitStateMs = now;
               }
               break;
            case SPLITTING:
               if (!(client.currentScreen instanceof InventoryScreen)) {
                  this.splitState = AutoSellController.SplitState.OPENING;
                  this.splitStateMs = now;
                  return;
               }

               if (!this.performSplitClicks(client)) {
                  this.sendFeedback("&cBrak wolnego slotu na split — pomijam.");
                  client.player.closeHandledScreen();
                  this.resetSplit();
                  this.lastInventoryScanMs = now + this.sellIntervalMs;
                  return;
               }

               this.splitState = AutoSellController.SplitState.VERIFYING;
               this.splitStateMs = now;
               break;
            case VERIFYING:
               ItemStack held = client.player.getInventory().getStack(this.splitHotbarSlot);
               if (!held.isEmpty() && held.getName().getString().equals(this.splitItemName) && held.getCount() == this.splitKeepCount) {
                  this.splitState = AutoSellController.SplitState.CLOSING;
                  this.splitStateMs = now;
               }
               break;
            case CLOSING:
               if (client.currentScreen instanceof InventoryScreen) {
                  client.player.closeHandledScreen();
                  return;
               }

               if (this.splitHotbarSlot < 9) {
                  client.player.getInventory().selectedSlot = this.splitHotbarSlot;
               }

               String cmd = this.effectiveSellCommandTemplate()
                  .replace("{quantity}", String.valueOf(this.splitKeepCount))
                  .replace("{price}", String.valueOf((int)this.splitSellPrice));
               if (cmd.startsWith("/")) {
                  cmd = cmd.substring(1);
               }

               if (this.splitNeedsRepair) {
                  String repCmd = this.repairCommand.startsWith("/") ? this.repairCommand.substring(1) : this.repairCommand;
                  client.player.networkHandler.sendChatCommand(repCmd);
                  this.pendingSellDelay = this.sellIntervalMs + 300L;
               } else {
                  this.pendingSellDelay = this.sellIntervalMs;
               }

               this.pendingSellCommand = cmd;
               this.pendingSlotId = this.splitHotbarSlot;
               this.pendingExpectedName = this.splitItemName;
               this.lastActionMs = now;
               this.lastInventoryScanMs = now + this.sellIntervalMs;
               this.resetSplit();
               break;
            default:
               this.resetSplit();
         }
      }
   }

   private boolean performSplitClicks(MinecraftClient client) {
      PlayerInventory inv = client.player.getInventory();
      int syncId = client.player.currentScreenHandler.syncId;
      if (this.splitSourceIndex >= 9 && this.splitSourceIndex != this.splitHotbarSlot) {
         int srcScreen = this.hotbarToScreenSlot(this.splitSourceIndex);
         client.interactionManager.clickSlot(syncId, srcScreen, this.splitHotbarSlot, SlotActionType.SWAP, client.player);
      }

      ItemStack source = inv.getStack(this.splitHotbarSlot);
      if (!source.isEmpty() && source.getCount() > this.splitKeepCount) {
         int emptyInvIndex = -1;

         for (int s = 0; s < 36; s++) {
            if (s != this.splitHotbarSlot && inv.getStack(s).isEmpty()) {
               emptyInvIndex = s;
               break;
            }
         }

         if (emptyInvIndex == -1) {
            return false;
         }

         int sourceSlot = this.hotbarToScreenSlot(this.splitHotbarSlot);
         int emptySlot = this.hotbarToScreenSlot(emptyInvIndex);
         client.interactionManager.clickSlot(syncId, sourceSlot, 0, SlotActionType.PICKUP, client.player);

         for (int k = 0; k < this.splitKeepCount; k++) {
            client.interactionManager.clickSlot(syncId, sourceSlot, 1, SlotActionType.PICKUP, client.player);
         }

         client.interactionManager.clickSlot(syncId, emptySlot, 0, SlotActionType.PICKUP, client.player);
         return true;
      } else {
         return true;
      }
   }

   private void resetSplit() {
      this.splitState = AutoSellController.SplitState.IDLE;
      this.splitStateMs = 0L;
      this.splitSourceIndex = -1;
      this.splitHotbarSlot = -1;
      this.splitKeepCount = 0;
      this.splitItemName = null;
      this.splitSellPrice = 0.0;
      this.splitNeedsRepair = false;
   }

   private int hotbarToScreenSlot(int invIndex) {
      return invIndex < 9 ? 36 + invIndex : invIndex;
   }

   public boolean hasItemsToSell(List<PriceEntry> entries) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player == null) {
         return false;
      }

      PlayerInventory inv = client.player.getInventory();

      for (int i = 0; i < 36; i++) {
         ItemStack stack = inv.getStack(i);
         if (!stack.isEmpty()) {
            for (PriceEntry entry : entries) {
               if (entry.isSellEnabled() && !(this.sellPriceFor(entry) <= 0.0) && this.scanner.matchesForSell(stack, entry)) {
                  int sellQuantity = Math.max(1, entry.getMinSellCount());
                  if (stack.getCount() >= sellQuantity) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean isMarketLimitText(String cleanTextLower) {
      String normalized = this.normalizeSignalText(cleanTextLower);
      return !normalized.contains("limit itemow")
            && !normalized.contains("limit produktow")
            && !normalized.contains("limit wystawionych")
            && !normalized.contains("osiagnales limit")
            && (!normalized.contains("osiagn") || !normalized.contains("limit"))
         ? cleanTextLower.contains("limit produktów")
            || cleanTextLower.contains("limit wystawionych")
            || cleanTextLower.contains("osiągnąłeś limit")
            || cleanTextLower.contains("osiagnales limit")
            || cleanTextLower.contains("limit możesz zwiększyć")
            || cleanTextLower.contains("limit mozesz zwiekszyc")
            || cleanTextLower.contains("osiagn") && cleanTextLower.contains("limit")
         : true;
   }

   private String normalizeSignalText(String text) {
      String clean = ItemStackExtractor.toReadablePlain(text == null ? "" : text).toLowerCase(Locale.ROOT);
      clean = Normalizer.normalize(clean, Form.NFD).replaceAll("\\p{M}", "");
      clean = this.replacePolishLetters(clean);
      return clean.replace('ł', 'l')
         .replace('Ł', 'L')
         .replace('ą', 'a')
         .replace('ę', 'e')
         .replace('ó', 'o')
         .replace('ń', 'n')
         .replace('ż', 'z')
         .replace('ź', 'z')
         .replace('ć', 'c')
         .replace('ś', 's');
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

   private void triggerMarketLimit() {
      this.marketLimitReached = true;
      this.pendingSellCommand = null;
      if (this.pauseActive) {
         this.sendFeedback("&cOsiągnięto limit wystawionych produktów! Wznawiam kupowanie...");
         if (this.controller != null) {
            this.controller.restartScan(System.currentTimeMillis(), 0, true);
         }
      }
   }

   public void onTitleMessage(String cleanTextLower) {
      if (!this.minestarConfirmationMode) {
         String normalized = this.normalizeSignalText(cleanTextLower);
         if (this.isRapyTitleSale(normalized)) {
            this.onChatMessage(normalized);
         } else if (this.isListingConfirmation(cleanTextLower)) {
            this.onChatMessage(cleanTextLower);
         } else if (this.minestarSellMode && !this.marketLimitReached) {
            if (this.isMarketLimitText(cleanTextLower)) {
               this.triggerMarketLimit();
            }
         }
      }
   }

   private boolean isRapyTitleSale(String normalizedText) {
      return normalizedText != null && normalizedText.contains("przedmiot zostal kupiony") && normalizedText.contains("za");
   }

   private boolean isListingConfirmation(String text) {
      String normalized = this.normalizeSignalText(text);
      return normalized.contains("wystawiono produkt")
         || normalized.contains("wystawiono przedmiot")
         || normalized.contains("successfully listed")
         || normalized.contains("pomyslnie wystawiles") && (normalized.contains("item") || normalized.contains("przedmiot") || normalized.contains("produkt"));
   }

   public void onChatMessage(String cleanTextLower) {
      if (!this.minestarConfirmationMode) {
         if (!cleanTextLower.contains("[bk") && !cleanTextLower.contains("bk rynek") && !cleanTextLower.contains("bk sprzedaż")) {
            if (this.isMarketLimitText(cleanTextLower)) {
               this.triggerMarketLimit();
            } else if (!this.isListingConfirmation(cleanTextLower)) {
               boolean isError = cleanTextLower.contains("prawdopodobnie")
                  || cleanTextLower.contains("usun")
                  || cleanTextLower.contains("juz sprzedane")
                  || cleanTextLower.contains("already sold");
               boolean isMinestarSale = (cleanTextLower.contains("twój przedmiot") || cleanTextLower.contains("twoj przedmiot"))
                  && (cleanTextLower.contains("został kupiony") || cleanTextLower.contains("zostal kupiony"));
               boolean rapyTitleSale = this.isRapyTitleSale(this.normalizeSignalText(cleanTextLower));
               if (!isError
                  && (
                     rapyTitleSale
                        || cleanTextLower.contains("sprzedany")
                        || cleanTextLower.contains("bought") && !cleanTextLower.contains("you bought")
                        || cleanTextLower.contains("sold")
                        || cleanTextLower.contains("dodane")
                        || cleanTextLower.contains("zarobek")
                        || cleanTextLower.contains("sprzedales")
                        || cleanTextLower.contains("sprzedano")
                        || isMinestarSale
                  )) {
                  this.sessionSold++;
                  String profit = this.extractPrice(cleanTextLower);
                  double profitValue = 0.0;
                  if (!"???".equals(profit)) {
                     profitValue = AutoMarketScanner.parsePriceWithSuffix(profit);
                     if (profitValue > 0.0) {
                        this.sessionProfit += profitValue;
                     }
                  }

                  if (profitValue > 0.0) {
                     SaleLedger.onSale(profitValue, this.taxPercent());
                  }

                  AutoMarketHistoryManager historyManager = AutoMarketHistoryManager.getInstance();
                  if (historyManager != null) {
                     historyManager.incrementSold();
                     historyManager.decrementListed();
                     if (profitValue > 0.0) {
                        historyManager.addProfit(profitValue);
                     }
                  }

                  String msg = Localizator.translate("modules.notifications.auto_market.sold", profit);
                  this.sendFeedback("§a" + msg);
                  if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                     String serverAddr = MinecraftClient.getInstance().getCurrentServerEntry() != null ? MinecraftClient.getInstance().getCurrentServerEntry().address : "local";
                     String itemName = this.findItemNameByPrice(profit);
                     DiscordWebhook.sendSaleNotification(this.webhookUrl, profit, serverAddr, itemName, "---");
                  }

                  if (this.marketLimitReached) {
                     this.marketLimitReached = false;
                  }
               }
            } else if (this.hasPendingListingContext()) {
               this.sessionListed++;
               AutoMarketHistoryManager.getInstance().incrementListed();
               if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                  String serverAddr = MinecraftClient.getInstance().getCurrentServerEntry() != null ? MinecraftClient.getInstance().getCurrentServerEntry().address : "local";
                  DiscordWebhook.sendListingNotification(
                     this.webhookUrl, this.lastListingItemName, String.valueOf((int)this.lastListingPrice), serverAddr, this.lastListingAmount
                  );
               }

               this.clearPendingListingContext();
            }
         }
      }
   }

   public void onMinestarEvent(MinestarMessages.Event event) {
      if (this.minestarConfirmationMode && event != null) {
         switch (event.kind()) {
            case PURCHASE:
            default:
               break;
            case LIMIT:
               this.minestarMarketLimit = event.marketLimit();
               boolean first = !this.marketLimitReached;
               boolean wasPaused = this.pauseActive;
               this.marketLimitReached = true;
               this.pauseActive = false;
               this.pendingSellCommand = null;
               this.pendingSlotId = -1;
               this.pendingExpectedName = null;
               this.resetSplit();
               this.clearPendingListingContext();
               if (first) {
                  this.sendFeedback("§cLimit rynku: " + this.minestarMarketLimit + ". Wznawiam kupowanie.");
                  if (wasPaused && this.controller != null) {
                     this.controller.restartScan(System.currentTimeMillis(), 0, true);
                  }
               }
               break;
            case LISTING:
               if (this.hasPendingListingContext()
                  && this.lastListingAmount == event.quantity()
                  && (int)this.lastListingPrice == event.amount()
                  && this.webhookUrl != null
                  && !this.webhookUrl.isEmpty()) {
                  DiscordWebhook.sendListingNotification(
                     this.webhookUrl, this.lastListingItemName, event.displayPrice(), this.minestarServerAddress(), event.quantity()
                  );
               }

               this.clearPendingListingContext();
               break;
            case SALE:
               this.marketLimitReached = false;
               String proceeds = AutoMarketHistoryManager.formatPrice(event.proceeds(this.sellTaxPercent));
               this.sendFeedback("§a" + Localizator.translate("modules.notifications.auto_market.sold", proceeds));
               if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                  String itemName = null;

                  for (PriceEntry entry : this.lastKnownEntries) {
                     if (entry.isSellEnabled() && (int)entry.getSellPrice() == event.amount()) {
                        String storedName = entry.getName();
                        itemName = ItemStackExtractor.toReadablePlain(storedName == null ? "" : storedName.replaceAll("&(?=[0-9A-FK-ORXa-fk-orx])", "§"));
                        break;
                     }
                  }

                  DiscordWebhook.sendSaleNotification(this.webhookUrl, proceeds, this.minestarServerAddress(), itemName, "---");
               }
         }
      }
   }

   private String minestarServerAddress() {
      ServerInfo server = MinecraftClient.getInstance().getCurrentServerEntry();
      return server == null ? "local" : server.address;
   }

   private boolean hasPendingListingContext() {
      return this.lastListingAmount > 0 && this.lastListingPrice > 0.0 && this.lastListingItemName != null && !this.lastListingItemName.isBlank();
   }

   private void clearPendingListingContext() {
      this.lastListingItemName = "";
      this.lastListingPrice = 0.0;
      this.lastListingAmount = 0;
   }

   public void reset() {
      this.pauseActive = false;
      this.lastPauseMs = 0L;
      this.lastInventoryScanMs = 0L;
      this.marketLimitReached = false;
      this.pendingSellCommand = null;
      this.pendingSellDelay = 500L;
      this.lastActionMs = 0L;
      this.resetSplit();
   }

   public void resetSessionStats() {
      this.sessionListed = 0;
      this.sessionSold = 0;
      this.sessionProfit = 0.0;
   }

   private String findItemNameByPrice(String profitStr) {
      try {
         double profitVal = AutoMarketScanner.parsePriceWithSuffix(profitStr);
         double taxFactor = 1.0 - this.sellTaxPercent / 100.0;

         for (PriceEntry entry : this.lastKnownEntries) {
            if (entry.isSellEnabled() && Math.round(entry.getSellPrice() * taxFactor) == Math.round(profitVal)) {
               return entry.getName();
            }
         }
      } catch (Exception var8) {
      }

      return null;
   }

   private String extractPrice(String msg) {
      try {
         Pattern priorityPattern = Pattern.compile("(?:dodane|profit|zarobek|otrzymasz|za|sold for)\\s*([\\d\\s.,]+[kKmMldLD]?)\\s*\\$");
         Matcher priorityMatcher = priorityPattern.matcher(msg);
         if (priorityMatcher.find()) {
            return priorityMatcher.group(1).trim();
         }

         Pattern minestarPattern = Pattern.compile("(?:za)\\s*([0-9][0-9\\s.,]*[kKmMldLD]?)");
         Matcher minestarMatcher = minestarPattern.matcher(msg);
         if (minestarMatcher.find()) {
            return minestarMatcher.group(1).trim();
         }

         Pattern pattern = Pattern.compile("([\\d\\s.,]+[kKmMldLD]?)\\s*\\$");
         Matcher matcher = pattern.matcher(msg);
         if (matcher.find()) {
            return matcher.group(1).trim();
         }
      } catch (Exception var8) {
      }

      return "???";
   }

   private void sendFeedback(String msg) {
      MarketFeedback.show(msg);
   }

   private enum SplitState {
      IDLE,
      OPENING,
      SPLITTING,
      VERIFYING,
      CLOSING;
   }
}
