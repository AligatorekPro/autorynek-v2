package pl.bkubiak.bkrynek.core.util;

/** Autoceny: parsowanie kwot (1.5k), zaokraglanie (kupno konczy sie na 1, sprzedaz na 0) i swiezosc skanu. */
public final class AutoPricer {
   public static volatile long staleMs = 1800000L;
   public static volatile int jumpPercent = 30;
   public static volatile long jumpWindowMs = 36000000L;

   private AutoPricer() {
   }

   /** "1500", "1.5k", "1,5k", "2 tys", "3m" -> liczba. Rzuca IllegalArgumentException przy bledzie. */
   public static double parseAmount(String text) {
      if (text == null) {
         throw new IllegalArgumentException("pusta wartosc");
      }

      String s = text.trim().toLowerCase().replace(" ", "").replace(",", ".").replace("$", "");
      double mult = 1.0;
      if (s.endsWith("tys")) {
         mult = 1000.0;
         s = s.substring(0, s.length() - 3);
      } else if (s.endsWith("mln")) {
         mult = 1000000.0;
         s = s.substring(0, s.length() - 3);
      } else if (s.endsWith("k")) {
         mult = 1000.0;
         s = s.substring(0, s.length() - 1);
      } else if (s.endsWith("m")) {
         mult = 1000000.0;
         s = s.substring(0, s.length() - 1);
      }

      if (s.isEmpty()) {
         throw new IllegalArgumentException("pusta wartosc");
      }

      double v = Double.parseDouble(s) * mult;
      if (Double.isNaN(v) || Double.isInfinite(v)) {
         throw new IllegalArgumentException("zla wartosc");
      }

      return v;
   }

   public static double step(double v) {
      if (v < 1000.0) {
         return 10.0;
      } else if (v < 10000.0) {
         return 100.0;
      } else {
         return v < 100000.0 ? 500.0 : 1000.0;
      }
   }

   /** Max cena kupna: zaokraglenie do "ladnej" kwoty i +1 (zawsze konczy sie na 1). 0 = brak sensownej ceny. */
   public static double buyPrice(double raw) {
      if (raw < 5.0) {
         return 0.0;
      }

      double step = step(raw);
      double r = Math.round(raw / step) * step;
      return Math.max(r, 10.0) + 1.0;
   }

   /** Cena sprzedazy: zaokraglona do pelnych 10 (zawsze konczy sie na 0). */
   public static double sellPrice(double raw) {
      if (raw <= 0.0) {
         return 0.0;
      }

      return Math.max(Math.round(raw / 10.0) * 10.0, 10.0);
   }

   /** Cena sprzedazy za sztuke: rynek minus undercut (domyslnie 10), zaokraglona w dol do pelnych 10, wiec konczy sie na 0. */
   public static double sellUnit(double ref, double undercut) {
      double u = undercut > 0.0 ? undercut : 10.0;
      double v = Math.floor((ref - u) / 10.0) * 10.0;
      return v > 0.0 ? v : 0.0;
   }

   public static boolean isStale(long scanTimeMs) {
      return scanTimeMs <= 0L || System.currentTimeMillis() - scanTimeMs > staleMs;
   }
}
