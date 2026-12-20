package pl.bkubiak.bkrynek.client.market.clean;

import com.google.gson.Gson;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;



public final class DiscordWebhook {
   private static final Gson GSON = new Gson();

   private DiscordWebhook() {
   }

   public static void send(String webhookUrl, Object bodyObject) {
      if (webhookUrl != null && !webhookUrl.isEmpty() && webhookUrl.startsWith("http")) {
         ClientAsyncExecutor.execute(() -> {
            HttpURLConnection connection = null;

            try {
               URL url = URI.create(executionUrl(webhookUrl)).toURL();
               connection = (HttpURLConnection)url.openConnection();
               configure(connection);
               connection.setRequestMethod("POST");
               connection.setRequestProperty("Content-Type", "application/json");
               connection.setRequestProperty("User-Agent", "Mozilla/5.0");
               connection.setDoOutput(true);
               String json = GSON.toJson(bodyObject);

               try (OutputStream os = connection.getOutputStream()) {
                  byte[] input = json.getBytes(StandardCharsets.UTF_8);
                  os.write(input, 0, input.length);
               }

               checkResponse(connection);
            } catch (Exception e) {
               e.printStackTrace();
            } finally {
               if (connection != null) {
                  connection.disconnect();
               }
            }
         });
      }
   }

   public static void sendTestNotification(String webhookUrl, Consumer<Boolean> completion) {
      Map<String, Object> body = createBaseBody();
      Map<String, Object> notification = new HashMap<>();
      notification.put("title", "\ud83d\uded2 Zakup udany · PODGLĄD TESTOWY");
      notification.put("color", 3066993);
      notification.put(
         "fields",
         List.of(
            createField("Przedmiot", "`Buty Hadesa ★ 14`", false),
            createField("Ilość", "`1 szt.`", true),
            createField("Cena", "`11 000$`", true),
            createField("Stan konta", "`248 500$`", true),
            createField("Enchanty", "```Protection IV\nUnbreaking III\nMending```", false),
            createField("Lore", "```Przykladowy zakup AK Rynek.\nTo test wygladu, bez prawdziwej transakcji.```", false),
            createField("Serwer", "`demo.bkclient.local`", false)
         )
      );
      addComponents(body, notification);
      ClientAsyncExecutor.execute(() -> completion.accept(sendSync(webhookUrl, body)));
   }

   public static void sendPurchaseNotification(
      String webhookUrl, String itemName, String price, String server, int amount, String enchants, String lore, String ignoredBalance
   ) {
      if (webhookUrl != null && !webhookUrl.isEmpty()) {
         ClientAsyncExecutor.schedule(() -> {
            String balance = ScoreboardUtility.getFormattedBalance();
            Map<String, Object> body = createBaseBody();
            Map<String, Object> embed = new HashMap<>();
            embed.put("title", "\ud83d\uded2 Pomyślnie zakupiono przedmiot!");
            embed.put("color", 3066993);
            List<Map<String, Object>> fields = new ArrayList<>();
            fields.add(createField("Przedmiot", "`" + itemName + "`", true));
            fields.add(createField("Ilość", "`" + amount + " szt.`", true));
            fields.add(createField("Cena", "`" + price + "$`", true));
            fields.add(createField("Stan konta", "`" + balance + "`", true));
            if (enchants != null && !enchants.isEmpty()) {
               fields.add(createField("Enchanty", "```" + truncate(enchants, 900) + "```", false));
            }

            if (lore != null && !lore.isEmpty()) {
               fields.add(createField("Lore", "```" + truncate(lore, 900) + "```", false));
            }

            fields.add(createField("Serwer", "`" + server + "`", false));
            embed.put("fields", fields);
            addComponents(body, embed);
            sendSync(webhookUrl, body);
         }, 3L, TimeUnit.SECONDS);
      }
   }

   public static void sendSaleNotification(String webhookUrl, String earnings, String server, String itemName, String ignoredBalance) {
      if (webhookUrl != null && !webhookUrl.isEmpty()) {
         ClientAsyncExecutor.schedule(() -> {
            String balance = ScoreboardUtility.getFormattedBalance();
            Map<String, Object> body = createBaseBody();
            Map<String, Object> embed = new HashMap<>();
            embed.put("title", "\ud83d\udcb0 Przedmiot sprzedany!");
            embed.put("color", 15844367);
            List<Map<String, Object>> fields = new ArrayList<>();
            if (itemName != null && !itemName.isEmpty()) {
               fields.add(createField("Przedmiot", "`" + itemName + "`", true));
            }

            fields.add(createField("Zarobek", "`" + earnings + "$`", true));
            fields.add(createField("Stan konta", "`" + balance + "`", true));
            fields.add(createField("Serwer", "`" + server + "`", true));
            embed.put("fields", fields);
            addComponents(body, embed);
            sendSync(webhookUrl, body);
         }, 3L, TimeUnit.SECONDS);
      }
   }

   public static void sendListingNotification(String webhookUrl, String itemName, String price, String server, int amount) {
      if (webhookUrl != null && !webhookUrl.isEmpty()) {
         Map<String, Object> body = createBaseBody();
         Map<String, Object> embed = new HashMap<>();
         embed.put("title", "\ud83d\udcdc Przedmiot wystawiony!");
         embed.put("color", 1629439);
         List<Map<String, Object>> fields = new ArrayList<>();
         fields.add(createField("Przedmiot", "`" + itemName + "`", true));
         fields.add(createField("Ilość", "`" + amount + " szt.`", true));
         fields.add(createField("Cena", "`" + price + "$`", true));
         fields.add(createField("Serwer", "`" + server + "`", true));
         embed.put("fields", fields);
         addComponents(body, embed);
         send(webhookUrl, body);
      }
   }

   public static void sendErrorNotification(String webhookUrl, String reason, String server, String itemName, String price) {
      if (webhookUrl != null && !webhookUrl.isEmpty()) {
         Map<String, Object> body = createBaseBody();
         Map<String, Object> embed = new HashMap<>();
         embed.put("title", "⚠️ Błąd automatyzacji!");
         embed.put("color", 15158332);
         List<Map<String, Object>> fields = new ArrayList<>();
         fields.add(createField("Powód", "`" + reason + "`", true));
         if (itemName != null && !itemName.isEmpty()) {
            fields.add(createField("Przedmiot", "`" + itemName + "`", true));
         }

         if (price != null && !price.isEmpty()) {
            fields.add(createField("Cena", "`" + price + "`", true));
         }

         fields.add(createField("Serwer", "`" + server + "`", true));
         embed.put("fields", fields);
         addComponents(body, embed);
         send(webhookUrl, body);
      }
   }

   public static void sendWithScreenshot(String webhookUrl, Map<String, Object> body, byte[] pngBytes, String fileName) {
      if (webhookUrl != null && !webhookUrl.isEmpty() && pngBytes != null) {
         ClientAsyncExecutor.execute(() -> {
            HttpURLConnection conn = null;

            try {
               String boundary = "----AKClientInitBoundary" + Long.toHexString(System.currentTimeMillis());
               String payloadJson = new Gson().toJson(body);
               URL url = URI.create(executionUrl(webhookUrl)).toURL();
               conn = (HttpURLConnection)url.openConnection();
               configure(conn);
               conn.setRequestMethod("POST");
               conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
               conn.setRequestProperty("User-Agent", "Mozilla/5.0");
               conn.setDoOutput(true);
               ByteArrayOutputStream baos = new ByteArrayOutputStream();
               DataOutputStream dos = new DataOutputStream(baos);
               dos.writeBytes("--" + boundary + "\r\n");
               dos.writeBytes("Content-Disposition: form-data; name=\"payload_json\"\r\n");
               dos.writeBytes("Content-Type: application/json\r\n\r\n");
               dos.write(payloadJson.getBytes(StandardCharsets.UTF_8));
               dos.writeBytes("\r\n");
               dos.writeBytes("--" + boundary + "\r\n");
               dos.writeBytes("Content-Disposition: form-data; name=\"files[0]\"; filename=\"" + fileName + "\"\r\n");
               dos.writeBytes("Content-Type: image/png\r\n\r\n");
               dos.write(pngBytes);
               dos.writeBytes("\r\n");
               dos.writeBytes("--" + boundary + "--\r\n");
               dos.flush();
               byte[] multipartData = baos.toByteArray();
               conn.setRequestProperty("Content-Length", String.valueOf(multipartData.length));

               try (OutputStream os = conn.getOutputStream()) {
                  os.write(multipartData);
               }

               checkResponse(conn);
            } catch (Exception e) {
               e.printStackTrace();
            } finally {
               if (conn != null) {
                  conn.disconnect();
               }
            }
         });
      }
   }

   public static void sendPurchaseNotificationWithScreenshot(
      String webhookUrl, String itemName, String price, String server, int amount, String enchants, String lore, byte[] screenshotPng
   ) {
      if (webhookUrl != null && !webhookUrl.isEmpty()) {
         ClientAsyncExecutor.schedule(() -> {
            String balance = ScoreboardUtility.getFormattedBalance();
            Map<String, Object> body = createBaseBody();
            Map<String, Object> embed = new HashMap<>();
            embed.put("title", "\ud83d\uded2 Pomyślnie zakupiono przedmiot!");
            embed.put("color", 3066993);
            List<Map<String, Object>> fields = new ArrayList<>();
            fields.add(createField("Przedmiot", "`" + itemName + "`", true));
            fields.add(createField("Ilość", "`" + amount + " szt.`", true));
            fields.add(createField("Cena", "`" + price + "$`", true));
            fields.add(createField("Stan konta", "`" + balance + "`", true));
            if (enchants != null && !enchants.isEmpty()) {
               fields.add(createField("Enchanty", "```" + truncate(enchants, 900) + "```", false));
            }

            if (lore != null && !lore.isEmpty()) {
               fields.add(createField("Lore", "```" + truncate(lore, 900) + "```", false));
            }

            fields.add(createField("Serwer", "`" + server + "`", false));
            if (screenshotPng != null) {
               embed.put("image", Map.of("url", "attachment://screen.png"));
            }

            embed.put("fields", fields);
            addComponents(body, embed);
            if (screenshotPng != null) {
               sendWithScreenshot(webhookUrl, body, screenshotPng, "screen.png");
            } else {
               sendSync(webhookUrl, body);
            }
         }, 500L, TimeUnit.MILLISECONDS);
      }
   }

   public static void sendFullInventoryNotification(String webhookUrl, String server) {
      if (webhookUrl != null && !webhookUrl.isEmpty()) {
         Map<String, Object> body = createBaseBody();
         Map<String, Object> embed = new HashMap<>();
         embed.put("title", "⚠️ Ekwipunek pełny!");
         embed.put("color", 16729943);
         List<Map<String, Object>> fields = new ArrayList<>();
         fields.add(createField("Status", "Automatyzacja zatrzymana", false));
         fields.add(createField("Serwer", "`" + server + "`", false));
         embed.put("fields", fields);
         addComponents(body, embed);
         send(webhookUrl, body);
      }
   }

   private static Map<String, Object> createBaseBody() {
      Map<String, Object> body = new HashMap<>();
      body.put("username", "AK Rynek");
      body.put("avatar_url", "https://i.imgur.com/qeb3gQc.jpeg");
      return body;
   }

   static void addComponents(Map<String, Object> body, Map<String, Object> notification) {
      List<Map<String, Object>> parts = new ArrayList<>();
      parts.add(text("-# AK RYNEK / AUTOMARKET"));
      parts.add(text("## " + notification.get("title")));
      parts.add(Map.of("type", 14, "divider", true, "spacing", 1));

      for (Map<String, Object> field : (List<Map<String, Object>>)notification.get("fields")) {
         String value = String.valueOf(field.get("value"));
         parts.add(text("**" + field.get("name") + "**\n" + truncate(value, 1100)));
      }

      if (notification.get("image") instanceof Map<?, ?> image) {
         parts.add(gallery(String.valueOf(image.get("url")), "Zrzut ekranu po zakupie"));
         body.put("attachments", List.of(Map.of("id", 0, "filename", "screen.png")));
      }

      parts.add(Map.of("type", 14, "divider", true, "spacing", 1));
      parts.add(
         Map.of(
            "type",
            9,
            "components",
            List.of(
               text(
                  "-# AK Rynek\n-# <t:"
                     + Instant.now().getEpochSecond()
                     + ":f>\n[Wesprzyj projekt](https://donate.bkubiak.dev)"
               )
            ),
            "accessory",
            Map.of("type", 11, "media", Map.<String, String>of("url", "https://i.imgur.com/2fffrrr.jpeg"), "description", "AK Rynek")
         )
      );
      body.put("flags", 32768);
      body.put("allowed_mentions", Map.of("parse", List.of()));
      body.put("components", List.of(Map.of("type", 17, "accent_color", (Integer)notification.get("color"), "components", parts)));
   }

   private static Map<String, Object> text(String content) {
      return Map.of("type", 10, "content", content);
   }

   private static Map<String, Object> gallery(String url, String description) {
      return Map.of("type", 12, "items", List.of(Map.of("media", Map.of("url", url), "description", description)));
   }

   static String executionUrl(String webhookUrl) {
      URI uri = URI.create(webhookUrl);
      String query = uri.getRawQuery();
      List<String> parameters = new ArrayList<>();
      if (query != null) {
         for (String parameter : query.split("&")) {
            String key = parameter.split("=", 2)[0];
            if (!key.equals("with_components") && !key.equals("wait")) {
               parameters.add(parameter);
            }
         }
      }

      parameters.add("with_components=true");
      parameters.add("wait=true");
      String base = webhookUrl.split("[?#]", 2)[0];
      return base + "?" + String.join("&", parameters);
   }

   private static void checkResponse(HttpURLConnection connection) throws IOException {
      int status = connection.getResponseCode();
      if (status >= 200 && status < 300) {
         try (InputStream response = connection.getInputStream()) {
            response.transferTo(OutputStream.nullOutputStream());
         }
      } else {
         throw new IOException("AK webhook rejected: HTTP " + status);
      }
   }

   private static Map<String, Object> createField(String name, String value, boolean inline) {
      Map<String, Object> field = new HashMap<>();
      field.put("name", name);
      field.put("value", value);
      field.put("inline", inline);
      return field;
   }

   private static String truncate(String text, int maxLength) {
      return text != null && text.length() > maxLength ? text.substring(0, maxLength) + "..." : text;
   }

   private static boolean sendSync(String webhookUrl, Object bodyObject) {
      if (webhookUrl != null && !webhookUrl.isEmpty()) {
         HttpURLConnection connection = null;

         try {
            URL url = URI.create(executionUrl(webhookUrl)).toURL();
            connection = (HttpURLConnection)url.openConnection();
            configure(connection);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            connection.setDoOutput(true);
            String json = GSON.toJson(bodyObject);

            try (OutputStream os = connection.getOutputStream()) {
               byte[] input = json.getBytes(StandardCharsets.UTF_8);
               os.write(input, 0, input.length);
            }

            checkResponse(connection);
            return true;
         } catch (Exception e) {
            e.printStackTrace();
            return false;
         } finally {
            if (connection != null) {
               connection.disconnect();
            }
         }
      } else {
         return false;
      }
   }

   private static void configure(HttpURLConnection connection) {
      connection.setConnectTimeout(5000);
      connection.setReadTimeout(10000);
      connection.setUseCaches(false);
   }
}
