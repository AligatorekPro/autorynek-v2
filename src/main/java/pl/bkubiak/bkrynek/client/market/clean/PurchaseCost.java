package pl.bkubiak.bkrynek.client.market.clean;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/** Pamieta, za ile (za sztuke) ostatnio kupiono dany przedmiot, zeby nie wystawic go taniej. */
public final class PurchaseCost {
   private static final Gson GSON = new Gson();
   private static Map<String, Double> costs;

   private PurchaseCost() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("autorynek-koszty.json");
   }

   private static synchronized Map<String, Double> map() {
      if (costs == null) {
         costs = new HashMap<>();

         try {
            if (Files.exists(file())) {
               Map<String, Double> loaded = GSON.fromJson(
                  Files.readString(file(), StandardCharsets.UTF_8), new TypeToken<Map<String, Double>>() {}.getType()
               );
               if (loaded != null) {
                  costs.putAll(loaded);
               }
            }
         } catch (Exception ignored) {
         }
      }

      return costs;
   }

   public static synchronized void record(PriceEntry entry, double unitPrice) {
      if (unitPrice > 0.0) {
         map().put(MarketReference.key(entry), unitPrice);

         try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(map()), StandardCharsets.UTF_8);
         } catch (Exception ignored) {
         }
      }
   }

   /** Cena zakupu za sztuke albo 0, gdy nie wiadomo. */
   public static synchronized double unit(PriceEntry entry) {
      Double v = map().get(MarketReference.key(entry));
      return v == null ? 0.0 : v;
   }
}
