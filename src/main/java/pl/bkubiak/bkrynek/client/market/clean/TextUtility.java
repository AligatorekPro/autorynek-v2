package pl.bkubiak.bkrynek.client.market.clean;

import java.util.Locale;



public final class TextUtility {
   public static String formatMoney(double value) {
      return value < 1000.0
         ? String.valueOf((int)value)
         : String.format(Locale.ROOT, value < 1000000.0 ? "%.2fk" : "%.2fM", value / (value < 1000000.0 ? 1000 : 1000000));
   }
}
