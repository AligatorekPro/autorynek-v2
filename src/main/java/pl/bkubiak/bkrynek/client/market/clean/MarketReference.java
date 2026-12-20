package pl.bkubiak.bkrynek.client.market.clean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cena rynkowa liczona ze skanu rynku (ta sama idea co "podloga" w Rynku 1.0.0):
 * bierzemy najnizsza cene, ktora ma poparcie innych ofert w zakresie +10%.
 * Samotna, bardzo tania oferta nie psuje ceny rynkowej.
 */
public final class MarketReference {
   private static final long TTL_MS = 45L * 60L * 1000L;
   private static final int MIN_SAMPLES = 3;
   private static Map<String, Map<String, double[]>> current = new HashMap<>();
   private static Map<String, Map<String, double[]>> previous = new HashMap<>();
   private static final long LOOKUP_TTL_MS = 15L * 60L * 1000L;
   private static final Map<String, double[]> LOOKUP_RESULTS = new HashMap<>();
   private static String lookupKey = null;
   private static double lookupMin = Double.MAX_VALUE;

   private MarketReference() {
   }

   public static String key(PriceEntry e) {
      return e.getName() + "|" + e.getMaterial() + "|" + e.getLore() + "|" + e.getEnchants();
   }

   public static synchronized void observe(PriceEntry entry, String itemName, int stackSize, double totalPrice) {
      if (stackSize > 0 && totalPrice > 0.0) {
         double unit = totalPrice / stackSize;
         if (lookupKey != null && lookupKey.equals(key(entry)) && unit < lookupMin) {
            lookupMin = unit;
         }

         String listing = itemName + "|" + stackSize + "|" + Math.round(totalPrice);
         current.computeIfAbsent(key(entry), k -> new HashMap<>()).put(listing, new double[]{unit, (double)System.currentTimeMillis()});
      }
   }

   /** Zwraca cene za sztuke, ponizej ktorej kupujemy. Gdy brak danych: bardzo mala liczba (nic nie kupi). */
   public static synchronized double limit(PriceEntry entry) {
      double ref = reference(entry);
      if (ref <= 0.0) {
         return Double.MIN_VALUE;
      }

      double lim = ref - entry.getBelowMarketAmount();
      return lim > 0.0 ? lim : Double.MIN_VALUE;
   }

   public static synchronized double referencePrice(PriceEntry entry) {
      return reference(entry);
   }

   public static synchronized void beginLookup(PriceEntry entry) {
      lookupKey = key(entry);
      lookupMin = Double.MAX_VALUE;
   }

   public static synchronized boolean lookupFound() {
      return lookupKey != null && lookupMin < Double.MAX_VALUE;
   }

   /** Konczy sprawdzanie ceny w /ah. Zwraca najnizsza cene za sztuke albo -1, gdy nie znaleziono. */
   public static synchronized double endLookup() {
      double result = -1.0;
      if (lookupKey != null && lookupMin < Double.MAX_VALUE) {
         result = lookupMin;
         LOOKUP_RESULTS.put(lookupKey, new double[]{lookupMin, (double)System.currentTimeMillis()});
      }

      lookupKey = null;
      lookupMin = Double.MAX_VALUE;
      return result;
   }

   /** Cena odniesienia do sprzedazy: swieza cena z /ah, a gdy jej nie ma, cena ze skanu. */
   public static synchronized double sellReference(PriceEntry entry) {
      double[] r = LOOKUP_RESULTS.get(key(entry));
      return r != null && System.currentTimeMillis() - (long)r[1] <= LOOKUP_TTL_MS ? r[0] : reference(entry);
   }

   public static synchronized void beginCycle() {
      current = new HashMap<>();
   }

   public static synchronized void finishCycle() {
      if (!current.isEmpty()) {
         previous = current;
      }

      current = new HashMap<>();
   }

   public static synchronized void clear() {
      current = new HashMap<>();
      previous = new HashMap<>();
   }

   private static double reference(PriceEntry entry) {
      String k = key(entry);
      long now = System.currentTimeMillis();
      Map<String, double[]> merged = new HashMap<>();
      Map<String, double[]> p = previous.get(k);
      if (p != null) {
         merged.putAll(p);
      }

      Map<String, double[]> c = current.get(k);
      if (c != null) {
         merged.putAll(c);
      }

      List<Double> prices = new ArrayList<>();
      for (double[] o : merged.values()) {
         if (now - (long)o[1] <= TTL_MS) {
            prices.add(o[0]);
         }
      }

      if (prices.size() < MIN_SAMPLES) {
         return -1.0;
      }

      double[] sorted = prices.stream().mapToDouble(Double::doubleValue).sorted().toArray();
      return floor(sorted);
   }

   public static double floor(double[] p) {
      int n = p.length;
      int support = n >= 10 ? 3 : (n >= 4 ? 2 : 1);

      for (int i = 0; i < n; i++) {
         int count = 0;

         for (int j = i; j < n && p[j] <= p[i] * 1.1; j++) {
            count++;
         }

         if (count >= support) {
            return p[i];
         }
      }

      return p[n / 2];
   }
}
