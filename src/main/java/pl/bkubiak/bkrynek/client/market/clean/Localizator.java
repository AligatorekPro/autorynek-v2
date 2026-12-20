package pl.bkubiak.bkrynek.client.market.clean;

import java.util.Map;



public final class Localizator {
   private static final Map<String, String> TEXT = Map.ofEntries(
      Map.entry("modules.notifications.auto_market.already_sold", "Przedmiot został już sprzedany!"),
      Map.entry("modules.notifications.auto_market.bought", "Kupiono: %s za %s"),
      Map.entry("modules.notifications.auto_market.buying", "Kupowanie: %s za %s"),
      Map.entry("modules.notifications.auto_market.config_cloud_error", "Błąd chmury!"),
      Map.entry("modules.notifications.auto_market.config_downloading", "Pobieranie..."),
      Map.entry("modules.notifications.auto_market.config_file_missing", "Błąd: Plik nie istnieje!"),
      Map.entry("modules.notifications.auto_market.config_imported", "Pomyślnie zaimportowano: %s"),
      Map.entry("modules.notifications.auto_market.config_invalid_format", "Błędny format!"),
      Map.entry("modules.notifications.auto_market.config_json_error", "Błąd formatu JSON!"),
      Map.entry("modules.notifications.auto_market.config_load_error", "Błąd wczytania profilu: %s"),
      Map.entry("modules.notifications.auto_market.config_not_found", "Nie znaleziono kodu!"),
      Map.entry("modules.notifications.auto_market.config_private_shared", "Prywatny kod skopiowany"),
      Map.entry("modules.notifications.auto_market.config_shared", "Kod skopiowany"),
      Map.entry("modules.notifications.auto_market.config_sharing", "Udostępnianie..."),
      Map.entry("modules.notifications.auto_market.failed", "Błąd zakupu: %s"),
      Map.entry("modules.notifications.auto_market.force_restart", "Wymuszony restart rynku..."),
      Map.entry("modules.notifications.auto_market.inventory_full", "EKWIPUNEK PEŁNY! Skaner zatrzymany."),
      Map.entry("modules.notifications.auto_market.limit", "Osiągnięto limit rynku!"),
      Map.entry("modules.notifications.auto_market.listed", "Wystawiono przedmiot: %s"),
      Map.entry("modules.notifications.auto_market.market_detected", "Rynek wykryty"),
      Map.entry("modules.notifications.auto_market.match_found", "ZNALEZIONO: %s za %s"),
      Map.entry("modules.notifications.auto_market.no_money", "Brak środków na zakup: %s"),
      Map.entry("modules.notifications.auto_market.restart", "Restart skanowania..."),
      Map.entry("modules.notifications.auto_market.scanner_off", "Skaner: WYL"),
      Map.entry("modules.notifications.auto_market.scanner_on", "Skaner: WL"),
      Map.entry("modules.notifications.auto_market.sold", "Przedmiot sprzedany! Zysk: %s"),
      Map.entry("modules.notifications.auto_market.stats_reset", "Statystyki zostały zresetowane!"),
      Map.entry("modules.notifications.auto_market.stuck_confirm", "Zacięcie na ekranie potwierdzenia. Restart...")
   );

   public static String translate(String key, Object... args) {
      String text = TEXT.getOrDefault(key, key);

      try {
         return String.format(text, args);
      } catch (RuntimeException e) {
         return text;
      }
   }
}
