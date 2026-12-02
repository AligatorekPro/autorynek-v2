package pl.bkubiak.bkrynek.core.scan;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.config.ServersConfig;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;



public final class ScanEvaluator {
   private ScanEvaluator() {
   }

   public static ScanResult evaluate(ScanInput input, ServersConfig config, boolean isSumMode) {
      if (input != null && config != null && config.servers != null && input.stackSize > 0) {
         ServerEntry server = config.servers
            .stream()
            .filter(s -> Objects.equals(s.profileName, ClientPriceListManager.getActiveProfile()))
            .findFirst()
            .orElse(null);
         if (server == null) {
            return ScanResult.noHighlight();
         }

         try {
            Pattern pricePattern = Pattern.compile(server.loreRegex, 2);
            if (pricePattern.matcher("").groupCount() < 1) {
               return ScanResult.noHighlight();
            }

            double price = -1.0;

            for (String line : input.loreLines) {
               Matcher matcher = pricePattern.matcher(line);
               if (matcher.find()) {
                  double parsed = parsePriceWithSuffix(matcher.group(1));
                  if (parsed >= 0.0) {
                     price = parsed;
                     break;
                  }
               }
            }

            if (Double.isFinite(price) && !(price < 0.0)) {
               if (server.loreSellerRegex != null && !server.loreSellerRegex.isBlank()) {
                  Pattern seller = Pattern.compile(server.loreSellerRegex, 2);
                  if (input.loreLines.stream().noneMatch(line -> seller.matcher(line).find())) {
                     return ScanResult.noHighlight();
                  }
               }

               Integer days = daysLeft(input.loreLines);
               PriceEntry match = ClientPriceListManager.findMatchingPriceEntry(
                  input.noColorName,
                  input.loreLines,
                  input.materialId,
                  input.enchantments,
                  input.componentCount,
                  input.customModelData,
                  input.details == null
                     ? days
                     : new ItemDetails(
                        false, days, input.details.dyeColor(), input.details.headTexture(), input.details.enchantments(), input.details.potions()
                     )
               );
               if (match == null) {
                  return ScanResult.noHighlight();
               }

               boolean sum = match.unitMode == null ? isSumMode : !match.unitMode;
               double compared = sum ? price : price / input.stackSize;
               if (!(compared > match.maxPrice + 1.0E-4) && Double.isFinite(match.maxPrice)) {
                  if (sum && match.requiredCount != null && match.requiredCount > 0 && input.stackSize != match.requiredCount) {
                     return ScanResult.noHighlight();
                  }

                  String color = compared < match.maxPrice - 1.0E-4 ? server.highlightColor : server.highlightColorStack;
                  if (color == null || color.isBlank()) {
                     color = server.highlightColor;
                  }

                  return new ScanResult(true, parseColor(color), price, match.maxPrice, match);
               } else {
                  return ScanResult.noHighlight();
               }
            } else {
               return ScanResult.noHighlight();
            }
         } catch (IllegalArgumentException invalidConfig) {
            return ScanResult.noHighlight();
         }
      } else {
         return ScanResult.noHighlight();
      }
   }

   static Integer daysLeft(List<String> lore) {
      for (String line : lore) {
         Matcher relative = Pattern.compile("(?iu)wyga[śs]nie\\s+za:\\s*(?:(\\d+)d)?\\s*(?:(\\d+)h)?").matcher(line);
         if (relative.find() && (relative.group(1) != null || relative.group(2) != null)) {
            return relative.group(1) == null ? 0 : Integer.parseInt(relative.group(1));
         }

         Matcher date = Pattern.compile("(?iu)wyga[śs]nie:\\s*(\\d{2})-(\\d{2})-(\\d{4})").matcher(line);
         if (date.find()) {
            try {
               Instant expiry = LocalDate.of(Integer.parseInt(date.group(3)), Integer.parseInt(date.group(2)), Integer.parseInt(date.group(1)))
                  .atTime(23, 59, 59)
                  .atZone(ZoneId.systemDefault())
                  .toInstant();
               return (int)Duration.between(Instant.now(), expiry).toDays();
            } catch (DateTimeException ignored) {
               return null;
            }
         }
      }

      return null;
   }

   private static int parseColor(String value) {
      try {
         return 0xFF000000 | (int)Long.parseLong(value.replace("#", ""), 16);
      } catch (RuntimeException invalid) {
         return -1;
      }
   }

   public static double parsePriceWithSuffix(String raw) {
      if (raw == null) {
         return -1.0;
      }

      raw = raw.trim().replaceAll("[\\s\\u00A0\\u202F]+", "");
      if (raw.contains("(")) {
         raw = raw.substring(0, raw.indexOf(40));
      }

      String lower = raw.toLowerCase(Locale.ROOT);
      double multiplier = 1.0;
      if (lower.endsWith("mld") || lower.endsWith("b")) {
         multiplier = 1.0E9;
         raw = raw.substring(0, raw.length() - (lower.endsWith("mld") ? 3 : 1));
      } else if (lower.endsWith("t")) {
         multiplier = 1.0E12;
         raw = raw.substring(0, raw.length() - 1);
      } else if (lower.endsWith("m")) {
         multiplier = 1000000.0;
         raw = raw.substring(0, raw.length() - 1);
      } else if (lower.endsWith("k")) {
         multiplier = 1000.0;
         raw = raw.substring(0, raw.length() - 1);
      }

      String digits = raw.replaceAll("[^0-9.,]", "");
      int separator = Math.max(digits.lastIndexOf(46), digits.lastIndexOf(44));
      if (separator >= 0) {
         int after = digits.length() - separator - 1;
         if (after > 0 && after <= 2) {
            digits = digits.substring(0, separator).replaceAll("[.,]", "") + "." + digits.substring(separator + 1);
         } else {
            digits = digits.replaceAll("[.,]", "");
         }
      }

      try {
         double result = Double.parseDouble(digits) * multiplier;
         return Double.isFinite(result) ? result : -1.0;
      } catch (NumberFormatException invalid) {
         return -1.0;
      }
   }
}
