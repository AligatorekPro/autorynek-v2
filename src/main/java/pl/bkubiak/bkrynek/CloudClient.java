package pl.bkubiak.bkrynek.market;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;



public final class CloudClient {
   private static final String CODEC_KEY = "BK-Client-Config-Protection-Key-2026";
   private static final ExecutorService IO = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "bkrynek-cloud");
      t.setDaemon(true);
      return t;
   });
   private final URI base;
   private final int readTimeout;

   public CloudClient() {
      this(null);
   }

   public CloudClient(URI base) {
      this(base, 10000);
   }

   CloudClient(URI base, int readTimeout) {
      this.base = base;
      this.readTimeout = readTimeout;
   }

   public static boolean validOwnerKey(String value) {
      return value != null && value.matches("(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128})");
   }

   public static CloudClient.Code parseCode(String input) {
      if (input == null) {
         throw new IllegalArgumentException("Nieprawidłowy kod BK-");
      }

      String code = input.trim();
      if (code.regionMatches(true, 0, "BK-", 0, 3)) {
         code = code.substring(3);
      }

      if (!code.matches("[A-Za-z0-9_-]{12}(?:(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128}))?")) {
         throw new IllegalArgumentException("Nieprawidłowy kod BK-");
      } else {
         return new CloudClient.Code(code.substring(0, 12), code.length() > 12 ? code.substring(12) : null);
      }
   }

   public CompletableFuture<CloudClient.Share> upload(String json) {
      String clean = ProfileCodec.encode(ProfileCodec.decode(json));
      return CompletableFuture.supplyAsync(() -> {
         try {
            JsonObject result = JsonParser.parseString(this.request("post", "POST", null, encode(clean))).getAsJsonObject();
            String key = result.get("key").getAsString();
            String owner = result.has("deletionKey") && !result.get("deletionKey").isJsonNull() ? result.get("deletionKey").getAsString() : null;
            if (key.matches("[A-Za-z0-9_-]{12}") && (owner == null || owner.matches("(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128})"))) {
               return new CloudClient.Share(key, owner);
            } else {
               throw new IOException("Nieprawidłowa odpowiedź serwera cloud");
            }
         } catch (Exception e) {
            throw new CompletionException(e);
         }
      }, IO);
   }

   public CompletableFuture<String> download(String input) {
      CloudClient.Code code = parseCode(input);
      return CompletableFuture.supplyAsync(() -> {
         try {
            String json = decode(this.request(code.key(), "GET", code.credential(), null));
            ProfileCodec.decode(json);
            return json;
         } catch (Exception e) {
            throw new CompletionException(e);
         }
      }, IO);
   }

   public CompletableFuture<Void> delete(String key, String credential) {
      CloudClient.Code code = parseCode("BK-" + key);
      if (credential != null && credential.matches("(?:[A-Za-z0-9]{3}|[A-Za-z0-9_-]{16,128})")) {
         return CompletableFuture.runAsync(() -> {
            try {
               this.request(code.key(), "DELETE", credential, null);
            } catch (Exception e) {
               throw new CompletionException(e);
            }
         }, IO);
      } else {
         throw new IllegalArgumentException("Brak klucza właściciela");
      }
   }

   private String request(String route, String method, String credential, String body) throws IOException {
      if (this.base == null) {
         throw new IOException("Cloud jest wyłączony w tym wydaniu");
      }

      HttpURLConnection c = (HttpURLConnection)this.base.resolve(route).toURL().openConnection();

      try {
         c.setInstanceFollowRedirects(false);
         c.setConnectTimeout(5000);
         c.setReadTimeout(this.readTimeout);
         c.setRequestMethod(method);
         c.setRequestProperty("User-Agent", "BK-Rynek/3.0.3");
         c.setUseCaches(false);
         if (credential != null) {
            c.setRequestProperty("Deletion-Key", credential);
         }

         if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "text/plain; charset=utf-8");

            try (OutputStream out = c.getOutputStream()) {
               out.write(body.getBytes(StandardCharsets.UTF_8));
            }
         }

         int status = c.getResponseCode();
         if (status < 200 || status >= 300) {
            throw new IOException(switch (status) {
               case 401, 403 -> "Brak dostępu do configu";
               case 404 -> "Config nie istnieje";
               case 413 -> "Config przekracza limit serwera 256 KiB";
               case 429 -> "Za dużo żądań — spróbuj później";
               default -> "Cloud: HTTP " + status;
            });
         } else {
            try (InputStream in = c.getInputStream()) {
               return new String(limited(in), StandardCharsets.UTF_8);
            }
         }
      } finally {
         c.disconnect();
      }
   }

   private static byte[] limited(InputStream in) throws IOException {
      byte[] bytes = in.readNBytes(2097153);
      if (bytes.length > 2097152) {
         throw new IOException("Config przekracza limit 2 MiB");
      } else {
         return bytes;
      }
   }

   public static String encode(String json) throws IOException {
      if (json.getBytes(StandardCharsets.UTF_8).length > 2097152) {
         throw new IOException("Config przekracza limit");
      }

      ByteArrayOutputStream bytes = new ByteArrayOutputStream();

      try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
         gzip.write(json.getBytes(StandardCharsets.UTF_8));
      }

      return xor("BKGZ1:" + Base64.getEncoder().encodeToString(bytes.toByteArray()));
   }

   public static String decode(String input) throws IOException {
      if (input.length() > 2097152) {
         throw new IOException("Config przekracza limit");
      }

      String plain = xor(input);
      if (!plain.startsWith("BKGZ1:")) {
         return plain;
      }

      try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(plain.substring(6))))) {
         return new String(limited(gzip), StandardCharsets.UTF_8);
      } catch (IllegalArgumentException e) {
         throw new IOException("Uszkodzony config", e);
      }
   }

   private static String xor(String input) {
      StringBuilder out = new StringBuilder(input.length());

      for (int i = 0; i < input.length(); i++) {
         out.append((char)(input.charAt(i) ^ "BK-Client-Config-Protection-Key-2026".charAt(i % "BK-Client-Config-Protection-Key-2026".length())));
      }

      return out.toString();
   }

   public record Code(String key, String credential) {
   }

   public record Share(String key, String deletionKey) {
      public String code() {
         return "BK-" + this.key;
      }
   }
}
