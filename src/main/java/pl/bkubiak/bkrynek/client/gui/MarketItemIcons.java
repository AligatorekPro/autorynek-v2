package pl.bkubiak.bkrynek.client.gui;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import pl.bkubiak.bkrynek.core.config.PriceEntry;



public final class MarketItemIcons {
   private static final Map<MarketItemIcons.Key, ItemStack> CACHE = new LinkedHashMap<MarketItemIcons.Key, ItemStack>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<MarketItemIcons.Key, ItemStack> e) {
         return this.size() > 256;
      }
   };

   public static ItemStack of(PriceEntry e) {
      return CACHE.computeIfAbsent(new MarketItemIcons.Key(e.material, e.customModelData, e.dyeColor, e.headTextureValue), MarketItemIcons::create);
   }

   private static ItemStack create(MarketItemIcons.Key key) {
      try {
         Identifier id = Identifier.tryParse(Objects.toString(key.material, ""));
         ItemStack stack = (id == null ? Items.PAPER : (Item)Registries.ITEM.get(id)).getDefaultStack().copy();
         if (stack.isEmpty()) {
            return Items.BARRIER.getDefaultStack();
         }

         if (key.model != null) {
            stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(key.model.floatValue()), List.of(), List.of(), List.of()));
         }

         if (key.dye != null) {
            stack.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(key.dye, false));
         }

         if (key.texture != null && !key.texture.isBlank()) {
            GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(key.texture.getBytes(StandardCharsets.UTF_8)), "Rynek");
            profile.getProperties().put("textures", new Property("textures", key.texture));
            stack.set(DataComponentTypes.PROFILE, new ProfileComponent(profile));
         }

         return stack;
      } catch (RuntimeException invalid) {
         return Items.BARRIER.getDefaultStack();
      }
   }

   private record Key(String material, Integer model, Integer dye, String texture) {
   }
}
