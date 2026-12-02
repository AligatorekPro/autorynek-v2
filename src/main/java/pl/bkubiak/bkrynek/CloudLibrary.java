package pl.bkubiak.bkrynek.market;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;



public final class CloudLibrary {
   private final Path file;

   public CloudLibrary(Path directory) {
      this.file = directory.resolve("cloud-ownership-private.json");
   }

   public synchronized List<CloudLibrary.Entry> entries() throws IOException {
      if (!Files.exists(this.file)) {
         return List.of();
      }

      if (Files.size(this.file) > 2097152L) {
         throw new IOException("Za duża biblioteka kodów cloud");
      }

      try {
         JsonObject root = JsonParser.parseString(Files.readString(this.file)).getAsJsonObject();
         List<CloudLibrary.Entry> entries = new ArrayList<>();

         for (Map.Entry<String, JsonElement> member : root.entrySet()) {
            if (!member.getKey().matches("[A-Za-z0-9_-]{12}")) {
               throw new IllegalArgumentException("Kod");
            }

            JsonElement value = member.getValue();
            String owner = value.isJsonPrimitive() ? value.getAsString() : value.getAsJsonObject().get("ownerKey").getAsString();
            if (!CloudClient.validOwnerKey(owner)) {
               throw new IllegalArgumentException("Klucz");
            }

            String name = value.isJsonPrimitive() ? "Udostępniony profil" : value.getAsJsonObject().get("name").getAsString();
            long created = value.isJsonPrimitive() ? 0L : value.getAsJsonObject().get("created").getAsLong();
            entries.add(new CloudLibrary.Entry(member.getKey(), owner, name, created));
         }

         entries.sort(Comparator.comparingLong(CloudLibrary.Entry::created).reversed().thenComparing(CloudLibrary.Entry::key));
         return List.copyOf(entries);
      } catch (RuntimeException e) {
         throw new IOException("Nie można odczytać lokalnych kluczy cloud; oryginał zachowany", e);
      }
   }

   public synchronized void remember(CloudClient.Share share, String name) throws IOException {
      if (!CloudClient.validOwnerKey(share.deletionKey())) {
         throw new IOException("Serwer nie zwrócił poprawnego klucza właściciela");
      }

      if (!share.key().matches("[A-Za-z0-9_-]{12}")) {
         throw new IOException("Nieprawidłowy kod serwera");
      }

      List<CloudLibrary.Entry> entries = new ArrayList<>(this.entries());
      entries.removeIf(entry -> entry.key().equals(share.key()));
      entries.add(new CloudLibrary.Entry(share.key(), share.deletionKey(), name, System.currentTimeMillis()));
      this.write(entries);
   }

   public synchronized void forget(String key) throws IOException {
      List<CloudLibrary.Entry> entries = new ArrayList<>(this.entries());
      entries.removeIf(entry -> entry.key().equals(key));
      this.write(entries);
   }

   private void write(List<CloudLibrary.Entry> entries) throws IOException {
      JsonObject root = new JsonObject();

      for (CloudLibrary.Entry entry : entries) {
         JsonObject value = new JsonObject();
         value.addProperty("ownerKey", entry.ownerKey());
         value.addProperty("name", entry.name());
         value.addProperty("created", entry.created());
         root.add(entry.key(), value);
      }

      ProfileCodec.atomicWrite(this.file, ProfileCodec.GSON.toJson(root));
   }

   public record Entry(String key, String ownerKey, String name, long created) {
      public String code() {
         return "BK-" + this.key;
      }
   }
}
