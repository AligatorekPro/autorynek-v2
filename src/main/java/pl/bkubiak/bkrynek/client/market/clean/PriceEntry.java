package pl.bkubiak.bkrynek.client.market.clean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.item.ItemStack;



public class PriceEntry {
   private String name;
   private String material;
   private String lore;
   private String bannedLore = "";
   private String enchants;
   private String excludedEnchants;
   private Map<String, Integer> enchantments = new HashMap<>();
   private List<String> bannedEnchantsList = new ArrayList<>();
   private double maxPrice = 0.0;
   private double belowMarketPercent = 0.0;
   private double belowMarketAmount = 0.0;
   private double sellBelowMarketPercent = 0.0;
   private double sellBelowMarketAmount = 0.0;
   private double minSellPrice = 0.0;
   private boolean apAuto = false;
   private boolean apLocked = false;
   private long apScanTime = 0L;
   private double sellPrice = 0.0;
   private int requiredCount = 1;
   private int sellCount = 1;
   private int minBuyCount = 1;
   private int minSellCount = 1;
   private boolean buyEnabled = true;
   private boolean sellEnabled = false;
   private boolean unitMode = false;
   private Integer customModelData;
   private boolean ignoreCustomModelData = false;
   private Integer minDaysLeft;
   private Integer dyeColor;
   private String headTextureValue;
   private List<PriceEntry.PotionEffectEntry> potionEffects;
   private transient ItemStack cachedIconStack;

   public PriceEntry() {
   }

   public PriceEntry(String name, String material) {
      this.name = name;
      this.material = material;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getMaterial() {
      return this.material;
   }

   public void setMaterial(String material) {
      this.material = material;
   }

   public String getLore() {
      return this.lore;
   }

   public void setLore(String lore) {
      this.lore = lore;
   }

   public String getBannedLore() {
      return this.bannedLore == null ? "" : this.bannedLore;
   }

   public void setBannedLore(String bannedLore) {
      this.bannedLore = bannedLore == null ? "" : bannedLore;
   }

   public String getEnchants() {
      return this.enchants;
   }

   public void setEnchants(String enchants) {
      this.enchants = enchants;
   }

   public String getExcludedEnchants() {
      return this.excludedEnchants;
   }

   public void setExcludedEnchants(String excludedEnchants) {
      this.excludedEnchants = excludedEnchants;
   }

   public double getMaxPrice() {
      return this.maxPrice;
   }

   public void setMaxPrice(double maxPrice) {
      this.maxPrice = maxPrice;
   }

   public double getBelowMarketPercent() {
      return this.belowMarketPercent;
   }

   public double getBelowMarketAmount() {
      return this.belowMarketAmount;
   }

   public void setBelowMarketPercent(double belowMarketPercent) {
      this.belowMarketPercent = belowMarketPercent;
   }

   public double getSellBelowMarketPercent() {
      return this.sellBelowMarketPercent;
   }

   public double getSellBelowMarketAmount() {
      return this.sellBelowMarketAmount;
   }

   public double getMinSellPrice() {
      return this.minSellPrice;
   }

   public boolean isApAuto() {
      return this.apAuto;
   }

   public boolean isApLocked() {
      return this.apLocked;
   }

   public long getApScanTime() {
      return this.apScanTime;
   }

   public boolean isSellDynamic() {
      return this.sellBelowMarketAmount > 0.0;
   }

   public double getSellPrice() {
      return this.sellPrice;
   }

   public void setSellPrice(double sellPrice) {
      this.sellPrice = sellPrice;
   }

   public int getRequiredCount() {
      return this.minBuyCount;
   }

   public void setRequiredCount(int requiredCount) {
      this.requiredCount = requiredCount;
      this.minBuyCount = requiredCount;
   }

   public int getSellCount() {
      return this.minSellCount;
   }

   public void setSellCount(int sellCount) {
      this.sellCount = sellCount;
      this.minSellCount = sellCount;
   }

   public boolean isBuyEnabled() {
      return this.buyEnabled;
   }

   public void setBuyEnabled(boolean buyEnabled) {
      this.buyEnabled = buyEnabled;
   }

   public boolean isSellEnabled() {
      return this.sellEnabled;
   }

   public boolean isEnabled() {
      return this.buyEnabled || this.sellEnabled;
   }

   public void setSellEnabled(boolean sellEnabled) {
      this.sellEnabled = sellEnabled;
   }

   public Integer getCustomModelData() {
      return this.customModelData;
   }

   public boolean isIgnoreCustomModelData() {
      return this.ignoreCustomModelData;
   }

   public void setIgnoreCustomModelData(boolean ignoreCustomModelData) {
      this.ignoreCustomModelData = ignoreCustomModelData;
   }

   public void setCustomModelData(Integer customModelData) {
      this.customModelData = customModelData;
   }

   public Integer getDyeColor() {
      return this.dyeColor;
   }

   public void setDyeColor(Integer dyeColor) {
      this.dyeColor = dyeColor;
   }

   public String getHeadTextureValue() {
      return this.headTextureValue;
   }

   public void setHeadTextureValue(String headTextureValue) {
      this.headTextureValue = headTextureValue;
   }

   public ItemStack getCachedIconStack() {
      return this.cachedIconStack;
   }

   public void setCachedIconStack(ItemStack stack) {
      this.cachedIconStack = stack;
   }

   public Integer getMinDaysLeft() {
      return this.minDaysLeft;
   }

   public void setMinDaysLeft(Integer minDaysLeft) {
      this.minDaysLeft = minDaysLeft;
   }

   public List<PriceEntry.PotionEffectEntry> getPotionEffects() {
      return this.potionEffects;
   }

   public void setPotionEffects(List<PriceEntry.PotionEffectEntry> potionEffects) {
      this.potionEffects = potionEffects;
   }

   public boolean hasPotionEffects() {
      return this.potionEffects != null && !this.potionEffects.isEmpty();
   }

   public List<String> getLoreLines() {
      List<String> result = new ArrayList<>();
      if (this.lore != null && !this.lore.isEmpty()) {
         for (String part : this.lore.split(";")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
               result.add(trimmed);
            }
         }
      }

      return result;
   }

   public void setLoreLines(List<String> loreLines) {
      if (loreLines != null && !loreLines.isEmpty()) {
         this.lore = String.join(";", loreLines);
      }
   }

   public Map<String, Integer> getEnchantments() {
      return this.enchantments;
   }

   public void setEnchantments(Map<String, Integer> enchantments) {
      this.enchantments = enchantments;
   }

   public int getMinBuyCount() {
      return this.minBuyCount;
   }

   public void setMinBuyCount(int minBuyCount) {
      this.minBuyCount = minBuyCount;
      this.requiredCount = minBuyCount;
   }

   public boolean isUnitMode() {
      return this.unitMode;
   }

   public void setUnitMode(boolean unitMode) {
      this.unitMode = unitMode;
   }

   public int getMinSellCount() {
      return this.minSellCount;
   }

   public void setMinSellCount(int minSellCount) {
      this.minSellCount = minSellCount;
      this.sellCount = minSellCount;
   }

   public List<String> getBannedEnchantsList() {
      return this.bannedEnchantsList;
   }

   public void setBannedEnchantsList(List<String> bannedEnchantsList) {
      this.bannedEnchantsList = bannedEnchantsList;
   }

   public static class PotionEffectEntry {
      private String effectId;
      private int amplifier;
      private int duration;

      public PotionEffectEntry() {
      }

      public PotionEffectEntry(String effectId, int amplifier, int duration) {
         this.effectId = effectId;
         this.amplifier = amplifier;
         this.duration = duration;
      }

      public String getEffectId() {
         return this.effectId;
      }

      public void setEffectId(String effectId) {
         this.effectId = effectId;
      }

      public int getAmplifier() {
         return this.amplifier;
      }

      public void setAmplifier(int amplifier) {
         this.amplifier = amplifier;
      }

      public int getDuration() {
         return this.duration;
      }

      public void setDuration(int duration) {
         this.duration = duration;
      }
   }
}
