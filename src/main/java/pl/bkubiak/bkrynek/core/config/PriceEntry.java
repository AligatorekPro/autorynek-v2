package pl.bkubiak.bkrynek.core.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;



public class PriceEntry {
   public String name;
   public String lore;
   public String bannedLore;
   public Boolean unitMode;
   public boolean ignoreCustomModelData;
   public Integer dyeColor;
   public String headTextureValue;
   public Map<String, Integer> enchantments = new LinkedHashMap<>();
   public List<String> bannedEnchantsList = new ArrayList<>();
   public List<PriceEntry.PotionRequirement> potionEffects = new ArrayList<>();
   public String material;
   public String enchants;
   public double maxPrice = 0.0;
   public double belowMarketPercent = 0.0;
   public double belowMarketAmount = 0.0;
   public double sellBelowMarketPercent = 0.0;
   public double sellBelowMarketAmount = 0.0;
   public double minSellPrice = 0.0;
   public Boolean apAuto = false;
   public Boolean apLocked = false;
   public double apBuyAmount = 0.0;
   public double apBuyPercent = 0.0;
   public double apSellAmount = 0.0;
   public double apSellPercent = 0.0;
   public double apScanPrice = 0.0;
   public long apScanTime = 0L;
   public double apPendingPrice = 0.0;
   public double sellPrice = 0.0;
   public int componentCount = 0;
   public Integer customModelData;
   public Integer requiredCount = 1;
   public Integer sellCount = 1;
   public Boolean buyEnabled = true;
   public Boolean sellEnabled = false;
   public String excludedEnchants;
   public Integer minDaysLeft;

   public static class PotionRequirement {
      public String effectId;
      public int amplifier;
      public int duration;
   }
}
