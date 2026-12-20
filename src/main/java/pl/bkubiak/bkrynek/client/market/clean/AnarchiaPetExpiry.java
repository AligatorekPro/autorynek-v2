package pl.bkubiak.bkrynek.client.market.clean;

import java.text.Normalizer.Form;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;



public final class AnarchiaPetExpiry {
   private static final Pattern HEADER = Pattern.compile("(?:^|\\W)pet\\s+wygasnie\\s+za\\s*:");
   private static final Pattern DURATION = Pattern.compile("(?:(\\d+)\\s*d\\s*)?(?:(\\d+)\\s*h\\s*)?(?:(\\d+)\\s*m\\s*)?(?:(\\d+)\\s*s\\s*)?");

   private AnarchiaPetExpiry() {
   }

   private static String normalize(String line) {
      return line == null
         ? ""
         : Normalizer.normalize(line.replaceAll("(?i)§[0-9a-fk-orx]", ""), Form.NFD)
            .replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT)
            .replace(' ', ' ')
            .trim();
   }

   public static boolean isExpiryLine(String line) {
      return HEADER.matcher(normalize(line)).find();
   }

   public static boolean meetsMinimum(Integer days, Integer minimum) {
      return minimum == null || minimum <= 0 || days != null && days >= minimum;
   }

   public static Integer daysLeft(String line) {
      String normalized = normalize(line);
      Matcher header = HEADER.matcher(normalized);
      if (!header.find()) {
         return null;
      }

      Matcher duration = DURATION.matcher(normalized.substring(header.end()).trim());
      if (!duration.matches()) {
         return null;
      }

      long seconds = 0L;
      boolean found = false;
      long[] units = new long[]{86400L, 3600L, 60L, 1L};

      try {
         for (int i = 0; i < 4; i++) {
            if (duration.group(i + 1) != null) {
               found = true;
               seconds = Math.addExact(seconds, Math.multiplyExact(Long.parseLong(duration.group(i + 1)), units[i]));
            }
         }

         long days = seconds / 86400L;
         return found && days <= 2147483647L ? (int)days : null;
      } catch (ArithmeticException | NumberFormatException invalid) {
         return null;
      }
   }
}
