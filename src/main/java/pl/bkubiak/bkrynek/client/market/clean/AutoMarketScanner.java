package pl.bkubiak.bkrynek.client.market.clean;

import pl.bkubiak.bkrynek.core.util.AutoPricer;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.text.Normalizer.Form;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;



public final class AutoMarketScanner {
   private static final String DEFAULT_PRICE_REGEX = "(?i).*(?:Koszt|Cena|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*";
   private String loreRegex = "(?i).*(?:Koszt|Cena|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*";
   private static final Pattern FALLBACK_PRICE_PATTERN = Pattern.compile("(?i).*(?:koszt|cena|price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*");
   private String loreSellerRegex = "";
   private final Map<String, Pattern> patternCache = new ConcurrentHashMap<>();
   public volatile boolean debugMatch = false;
   private static final Map<Character, Character> SMALL_FONT_MAP = new HashMap<Character, Character>() {
      {
         this.put('ᴀ', 'a');
         this.put('ʙ', 'b');
         this.put('ᴄ', 'c');
         this.put('ᴅ', 'd');
         this.put('ᴇ', 'e');
         this.put('ꜰ', 'f');
         this.put('ɢ', 'g');
         this.put('ʜ', 'h');
         this.put('ɪ', 'i');
         this.put('ᴊ', 'j');
         this.put('ᴋ', 'k');
         this.put('ʟ', 'l');
         this.put('ᴌ', 'ł');
         this.put('ᴍ', 'm');
         this.put('ɴ', 'n');
         this.put('ᴏ', 'o');
         this.put('ᴘ', 'p');
         this.put('ʀ', 'r');
         this.put('ꜱ', 's');
         this.put('ᴛ', 't');
         this.put('ᴜ', 'u');
         this.put('ᴠ', 'v');
         this.put('ᴡ', 'w');
         this.put('ʏ', 'y');
         this.put('ᴢ', 'z');
         this.put('ᵃ', 'a');
         this.put('ᵇ', 'b');
         this.put('ᶜ', 'c');
         this.put('ᵈ', 'd');
         this.put('ᵉ', 'e');
         this.put('ᶠ', 'f');
         this.put('ᵍ', 'g');
         this.put('ʰ', 'h');
         this.put('ⁱ', 'i');
         this.put('ʲ', 'j');
         this.put('ᵏ', 'k');
         this.put('ˡ', 'l');
         this.put('ᵐ', 'm');
         this.put('ⁿ', 'n');
         this.put('ᵒ', 'o');
         this.put('ᵖ', 'p');
         this.put('ʳ', 'r');
         this.put('ˢ', 's');
         this.put('ᵗ', 't');
         this.put('ᵘ', 'u');
         this.put('ᵛ', 'v');
         this.put('ʷ', 'w');
         this.put('ˣ', 'x');
         this.put('ʸ', 'y');
         this.put('ᶻ', 'z');
         this.put('ғ', 'f');
         this.put('Ғ', 'F');
         this.put('ธ', 'ł');
         this.put('ป', 'ż');
         this.put('พ', 'ś');
         this.put('ท', 'ć');
         this.put('ถ', 'ę');
      }
   };
   private static final Set<String> ENCHANTMENT_KEYWORDS = Set.of(
      "ostrość",
      "sharpness",
      "pogromca nieumarłych",
      "smite",
      "zmora stawonogów",
      "bane of arthropods",
      "odrzut",
      "knockback",
      "zaklęty ogień",
      "fire aspect",
      "grabież",
      "looting",
      "szerokie ostrze",
      "sweeping edge",
      "wydajność",
      "efficiency",
      "jedwabny dotyk",
      "silk touch",
      "niezniszczalność",
      "unbreaking",
      "szczęście",
      "fortune",
      "moc",
      "power",
      "uderzenie",
      "punch",
      "płomień",
      "flame",
      "nieskończoność",
      "infinity",
      "morskie szczęście",
      "luck of the sea",
      "przynęta",
      "lure",
      "naprawa",
      "mending",
      "oddychanie",
      "respiration",
      "wydajność pod wodą",
      "aqua affinity",
      "ciernie",
      "thorns",
      "głębinowy wędrowiec",
      "depth strider",
      "lodowy wędrowiec",
      "frost walker",
      "prędkość duszy",
      "soul speed",
      "szybkie skradanie",
      "swift sneak",
      "powolne opadanie",
      "feather falling",
      "ochrona",
      "protection",
      "ochrona przed ogniem",
      "fire protection",
      "ochrona przed wybuchem",
      "blast protection",
      "ochrona przed pociskami",
      "projectile protection",
      "przebicie",
      "impaling",
      "wir",
      "riptide",
      "porażenie",
      "channeling",
      "lojalność",
      "loyalty",
      "wielostrzał",
      "multishot",
      "przeszycie",
      "piercing",
      "szybkie przeładowanie",
      "quick charge",
      "gęstość",
      "density",
      "wyłom",
      "breach",
      "podmuch wiatru",
      "wind burst"
   );
   private static final Pattern RANGE_PATTERN = Pattern.compile("(.*?)(\\d+(?:[.,]\\d+)?)-(\\d+(?:[.,]\\d+)?)(.*)", 32);
   private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d+(?:[.,]\\d+)?)");

   private String mapSmallFont(String input) {
      if (input == null) {
         return "";
      }

      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < input.length(); i++) {
         char c = input.charAt(i);
         if (SMALL_FONT_MAP.containsKey(c)) {
            sb.append(SMALL_FONT_MAP.get(c));
         } else {
            sb.append(c);
         }
      }

      return sb.toString();
   }

   public void setLoreRegex(String v) {
      String next = v == null ? "" : v;
      if (!Objects.equals(this.loreRegex, next)) {
         this.loreRegex = next;
         this.patternCache.clear();
      }
   }

   public void setLoreSellerRegex(String v) {
      String next = v == null ? "" : v;
      if (!Objects.equals(this.loreSellerRegex, next)) {
         this.loreSellerRegex = next;
         this.patternCache.clear();
      }
   }

   public static volatile boolean priceScanMode = false;

   public AutoMarketScanner.ScanResult evaluateSlot(Slot slot, Map<String, List<PriceEntry>> entryMap, boolean isSumMode) {
      if (slot != null && slot.hasStack() && entryMap != null && !entryMap.isEmpty()) {
         ItemStack stack = slot.getStack();
         String materialId = Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase();
         List<PriceEntry> searchEntries = entryMap.get(materialId);
         if (entryMap.containsKey("*")) {
            searchEntries = new ArrayList<>(searchEntries == null ? List.of() : searchEntries);
            searchEntries.addAll(entryMap.get("*"));
         }

         if (searchEntries != null && !searchEntries.isEmpty()) {
            LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.LORE);
            if (lore == null) {
               return AutoMarketScanner.ScanResult.noMatch();
            }

            List<String> loreLines = new ArrayList<>();
            List<Text> tooltip = lore.lines();
            boolean skipNext = false;

            for (Text line : tooltip) {
               String raw = ItemStackExtractor.toLegacy(line);
               String plain = this.mapSmallFont(raw.replaceAll("§[0-9a-fk-or]", "")).toLowerCase().trim();
               if (skipNext) {
                  skipNext = false;
               } else if (!AnarchiaPetExpiry.isExpiryLine(plain)
                  && !plain.contains("wygaśnie:")
                  && !plain.contains("wygasnie:")
                  && !plain.contains("wygasnie za")
                  && !plain.contains("wygasa:")
                  && !plain.contains("wygaśa:")) {
                  if (plain.contains("szyfr")) {
                     skipNext = true;
                  } else if (plain.contains("wygenerowany") && plain.contains("unikalny")) {
                     skipNext = true;
                  } else if (!plain.matches(".*[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}.*")) {
                     loreLines.add(raw);
                  }
               }
            }

            Integer daysLeft = this.remainingDays(tooltip);
            String itemName = ItemStackExtractor.toLegacy(stack.getName());
            String itemNameClean = this.cleanForMatch(itemName);
            String itemNameStripped = this.stripColors(itemName);
            AutoMarketScanner.ScanResult bestMatch = null;

            for (PriceEntry entry : searchEntries) {
               if ((entry.isBuyEnabled() || priceScanMode)
                  && AnarchiaPetExpiry.meetsMinimum(daysLeft, entry.getMinDaysLeft())
                  && this.matchesEntry(stack, tooltip, loreLines, entry, itemNameClean, itemNameStripped)) {
                  double foundPrice = this.extractPrice(loreLines);
                  if (foundPrice < 0.0) {
                     foundPrice = this.extractPrice(this.getFullTooltipLines(stack));
                  }

                  if (!(foundPrice < 0.0)) {
                     for (String line : loreLines) {
                        if (this.isCurrentLorePriceLine(line)) {
                           String clean = line.replaceAll("§[0-9a-fk-or]", "");
                           if (clean.contains("(") && clean.contains(")")) {
                              String brk = clean.substring(clean.indexOf("(") + 1, clean.indexOf(")")).replaceAll("[^0-9.,]", "");
                              if (!brk.isEmpty()) {
                                 double precise = parsePriceWithSuffix(brk);
                                 if (precise > 0.0) {
                                    foundPrice = precise;
                                 }
                              }
                           }
                           break;
                        }
                     }

                     double max = entry.getMaxPrice();
                     int stackSize = stack.getCount();
                     boolean isUnit = entry.isUnitMode() || !isSumMode;
                     if (entry.getBelowMarketAmount() > 0.0 || entry.isSellDynamic() || entry.isApAuto()) {
                        MarketReference.observe(entry, itemName, stackSize, foundPrice);
                     }

                     if (entry.getBelowMarketAmount() > 0.0) {
                        double unitLimit = MarketReference.limit(entry);
                        max = isUnit ? unitLimit : unitLimit * stackSize;
                        if (entry.getMaxPrice() > 0.0) {
                           max = Math.min(max, entry.getMaxPrice());
                        }
                     }

                     if (entry.isApAuto()
                        && !entry.isApLocked()
                        && (entry.getMaxPrice() <= 0.0 || AutoPricer.isStale(entry.getApScanTime()))) {
                        max = Double.MIN_VALUE;
                     }

                     if (priceScanMode) {
                        max = 0.0;
                     }
                     int requiredCount = Math.max(1, entry.getMinBuyCount());
                     if (isUnit ? stackSize >= requiredCount : stackSize == requiredCount) {
                        double effectivePrice = isUnit ? foundPrice / Math.max(1, stackSize) : foundPrice;
                        if (!(max > 0.0) || !(effectivePrice > max)) {
                           boolean isCheap = max <= 0.0 || effectivePrice < max;
                           AutoMarketScanner.ScanResult candidate = new AutoMarketScanner.ScanResult(
                              true, isCheap, entry, foundPrice, slot.id, itemName, stackSize
                           );
                           if (bestMatch == null || max > 0.0 && (bestMatch.entry.getMaxPrice() <= 0.0 || max < bestMatch.entry.getMaxPrice())) {
                              bestMatch = candidate;
                           }
                        }
                     }
                  }
               }
            }

            return bestMatch != null ? bestMatch : AutoMarketScanner.ScanResult.noMatch();
         } else {
            return AutoMarketScanner.ScanResult.noMatch();
         }
      } else {
         return AutoMarketScanner.ScanResult.noMatch();
      }
   }

   private boolean isVanillaOrSystemLine(String line, String cleanName) {
      String plain = this.normalizeLoreForFilter(line);
      if (plain.isEmpty()) {
         return true;
      }

      if (plain.equals(this.normalizeLoreForFilter(cleanName))) {
         return true;
      }

      if (plain.startsWith("minecraft:")) {
         return true;
      }

      if (plain.contains("wystawi")
         || plain.contains("wystawil")
         || plain.contains("wygas")
         || plain.contains("kliknij")
         || plain.contains("koszt")
         || plain.contains("cena")
         || plain.contains("seller")
         || plain.contains("price")
         || plain.contains("click")
         || plain.contains("expired")
         || plain.contains("expire")
         || plain.contains("wystawiono")
         || plain.contains("weryfik")
         || plain.contains("odblok")
         || plain.contains("komend")
         || plain.contains("darmo")
         || plain.contains("utrat")
         || plain.contains("utrac")) {
         return true;
      }

      if (!plain.equals("enchantments")
         && !plain.equals("enchanty")
         && !plain.contains("when in main hand")
         && !plain.contains("when in off hand")
         && !plain.contains("when on head")
         && !plain.contains("when on body")
         && !plain.contains("when on legs")
         && !plain.contains("when on feet")
         && !plain.equals("when applied:")
         && !plain.equals("when applied")
         && !plain.contains("po zastosowaniu")
         && !plain.contains("kiedy w")
         && !plain.contains("kiedy na")
         && !plain.contains("w głównej ręce")
         && !plain.contains("w drugiej ręce")
         && !plain.contains("na głowie")
         && !plain.contains("na ciele")
         && !plain.contains("na nogach")
         && !plain.contains("na stopach")
         && !plain.contains("obrażenia od ataku")
         && !plain.contains("szybkość ataku")
         && !plain.contains("attack damage")
         && !plain.contains("attack speed")
         && !plain.contains("armor")
         && !plain.contains("pancerz")
         && !plain.contains("speed")
         && !plain.contains("szybkość")
         && !plain.contains("health")
         && !plain.contains("zdrowie")
         && !plain.contains("durability")
         && !plain.contains("wytrzymałość")
         && !plain.contains("toughness")
         && !plain.contains("twardość")
         && !plain.contains("knockback")
         && !plain.contains("odrzut")
         && !plain.contains("oxygen")
         && !plain.contains("tlen")
         && !plain.contains("mining speed")
         && !plain.contains("szybkość wydobycia")
         && !plain.contains("color")
         && !plain.contains("kolor")
         && !plain.matches("^[+-]?\\d+.*")) {
         for (String keyword : ENCHANTMENT_KEYWORDS) {
            if (plain.contains(keyword) && (plain.matches(".*\\b(i|ii|iii|iv|v|vi|vii|viii|ix|x|1|2|3|4|5|6|7|8|9|10)\\b.*") || plain.equals(keyword))) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   public boolean matchesForSell(ItemStack stack, PriceEntry entry) {
      if (stack != null && !stack.isEmpty() && entry.isSellEnabled()) {
         String m1 = Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase();
         String m2 = entry.getMaterial() == null ? "" : entry.getMaterial().toLowerCase();
         if (m2.startsWith("minecraft:")) {
            m2 = m2.substring("minecraft:".length());
         }

         if (!m2.isBlank() && !m1.equals(m2)) {
            return false;
         }

         if (entry.getName() != null && !entry.getName().isEmpty()) {
            String itemName = ItemStackExtractor.toLegacy(stack.getName());
            if (!this.matchesConfiguredName(itemName, entry.getName())) {
               return false;
            }
         }

         boolean potionMatchDone = false;
         if (entry.hasPotionEffects()) {
            PotionContentsComponent potionContents = (PotionContentsComponent)stack.get(DataComponentTypes.POTION_CONTENTS);
            if (potionContents == null) {
               return false;
            }

            for (PriceEntry.PotionEffectEntry required : entry.getPotionEffects()) {
               if (required.getEffectId() != null) {
                  boolean found = false;

                  for (StatusEffectInstance fx : potionContents.getEffects()) {
                     String fxId = fx.getEffectType().getKey().map(k -> k.getValue().getPath()).orElse("").toLowerCase();
                     if (fxId.equals(required.getEffectId().toLowerCase())
                        && fx.getAmplifier() == required.getAmplifier()
                        && (required.getDuration() <= 0 || fx.getDuration() == required.getDuration())) {
                        found = true;
                        break;
                     }
                  }

                  if (!found) {
                     return false;
                  }
               }
            }

            potionMatchDone = true;
         }

         if (!potionMatchDone) {
            List<String> tooltipLines = stack.getTooltip(
                  TooltipContext.create(MinecraftClient.getInstance().world), MinecraftClient.getInstance().player, TooltipType.BASIC
               )
               .stream()
               .map(t -> this.stripColors(ItemStackExtractor.toLegacy(t)))
               .toList();
            String cleanName = this.stripColors(ItemStackExtractor.toLegacy(stack.getName())).toLowerCase().trim();
            LoreComponent customLore = (LoreComponent)stack.get(DataComponentTypes.LORE);
            boolean itemHasCustomLore = customLore != null
               && customLore.lines().stream().map(ItemStackExtractor::toLegacy).anyMatch(line -> !this.isVanillaOrSystemLine(line, cleanName));
            if (!entry.getLoreLines().isEmpty()) {
               for (String requiredLore : entry.getLoreLines()) {
                  if (requiredLore != null && !requiredLore.isEmpty()) {
                     String cleanRequired = this.normalizeLoreForFilter(requiredLore);
                     if (!this.shouldIgnoreRequiredLore(cleanRequired)) {
                        boolean found = tooltipLines.stream().anyMatch(l -> this.normalizeLoreForFilter(l).contains(cleanRequired));
                        if (!found) {
                           return false;
                        }
                     }
                  }
               }
            } else if ((entry.getLore() == null || entry.getLore().isEmpty()) && itemHasCustomLore && entry.getCustomModelData() == null) {
               return false;
            }
         }

         if (!entry.getEnchantments().isEmpty()) {
            for (Entry<String, Integer> e : entry.getEnchantments().entrySet()) {
               int currentLevel = EnchantmentUtility.getEnchantmentLevel(stack, this.getEnchantmentKey(e.getKey()));
               if (currentLevel != e.getValue()) {
                  return false;
               }
            }
         }

         if (!entry.getBannedEnchantsList().isEmpty()) {
            for (String banned : entry.getBannedEnchantsList()) {
               if (EnchantmentUtility.getEnchantmentLevel(stack, this.getEnchantmentKey(banned)) > 0) {
                  return false;
               }
            }
         }

         if (entry.getCustomModelData() != null && !entry.isIgnoreCustomModelData()) {
            CustomModelDataComponent cmdComponent = (CustomModelDataComponent)stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
            if (cmdComponent == null || cmdComponent.floats().isEmpty()) {
               return false;
            }

            int stackCMD = Math.round((Float)cmdComponent.floats().get(0));
            if (stackCMD != entry.getCustomModelData()) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public boolean matchesEntry(ItemStack stack, PriceEntry entry) {
      if (stack != null && !stack.isEmpty() && entry != null) {
         List<Text> tooltip = stack.getTooltip(
            TooltipContext.create(MinecraftClient.getInstance().world),
            MinecraftClient.getInstance().player,
            MinecraftClient.getInstance().options.advancedItemTooltips ? TooltipType.ADVANCED : TooltipType.BASIC
         );
         List<String> loreStrings = tooltip.stream().<String>map(Text::getString).toList();
         String itemName = ItemStackExtractor.toLegacy(stack.getName());
         return this.matchesEntry(stack, tooltip, loreStrings, entry, this.cleanForMatch(itemName), this.stripColors(itemName));
      } else {
         return false;
      }
   }

   public Integer remainingDays(List<Text> tooltip) {
      Integer daysLeft = null;

      for (Text line : tooltip) {
         String plain = this.mapSmallFont(ItemStackExtractor.toLegacy(line).replaceAll("§[0-9a-fk-or]", "")).toLowerCase();
         if (AnarchiaPetExpiry.isExpiryLine(plain)) {
            daysLeft = AnarchiaPetExpiry.daysLeft(plain);
            break;
         }

         if (!plain.contains("wygaśnie:") && !plain.contains("wygasnie:")) {
            if (!plain.contains("wygasa:") && !plain.contains("wygaśa:")) {
               continue;
            }

            try {
               String rest = plain.substring(plain.indexOf(":") + 1).trim();
               String datePart = rest.contains(" ") ? rest.substring(0, rest.indexOf(" ")).trim() : rest;
               String timePart = rest.contains(" ") ? rest.substring(rest.indexOf(" ") + 1).trim() : "";
               String[] d = datePart.split("\\.");
               if (d.length == 3) {
                  int day = Integer.parseInt(d[0].trim());
                  int month = Integer.parseInt(d[1].trim());
                  int year = Integer.parseInt(d[2].trim());
                  int hh = 23;
                  int mm = 59;
                  int ss = 59;
                  String[] t = timePart.split(":");
                  if (t.length >= 2) {
                     hh = Integer.parseInt(t[0].trim());
                     mm = Integer.parseInt(t[1].trim());
                     ss = t.length >= 3 ? Integer.parseInt(t[2].trim()) : 0;
                  }

                  Calendar cal = Calendar.getInstance();
                  long now = cal.getTimeInMillis();
                  cal.set(year, month - 1, day, hh, mm, ss);
                  daysLeft = (int)((cal.getTimeInMillis() - now) / 86400000L);
               }
            } catch (Exception var20) {
            }
            break;
         }

         try {
            String dateStr = plain.substring(plain.indexOf(":") + 1).trim();
            if (dateStr.contains(",")) {
               dateStr = dateStr.substring(0, dateStr.indexOf(",")).trim();
            }

            String[] parts = dateStr.split("-");
            if (parts.length == 3) {
               int day = Integer.parseInt(parts[0].trim());
               int month = Integer.parseInt(parts[1].trim());
               int year = Integer.parseInt(parts[2].trim());
               Calendar cal = Calendar.getInstance();
               long now = cal.getTimeInMillis();
               cal.set(year, month - 1, day, 23, 59, 59);
               daysLeft = (int)((cal.getTimeInMillis() - now) / 86400000L);
            }
         } catch (Exception var21) {
         }
         break;
      }

      return daysLeft;
   }

   public List<String> debugCompare(ItemStack stack, Map<String, List<PriceEntry>> entryMap, boolean globalUnitMode) {
      List<String> out = new ArrayList<>();
      if (stack != null && !stack.isEmpty()) {
         String materialId = Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
         List<PriceEntry> entries = entryMap == null ? null : entryMap.get(materialId);
         String itemNameRaw = ItemStackExtractor.toLegacy(stack.getName());
         out.add("§8§m--------------------------------");
         out.add("§aAutoMarket full debug §8- §f" + this.stripColors(itemNameRaw));
         out.add("§eITEM");
         out.add("§7material=§f" + materialId + " §8| §7count=§f" + stack.getCount());
         out.add("§7name.raw=§f" + this.debugRaw(itemNameRaw));
         out.add("§7name.plain=§f" + this.stripColors(itemNameRaw));
         out.add("§7name.clean=§f" + this.debugRaw(this.cleanForMatch(itemNameRaw)));
         out.add("§7name.format=§fcolor " + this.debugColor(itemNameRaw) + " style " + this.debugStyleMask(this.leadingStyleMask(itemNameRaw)));
         this.appendEnchantDump(out, stack);
         this.appendLoreDump(out, "item.lore", this.getDebugLoreLines(stack));
         LoreComponent expiryLore = (LoreComponent)stack.get(DataComponentTypes.LORE);
         if (expiryLore != null) {
            for (Text line : expiryLore.lines()) {
               String raw = ItemStackExtractor.toLegacy(line);
               if (AnarchiaPetExpiry.isExpiryLine(this.mapSmallFont(raw))) {
                  out.add("Pet expiry: " + this.stripColors(raw));
               }
            }

            Integer remaining = this.remainingDays(expiryLore.lines());
            out.add("Expiry days read: " + (remaining == null ? "UNKNOWN (brak / bledny format)" : remaining + " pelnych dni"));
         }

         this.appendLoreDump(out, "item.tooltip", this.getFullTooltipLines(stack));
         if (entries != null && !entries.isEmpty()) {
            AutoMarketScanner.DebugReport best = null;
            List<AutoMarketScanner.DebugReport> reports = new ArrayList<>();

            for (PriceEntry entry : entries) {
               AutoMarketScanner.DebugReport report = this.debugAgainstEntry(stack, entry, globalUnitMode);
               reports.add(report);
               if (best == null || report.failures < best.failures || report.failures == best.failures && report.score > best.score) {
                  best = report;
               }
            }

            if (best == null) {
               out.add("§cNie udalo sie zbudowac raportu debug.");
               out.add("§8§m--------------------------------");
               return out;
            }

            out.add("§eCONFIG closest §8(§7fail=§f" + best.failures + "§8, §7score=§f" + best.score + "§8, §7candidates=§f" + reports.size() + "§8)");
            this.appendEntryDump(out, best.entry, best);
            if (best.failures == 0) {
               out.add("§aMATCH OK: item powinien sie podswietlac.");
            } else {
               out.add("§cFAILURES");

               for (String issue : best.issues) {
                  out.add("§8- §f" + issue);
               }
            }

            if (!best.notes.isEmpty()) {
               out.add("§eNOTES");

               for (String note : best.notes) {
                  out.add("§7" + note);
               }
            }

            out.add("§eCANDIDATES");

            for (AutoMarketScanner.DebugReport report : reports) {
               out.add(
                  "§8- §7fail=§f" + report.failures + " §7score=§f" + report.score + " §7name=§f" + this.shorten(this.stripColors(report.entry.getName()), 42)
               );
            }

            out.add("§8§m--------------------------------");
            return out;
         } else {
            out.add("§cBrak wpisu w configu dla materialu: §f" + materialId);
            out.add("§8§m--------------------------------");
            return out;
         }
      } else {
         out.add("§cAutoMarket debug: pusty slot.");
         return out;
      }
   }

   private AutoMarketScanner.DebugReport debugAgainstEntry(ItemStack stack, PriceEntry entry, boolean globalUnitMode) {
      AutoMarketScanner.DebugReport report = new AutoMarketScanner.DebugReport(entry);
      if (!entry.isBuyEnabled()) {
         report.fail("wpis ma wyłączone kupowanie (buyEnabled=false)");
      } else {
         report.pass();
      }

      String itemName = ItemStackExtractor.toLegacy(stack.getName());
      String itemNameClean = this.cleanForMatch(itemName);
      if (entry.getName() != null && !entry.getName().isEmpty()) {
         if (this.matchesConfiguredName(itemNameClean, entry.getName())) {
            report.pass();
         } else {
            this.addNameDebugIssue(report, itemNameClean, entry.getName());
         }
      }

      LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.LORE);
      List<String> loreLines = new ArrayList<>();
      if (lore != null) {
         for (Text line : lore.lines()) {
            loreLines.add(ItemStackExtractor.toLegacy(line));
         }
      }

      String bannedLoreMatch = this.findBannedLore(entry, lore == null ? List.of() : lore.lines());
      if (bannedLoreMatch != null) {
         report.fail("REJECT: banned lore - " + bannedLoreMatch);
      } else if (!entry.getBannedLore().isBlank()) {
         report.notes.add("Banned lore: PASS (brak zakazanej frazy)");
      }

      Integer remaining = this.remainingDays(lore == null ? List.of() : lore.lines());
      Integer minimum = entry.getMinDaysLeft();
      String expiryInfo = "Min Days Left: odczyt="
         + (remaining == null ? "UNKNOWN" : remaining)
         + ", minimum="
         + (minimum != null && minimum > 0 ? minimum : "OFF");
      if (AnarchiaPetExpiry.meetsMinimum(remaining, minimum)) {
         report.notes.add(expiryInfo + " -> PASS");
      } else {
         report.fail(expiryInfo + " -> REJECT (za malo dni lub brak odczytu)");
      }

      if (entry.getLore() != null && !entry.getLore().isEmpty()) {
         for (String part : entry.getLore().split("[;\\n]+")) {
            if (!part.trim().isEmpty()) {
               String cleanPart = this.normalizeLoreForFilter(part);
               if (!this.shouldIgnoreRequiredLore(cleanPart)) {
                  if (this.debugLorePartFound(cleanPart, loreLines)) {
                     report.pass();
                  } else {
                     report.fail("lore brak: '" + this.shorten(this.stripColors(part), 44) + "'");
                  }
               }
            }
         }
      }

      if (!entry.getEnchantments().isEmpty()) {
         for (Entry<String, Integer> e : entry.getEnchantments().entrySet()) {
            int currentLevel = EnchantmentUtility.getEnchantmentLevel(stack, this.getEnchantmentKey(e.getKey()));
            int displayedLevel = this.getDisplayedEnchantmentLevel(loreLines, e.getKey());
            if (currentLevel >= e.getValue()) {
               report.pass();
            } else if (displayedLevel >= e.getValue()) {
               report.pass();
               report.notes.add("enchant " + e.getKey() + ": NBT " + currentLevel + ", lore " + displayedLevel + " OK");
            } else {
               report.fail("enchant " + e.getKey() + ": NBT " + currentLevel + ", lore " + displayedLevel + " < config " + e.getValue());
            }
         }
      }

      if (!entry.getBannedEnchantsList().isEmpty()) {
         for (String banned : entry.getBannedEnchantsList()) {
            if (EnchantmentUtility.hasEnchantments(stack, this.getEnchantmentKey(banned))) {
               report.fail("zbanowany enchant obecny: " + banned);
            } else {
               report.pass();
            }
         }
      }

      if (entry.getCustomModelData() != null && !entry.isIgnoreCustomModelData()) {
         CustomModelDataComponent cmdComponent = (CustomModelDataComponent)stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
         int stackCMD = -1;
         if (cmdComponent != null && !cmdComponent.floats().isEmpty()) {
            stackCMD = Math.round((Float)cmdComponent.floats().get(0));
         }

         if (stackCMD == entry.getCustomModelData()) {
            report.pass();
         } else {
            report.fail("CustomModelData: item " + stackCMD + " != config " + entry.getCustomModelData());
         }
      }

      double foundPrice = this.extractPrice(loreLines);
      if (foundPrice < 0.0) {
         foundPrice = this.extractPrice(this.getFullTooltipLines(stack));
      }

      if (foundPrice < 0.0) {
         report.fail("nie znaleziono ceny w tooltipie/lore");
      } else {
         report.pass();
         report.notes.add("Cena znaleziona: §f" + fmtDebugPrice(foundPrice) + "$");
      }

      report.unitMode = entry.isUnitMode() || globalUnitMode;
      report.requiredCount = Math.max(1, entry.getMinBuyCount());
      int stackSize = Math.max(1, stack.getCount());
      if (report.unitMode) {
         if (stackSize < report.requiredCount) {
            report.fail("ilość: item " + stackSize + " < min " + report.requiredCount + " (Unit)");
         } else {
            report.pass();
         }
      } else if (stackSize != report.requiredCount) {
         report.fail("ilość: item " + stackSize + " != config " + report.requiredCount + " (Sum)");
      } else {
         report.pass();
      }

      if (foundPrice >= 0.0) {
         double effectivePrice = report.unitMode ? foundPrice / stackSize : foundPrice;
         report.notes.add("Cena sprawdzana: §f" + fmtDebugPrice(effectivePrice) + "$" + (report.unitMode ? " za szt." : " suma"));
         if (entry.getMaxPrice() > 0.0 && effectivePrice > entry.getMaxPrice()) {
            report.fail("cena: " + fmtDebugPrice(effectivePrice) + "$ > max " + fmtDebugPrice(entry.getMaxPrice()) + "$");
         } else {
            report.pass();
         }
      }

      return report;
   }

   private void addNameDebugIssue(AutoMarketScanner.DebugReport report, String itemName, String targetName) {
      String itemPlain = this.stripColors(itemName).trim();
      String targetPlain = this.stripColors(targetName).trim();
      if (!itemPlain.equalsIgnoreCase(targetPlain)) {
         report.fail("name.plain mismatch item='" + itemPlain + "' config='" + targetPlain + "'");
      } else {
         String itemColor = this.leadingColorCode(itemName);
         String targetColor = this.leadingColorCode(targetName);
         int itemStyles = this.leadingStyleMask(itemName);
         int targetStyles = this.leadingStyleMask(targetName);
         int issueCountBefore = report.issues.size();
         if (!this.hasLegacyFormatting(targetName)) {
            report.fail("name unknown mismatch despite same plain text");
         } else {
            if ("§f".equals(targetColor)) {
               targetColor = "";
            }

            if (!targetColor.isEmpty() && !targetColor.equals(itemColor)) {
               report.fail("name.color mismatch item=" + this.debugColor(itemName) + " config=" + this.debugColor(targetName));
            }

            if ((itemStyles & targetStyles) != targetStyles) {
               report.fail("name.style mismatch item=" + this.debugStyleMask(itemStyles) + " config requires=" + this.debugStyleMask(targetStyles));
            }

            if (report.issues.size() == issueCountBefore) {
               report.fail("name.format mismatch item.raw=" + this.debugRaw(itemName) + " config.raw=" + this.debugRaw(targetName));
            }
         }
      }
   }

   private List<String> getDebugLoreLines(ItemStack stack) {
      List<String> lines = new ArrayList<>();
      LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.LORE);
      if (lore != null) {
         for (Text line : lore.lines()) {
            lines.add(ItemStackExtractor.toLegacy(line));
         }
      }

      return lines;
   }

   private void appendEnchantDump(List<String> out, ItemStack stack) {
      Object2IntArrayMap<RegistryEntry<Enchantment>> enchants = new Object2IntArrayMap();
      EnchantmentUtility.getEnchantments(stack, enchants);
      out.add("§7item.enchants.count=§f" + enchants.size());
      if (!enchants.isEmpty()) {
         ObjectIterator var4 = Object2IntMaps.fastIterable(enchants).iterator();

         while (var4.hasNext()) {
            it.unimi.dsi.fastutil.objects.Object2IntMap.Entry<RegistryEntry<Enchantment>> e = (it.unimi.dsi.fastutil.objects.Object2IntMap.Entry<RegistryEntry<Enchantment>>)var4.next();
            String id = ((RegistryEntry<?>)e.getKey())
               .getKey()
               .map(k -> k.getValue().toString())
               .orElse(((Enchantment)((RegistryEntry<?>)e.getKey()).value()).description().getString());
            out.add("§8  - §f" + id + " §7lvl=§f" + e.getIntValue());
         }
      }
   }

   private void appendLoreDump(List<String> out, String label, List<String> lines) {
      out.add("§7" + label + ".count=§f" + (lines == null ? 0 : lines.size()));
      if (lines != null && !lines.isEmpty()) {
         for (int i = 0; i < lines.size(); i++) {
            String raw = lines.get(i);
            out.add("§8  " + i + ".raw=§f" + this.debugRaw(raw));
            out.add("§8  " + i + ".norm=§7" + this.normalizeLoreForFilter(raw));
         }
      }
   }

   private void appendEntryDump(List<String> out, PriceEntry entry, AutoMarketScanner.DebugReport report) {
      String entryName = entry.getName() == null ? "" : entry.getName();
      out.add("§7config.material=§f" + entry.getMaterial());
      out.add("§7config.name.raw=§f" + this.debugRaw(entryName));
      out.add("§7config.name.plain=§f" + this.stripColors(entryName));
      out.add("§7config.name.clean=§f" + this.debugRaw(this.cleanForMatch(entryName)));
      out.add("§7config.name.format=§fcolor " + this.debugColor(entryName) + " style " + this.debugStyleMask(this.leadingStyleMask(entryName)));
      out.add("§7config.buyEnabled=§f" + entry.isBuyEnabled() + " §7sellEnabled=§f" + entry.isSellEnabled());
      out.add("§7config.maxPrice=§f" + fmtDebugPrice(entry.getMaxPrice()) + " §7sellPrice=§f" + fmtDebugPrice(entry.getSellPrice()));
      out.add("§7config.unitMode=§f" + entry.isUnitMode() + " §7effectiveMode=§f" + (report.unitMode ? "Unit" : "Sum"));
      out.add("§7config.minBuy=§f" + entry.getMinBuyCount() + " §7minSell=§f" + entry.getMinSellCount());
      out.add("§7config.customModelData=§f" + entry.getCustomModelData() + " §7ignoreCMD=§f" + entry.isIgnoreCustomModelData());
      out.add("§7config.minDaysLeft=§f" + entry.getMinDaysLeft());
      out.add("config.bannedLore=" + this.debugRaw(entry.getBannedLore()));
      List<String> loreParts = entry.getLoreLines();
      out.add("§7config.lore.count=§f" + loreParts.size());

      for (int i = 0; i < loreParts.size(); i++) {
         String part = loreParts.get(i);
         out.add("§8  " + i + ".raw=§f" + this.debugRaw(part));
         out.add("§8  " + i + ".norm=§7" + this.normalizeLoreForFilter(part));
      }

      out.add("§7config.enchantments.count=§f" + entry.getEnchantments().size());

      for (Entry<String, Integer> enchant : entry.getEnchantments().entrySet()) {
         out.add("§8  - §f" + enchant.getKey() + " §7lvl=§f" + enchant.getValue());
      }

      out.add("§7config.banned.count=§f" + entry.getBannedEnchantsList().size());

      for (String banned : entry.getBannedEnchantsList()) {
         out.add("§8  - §f" + banned);
      }
   }

   private String debugRaw(String s) {
      return s == null ? "null" : this.normalizeLegacyMarkers(s).replace("§", "&").replace("\n", "\\n").replace("\r", "\\r");
   }

   private String debugColor(String s) {
      String color = this.leadingColorCode(s);
      return color.isEmpty() ? "<none>" : this.debugRaw(color);
   }

   private String debugStyleMask(int mask) {
      if (mask == 0) {
         return "<none>";
      }

      List<String> styles = new ArrayList<>();
      if ((mask & 1) != 0) {
         styles.add("bold");
      }

      if ((mask & 2) != 0) {
         styles.add("strikethrough");
      }

      if ((mask & 4) != 0) {
         styles.add("underlined");
      }

      if ((mask & 8) != 0) {
         styles.add("obfuscated");
      }

      return String.join(",", styles);
   }

   private boolean debugLorePartFound(String cleanPart, List<String> loreLines) {
      Matcher rangeMatcher = RANGE_PATTERN.matcher(cleanPart);
      if (!rangeMatcher.matches()) {
         for (String tooltipLine : loreLines) {
            if (this.normalizeLoreForFilter(tooltipLine).contains(cleanPart)) {
               return true;
            }
         }

         return false;
      } else {
         String prefix = rangeMatcher.group(1).trim();
         double rangeMin = Double.parseDouble(rangeMatcher.group(2).replace(",", "."));
         double rangeMax = Double.parseDouble(rangeMatcher.group(3).replace(",", "."));
         String suffix = rangeMatcher.group(4).trim();

         for (String tooltipLine : loreLines) {
            String cleanLine = this.normalizeLoreForFilter(tooltipLine);
            if (prefix.isEmpty() || cleanLine.contains(prefix)) {
               Matcher numMatcher = NUMBER_PATTERN.matcher(
                  cleanLine.substring(cleanLine.contains(prefix) && !prefix.isEmpty() ? cleanLine.indexOf(prefix) + prefix.length() : 0)
               );

               while (numMatcher.find()) {
                  try {
                     double val = Double.parseDouble(numMatcher.group(1).replace(",", "."));
                     if (val >= rangeMin && val <= rangeMax && (suffix.isEmpty() || cleanLine.contains(suffix))) {
                        return true;
                     }
                  } catch (NumberFormatException var16) {
                  }
               }
            }
         }

         return false;
      }
   }

   private int getDisplayedEnchantmentLevel(List<String> loreLines, String enchantId) {
      if (loreLines != null && !loreLines.isEmpty() && enchantId != null && !enchantId.isBlank()) {
         String id = enchantId.toLowerCase(Locale.ROOT);
         if (id.contains(":")) {
            id = id.substring(id.indexOf(58) + 1);
         }

         id = id.replace(" ", "_");

         for (String line : loreLines) {
            String cleanLine = this.normalizeLoreForFilter(line);
            if (this.containsDisplayedEnchantKeyword(cleanLine, id)) {
               int last = 0;
               Matcher matcher = NUMBER_PATTERN.matcher(cleanLine);

               while (matcher.find()) {
                  try {
                     last = (int)Math.floor(Double.parseDouble(matcher.group(1).replace(",", ".")));
                  } catch (NumberFormatException var10) {
                  }
               }

               if (last > 0) {
                  return last;
               }
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   private boolean containsDisplayedEnchantKeyword(String cleanLine, String enchantId) {
      if (cleanLine != null && !cleanLine.isEmpty()) {
         return switch (enchantId) {
            case "efficiency" -> cleanLine.contains("wydajnosc") || cleanLine.contains("efficiency");
            case "fortune" -> cleanLine.contains("szczescie") || cleanLine.contains("fortune");
            case "unbreaking" -> cleanLine.contains("niezniszczalnosc") || cleanLine.contains("unbreaking");
            case "sharpness" -> cleanLine.contains("ostrosc") || cleanLine.contains("sharpness");
            case "looting" -> cleanLine.contains("grabiez") || cleanLine.contains("looting");
            case "mending" -> cleanLine.contains("naprawa") || cleanLine.contains("mending");
            case "silk_touch" -> cleanLine.contains("jedwabny dotyk") || cleanLine.contains("silk touch");
            case "protection" -> cleanLine.contains("ochrona") || cleanLine.contains("protection");
            case "power" -> cleanLine.contains("moc") || cleanLine.contains("power");
            default -> cleanLine.contains(enchantId.replace("_", " "));
         };
      } else {
         return false;
      }
   }

   private String shorten(String text, int max) {
      if (text == null) {
         return "";
      }

      String clean = text.replaceAll("\\s+", " ").trim();
      return clean.length() <= max ? clean : clean.substring(0, Math.max(0, max - 3)) + "...";
   }

   private static String fmtDebugPrice(double price) {
      if (price < 0.0) {
         return "?";
      } else if (price >= 1.0E9) {
         return String.format(Locale.ROOT, "%.2fb", price / 1.0E9);
      } else if (price >= 1000000.0) {
         return String.format(Locale.ROOT, "%.2fm", price / 1000000.0);
      } else if (price >= 1000.0) {
         return String.format(Locale.ROOT, "%.2fk", price / 1000.0);
      } else {
         return Math.floor(price) == price ? String.valueOf((long)price) : String.format(Locale.ROOT, "%.2f", price);
      }
   }

   private String stripColors(String s) {
      if (s == null) {
         return "";
      }

      s = this.normalizeLegacyMarkers(s);
      String clean = s.replaceAll("§x(§[0-9A-Fa-f]){6}", "").replaceAll("§[0-9A-FK-ORXa-fk-orx]", "").replace(" ", " ");
      return this.mapSmallFont(clean).replaceAll("\\s+", " ").trim();
   }

   private String normalizeLegacyMarkers(String s) {
      return s == null ? "" : s.replaceAll("&(?=[0-9A-FK-ORXa-fk-orx])", "§").replace("Â§", "§");
   }

   private boolean hasLegacyFormatting(String s) {
      return this.normalizeLegacyMarkers(s).matches("(?s).*§[0-9A-FK-ORXa-fk-orx].*");
   }

   private String leadingColorCode(String s) {
      String normalized = this.normalizeLegacyMarkers(s);

      for (int i = 0; i < normalized.length() - 1; i++) {
         char c = normalized.charAt(i);
         if (c != 167) {
            if (!Character.isWhitespace(c)) {
               break;
            }
         } else {
            char code = Character.toLowerCase(normalized.charAt(++i));
            if (code == 'x' && i + 12 < normalized.length()) {
               return normalized.substring(i - 1, i + 13).toLowerCase(Locale.ROOT);
            }

            if ("0123456789abcdef".indexOf(code) >= 0) {
               return "§" + code;
            }
         }
      }

      return "";
   }

   private int leadingStyleMask(String s) {
      String normalized = this.normalizeLegacyMarkers(s);
      int mask = 0;

      for (int i = 0; i < normalized.length() - 1; i++) {
         char c = normalized.charAt(i);
         if (c != 167) {
            if (!Character.isWhitespace(c)) {
               break;
            }
         } else {
            char code = Character.toLowerCase(normalized.charAt(++i));
            switch (code) {
               case 'k':
                  mask |= 8;
                  break;
               case 'l':
                  mask |= 1;
                  break;
               case 'm':
                  mask |= 2;
                  break;
               case 'n':
                  mask |= 4;
                  break;
               case 'o':
               case 'p':
               case 'q':
               case 's':
               case 't':
               case 'u':
               case 'v':
               case 'w':
               default:
                  if ("0123456789abcdef".indexOf(code) >= 0) {
                     mask = 0;
                  }
                  break;
               case 'r':
                  mask = 0;
                  break;
               case 'x':
                  i += 12;
            }
         }
      }

      return mask;
   }

   private boolean matchesConfiguredName(String itemName, String targetName) {
      String itemPlain = this.stripColors(itemName).trim();
      String targetPlain = this.stripColors(targetName).trim();
      if (!itemPlain.equalsIgnoreCase(targetPlain)) {
         return false;
      }

      if (!this.hasLegacyFormatting(targetName)) {
         return true;
      }

      String itemColor = this.leadingColorCode(itemName);
      String targetColor = this.leadingColorCode(targetName);
      if ("§f".equals(targetColor)) {
         targetColor = "";
      }

      if (!targetColor.isEmpty() && !targetColor.equals(itemColor)) {
         return false;
      }

      int requiredStyles = this.leadingStyleMask(targetName);
      int itemStyles = this.leadingStyleMask(itemName);
      return (itemStyles & requiredStyles) == requiredStyles;
   }

   private String cleanForMatch(String s) {
      if (s == null) {
         return "";
      }

      s = this.normalizeLegacyMarkers(s);
      String clean = s.replaceAll("(?i)§[ro]", "").replace(" ", " ");
      return this.mapSmallFont(clean).trim();
   }

   public String findBannedLore(PriceEntry entry, List<Text> rawLore) {
      if (!entry.getBannedLore().isBlank() && !rawLore.isEmpty()) {
         List<String> lines = rawLore.stream().<String>map(Text::getString).map(this::normalizeLoreForFilter).toList();

         for (String phrase : entry.getBannedLore().split("[;\\r\\n]+")) {
            String normalized = this.normalizeLoreForFilter(phrase);
            if (!normalized.isEmpty()) {
               for (String line : lines) {
                  if (line.contains(normalized)) {
                     return this.stripColors(phrase).trim();
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private String normalizeLoreForFilter(String input) {
      String clean = this.stripColors(input).toLowerCase(Locale.ROOT).replaceAll("[\\p{Co}•◦▪▫●○]+", " ").replaceAll("\\s+", " ").trim();
      return Normalizer.normalize(clean, Form.NFD).replaceAll("\\p{M}", "");
   }

   private boolean shouldIgnoreRequiredLore(String cleanPart) {
      if (cleanPart == null || cleanPart.isEmpty()) {
         return true;
      } else if (cleanPart.replaceAll("[⎯‹›«»—―─▬Ξ⚠×•神ᐐ \\-]+", "").isEmpty()) {
         return true;
      } else {
         return cleanPart.matches(".*[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}.*")
            ? true
            : cleanPart.contains("wygas")
               || cleanPart.contains("kliknij")
               || cleanPart.contains("click")
               || cleanPart.contains("koszt")
               || cleanPart.contains("cena")
               || cleanPart.contains("price")
               || cleanPart.contains("seller")
               || cleanPart.contains("wystawi")
               || cleanPart.contains("wystawiono")
               || cleanPart.contains("szyfr")
               || cleanPart.contains("unikalny")
               || cleanPart.contains("wygenerowany")
               || cleanPart.contains("weryfik")
               || cleanPart.contains("odblok")
               || cleanPart.contains("komend")
               || cleanPart.contains("darmo")
               || cleanPart.contains("utrat")
               || cleanPart.contains("utrac")
               || cleanPart.contains("expire");
      }
   }

   private boolean matchesEntry(
      ItemStack stack, List<Text> tooltip, List<String> loreStrings, PriceEntry entry, String itemNameClean, String itemNameStripped
   ) {
      LoreComponent rawLore = (LoreComponent)stack.get(DataComponentTypes.LORE);
      if (this.findBannedLore(entry, rawLore == null ? List.of() : rawLore.lines()) != null) {
         return false;
      }

      if (entry.getName() != null && !entry.getName().isEmpty() && !this.matchesConfiguredName(itemNameClean, entry.getName())) {
         return false;
      }

      boolean potionMatchDone = false;
      if (entry.hasPotionEffects()) {
         PotionContentsComponent potionContents = (PotionContentsComponent)stack.get(DataComponentTypes.POTION_CONTENTS);
         if (potionContents == null) {
            return false;
         }

         for (PriceEntry.PotionEffectEntry required : entry.getPotionEffects()) {
            if (required.getEffectId() != null) {
               boolean found = false;

               for (StatusEffectInstance fx : potionContents.getEffects()) {
                  String fxId = fx.getEffectType().getKey().map(k -> k.getValue().getPath()).orElse("").toLowerCase();
                  if (fxId.equals(required.getEffectId().toLowerCase())
                     && fx.getAmplifier() == required.getAmplifier()
                     && (required.getDuration() <= 0 || fx.getDuration() == required.getDuration())) {
                     found = true;
                     break;
                  }
               }

               if (!found) {
                  return false;
               }
            }
         }

         potionMatchDone = true;
      }

      if (!potionMatchDone && entry.getLore() != null && !entry.getLore().isEmpty()) {
         String[] requiredParts = entry.getLore().split("[;\\n]+");

         for (String part : requiredParts) {
            if (!part.trim().isEmpty()) {
               String cleanPart = this.normalizeLoreForFilter(part);
               if (!this.shouldIgnoreRequiredLore(cleanPart)) {
                  Matcher rangeMatcher = RANGE_PATTERN.matcher(cleanPart);
                  boolean found = false;
                  if (rangeMatcher.matches()) {
                     String prefix = rangeMatcher.group(1).trim();
                     double rangeMin = Double.parseDouble(rangeMatcher.group(2).replace(",", "."));
                     double rangeMax = Double.parseDouble(rangeMatcher.group(3).replace(",", "."));
                     String suffix = rangeMatcher.group(4).trim();

                     for (String tooltipLine : loreStrings) {
                        String cleanLine = this.normalizeLoreForFilter(tooltipLine);
                        if (prefix.isEmpty() || cleanLine.contains(prefix)) {
                           Matcher numMatcher = NUMBER_PATTERN.matcher(
                              cleanLine.substring(cleanLine.contains(prefix) && !prefix.isEmpty() ? cleanLine.indexOf(prefix) + prefix.length() : 0)
                           );

                           while (numMatcher.find()) {
                              try {
                                 double val = Double.parseDouble(numMatcher.group(1).replace(",", "."));
                                 if (val >= rangeMin && val <= rangeMax && (suffix.isEmpty() || cleanLine.contains(suffix))) {
                                    found = true;
                                    break;
                                 }
                              } catch (NumberFormatException var29) {
                              }
                           }

                           if (found) {
                              break;
                           }
                        }
                     }
                  } else {
                     for (String tooltipLine : loreStrings) {
                        if (this.normalizeLoreForFilter(tooltipLine).contains(cleanPart)) {
                           found = true;
                           break;
                        }
                     }
                  }

                  if (!found) {
                     return false;
                  }
               }
            }
         }
      }

      if (!entry.getEnchantments().isEmpty()) {
         for (Entry<String, Integer> e : entry.getEnchantments().entrySet()) {
            int currentLevel = EnchantmentUtility.getEnchantmentLevel(stack, this.getEnchantmentKey(e.getKey()));
            if (currentLevel < e.getValue() && this.getDisplayedEnchantmentLevel(loreStrings, e.getKey()) < e.getValue()) {
               return false;
            }
         }
      }

      if (!entry.getBannedEnchantsList().isEmpty()) {
         for (String banned : entry.getBannedEnchantsList()) {
            if (EnchantmentUtility.hasEnchantments(stack, this.getEnchantmentKey(banned))) {
               return false;
            }
         }
      }

      if (entry.getCustomModelData() != null && !entry.isIgnoreCustomModelData()) {
         CustomModelDataComponent cmdComponent = (CustomModelDataComponent)stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
         if (cmdComponent == null || cmdComponent.floats().isEmpty()) {
            return false;
         }

         int stackCMD = Math.round((Float)cmdComponent.floats().get(0));
         if (stackCMD != entry.getCustomModelData()) {
            return false;
         }
      }

      return true;
   }

   private List<String> getFullTooltipLines(ItemStack stack) {
      try {
         MinecraftClient mc = MinecraftClient.getInstance();
         return stack.getTooltip(TooltipContext.create(mc.world), mc.player, TooltipType.BASIC)
            .stream()
            .map(ItemStackExtractor::toLegacy)
            .toList();
      } catch (Exception e) {
         return Collections.emptyList();
      }
   }

   private boolean isCurrentLorePriceLine(String line) {
      if (line != null && this.loreRegex != null && !this.loreRegex.isEmpty()) {
         String cleanLine = line.replaceAll("Â§x(Â§[0-9A-Fa-f]){6}", "").replaceAll("Â§[0-9A-FK-ORXa-fk-orx]", "").trim();
         if (cleanLine.isEmpty()) {
            return false;
         } else if ("(?i).*(?:Koszt|Cena|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*".equals(this.loreRegex)
            && !hasDefaultPriceLabel(cleanLine)) {
            return false;
         } else {
            return this.isItemUsageCostLine(cleanLine) ? false : this.getPattern(this.loreRegex).matcher(cleanLine).find();
         }
      } else {
         return false;
      }
   }

   private static boolean hasDefaultPriceLabel(String line) {
      String lower = line.toLowerCase(Locale.ROOT);
      return lower.contains("koszt") || lower.contains("cena") || lower.contains("price");
   }

   private boolean isItemUsageCostLine(String cleanLine) {
      if (cleanLine != null && !cleanLine.isBlank()) {
         String normalized = Normalizer.normalize(cleanLine.toLowerCase(Locale.ROOT), Form.NFD).replaceAll("\\p{M}", "");
         return normalized.contains("kosztuje")
            || normalized.contains("powyzej")
            || normalized.contains("sztuk") && !normalized.contains("cena") && !normalized.contains("price") && !normalized.contains("$");
      } else {
         return false;
      }
   }

   public double extractPrice(List<String> loreLines) {
      if (loreLines != null && !loreLines.isEmpty()) {
         if (this.loreRegex != null && !this.loreRegex.isEmpty()) {
            Pattern pattern = this.getPattern(this.loreRegex);

            for (String line : loreLines) {
               String cleanLine = line.replaceAll("§x(§[0-9A-Fa-f]){6}", "").replaceAll("§[0-9A-FK-ORXa-fk-orx]", "").trim();
               if (!cleanLine.isEmpty()) {
                  boolean hasPriceLabel = hasDefaultPriceLabel(cleanLine);
                  if ((!"(?i).*(?:Koszt|Cena|Price).*?(?:\\$\\s*)?([\\d\\s.,]+(?:mld|[kmbt])?)\\s*\\$?.*".equals(this.loreRegex) || hasPriceLabel)
                     && !this.isItemUsageCostLine(cleanLine)
                     && (this.loreSellerRegex == null || this.loreSellerRegex.isEmpty() || !this.getPattern(this.loreSellerRegex).matcher(cleanLine).find())) {
                     String cleanLower = cleanLine.toLowerCase();
                     if (!cleanLower.contains("wystawil") && !cleanLower.contains("wystawił") && !cleanLower.contains("wystawiono przez")) {
                        Matcher matcher = pattern.matcher(cleanLine);
                        if (matcher.find()) {
                           String raw = matcher.groupCount() >= 1 ? matcher.group(1) : matcher.group();
                           double parsed = parsePriceWithSuffix(raw);
                           double precise = extractBracketPrice(cleanLine);
                           return precise > 0.0 ? precise : parsed;
                        }

                        Matcher fallbackMatcher = FALLBACK_PRICE_PATTERN.matcher(cleanLine);
                        if (hasPriceLabel && fallbackMatcher.find()) {
                           String raw = fallbackMatcher.group(1);
                           double parsed = parsePriceWithSuffix(raw);
                           double precise = extractBracketPrice(cleanLine);
                           return precise > 0.0 ? precise : parsed;
                        }
                     }
                  }
               }
            }

            return -1.0;
         } else {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   private static double extractBracketPrice(String cleanLine) {
      int open = cleanLine.indexOf(40);
      int close = open >= 0 ? cleanLine.indexOf(41, open + 1) : -1;
      if (open >= 0 && close > open) {
         String bracket = cleanLine.substring(open + 1, close).replaceAll("[^0-9.,A-Za-z]", "");
         return bracket.isEmpty() ? -1.0 : parsePriceWithSuffix(bracket);
      } else {
         return -1.0;
      }
   }

   public static double parsePriceWithSuffix(String raw) {
      if (raw != null && !raw.trim().isEmpty()) {
         raw = raw.toLowerCase().trim();
         if (raw.contains("(") && raw.contains(")")) {
            String insideBrackets = raw.substring(raw.indexOf("(") + 1, raw.indexOf(")")).trim();
            if (!insideBrackets.isEmpty() && !insideBrackets.equals(raw)) {
               insideBrackets = insideBrackets.replaceAll("\\$", "");
               double preciseParsed = parsePriceWithSuffix(insideBrackets);
               if (preciseParsed > 0.0) {
                  return preciseParsed;
               }
            }

            raw = raw.substring(0, raw.indexOf("(")).trim();
         }

         double multiplier = 1.0;
         if (raw.endsWith("mld") || raw.endsWith("b")) {
            multiplier = 1.0E9;
            raw = raw.substring(0, raw.length() - (raw.endsWith("mld") ? 3 : 1));
         } else if (raw.endsWith("t")) {
            multiplier = 1.0E12;
            raw = raw.substring(0, raw.length() - 1);
         } else if (raw.endsWith("m")) {
            multiplier = 1000000.0;
            raw = raw.substring(0, raw.length() - 1);
         } else if (raw.endsWith("k")) {
            multiplier = 1000.0;
            raw = raw.substring(0, raw.length() - 1);
         }

         String digits = raw.replaceAll("[^0-9.,]", "");
         if (digits.isEmpty()) {
            return -1.0;
         }

         int lastDot = digits.lastIndexOf(46);
         int lastComma = digits.lastIndexOf(44);
         int lastSep = Math.max(lastDot, lastComma);
         if (lastSep != -1) {
            int digitsAfter = digits.length() - lastSep - 1;
            if (digitsAfter == 3) {
               digits = digits.replaceAll("[.,]", "");
            } else if (digitsAfter > 0 && digitsAfter <= 2) {
               String intPart = digits.substring(0, lastSep).replaceAll("[.,]", "");
               String fracPart = digits.substring(lastSep + 1);
               digits = intPart + "." + fracPart;
            } else {
               digits = digits.replaceAll("[.,]", "");
            }
         }

         try {
            return Double.parseDouble(digits) * multiplier;
         } catch (NumberFormatException e) {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   private RegistryKey<Enchantment> getEnchantmentKey(String id) {
      String normalized = id.toLowerCase().replace(" ", "_");
      Identifier identifier = normalized.contains(":") ? Identifier.of(normalized) : Identifier.of("minecraft", normalized);
      return RegistryKey.of(RegistryKeys.ENCHANTMENT, identifier);
   }

   private Pattern getPattern(String regex) {
      return this.patternCache.computeIfAbsent(regex, r -> Pattern.compile(r, 2));
   }

   private static boolean isRegex(String s) {
      return s.contains("*") || s.contains("+") || s.contains("?") || s.contains("[") || s.contains("(") || s.contains("\\");
   }

   private static final class DebugReport {
      final PriceEntry entry;
      final List<String> issues = new ArrayList<>();
      final List<String> notes = new ArrayList<>();
      int failures;
      int score;
      boolean unitMode;
      int requiredCount;

      DebugReport(PriceEntry entry) {
         this.entry = entry;
      }

      void fail(String text) {
         this.issues.add(text);
         this.failures++;
      }

      void pass() {
         this.score++;
      }
   }

   public static class ScanResult {
      public final boolean matched;
      public final boolean cheap;
      public final PriceEntry entry;
      public final double foundPrice;
      public final int slotId;
      public final String itemName;
      public final int stackSize;

      public ScanResult(boolean matched, boolean cheap, PriceEntry entry, double foundPrice, int slotId, String itemName, int stackSize) {
         this.matched = matched;
         this.cheap = cheap;
         this.entry = entry;
         this.foundPrice = foundPrice;
         this.slotId = slotId;
         this.itemName = itemName;
         this.stackSize = stackSize;
      }

      public static AutoMarketScanner.ScanResult noMatch() {
         return new AutoMarketScanner.ScanResult(false, false, null, -1.0, -1, "", 0);
      }
   }
}
