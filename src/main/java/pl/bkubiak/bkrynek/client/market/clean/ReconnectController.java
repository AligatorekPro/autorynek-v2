package pl.bkubiak.bkrynek.client.market.clean;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo.ServerType;
import net.minecraft.client.network.ServerInfo;



public final class ReconnectController {
   private String lastServerAddress;
   private ServerInfo lastServerInfo;
   private long reconnectAt = 0L;
   private boolean pending = false;
   private boolean reconnecting = false;
   private Screen lastDisconnectScreen = null;
   private boolean cancelled = false;
   private int delaySeconds = 8;

   public void setDelaySeconds(int seconds) {
      this.delaySeconds = Math.max(0, seconds);
   }

   public boolean isReconnecting() {
      return this.reconnecting;
   }

   public void setReconnecting(boolean val) {
      this.reconnecting = val;
   }

   public void globalTick(boolean autoReconnectEnabled) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client != null) {
         this.rememberCurrentServer(client);
         if (autoReconnectEnabled) {
            Screen currentScreen = client.currentScreen;
            if (currentScreen instanceof DisconnectedScreen) {
               this.onDisconnectScreenInit(currentScreen);
            } else {
               this.lastDisconnectScreen = null;
            }

            if (this.pending && currentScreen instanceof DisconnectedScreen && !this.cancelled && System.currentTimeMillis() >= this.reconnectAt) {
               this.reconnect();
            }
         }
      }
   }

   public void onDisconnectScreenInit(Screen screen) {
      this.rememberCurrentServer(MinecraftClient.getInstance());
      if (screen != this.lastDisconnectScreen) {
         this.lastDisconnectScreen = screen;
         this.startCountdown();
      }
   }

   private void rememberCurrentServer(MinecraftClient client) {
      if (client != null) {
         ServerInfo currentEntry = client.getCurrentServerEntry();
         if (currentEntry != null && currentEntry.address != null && !currentEntry.address.isBlank()) {
            this.lastServerInfo = currentEntry;
            this.lastServerAddress = currentEntry.address;
         }
      }
   }

   public void setLastServer(ServerInfo info) {
      if (info != null) {
         this.lastServerInfo = info;
         this.lastServerAddress = info.address;
      }
   }

   private void startCountdown() {
      if (this.lastServerAddress != null || this.lastServerInfo != null) {
         this.cancelled = false;
         this.reconnectAt = System.currentTimeMillis() + this.delaySeconds * 1000L;
         this.pending = true;
      }
   }

   public boolean isPending() {
      return this.pending;
   }

   public boolean isCancelled() {
      return this.cancelled;
   }

   public int getSecondsUntilReconnect() {
      long remaining = Math.max(0L, this.reconnectAt - System.currentTimeMillis());
      return (int)Math.ceil(remaining / 1000.0);
   }

   public void reconnect() {
      this.pending = false;
      this.cancelled = false;
      this.reconnecting = true;
      MinecraftClient client = MinecraftClient.getInstance();
      if (this.lastServerInfo != null) {
         String addrStr = this.lastServerAddress != null ? this.lastServerAddress : this.lastServerInfo.address;
         ConnectScreen.connect(client.currentScreen, client, ServerAddress.parse(addrStr), this.lastServerInfo, false, null);
      } else if (this.lastServerAddress != null) {
         ServerInfo info = new ServerInfo("Auto-Reconnect", this.lastServerAddress, ServerType.OTHER);
         ConnectScreen.connect(client.currentScreen, client, ServerAddress.parse(this.lastServerAddress), info, false, null);
      }
   }

   public void cancel() {
      this.pending = false;
      this.cancelled = true;
   }

   public void reset() {
      this.pending = false;
      this.cancelled = false;
      this.reconnecting = false;
      this.lastDisconnectScreen = null;
   }

   public String getLastServerAddress() {
      return this.lastServerAddress;
   }
}
