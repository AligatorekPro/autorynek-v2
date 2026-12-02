package pl.bkubiak.bkrynek.market;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;



public final class RynekPresence implements AutoCloseable {
   public static final long INTERVAL_SECONDS = 30L;
   private static final int MAX_RESPONSE_BYTES = 4096;
   private static final byte[] BODY = "{}".getBytes(StandardCharsets.UTF_8);
   private final URI endpoint;
   private final int timeoutMillis;
   private final String sessionId;
   private final ScheduledExecutorService worker;
   private boolean started;
   private boolean closed;
   private HttpURLConnection active;

   public RynekPresence() {
      this(null, 5000);
   }

   RynekPresence(URI endpoint, int timeoutMillis) {
      this.endpoint = endpoint;
      this.timeoutMillis = timeoutMillis;
      byte[] random = new byte[32];
      new SecureRandom().nextBytes(random);
      this.sessionId = HexFormat.of().formatHex(random);
      this.worker = Executors.newSingleThreadScheduledExecutor(task -> {
         Thread thread = new Thread(task, "bkrynek-presence");
         thread.setDaemon(true);
         return thread;
      });
   }

   public synchronized void start() {
      if (this.endpoint != null && !this.started && !this.closed) {
         this.started = true;
         this.worker.scheduleWithFixedDelay(this::sendQuietly, 0L, 30L, TimeUnit.SECONDS);
      }
   }

   private void sendQuietly() {
      try {
         this.sendHeartbeat();
      } catch (IOException var2) {
      }
   }

   boolean sendHeartbeat() throws IOException {
      HttpURLConnection connection;
      synchronized (this) {
         if (this.endpoint == null || this.closed || this.active != null) {
            return false;
         }

         connection = (HttpURLConnection)this.endpoint.toURL().openConnection();
         this.active = connection;
      }

      try {
         connection.setRequestMethod("POST");
         connection.setInstanceFollowRedirects(false);
         connection.setConnectTimeout(this.timeoutMillis);
         connection.setReadTimeout(this.timeoutMillis);
         connection.setUseCaches(false);
         connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
         connection.setRequestProperty("User-Agent", "Rynek");
         connection.setRequestProperty("x-bk-client-id", this.sessionId);
         connection.setRequestProperty("x-bk-client-variant", "Rynek");
         connection.setDoOutput(true);
         connection.setFixedLengthStreamingMode(BODY.length);
         synchronized (this) {
            if (this.closed) {
               return false;
            }
         }

         try (OutputStream output = connection.getOutputStream()) {
            output.write(BODY);
         }

         if (connection.getResponseCode() != 200) {
            return false;
         }

         try (InputStream input = connection.getInputStream()) {
            byte[] response = input.readNBytes(4097);
            if (response.length > 4096) {
               return false;
            }

            try {
               JsonObject json = JsonParser.parseString(new String(response, StandardCharsets.UTF_8)).getAsJsonObject();
               JsonElement ok = json.get("ok");
               return ok != null && ok.isJsonPrimitive() && ok.getAsJsonPrimitive().isBoolean() && ok.getAsBoolean();
            } catch (RuntimeException malformed) {
               return false;
            }
         }
      } finally {
         connection.disconnect();
         synchronized (this) {
            if (this.active == connection) {
               this.active = null;
            }
         }
      }
   }

   @Override
   public void close() {
      HttpURLConnection connection;
      synchronized (this) {
         this.closed = true;
         connection = this.active;
      }

      this.worker.shutdownNow();
      if (connection != null) {
         connection.disconnect();
      }
   }
}
