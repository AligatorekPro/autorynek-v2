package pl.bkubiak.bkrynek.core.config;



public final class HudOptions {
   public boolean hudAlwaysDisplay = false;
   public boolean hudBought = true;
   public boolean hudSold = true;
   public boolean hudListed = true;
   public boolean hudProfit = true;
   public boolean hudWallet = true;
   public boolean hudStatus = true;
   public int hudHistoryLimit = 3;
   public int hudX = 10;
   public int hudY = 10;

   public void validate() {
      if (this.hudHistoryLimit < 0 || this.hudHistoryLimit > 10 || this.hudX < 0 || this.hudY < 0) {
         throw new IllegalArgumentException("HUD: historia 0–10, pozycja minimum 0");
      }
   }
}
