package pl.bkubiak.bkrynek.client.gui;

import pl.bkubiak.bkrynek.client.market.PriceScanner;
import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Formatting;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.market.MarketService;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.core.config.HudOptions;
import pl.bkubiak.bkrynek.core.config.ServersConfig;



public final class SearchHudOverlay {
   public static void render(DrawContext context) {
      MinecraftClient client = MinecraftClient.getInstance();
      MarketService market = MarketService.shared();
      ServersConfig config = BkRynekClient.serversConfig;
      if (client.player != null && config != null && market.profile() != null && Boolean.TRUE.equals(market.profile().showHistory)) {
         HudOptions h = config.hud;
         if (h == null) {
            h = config.hud = new HudOptions();
         }

         if (market.running() || h.hudAlwaysDisplay) {
            AutoMarketHistoryManager manager = AutoMarketHistoryManager.getInstance();
            ArrayList<String> rows = new ArrayList<>();
            if (h.hudBought) {
               rows.add("Kupiono: " + manager.getBoughtCount());
            }

            if (h.hudSold) {
               rows.add("Sprzedano: " + manager.getSoldCount());
            }

            if (h.hudListed) {
               rows.add("Wystawiono: " + manager.getListedCount());
            }

            if (h.hudWallet) {
               rows.add("Wydano: " + AutoMarketHistoryManager.formatPrice(manager.getTotalSpent()) + " $");
            }

            if (h.hudProfit) {
               rows.add("Zysk: " + AutoMarketHistoryManager.formatPrice(manager.getTotalProfit()));
            }

            if (h.hudWallet) {
               double balance = manager.getWalletBalance();
               rows.add("Saldo: " + (balance < 0.0 ? "—" : AutoMarketHistoryManager.formatPrice(balance)));
            }

            if (h.hudStatus) {
               rows.add("Status: " + Formatting.strip(SearchAutomationController.getCurrentStatus()));
            }

            if (market.running()) {
               String speed = SearchAutomationController.speedRow();
               if (speed != null) {
                  rows.add(speed);
               }
            }

            String priceRow = PriceScanner.hudRow();
            if (priceRow != null) {
               rows.add(priceRow);
            }

            List<AutoMarketHistoryManager.HistoryEntry> history = manager.getHistory().stream().limit(Math.clamp(h.hudHistoryLimit, 0, 10)).toList();
            float height = 42 + rows.size() * 20 + (history.isEmpty() ? 0 : 28 + history.size() * 25);
            float x = Math.max(8, Math.min(client.getWindow().getFramebufferWidth() - 324, h.hudX));
            float y = Math.max(8.0F, Math.min(client.getWindow().getFramebufferHeight() - height - 8.0F, h.hudY));
            RynekUiContext ui = RynekUiContext.get();
            DrawCtx d = ui.begin(context, 1.0F, 0.0, 0.0, false);

            try {
               d.fillRoundedRect(x, y, 316.0F, height, 10.0F, -301463544);
               d.text(Fonts.INTER_SEMIBOLD.get(), "Rynek / " + market.profile().profileName, 13, x + 14.0F, y + 12.0F, -1118482);
               float yy = y + 36.0F;

               for (String row : rows) {
                  d.text(Fonts.INTER_MEDIUM.get(), row, 12, x + 14.0F, yy, -3355444);
                  yy += 20.0F;
               }

               if (!history.isEmpty()) {
                  d.text(Fonts.INTER_SEMIBOLD.get(), "Ostatnie zakupy", 12, x + 14.0F, yy + 3.0F, -1118482);
                  yy += 28.0F;

                  for (AutoMarketHistoryManager.HistoryEntry e : history) {
                     String name = e.name();

                     while (name.length() > 2 && Fonts.INTER_MEDIUM.get().getWidth(name, 11.0F) > 155.0F) {
                        name = name.substring(0, name.length() - 2) + "…";
                     }

                     d.text(Fonts.INTER_MEDIUM.get(), name + " ×" + e.count(), 11, x + 38.0F, yy, -4473925);
                     d.text(Fonts.INTER_MEDIUM.get(), AutoMarketHistoryManager.formatPrice(e.price()), 11, x + 245.0F, yy, -1118482);
                     yy += 25.0F;
                  }
               }
            } finally {
               ui.end();
            }

            float var22 = (float)(1.0 / client.getWindow().getScaleFactor());
            float var24 = y + 36.0F + rows.size() * 20 + 28.0F;

            for (AutoMarketHistoryManager.HistoryEntry e : history) {
               drawItem(context, e.stack(), (x + 13.0F) * var22, (var24 - 3.0F) * var22, var22);
               var24 += 25.0F;
            }
         }
      }
   }

   private static void drawItem(DrawContext context, ItemStack stack, float x, float y, float factor) {
      context.getMatrices().push();
      context.getMatrices().translate(x, y, 0.0F);
      context.getMatrices().scale(factor, factor, 1.0F);
      context.drawItem(stack, 0, 0);
      context.getMatrices().pop();
   }
}
