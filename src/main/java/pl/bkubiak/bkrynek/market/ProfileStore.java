package pl.bkubiak.bkrynek.market;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import pl.bkubiak.bkrynek.core.config.CoreConfigLoader;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.config.ServersConfig;



public final class ProfileStore {
   private final Path root;

   public ProfileStore(Path configDirectory) {
      this.root = configDirectory.resolve("auto_market_configs");
   }

   public Path directory() {
      return this.root;
   }

   private Path file(String name) {
      if (name != null && name.matches("[\\p{L}\\p{N} _()+.-]{1,80}") && !name.equals(".") && !name.equals("..")) {
         return this.root.resolve(name + ".json");
      } else {
         throw new IllegalArgumentException("Nieprawidłowa nazwa profilu");
      }
   }

   public void save(ServerEntry entry) throws IOException {
      String text = ProfileCodec.encodeLocal(entry);
      Path path = this.file(entry.profileName);
      if (Files.exists(path)) {
         ProfileCodec.decode(Files.readString(path));
      }

      ProfileCodec.atomicWrite(path, text);
   }

   public void loadInto(ServersConfig legacy) throws IOException {
      if (!Files.exists(this.root)) {
         Path legacyFile = this.root.getParent().resolve(CoreConfigLoader.getActiveConfigName() + ".json");
         if (Files.exists(legacyFile)) {
            Files.copy(legacyFile, legacyFile.resolveSibling(legacyFile.getFileName() + ".pre-clean.bak"), StandardCopyOption.REPLACE_EXISTING);
         }

         for (ServerEntry p : legacy.servers) {
            ProfileCodec.validate(p);
            this.file(p.profileName);
         }

         Files.createDirectories(this.root);

         for (ServerEntry p : legacy.servers) {
            this.save(p);
         }
      }

      List<ServerEntry> loaded = new ArrayList<>();

      try (Stream<Path> files = Files.list(this.root)) {
         for (Path path : files.filter(px -> px.toString().endsWith(".json")).sorted().toList()) {
            if (Files.size(path) > 2097152L) {
               throw new IOException("Za duży profil: " + path.getFileName());
            }

            String source = Files.readString(path);
            ServerEntry p = ProfileCodec.decode(source);
            JsonObject envelope = JsonParser.parseString(source).getAsJsonObject();
            boolean hasLoginCommand = envelope.has("settings") && envelope.getAsJsonObject("settings").has("modules.settings.auto_market.login_command")
               || envelope.has("settings") && envelope.getAsJsonObject("settings").has("login_command");
            legacy.servers.stream().filter(old -> Objects.equals(old.profileName, p.profileName)).findFirst().ifPresent(old -> {
               if (!hasLoginCommand) {
                  p.loginCommand = old.loginCommand;
               }

               p.successMessages = old.successMessages;
               p.errorMessages = old.errorMessages;
               if (old.domains != null && !old.domains.isEmpty()) {
                  p.domains = new ArrayList<>(old.domains);
               }

               p.sourceFile = old.sourceFile;
            });
            loaded.add(p);
         }
      }

      legacy.servers = loaded;
   }

   public ServerEntry importNew(String text, ServersConfig config) throws IOException {
      ServerEntry imported = ProfileCodec.decode(ProfileCodec.encode(ProfileCodec.decode(text)));
      imported.loginCommand = "";
      imported.loginPassword = "";
      String stem = imported.profileName;
      int suffix = 2;

      while (Files.exists(this.file(imported.profileName)) || this.contains(config, imported.profileName)) {
         imported.profileName = stem.substring(0, Math.min(stem.length(), 72)) + "_" + suffix++;
      }

      this.save(imported);
      config.servers.add(imported);
      return imported;
   }

   public void remove(String name) throws IOException {
      Path path = this.file(name);
      if (Files.exists(path)) {
         Files.move(path, path.resolveSibling(path.getFileName() + ".deleted-" + System.currentTimeMillis() + ".bak"));
      }
   }

   public void rename(ServerEntry entry, String name) throws IOException {
      Path next = this.file(name);
      if (Files.exists(next)) {
         throw new IllegalArgumentException("Profil już istnieje");
      }

      ServerEntry copy = (ServerEntry)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(entry), ServerEntry.class);
      copy.profileName = name;
      this.save(copy);

      try {
         this.remove(entry.profileName);
      } catch (IOException failure) {
         Files.deleteIfExists(next);
         throw failure;
      }
   }

   private boolean contains(ServersConfig config, String name) {
      return config.servers.stream().anyMatch(p -> Objects.equals(p.profileName, name));
   }
}
