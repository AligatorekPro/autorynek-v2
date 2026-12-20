package pl.bkubiak.bkrynek.market;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pl.bkubiak.bkrynek.core.config.PriceEntry;



public final class EnchantmentRules {
   private static final Pattern REQUIRED = Pattern.compile("^([a-z0-9_.-]+(?::[a-z0-9_./-]+)?)(?:\\s*=\\s*|\\s+)([0-9]+)$", 2);

   private static String id(String value) {
      String id = value.trim().toLowerCase(Locale.ROOT);
      if (!id.matches("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+")) {
         throw new IllegalArgumentException("Użyj identyfikatora enchantu, np. minecraft:unbreaking");
      } else {
         return id.contains(":") ? id : "minecraft:" + id;
      }
   }

   public static Map<String, Integer> required(String text) {
      Map<String, Integer> rules = new LinkedHashMap<>();

      for (String raw : text.split("[;,\\r\\n]+")) {
         if (!raw.isBlank()) {
            Matcher m = REQUIRED.matcher(raw.trim());
            if (!m.matches()) {
               throw new IllegalArgumentException("Enchanty: sharpness=5; unbreaking=3");
            }

            int level = Integer.parseInt(m.group(2));
            if (level < 1 || level > 255) {
               throw new IllegalArgumentException("Poziom enchantu: 1–255");
            }

            rules.put(id(m.group(1)), level);
         }
      }

      return rules;
   }

   public static List<String> banned(String text) {
      Set<String> rules = new LinkedHashSet<>();

      for (String raw : text.split("[;,\\r\\n]+")) {
         if (!raw.isBlank()) {
            rules.add(id(raw));
         }
      }

      return new ArrayList<>(rules);
   }

   public static void apply(PriceEntry item, String key, Object value) {
      switch (key) {
         case "enchants":
            item.enchantments = required(Objects.toString(value, ""));
            break;
         case "excludedEnchants":
            item.bannedEnchantsList = banned(Objects.toString(value, ""));
            break;
         case "enchantments": {
            Map<String, Integer> rules = (Map<String, Integer>)value;
            item.enchants = format(rules);
            break;
         }
         case "bannedEnchantsList": {
            List<String> rules = (List<String>)value;
            item.excludedEnchants = rules == null ? "" : String.join("; ", rules);
         }
      }
   }

   public static String format(Map<String, Integer> rules) {
      return rules == null ? "" : String.join("; ", rules.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).toList());
   }
}
