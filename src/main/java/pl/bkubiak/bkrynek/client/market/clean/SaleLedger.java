package pl.bkubiak.bkrynek.client.market.clean;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Paruje wystawienia ze sprzedazami (po kwocie netto), zeby policzyc zysk w zakladce Kupione. */
public final class SaleLedger {
   private static final List<SaleLedger.Listing> LISTINGS = new ArrayList<>();

   private SaleLedger() {
   }

   private static final class Listing {
      final String key;
      final double price;
      final int qty;
      final long time;

      Listing(String key, double price, int qty) {
         this.key = key;
         this.price = price;
         this.qty = qty;
         this.time = System.currentTimeMillis();
      }
   }

   public static synchronized void onListing(String key, double price, int qty) {
      if (price > 0.0) {
         LISTINGS.add(new SaleLedger.Listing(key, price, Math.max(1, qty)));
         long now = System.currentTimeMillis();
         Iterator<SaleLedger.Listing> it = LISTINGS.iterator();

         while (it.hasNext()) {
            if (now - it.next().time > 3L * 24L * 3600L * 1000L) {
               it.remove();
            }
         }

         while (LISTINGS.size() > 300) {
            LISTINGS.remove(0);
         }
      }
   }

   /** net = kwota, ktora wpadla na konto po prowizji. */
   public static synchronized void onSale(double net, double taxPercent) {
      double factor = 1.0 - taxPercent / 100.0;
      Iterator<SaleLedger.Listing> it = LISTINGS.iterator();

      while (it.hasNext()) {
         SaleLedger.Listing l = it.next();
         double expected = l.price * factor;
         if (Math.abs(expected - net) <= Math.max(2.0, expected * 0.005)) {
            it.remove();
            PurchaseLog.markSold(l.key, l.qty, net);
            return;
         }
      }
   }
}
