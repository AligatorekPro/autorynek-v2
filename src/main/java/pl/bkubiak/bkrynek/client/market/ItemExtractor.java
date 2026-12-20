package pl.bkubiak.bkrynek.client.market;

import com.mojang.authlib.properties.Property;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.scan.ItemDetails;
import pl.bkubiak.bkrynek.core.scan.ScanInput;



public final class ItemExtractor {
   public static ItemDetails details(ItemStack stack, boolean selling) {
      Map<String, Integer> enchantments = new HashMap<>();

      for (ComponentType<ItemEnchantmentsComponent> component : List.of(DataComponentTypes.ENCHANTMENTS, DataComponentTypes.STORED_ENCHANTMENTS)) {
         ItemEnchantmentsComponent enchants = (ItemEnchantmentsComponent)stack.get(component);
         if (enchants != null) {
            for (Entry<RegistryEntry<Enchantment>> e : enchants.getEnchantmentEntries()) {
               ((RegistryEntry<?>)e.getKey()).getKey().ifPresent(key -> enchantments.put(key.getValue().getPath(), e.getIntValue()));
            }
         }
      }

      DyedColorComponent dye = (DyedColorComponent)stack.get(DataComponentTypes.DYED_COLOR);
      String texture = null;
      ProfileComponent profile = (ProfileComponent)stack.get(DataComponentTypes.PROFILE);
      if (profile != null) {
         Collection<Property> values = profile.gameProfile().getProperties().get("textures");
         if (!values.isEmpty()) {
            texture = values.iterator().next().value();
         }
      }

      List<PriceEntry.PotionRequirement> potions = new ArrayList<>();
      PotionContentsComponent potion = (PotionContentsComponent)stack.get(DataComponentTypes.POTION_CONTENTS);
      if (potion != null) {
         for (StatusEffectInstance effect : potion.getEffects()) {
            PriceEntry.PotionRequirement value = new PriceEntry.PotionRequirement();
            value.effectId = effect.getEffectType().getKey().map(k -> k.getValue().getPath()).orElse("");
            value.amplifier = effect.getAmplifier();
            value.duration = effect.getDuration();
            potions.add(value);
         }
      }

      return new ItemDetails(selling, null, dye == null ? null : dye.rgb(), texture, enchantments, potions);
   }

   public static ScanInput enrich(ScanInput input, ItemStack stack) {
      input.details = details(stack, false);
      return input;
   }
}
