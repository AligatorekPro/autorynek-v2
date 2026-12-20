package pl.bkubiak.bkrynek.client.market.clean;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Kolejka sprawdzen ceny w /ah po drogim zakupie. */
public final class PriceLookup {
   private static final long TTL_MS = 120000L;
   private static final List<PriceLookup.Request> QUEUE = new ArrayList<>();
   private static final java.util.Map<String, Long> RELIST = new java.util.HashMap<>();
   private static volatile double relistPercent = 3.0;

   private PriceLookup() {
   }

   public static final class Request {
      public final PriceEntry entry;
      public final String query;
      public final long time;
      public int attempts;

      Request(PriceEntry entry, String query) {
         this.entry = entry;
         this.query = query;
         this.time = System.currentTimeMillis();
      }
   }

   private static void cleanup() {
      long now = System.currentTimeMillis();
      Iterator<PriceLookup.Request> it = QUEUE.iterator();

      while (it.hasNext()) {
         PriceLookup.Request r = it.next();
         if (now - r.time > 120000L || r.attempts > 3) {
            it.remove();
         }
      }
   }

   public static synchronized void enqueue(PriceEntry entry, String query) {
      cleanup();
      String key = MarketReference.key(entry);

      for (PriceLookup.Request r : QUEUE) {
         if (MarketReference.key(r.entry).equals(key)) {
            return;
         }
      }

      QUEUE.add(new PriceLookup.Request(entry, query));
   }

   public static synchronized PriceLookup.Request peek() {
      cleanup();
      return QUEUE.isEmpty() ? null : QUEUE.get(0);
   }

   public static void setRelistPercent(double p) {
      relistPercent = Math.max(0.0, Math.min(50.0, p));
   }

   public static synchronized void markRelist(PriceEntry entry) {
      RELIST.put(MarketReference.key(entry), System.currentTimeMillis());
   }

   /** Dodatkowa znizka (%) dla przedmiotow odebranych z wygaslych, przez 15 minut. */
   public static synchronized double relistDiscount(PriceEntry entry) {
      Long t = RELIST.get(MarketReference.key(entry));
      return t != null && System.currentTimeMillis() - t <= 900000L ? relistPercent : 0.0;
   }

   public static synchronized void done(PriceLookup.Request r) {
      QUEUE.remove(r);
   }

   public static synchronized boolean pending(PriceEntry entry) {
      cleanup();
      if (QUEUE.isEmpty()) {
         return false;
      }

      String key = MarketReference.key(entry);

      for (PriceLookup.Request r : QUEUE) {
         if (MarketReference.key(r.entry).equals(key)) {
            return true;
         }
      }

      return false;
   }
}
