package pl.bkubiak.bkrynek.client.market.clean;

import java.text.Normalizer;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

/** Kategorie i podkategorie Rynku (/ah) na anarchia.gg: sloty z lewej kolumny i kolejnosc podkategorii. */
public final class AhCategories {
   public static final int TOOLS_SLOT = 0;
   public static final int ARMOR_SLOT = 9;
   private static final String[] TOOLS = new String[]{"Wszystko", "Miecze", "Kilofy", "Łopaty", "Siekiery", "Motyki", "Łuki", "Trójzęby"};
   private static final String[] ARMOR = new String[]{"Wszystko", "Hełmy", "Napierśniki", "Spodnie", "Buty", "Elytry", "Kostiumy"};

   private AhCategories() {
   }

   /** slot kategorii, nazwa podkategorii i liczba klikniec lewym (pierwszy klik wybiera "Wszystko"). */
   public record Info(int slot, String sub, int clicks) {
   }

   public static String norm(String s) {
      String n = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
      return n.replace('ł', 'l').replace('Ł', 'L').toLowerCase().trim();
   }

   public static boolean isKnown(int slot, String text) {
      String[] arr = slot == 0 ? TOOLS : (slot == 9 ? ARMOR : null);
      if (arr == null) {
         return false;
      }

      String t = norm(text);
      for (String s : arr) {
         if (norm(s).equals(t)) {
            return true;
         }
      }

      return false;
   }

   private static Info info(int slot, String[] arr, String sub) {
      for (int i = 0; i < arr.length; i++) {
         if (arr[i].equals(sub)) {
            return new Info(slot, sub, i + 1);
         }
      }

      return null;
   }

   /** Zwraca kategorie dla narzedzi i zbroi, dla reszty null (wtedy zostaje cena ze skanu). */
   public static Info of(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return null;
      }

      String id = Registries.ITEM.getId(stack.getItem()).getPath();
      if (id.endsWith("_sword")) {
         return info(0, TOOLS, "Miecze");
      } else if (id.endsWith("_pickaxe")) {
         return info(0, TOOLS, "Kilofy");
      } else if (id.endsWith("_shovel")) {
         return info(0, TOOLS, "Łopaty");
      } else if (id.endsWith("_axe")) {
         return info(0, TOOLS, "Siekiery");
      } else if (id.endsWith("_hoe")) {
         return info(0, TOOLS, "Motyki");
      } else if (id.equals("bow") || id.equals("crossbow")) {
         return info(0, TOOLS, "Łuki");
      } else if (id.equals("trident")) {
         return info(0, TOOLS, "Trójzęby");
      } else if (id.endsWith("_helmet")) {
         return info(9, ARMOR, "Hełmy");
      } else if (id.endsWith("_chestplate")) {
         return info(9, ARMOR, "Napierśniki");
      } else if (id.endsWith("_leggings")) {
         return info(9, ARMOR, "Spodnie");
      } else if (id.endsWith("_boots")) {
         return info(9, ARMOR, "Buty");
      } else {
         return id.equals("elytra") ? info(9, ARMOR, "Elytry") : null;
      }
   }
}
