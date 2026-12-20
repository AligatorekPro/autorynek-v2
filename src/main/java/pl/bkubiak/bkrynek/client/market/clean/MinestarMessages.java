package pl.bkubiak.bkrynek.client.market.clean;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer.Form;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;



public final class MinestarMessages {
   private static final String PREFIX = "^[\\s\\u00d7\\u2022-]*";
   private static final String NUMBER = "(?:[0-9]{1,3}(?:[ _.,][0-9]{3})+|[0-9]+)(?:[.,][0-9]{1,2})?";
   private static final String PRICE = "\\$?\\s*(?<price>(?:[0-9]{1,3}(?:[ _.,][0-9]{3})+|[0-9]+)(?:[.,][0-9]{1,2})?\\s*(?:mld|[kmbt])?)\\s*\\$?";
   private static final Pattern PURCHASE = Pattern.compile(
      "^[\\s\\u00d7\\u2022-]*zakupiono przedmiot za\\s*\\$?\\s*(?<price>(?:[0-9]{1,3}(?:[ _.,][0-9]{3})+|[0-9]+)(?:[.,][0-9]{1,2})?\\s*(?:mld|[kmbt])?)\\s*\\$?\\s*[!.]?$"
   );
   private static final Pattern LISTING = Pattern.compile(
      "^[\\s\\u00d7\\u2022-]*wystawiono x(?<quantity>[1-9][0-9]*) za\\s*\\$?\\s*(?<price>(?:[0-9]{1,3}(?:[ _.,][0-9]{3})+|[0-9]+)(?:[.,][0-9]{1,2})?\\s*(?:mld|[kmbt])?)\\s*\\$?\\s*[!.]?$"
   );
   private static final Pattern SALE = Pattern.compile(
      "^[\\s\\u00d7\\u2022-]*twoj przedmiot na rynku zostal kupiony(?: przez [a-z0-9_]{1,16})? za\\s*\\$?\\s*(?<price>(?:[0-9]{1,3}(?:[ _.,][0-9]{3})+|[0-9]+)(?:[.,][0-9]{1,2})?\\s*(?:mld|[kmbt])?)\\s*\\$?(?: przez [a-z0-9_]{1,16})?\\s*[!.]?(?:\\s+pobrano podatek (?<tax>[0-9]+(?:[.,][0-9]{1,2})?)\\s*%[!.]?)?$"
   );
   private static final Pattern LIMIT = Pattern.compile(
      "^[\\s\\u00d7\\u2022-]*w jednym momencie mozesz miec wystawione maksymalnie (?<limit>[1-9][0-9]*) przedmiot(?:ow|y)?[!.]?(?: limit mozesz zwiekszyc (?:po przez|poprzez|przez) zakup rangi premium, wiecej pod /rangi[!.]?)?$"
   );

   private MinestarMessages() {
   }

   public static String plain(String message) {
      String readable = ItemStackExtractor.toReadablePlain(message == null ? "" : message.replaceAll("&(?=[0-9A-FK-ORXa-fk-orx])", "§"));
      return Normalizer.normalize(readable, Form.NFD)
         .replaceAll("\\p{M}", "")
         .replace('ł', 'l')
         .replace('Ł', 'L')
         .replace(' ', ' ')
         .replaceAll("\\s+", " ")
         .trim()
         .toLowerCase(Locale.ROOT);
   }

   public static MinestarMessages.Event parse(String message) {
      String text = plain(message);

      try {
         Matcher limit = LIMIT.matcher(text);
         if (limit.matches()) {
            return new MinestarMessages.Event(MinestarMessages.Kind.LIMIT, 0.0, 0, 0.0, Integer.parseInt(limit.group("limit")), "");
         }

         Matcher purchase = PURCHASE.matcher(text);
         if (purchase.matches()) {
            return priced(MinestarMessages.Kind.PURCHASE, purchase, 0, 0.0);
         }

         Matcher listing = LISTING.matcher(text);
         if (listing.matches()) {
            return priced(MinestarMessages.Kind.LISTING, listing, Integer.parseInt(listing.group("quantity")), 0.0);
         }

         Matcher sale = SALE.matcher(text);
         if (sale.matches()) {
            double tax = sale.group("tax") == null ? 0.0 : Double.parseDouble(sale.group("tax").replace(',', '.'));
            if (tax > 100.0) {
               return null;
            }

            return priced(MinestarMessages.Kind.SALE, sale, 0, tax);
         }
      } catch (NumberFormatException var8) {
      }

      return null;
   }

   private static MinestarMessages.Event priced(MinestarMessages.Kind kind, Matcher match, int quantity, double tax) {
      String price = match.group("price").trim();
      double amount = AutoMarketScanner.parsePriceWithSuffix(price);
      return Double.isFinite(amount) && amount > 0.0 ? new MinestarMessages.Event(kind, amount, quantity, tax, 0, price) : null;
   }

   public record Event(MinestarMessages.Kind kind, double amount, int quantity, double taxPercent, int marketLimit, String displayPrice) {
      public double proceeds(double configuredTaxPercent) {
         return BigDecimal.valueOf(this.amount)
            .multiply(BigDecimal.valueOf(100L).subtract(BigDecimal.valueOf(Math.max(0.0, Math.min(100.0, configuredTaxPercent)))))
            .movePointLeft(2)
            .setScale(2, RoundingMode.HALF_UP)
            .doubleValue();
      }
   }

   public enum Kind {
      PURCHASE,
      LISTING,
      SALE,
      LIMIT;
   }
}
