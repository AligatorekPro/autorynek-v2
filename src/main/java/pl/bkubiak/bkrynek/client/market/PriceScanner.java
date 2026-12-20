package pl.bkubiak.bkrynek.client.market;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.client.gui.MarketDisplayNames;
import pl.bkubiak.bkrynek.client.market.clean.AhCategories;
import pl.bkubiak.bkrynek.client.market.clean.MarketReference;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.core.util.AutoPricer;

/**
 * Skan autocen pod osobnym bindem: nie wlacza autorynku. Ustawia sortowanie "Najnowsze", przechodzi caly rynek
 * strona po stronie (slot 50), czyta ceny, liczy cene rynkowa dla przedmiotow z autocenami, wpisuje ceny do listy
 * i zapisuje raport do pliku.
 */
public final class PriceScanner {
   private static final Pattern PAGE = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");
   private static int state = 0;
   private static final Map<PriceEntry, Map<String, Double>> OBS = new IdentityHashMap<>();
   private static final Set<String> TARGET_MATS = new HashSet<>();
   private static boolean evalAll = false;
   private static int targets = 0;
   private static String profileName = "";
   private static long startMs = 0L;
   private static long scanStartMs = 0L;
   private static long stateMs = 0L;
   private static long nextMs = 0L;
   private static long pageSeenMs = 0L;
   private static int curPage = -1;
   private static int totalPages = 0;
   private static int retries = 0;
   private static int fix = 0;
   private static int lastCount = -1;
   private static int pagesScanned = 0;
   private static int offersRead = 0;
   private static boolean pageRead = false;
   private static final Map<String, Integer> MAT_SEEN = new HashMap<>();
   private static int curSeen = 0;

   private PriceScanner() {
   }

   public static boolean isActive() {
      return state != 0;
   }

   private static void msg(MinecraftClient mc, String text) {
      if (mc.player != null) {
         mc.player.sendMessage(Text.literal(text), false);
      }
   }

   private static String normMat(String material) {
      String m = material.trim().toLowerCase(Locale.ROOT);
      return m.contains(":") ? m : "minecraft:" + m;
   }

   public static synchronized void start() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.getNetworkHandler() == null) {
         return;
      }

      if (state != 0) {
         state = 0;
         OBS.clear();
         msg(mc, "§eSkan cen anulowany");
         return;
      }

      ServerEntry p = BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
      if (p == null) {
         msg(mc, "§cBrak aktywnego profilu");
         return;
      }

      profileName = p.profileName;
      targets = 0;
      evalAll = false;
      TARGET_MATS.clear();

      for (PriceEntry e : ClientPriceListManager.getPriceListForProfile(profileName)) {
         if (Boolean.TRUE.equals(e.apAuto) && !Boolean.TRUE.equals(e.apLocked)) {
            targets++;
            if (e.material == null || e.material.isBlank()) {
               evalAll = true;
            } else {
               TARGET_MATS.add(normMat(e.material));
            }
         }
      }

      if (targets == 0) {
         msg(mc, "§cBrak przedmiotów z autocenami do skanu (dodaj je z włączonymi autocenami albo użyj Zaznacz)");
         return;
      }

      if (SearchAutomationController.isActive()) {
         SearchAutomationController.cancel();
         msg(mc, "§eZatrzymałem autorynek na czas skanu cen");
      }

      OBS.clear();
      MAT_SEEN.clear();
      long now = System.currentTimeMillis();
      startMs = now;
      scanStartMs = 0L;
      stateMs = now;
      curPage = -1;
      totalPages = 0;
      retries = 0;
      fix = 0;
      pagesScanned = 0;
      offersRead = 0;
      lastCount = -1;
      pageRead = false;
      state = 1;
      if (!(mc.currentScreen instanceof HandledScreen)) {
         String cmd = p.marketCommands != null && !p.marketCommands.isEmpty() ? p.marketCommands.getFirst() : "/ah";
         mc.getNetworkHandler().sendChatCommand(cmd.startsWith("/") ? cmd.substring(1) : cmd);
      }

      msg(mc, "§eSkan cen: skanuję cały rynek (" + targets + " przedmiotów z autocenami). Bind jeszcze raz = anuluj");
   }

   private static void click(MinecraftClient mc, ScreenHandler handler, int slot, int button) {
      mc.interactionManager.clickSlot(handler.syncId, slot, button, SlotActionType.PICKUP, mc.player);
   }

   private static String underlined(ItemStack stack) {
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

   private static int countItems(List<Slot> slots) {
      int c = 0;

      for (int i = 0; i < Math.min(slots.size(), 45); i++) {
         if (slots.get(i).hasStack()) {
            c++;
         }
      }

      return c;
   }

   private static void readPage(List<Slot> slots) {
      for (int i = 0; i < Math.min(slots.size(), 45); i++) {
         Slot s = slots.get(i);
         if (s != null && s.hasStack()) {
            offersRead++;
            String id = Registries.ITEM.getId(s.getStack().getItem()).toString();
            if (evalAll || TARGET_MATS.contains(id)) {
               MAT_SEEN.merge(id, 1, Integer::sum);
               CleanMarketEngine.Observed o = CleanMarketEngine.scanSlot(s);
               if (o != null) {
                  OBS.computeIfAbsent(o.entry(), k -> new HashMap<>()).put(o.key(), o.unit());
               }
            }
         }
      }
   }

   private static double pagesPerSecond(long now) {
      return scanStartMs > 0L && now > scanStartMs ? pagesScanned * 1000.0 / (now - scanStartMs) : 0.0;
   }

   /** Zwraca true, gdy ekran obsluzono tutaj (kontroler rynku ma go pominac). */
   public static boolean onScreenRender(Text title, ScreenHandler handler, List<Slot> slots) {
      if (state == 0) {
         return false;
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || mc.interactionManager == null || handler == null || slots == null) {
         return false;
      }

      long now = System.currentTimeMillis();
      if (now - startMs > 900000L) {
         finish(mc, "przekroczono czas");
         return true;
      }

      String t = title.getString().toLowerCase(Locale.ROOT);
      if (state == 1) {
         if (t.contains("rynek")) {
            state = 3;
            fix = 0;
            nextMs = now + 400L;
            stateMs = now;
         } else if (now - stateMs > 8000L) {
            finish(mc, "rynek się nie otworzył");
         }

         return true;
      }

      if (state == 3) {
         if (now < nextMs) {
            return true;
         }

         String cur = slots.size() > 53 ? underlined(slots.get(53).getStack()) : null;
         if (cur != null && AhCategories.norm(cur).contains("najnowsze")) {
            state = 2;
            scanStartMs = now;
            stateMs = now;
         } else if (fix < 10 && slots.size() > 53) {
            fix++;
            click(mc, handler, 53, 1);
            nextMs = now + 300L;
         } else {
            msg(mc, "§eNie udało się ustawić sortowania Najnowsze - skanuję bez niego");
            state = 2;
            scanStartMs = now;
            stateMs = now;
         }

         return true;
      }

      Matcher m = PAGE.matcher(t);
      if (!t.contains("rynek") || !m.find()) {
         if (now - stateMs > 6000L) {
            finish(mc, "nie widzę numeru strony w tytule okna");
         }

         return true;
      }

      int k;
      int n;
      try {
         k = Integer.parseInt(m.group(1));
         n = Integer.parseInt(m.group(2));
      } catch (Exception ex) {
         return true;
      }

      totalPages = n;
      if (k != curPage) {
         curPage = k;
         pageRead = false;
         pageSeenMs = now;
         stateMs = now;
         retries = 0;
         lastCount = -1;
      }

      if (!pageRead) {
         int c = countItems(slots);
         long waited = now - pageSeenMs;
         boolean stable = c > 0 && c == lastCount;
         lastCount = c;
         if (stable && waited >= 20L || waited >= 600L) {
            readPage(slots);
            pageRead = true;
            pagesScanned++;
            if (curPage >= totalPages) {
               finish(mc, null);
            } else {
               click(mc, handler, 50, 0);
               stateMs = now;
            }
         }
      } else if (now - stateMs > 1200L) {
         retries++;
         if (retries > 3) {
            finish(mc, "nie udało się przejść dalej (strona " + curPage + "/" + totalPages + ")");
         } else {
            click(mc, handler, 50, 0);
            stateMs = now;
         }
      }

      return true;
   }

   private static void finish(MinecraftClient mc, String error) {
      state = 0;
      long now = System.currentTimeMillis();
      double sec = Math.max(0.001, (now - (scanStartMs > 0L ? scanStartMs : startMs)) / 1000.0);
      if (error != null) {
         msg(mc, "§cSkan cen przerwany: " + error);
      }

      compute(mc, error, sec);
      OBS.clear();
      MAT_SEEN.clear();
      if (mc.player != null) {
         mc.player.closeHandledScreen();
      }
   }

   private static String fmt(double v) {
      return v <= 0.0 ? "-" : String.format(Locale.US, "%,.0f", v);
   }

   private static String label(PriceEntry e) {
      String n = e.name != null && !e.name.isBlank() ? MarketDisplayNames.plain(e.name) : null;
      String base = n != null && !n.isBlank() ? n : (e.material == null ? "?" : e.material.replace("minecraft:", ""));
      return base.length() > 30 ? base.substring(0, 30) : base;
   }

   private static String row(String name, int samples, double ref, double buyOld, double buyNew, double sellOld, double sellNew, String note) {
      return String.format(
         Locale.US, "%-30s | %3d/%-4d ofert | rynek %11s | kupno %11s -> %11s | sprzedaż %11s -> %11s | %s%n", name, samples, curSeen, fmt(ref), fmt(buyOld), fmt(buyNew), fmt(sellOld), fmt(sellNew), note
      );
   }

   private static void compute(MinecraftClient mc, String error, double sec) {
      ServerEntry p = BkRynekClient.findServerEntryByProfile(profileName);
      boolean profileUnit = p != null && Boolean.TRUE.equals(p.unitMode);
      List<PriceEntry> list = ClientPriceListManager.getPriceListForProfile(profileName);
      long now = System.currentTimeMillis();
      int updated = 0;
      int noData = 0;
      int jumped = 0;
      int locked = 0;
      int total = 0;
      StringBuilder rows = new StringBuilder();
      List<String> changes = new ArrayList<>();

      for (PriceEntry e : list) {
         if (Boolean.TRUE.equals(e.apAuto)) {
            total++;
            String name = label(e);
            curSeen = e.material == null ? 0 : MAT_SEEN.getOrDefault(normMat(e.material), 0);
            double oldBuy = e.maxPrice;
            double oldSell = e.sellPrice;
            if (Boolean.TRUE.equals(e.apLocked)) {
               locked++;
               rows.append(row(name, 0, e.apScanPrice, oldBuy, oldBuy, oldSell, oldSell, "zablokowana"));
            } else {
               Map<String, Double> m = OBS.get(e);
               int samples = m == null ? 0 : m.size();
               if (samples >= 3) {
                  double[] arr = m.values().stream().mapToDouble(Double::doubleValue).sorted().toArray();
                  double ref = MarketReference.floor(arr);
                  if (applyRef(e, ref, profileUnit, now)) {
                     updated++;
                     rows.append(row(name, samples, ref, oldBuy, e.maxPrice, oldSell, e.sellPrice, "ustawiono"));
                     changes.add(name + ": kupno " + fmt(oldBuy) + " -> " + fmt(e.maxPrice) + ", sprzedaż " + fmt(oldSell) + " -> " + fmt(e.sellPrice));
                  } else {
                     jumped++;
                     rows.append(row(name, samples, ref, oldBuy, oldBuy, oldSell, oldSell, "duży skok ceny - potwierdź kolejnym skanem"));
                  }
               } else {
                  noData++;
                  rows.append(row(name, samples, 0.0, oldBuy, oldBuy, oldSell, oldSell, curSeen > 0 ? "bez danych: oferty tego przedmiotu są, ale filtr (nazwa/lore) nie pasuje" : "bez danych: brak ofert tego przedmiotu"));
               }
            }
         }
      }

      if (updated > 0) {
         try {
            ClientPriceListManager.addProfile(profileName, list);
            ClientPriceListManager.syncMemoryToConfig(BkRynekClient.serversConfig);
            ConfigLoader.saveAllConfigs(BkRynekClient.serversConfig);
            SearchAutomationController.refreshSettings();
         } catch (Exception ex) {
            msg(mc, "§cNie udało się zapisać cen: " + ex.getMessage());
         }
      }

      double pps = pagesScanned / sec;
      String header = String.format(
         Locale.US,
         "AK Rynek - raport skanu cen%nData: %s%nProfil: %s%nStron: %d/%d w %.1f s (%.1f str/s), przeczytanych ofert: %d%nPrzedmioty z autocenami: %d, ustawiono: %d, bez danych: %d, duży skok: %d, zablokowane: %d%s%n%n",
         LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
         profileName,
         pagesScanned,
         totalPages,
         sec,
         pps,
         offersRead,
         total,
         updated,
         noData,
         jumped,
         locked,
         error != null ? "\nSkan przerwany: " + error : ""
      );
      String fileName = "skan-cen-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".txt";
      String savedAs = null;

      try {
         Path dir = FabricLoader.getInstance().getConfigDir().resolve("autorynek").resolve("raporty");
         Files.createDirectories(dir);
         Files.writeString(dir.resolve(fileName), header + rows, StandardCharsets.UTF_8);
         savedAs = "config/autorynek/raporty/" + fileName;
      } catch (Exception ignored) {
      }

      msg(
         mc,
         String.format(Locale.US, "§aSkan cen: %d stron w %.0f s (%.1f str/s). Ustawiono %d/%d, bez danych %d", pagesScanned, sec, pps, updated, total, noData)
            + (jumped > 0 ? ", duży skok " + jumped + " (zrób skan jeszcze raz)" : "")
      );

      for (int i = 0; i < Math.min(changes.size(), 10); i++) {
         msg(mc, "§7" + changes.get(i));
      }

      if (changes.size() > 10) {
         msg(mc, "§7... i " + (changes.size() - 10) + " więcej w raporcie");
      }

      if (savedAs != null) {
         msg(mc, "§eRaport: " + savedAs);
      }
   }

   /**
    * Zapisuje ceny dla wpisu na podstawie ceny rynkowej (za sztuke). Zwraca false, gdy cena skoczyla zbyt mocno
    * i czeka na potwierdzenie kolejnym skanem (nie dotyczy cen starszych niz okno kontroli skoku).
    */
   public static boolean applyRef(PriceEntry e, double ref, boolean profileUnit, long now) {
      double old = e.apScanPrice;
      boolean recent = e.apScanTime > 0L && now - e.apScanTime <= AutoPricer.jumpWindowMs;
      if (old > 0.0 && recent && AutoPricer.jumpPercent > 0 && Math.abs(ref - old) / old * 100.0 > AutoPricer.jumpPercent) {
         double pend = e.apPendingPrice;
         if (!(pend > 0.0) || !(Math.abs(ref - pend) / pend * 100.0 <= 10.0)) {
            e.apPendingPrice = ref;
            return false;
         }
      }

      e.apPendingPrice = 0.0;
      e.apScanPrice = ref;
      e.apScanTime = now;
      boolean unit = Boolean.TRUE.equals(e.unitMode) || profileUnit;
      int buyQty = unit ? 1 : Math.max(1, e.requiredCount == null ? 1 : e.requiredCount);
      int sellQty = Math.max(1, e.sellCount == null ? 1 : e.sellCount);
      double buyRaw = (ref - e.apBuyAmount) * buyQty;
      e.maxPrice = AutoPricer.buyPrice(buyRaw);
      double undercut = e.apSellAmount;
      double sellUnit = AutoPricer.sellUnit(ref, undercut);
      e.sellPrice = sellUnit > 0.0 ? sellUnit * sellQty : 0.0;
      return true;
   }

   /** Linijka na HUD: postep skanu (strony na sekunde) albo kiedy ostatnio zaktualizowano ceny. */
   public static String hudRow() {
      if (state != 0) {
         if (state != 2) {
            return "Skan cen: przygotowanie (rynek, sortowanie Najnowsze)...";
         }

         int have = 0;

         for (Map<String, Double> m : OBS.values()) {
            if (m.size() >= 3) {
               have++;
            }
         }

         return String.format(
            Locale.US, "Skan cen: strona %d/%d · %.1f str/s · ceny znalezione %d/%d", Math.max(curPage, 1), totalPages, pagesPerSecond(System.currentTimeMillis()), have, targets
         );
      }

      ServerEntry p = BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
      if (p == null || !Boolean.TRUE.equals(p.autoPrice)) {
         return null;
      }

      long oldest = Long.MAX_VALUE;
      boolean any = false;

      for (PriceEntry e : ClientPriceListManager.getPriceListForProfile(p.profileName)) {
         if (Boolean.TRUE.equals(e.apAuto) && !Boolean.TRUE.equals(e.apLocked)) {
            any = true;
            oldest = Math.min(oldest, e.apScanTime);
         }
      }

      if (!any) {
         return null;
      } else if (oldest <= 0L) {
         return "Ceny: brak skanu (użyj bindu)";
      } else {
         long min = (System.currentTimeMillis() - oldest) / 60000L;
         return "Ceny: skan " + min + " min temu" + (AutoPricer.isStale(oldest) ? " (stare!)" : "");
      }
   }
}
