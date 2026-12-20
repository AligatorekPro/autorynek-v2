package pl.bkubiak.bkrynek.client.market;

import pl.bkubiak.bkrynek.client.market.clean.MarketReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketScanner;
import pl.bkubiak.bkrynek.client.market.clean.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.core.scan.ScanResult;
import pl.bkubiak.bkrynek.market.ProfileCodec;



public final class CleanMarketEngine {
   private static final AutoMarketScanner SCANNER = new AutoMarketScanner();
   private static long version = Long.MIN_VALUE;
   private static String profile = "";
   private static final List<PriceEntry> ordered = new ArrayList<>();
   private static final Map<String, List<PriceEntry>> entries = new HashMap<>();
   private static final Map<PriceEntry, pl.bkubiak.bkrynek.core.config.PriceEntry> originals = new IdentityHashMap<>();

   private static void refresh() {
      ServerEntry p = BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
      if (p != null) {
         SCANNER.setLoreRegex(p.loreRegex);
         SCANNER.setLoreSellerRegex(p.loreSellerRegex);
         if (version != ClientPriceListManager.getVersion() || !profile.equals(p.profileName)) {
            entries.clear();
            originals.clear();
            ordered.clear();
            profile = p.profileName;
            version = ClientPriceListManager.getVersion();

            for (pl.bkubiak.bkrynek.core.config.PriceEntry item : ClientPriceListManager.getPriceListForProfile(profile)) {
               PriceEntry clean = (PriceEntry)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(item), PriceEntry.class);
               clean.setMinBuyCount(item.requiredCount == null ? 1 : item.requiredCount);
               clean.setMinSellCount(item.sellCount == null ? 1 : item.sellCount);
               clean.setUnitMode(Boolean.TRUE.equals(item.unitMode));
               if (item.enchantments == null) {
                  clean.setEnchantments(new HashMap<>());
               }

               if (item.bannedEnchantsList == null) {
                  clean.setBannedEnchantsList(new ArrayList<>());
               }

               Identifier itemId = Identifier.tryParse(Objects.toString(item.material, ""));
               if (itemId != null && Registries.ITEM.get(itemId) instanceof BlockItem) {
                  clean.setEnchantments(new HashMap<>());
               }

               ordered.add(clean);
               originals.put(clean, item);
               String material = item.material != null && !item.material.isBlank() ? item.material.replace("minecraft:", "").toLowerCase(Locale.ROOT) : "*";
               entries.computeIfAbsent(material, k -> new ArrayList<>()).add(clean);
            }
         }
      }
   }

   public static synchronized List<PriceEntry> allEntries() {
      refresh();
      return new ArrayList<>(ordered);
   }

   /** Wpis konfiguracji (core) odpowiadajacy wpisowi kontrolera. */
   public static synchronized pl.bkubiak.bkrynek.core.config.PriceEntry original(PriceEntry clean) {
      pl.bkubiak.bkrynek.core.config.PriceEntry found = originals.get(clean);
      if (found == null) {
         refresh();
         found = originals.get(clean);
      }

      if (found == null) {
         String key = MarketReference.key(clean);

         for (Map.Entry<PriceEntry, pl.bkubiak.bkrynek.core.config.PriceEntry> en : originals.entrySet()) {
            if (MarketReference.key(en.getKey()).equals(key)) {
               return en.getValue();
            }
         }
      }

      return found;
   }

   public record Observed(pl.bkubiak.bkrynek.core.config.PriceEntry entry, double unit, String key) {
   }

   /** Czyta oferte ze slotu niezaleznie od limitow cen (do skanu cen). */
   public static synchronized Observed scanSlot(Slot slot) {
      refresh();
      ServerEntry p = BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
      if (p == null) {
         return null;
      }

      AutoMarketScanner.priceScanMode = true;

      AutoMarketScanner.ScanResult r;
      try {
         r = SCANNER.evaluateSlot(slot, entries, !Boolean.TRUE.equals(p.unitMode));
      } finally {
         AutoMarketScanner.priceScanMode = false;
      }

      if (r.matched && r.entry != null && r.foundPrice > 0.0) {
         pl.bkubiak.bkrynek.core.config.PriceEntry core = originals.get(r.entry);
         if (core != null) {
            int n = Math.max(1, r.stackSize);
            return new Observed(core, r.foundPrice / n, r.itemName + "|" + n + "|" + Math.round(r.foundPrice));
         }
      }

      return null;
   }

   public static synchronized ScanResult evaluate(Slot slot) {
      refresh();
      ServerEntry p = BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
      if (p == null) {
         return ScanResult.noHighlight();
      }

      AutoMarketScanner.ScanResult result = SCANNER.evaluateSlot(slot, entries, !Boolean.TRUE.equals(p.unitMode));
      if (!result.matched) {
         return ScanResult.noHighlight();
      }

      int color;
      try {
         String hex = (result.cheap ? p.highlightColor : p.highlightColorStack).replace("#", "");
         color = (int)Long.parseLong(hex, 16);
         if (hex.length() <= 6) {
            color |= -16777216;
         }
      } catch (Exception e) {
         color = -12002368;
      }

      pl.bkubiak.bkrynek.core.config.PriceEntry item = originals.get(result.entry);
      return new ScanResult(true, color, result.foundPrice, item.maxPrice, item);
   }

   public static synchronized pl.bkubiak.bkrynek.core.config.PriceEntry selling(ItemStack stack) {
      refresh();

      for (PriceEntry entry : entries.getOrDefault(Registries.ITEM.getId(stack.getItem()).getPath(), List.of())) {
         if (SCANNER.matchesForSell(stack, entry)) {
            return originals.get(entry);
         }
      }

      return null;
   }

   public static synchronized List<String> debug(ItemStack stack) {
      refresh();
      ServerEntry p = BkRynekClient.findServerEntryByProfile(profile);
      return SCANNER.debugCompare(stack, entries, p != null && Boolean.TRUE.equals(p.unitMode));
   }
}
