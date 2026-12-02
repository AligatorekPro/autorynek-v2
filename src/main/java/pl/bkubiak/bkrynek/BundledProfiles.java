package pl.bkubiak.bkrynek.market;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.config.ServersConfig;



public final class BundledProfiles {
   private static final List<BundledProfiles.Starter> STARTERS = List.of(
      new BundledProfiles.Starter("BK-AO0nxQDOD0wy", "Anarchia", "anarchia.json"), new BundledProfiles.Starter("BK-szJWw39zUP3W", "MineStar", "minestar.json")
   );

   private BundledProfiles() {
   }

   private static ServerEntry read(BundledProfiles.Starter starter) throws IOException {
      try (InputStream stream = BundledProfiles.class.getResourceAsStream("/assets/bkrynek/default_profiles/" + starter.resource)) {
         if (stream == null) {
            throw new IOException("Brak wbudowanego configu: " + starter.name);
         }

         ServerEntry profile = ProfileCodec.decode(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
         profile.profileName = starter.name;
         return profile;
      }
   }

   public static ServersConfig createDefaultConfig() {
      ServersConfig config = new ServersConfig();

      try {
         for (BundledProfiles.Starter starter : STARTERS) {
            config.servers.add(read(starter));
         }
      } catch (IOException e) {
         throw new IllegalStateException("Nie można wczytać wbudowanych configów", e);
      }

      config.defaultProfile = STARTERS.getFirst().name;
      return config;
   }

   private static JsonObject content(ServerEntry profile) {
      JsonObject json = JsonParser.parseString(ProfileCodec.encode(profile)).getAsJsonObject();
      json.remove("name");
      json.remove("date");
      json.remove("favicon");
      return json;
   }

   public static boolean install(ProfileStore store, ServersConfig config) throws IOException {
      Path markers = store.directory().getParent().resolve("bundled_profiles");
      List<ServerEntry> bundled = new ArrayList<>();

      for (BundledProfiles.Starter starter : STARTERS) {
         bundled.add(read(starter));
      }

      boolean added = false;

      for (int i = 0; i < STARTERS.size(); i++) {
         BundledProfiles.Starter starter = STARTERS.get(i);
         Path marker = markers.resolve(starter.code + ".installed");
         if (!Files.exists(marker)) {
            ServerEntry profile = bundled.get(i);
            JsonObject expected = content(profile);
            Optional<ServerEntry> existing = config.servers.stream().filter(p -> content(p).equals(expected)).findFirst();
            String installedName;
            if (existing.isPresent()) {
               installedName = existing.get().profileName;
            } else {
               installedName = store.importNew(ProfileCodec.encode(profile), config).profileName;
               added = true;
            }

            ProfileCodec.atomicWrite(marker, installedName + "\n");
         }
      }

      return added;
   }

   private record Starter(String code, String name, String resource) {
   }
}
