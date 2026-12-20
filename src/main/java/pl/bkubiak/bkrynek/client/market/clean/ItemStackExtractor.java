package pl.bkubiak.bkrynek.client.market.clean;

import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.text.Normalizer.Form;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PotionItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;



public final class ItemStackExtractor {
   private static final Map<Character, Character> SMALL_FONT_MAP = new HashMap<Character, Character>() {
      {
         this.put('ᴀ', 'a');
         this.put('ᴁ', 'a');
         this.put('ᴀ', 'a');
         this.put('ᴃ', 'b');
         this.put('ʙ', 'b');
         this.put('ᴄ', 'c');
         this.put('ᴅ', 'd');
         this.put('ᴇ', 'e');
         this.put('ꜰ', 'f');
         this.put('ғ', 'f');
         this.put('ɢ', 'g');
         this.put('ʜ', 'h');
         this.put('ɪ', 'i');
         this.put('ᴊ', 'j');
         this.put('ᴋ', 'k');
         this.put('ᴌ', 'ł');
         this.put('ʟ', 'l');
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
      }
   };

   private ItemStackExtractor() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   private static String mapSmallFont(String input) {
      if (input == null) {
         return "";
      }

      StringBuilder sb = new StringBuilder(input.length());

      for (int i = 0; i < input.length(); i++) {
         char c = input.charAt(i);
         sb.append(SMALL_FONT_MAP.getOrDefault(c, c));
      }

      return sb.toString();
   }

   private static String stripLegacyCodes(String input) {
      return input == null
         ? ""
         : input.replaceAll("§x(§[0-9A-Fa-f]){6}", "")
            .replaceAll("§[0-9A-FK-ORXa-fk-orx]", "")
            .replaceAll("Â§x(Â§[0-9A-Fa-f]){6}", "")
            .replaceAll("Â§[0-9A-FK-ORXa-fk-orx]", "")
            .replace(" ", " ");
   }

   private static String normalizeLegacyCodeMarkers(String input) {
      return input == null ? "" : input.replaceAll("&(?=[0-9A-FK-ORXa-fk-orx])", "§");
   }

   private static String stripLegacyHexCodes(String input) {
      return input == null ? "" : input.replaceAll("§x(§[0-9A-Fa-f]){6}", "").replaceAll("Ã‚Â§x(Ã‚Â§[0-9A-Fa-f]){6}", "");
   }

   private static String fixRapyGlyphs(String input) {
      return input == null
         ? ""
         : input.replace('ғ', 'f').replace('Ғ', 'F').replace('ธ', 'ł').replace('ป', 'ż').replace('พ', 'ś').replace('ท', 'ć').replace('ถ', 'ę');
   }

   private static String firstLegacyPrefix(String input) {
      if (input != null && !input.isEmpty()) {
         for (int i = 0; i < input.length() - 1; i++) {
            char marker = input.charAt(i);
            if (marker == 167 || marker == 194) {
               int codeIndex = marker == 167 ? i + 1 : i + 2;
               if (codeIndex < input.length()) {
                  char code = Character.toLowerCase(input.charAt(codeIndex));
                  if (code == 'x') {
                     i = codeIndex + 12;
                  } else if ("0123456789abcdef".indexOf(code) >= 0) {
                     return "§" + code;
                  }
               }
            }
         }

         return "";
      } else {
         return "";
      }
   }

   private static String compactLegacyText(String raw) {
      String normalized = normalizeLegacyCodeMarkers(raw);
      String clean = fixRapyGlyphs(stripLegacyHexCodes(normalized)).replaceAll("\\s+", " ").trim();
      if (stripLegacyCodes(clean).trim().isEmpty()) {
         return "";
      }

      if (!clean.startsWith("§") && !clean.startsWith("Ã‚Â§")) {
         clean = firstLegacyPrefix(normalized) + clean;
      }

      return clean;
   }

   private static String normalizeLoreForFilter(String input) {
      String clean = mapSmallFont(fixRapyGlyphs(stripLegacyCodes(input))).toLowerCase(Locale.ROOT).trim();
      return Normalizer.normalize(clean, Form.NFD).replaceAll("\\p{M}", "");
   }

   private static boolean shouldSkipStoredLoreLine(String clean) {
      if (clean == null || clean.isEmpty()) {
         return true;
      } else if (clean.replaceAll("[⎯‹›«»—―─▬Ξ⚠×•神ᐐ \\-]+", "").isEmpty()) {
         return true;
      } else {
         return clean.matches(".*[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}.*")
            ? true
            : clean.contains("sprzedaj")
               || clean.contains("seller")
               || clean.contains("wystawi")
               || clean.contains("wystawiono")
               || clean.contains("wygas")
               || clean.contains("expire")
               || clean.contains("kliknij")
               || clean.contains("click")
               || clean.contains("koszt")
               || clean.contains("cena")
               || clean.contains("price")
               || clean.contains("szyfr")
               || clean.contains("unikalny")
               || clean.contains("wygenerowany")
               || clean.contains("weryfik")
               || clean.contains("odblok")
               || clean.contains("komend")
               || clean.contains("darmo")
               || clean.contains("utrat")
               || clean.contains("utrac");
      }
   }

   public static boolean shouldSkipLoreLine(Text line) {
      return shouldSkipStoredLoreLine(normalizeLoreForFilter(toLegacy(line)));
   }

   public static String toReadablePlain(Text text) {
      return toReadablePlain(toLegacy(text));
   }

   public static String toReadablePlain(String legacyText) {
      return mapSmallFont(fixRapyGlyphs(stripLegacyCodes(legacyText))).replaceAll("\\s+", " ").trim();
   }

   public static String toEditableLegacy(String legacyText) {
      return mapSmallFont(compactLegacyText(normalizeLegacyCodeMarkers(legacyText))).replace('ǫ', 'o').replace('Ǫ', 'O').replace('§', '&').replace("Ã‚Â§", "&");
   }

   public static String toEditableLore(String legacyLore) {
      if (legacyLore != null && !legacyLore.isBlank()) {
         List<String> parts = new ArrayList<>();

         for (String part : legacyLore.split(";")) {
            String editable = toEditableLegacy(part);
            if (!editable.isBlank()) {
               parts.add(editable);
            }
         }

         return String.join(";", parts);
      } else {
         return "";
      }
   }

   public static String fromEditableLegacy(String editableText) {
      return fixRapyGlyphs(normalizeLegacyCodeMarkers(editableText)).replaceAll("\\s+", " ").trim();
   }

   public static String fromEditableLore(String editableLore) {
      if (editableLore != null && !editableLore.isBlank()) {
         List<String> parts = new ArrayList<>();

         for (String part : editableLore.split(";")) {
            String legacy = fromEditableLegacy(part);
            if (!legacy.isBlank()) {
               parts.add(legacy);
            }
         }

         return String.join(";", parts);
      } else {
         return "";
      }
   }

   public static PriceEntry extract(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Identifier itemId = Registries.ITEM.getId(stack.getItem());
         String material = itemId.getPath();
         CustomModelDataComponent cmd = (CustomModelDataComponent)stack.get(DataComponentTypes.CUSTOM_MODEL_DATA);
         boolean hasCustomModelData = cmd != null && !cmd.floats().isEmpty();
         String name = compactLegacyText(toLegacy(stack.getName()));
         PriceEntry entry = new PriceEntry(name, material);
         int count = Math.max(1, stack.getCount());
         entry.setMinBuyCount(count);
         entry.setMinSellCount(count);
         if (hasCustomModelData) {
            entry.setCustomModelData(((Float)cmd.floats().get(0)).intValue());
         }

         try {
            PotionContentsComponent potionContents = (PotionContentsComponent)stack.get(DataComponentTypes.POTION_CONTENTS);
            if (potionContents != null && stack.getItem() instanceof PotionItem) {
               List<PriceEntry.PotionEffectEntry> effects = new ArrayList<>();

               for (StatusEffectInstance fx : potionContents.getEffects()) {
                  String effectId = fx.getEffectType().getKey().map(k -> k.getValue().getPath()).orElse("unknown");
                  effects.add(new PriceEntry.PotionEffectEntry(effectId, fx.getAmplifier(), fx.getDuration()));
               }

               if (!effects.isEmpty()) {
                  entry.setPotionEffects(effects);
               }
            }
         } catch (Exception var17) {
         }

         try {
            LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.LORE);
            if (lore != null) {
               StringBuilder sb = new StringBuilder();

               for (Text line : lore.lines()) {
                  String rawLine = toLegacy(line);
                  String clean = normalizeLoreForFilter(rawLine);
                  if (!shouldSkipStoredLoreLine(clean)) {
                     String storedLine = compactLegacyText(rawLine);
                     if (!storedLine.isEmpty()) {
                        if (sb.length() > 0) {
                           sb.append(";");
                        }

                        sb.append(storedLine);
                     }
                  }
               }

               if (sb.length() > 0) {
                  entry.setLore(sb.toString());
               }
            }
         } catch (Exception var16) {
         }

         if (!(stack.getItem() instanceof BlockItem)) {
            Object2IntArrayMap<RegistryEntry<Enchantment>> enchantments = new Object2IntArrayMap();
            EnchantmentUtility.getEnchantments(stack, enchantments);
            StringBuilder enchantsBuilder = new StringBuilder();
            ObjectIterator var25 = Object2IntMaps.fastIterable(enchantments).iterator();

            while (var25.hasNext()) {
               Entry<RegistryEntry<Enchantment>> e = (Entry<RegistryEntry<Enchantment>>)var25.next();
               ((RegistryEntry<?>)e.getKey()).getKey().ifPresent(key -> {
                  String enchantName = key.getValue().getPath();
                  int level = e.getIntValue();
                  entry.getEnchantments().put(enchantName, level);
                  if (enchantsBuilder.length() > 0) {
                     enchantsBuilder.append(", ");
                  }

                  enchantsBuilder.append(enchantName).append(" ").append(level);
               });
            }

            entry.setEnchants(enchantsBuilder.toString());
         } else {
            entry.setEnchants("");
         }

         DyedColorComponent dyedColor = (DyedColorComponent)stack.get(DataComponentTypes.DYED_COLOR);
         if (dyedColor != null) {
            entry.setDyeColor(dyedColor.rgb());
         }

         try {
            ProfileComponent profile = (ProfileComponent)stack.get(DataComponentTypes.PROFILE);
            if (profile != null && profile.gameProfile() != null) {
               PropertyMap props = profile.gameProfile().getProperties();
               Collection<Property> textures = props.get("textures");
               if (!textures.isEmpty()) {
                  entry.setHeadTextureValue(textures.iterator().next().value());
               }
            }
         } catch (Exception var15) {
         }

         entry.setCachedIconStack(stack.copy());
         entry.setBuyEnabled(true);
         entry.setSellEnabled(false);
         return entry;
      } else {
         return null;
      }
   }

   public static String toLegacy(Text text) {
      if (text == null) {
         return "";
      }

      StringBuilder sb = new StringBuilder();
      text.visit((style, string) -> {
         Formatting color = null;
         if (style.getColor() != null) {
            for (Formatting f : Formatting.values()) {
               if (f.isColor() && f.getColorValue() != null && f.getColorValue().equals(style.getColor().getRgb())) {
                  color = f;
                  break;
               }
            }
         }

         if (color != null) {
            sb.append("§").append(color.getCode());
         } else if (style.getColor() != null) {
            String hex = String.format("%06x", style.getColor().getRgb());
            sb.append("§x");

            for (char c : hex.toCharArray()) {
               sb.append("§").append(c);
            }
         }

         if (style.isBold()) {
            sb.append("§l");
         }

         if (style.isItalic()) {
            sb.append("§o");
         }

         if (style.isUnderlined()) {
            sb.append("§n");
         }

         if (style.isStrikethrough()) {
            sb.append("§m");
         }

         if (style.isObfuscated()) {
            sb.append("§k");
         }

         sb.append(string);
         return Optional.empty();
      }, Style.EMPTY);
      return sb.toString();
   }
}
