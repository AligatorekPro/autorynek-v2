package pl.bkubiak.bkrynek.client.market.clean;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/** Zapisywana na dysk lista kupionych przedmiotow (zakladka "Kupione"). */
public final class PurchaseLog {
   private static final Gson GSON = new Gson();
   private static final int MAX = 1000;
   private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM HH:mm");
   private static List<PurchaseLog.Entry> list;

   private PurchaseLog() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("autorynek-kupione.json");
   }

   private static synchronized List<PurchaseLog.Entry> list() {
      if (list == null) {
         list = new ArrayList<>();

         try {
            if (Files.exists(file())) {
               List<PurchaseLog.Entry> loaded = GSON.fromJson(
                  Files.readString(file(), StandardCharsets.UTF_8), new TypeToken<List<PurchaseLog.Entry>>() {}.getType()
               );
               if (loaded != null) {
                  list.addAll(loaded);
               }
            }
         } catch (Exception ignored) {
         }
      }

      return list;
   }

   public static synchronized void add(String name, double price, int count, net.minecraft.item.ItemStack stack) {
      PurchaseLog.Entry e = new PurchaseLog.Entry();
      if (stack != null && !stack.isEmpty()) {
         e.item = net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).toString();
      }

      e.time = System.currentTimeMillis();
      e.name = name == null ? "" : name;
      e.price = price;
      e.count = Math.max(1, count);
      list().add(0, e);

      while (list().size() > 1000) {
         list().remove(list().size() - 1);
      }

      save();
   }

   public static synchronized void tagLatest(String key) {
      if (!list().isEmpty() && (list().get(0).key == null || list().get(0).key.isEmpty())) {
         list().get(0).key = key == null ? "" : key;
         save();
      }
   }

   public static synchronized void markSold(String key, int qty, double net) {
      for (int i = list().size() - 1; i >= 0; i--) {
         PurchaseLog.Entry e = list().get(i);
         if (key != null && key.equals(e.key) && e.soldQty < e.count) {
            e.soldQty = Math.min(e.count, e.soldQty + Math.max(1, qty));
            e.soldNet += net;
            save();
            return;
         }
      }
   }

   public static synchronized double totalProfit() {
      double sum = 0.0;

      for (PurchaseLog.Entry e : list()) {
         sum += e.profit();
      }

      return sum;
   }

   public static synchronized List<PurchaseLog.Entry> all() {
      return new ArrayList<>(list());
   }

   public static synchronized double totalSpent() {
      double sum = 0.0;

      for (PurchaseLog.Entry e : list()) {
         sum += e.price;
      }

      return sum;
   }

   public static synchronized void clear() {
      list().clear();
      save();
   }

   private static void save() {
      try {
         Files.createDirectories(file().getParent());
         Files.writeString(file(), GSON.toJson(list()), StandardCharsets.UTF_8);
      } catch (Exception ignored) {
      }
   }

   public static class Entry {
      public long time;
      public String name = "";
      public String item = "";
      public int count = 1;
      public double price;
      public String key = "";
      public int soldQty;
      public double soldNet;

      /** Zysk netto (po prowizji) ze sprzedanej czesci albo 0, gdy nic jeszcze nie sprzedano. */
      public double profit() {
         return this.soldQty <= 0 ? 0.0 : this.soldNet - this.price / Math.max(1, this.count) * this.soldQty;
      }

      public String when() {
         return FORMAT.format(LocalDateTime.ofInstant(Instant.ofEpochMilli(this.time), ZoneId.systemDefault()));
      }
   }
}
