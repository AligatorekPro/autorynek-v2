package pl.bkubiak.bkrynek.client;

import pl.bkubiak.bkrynek.client.keybinding.PriceScanKey;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.StartTick;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Game;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import pl.bkubiak.bkrynek.client.command.ClientCommandRegistration;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.client.gui.RynekUiContext;
import pl.bkubiak.bkrynek.client.gui.SearchHudOverlay;
import pl.bkubiak.bkrynek.client.keybinding.MarketBindings;
import pl.bkubiak.bkrynek.client.keybinding.ToggleAutomation;
import pl.bkubiak.bkrynek.client.keybinding.ToggleScanner;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager;
import pl.bkubiak.bkrynek.client.market.clean.ClientAsyncExecutor;
import pl.bkubiak.bkrynek.client.market.clean.MarketFeedback;
import pl.bkubiak.bkrynek.client.util.AfkController;
import pl.bkubiak.bkrynek.client.util.ColorUtils;
import pl.bkubiak.bkrynek.client.util.LobbyAutomationController;
import pl.bkubiak.bkrynek.client.util.ReconnectController;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.client.util.SetupManager;
import pl.bkubiak.bkrynek.client.util.ToastManager;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.config.ServersConfig;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.core.util.Messages;



public class BkRynekClient implements ClientModInitializer {
   public static ServersConfig serversConfig;
   public static boolean isSumMode = true;
   public static boolean isSniperMode = true;
   private static boolean welcomeShown = false;

   public void onInitializeClient() {
      System.out.println("[AK-Rynek] Initializing Client Mod...");
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
         SearchAutomationController.shutdown();
         RynekUiContext.shutdown();
      });
      ToggleScanner.init();
      PriceScanKey.init();
      ToggleAutomation.init();
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         MarketBindings.tick(client);
         AfkController.onTick(client);
         SearchAutomationController.onTick();
         ReconnectController.globalTick();
         if (client.currentScreen instanceof DisconnectedScreen && ReconnectController.isPending() && !ReconnectController.isCancelled()) {
            int seconds = ReconnectController.getSecondsUntilReconnect();

            for (ClickableWidget btn : Screens.getButtons(client.currentScreen)) {
               if (btn.getMessage() != null && btn.getMessage().getString().contains("STOP Auto-Reconnect")) {
                  btn.setMessage(Text.literal("STOP Auto-Reconnect (" + seconds + "s)"));
               }
            }
         }
      });
      ClientTickEvents.START_CLIENT_TICK.register((StartTick)client -> LobbyAutomationController.onTick());
      serversConfig = ConfigLoader.loadConfig();
      ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
         public Identifier getFabricId() {
            return Identifier.of("bkrynek", "gui");
         }

         public void reload(ResourceManager resources) {
            MinecraftClient.getInstance().execute(RynekUiContext::reload);
         }
      });
      if (FabricLoader.getInstance().isDevelopmentEnvironment() && Boolean.getBoolean("bkrynek.guiSmoke")) {
         try {
            Class.forName("pl.bkubiak.bkrynek.client.gui.MarketGuiSmoke").getMethod("install").invoke(null);
         } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
         }
      }

      Messages.load(serversConfig.language);
      ClientPriceListManager.fullReloadMemory(serversConfig);
      updateProfileFromConnection();
      AutoMarketHistoryManager.getInstance().setWalletBalance(-1.0);
      ClientPlayConnectionEvents.JOIN
         .register(
            (Join)(handler, sender, client) -> client.execute(
               () -> {
                  if (!welcomeShown && client.player != null) {
                     ToastManager.show("AK Rynek - /bkr gui", 16777215);
                     welcomeShown = true;
                  }

                  ServerInfo info = client.getCurrentServerEntry();
                  if (info != null) {
                     ReconnectController.setLastServer(info);
                  }

                  updateProfileFromConnection();
                  AutoMarketHistoryManager.getInstance().setWalletBalance(-1.0);
                  SearchAutomationController.resetSessionStats();
                  String address = getServerAddress();
                  ServerEntry connectedProfile = findServerEntry(address);
                  ServerEntry entry = connectedProfile != null ? connectedProfile : findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
                  if (entry != null) {
                     if (Boolean.FALSE.equals(entry.usePremiumAccount) && entry.loginCommand != null && !entry.loginCommand.isEmpty()) {
                        if (client.player != null) {
                           ClientPlayerEntity loginPlayer = client.player;
                           long loginGeneration = SearchAutomationController.generation();
                           ClientAsyncExecutor.execute(
                              () -> {
                                 try {
                                    Thread.sleep(5000L);
                                    client.execute(
                                       () -> {
                                          if (client.player == loginPlayer && loginGeneration == SearchAutomationController.generation()) {
                                             client.player
                                                .networkHandler
                                                .sendChatCommand(
                                                   entry.loginCommand
                                                      .replace("{password}", entry.loginPassword == null ? "" : entry.loginPassword)
                                                      .replaceFirst("^/", "")
                                                );
                                             if (ReconnectController.isReconnecting()) {
                                                LobbyAutomationController.isAutoReconnectedContext = true;
                                                LobbyAutomationController.onAutoReconnectComplete();
                                                ReconnectController.setReconnecting(false);
                                             } else {
                                                LobbyAutomationController.isAutoReconnectedContext = false;
                                             }
                                          }
                                       }
                                    );
                                 } catch (InterruptedException var6x) {
                                 }
                              }
                           );
                        }
                     } else if (ReconnectController.isReconnecting()) {
                        LobbyAutomationController.isAutoReconnectedContext = true;
                        LobbyAutomationController.onAutoReconnectComplete();
                        ReconnectController.setReconnecting(false);
                     } else {
                        LobbyAutomationController.isAutoReconnectedContext = false;
                     }
                  }
               }
            )
         );
      ClientCommandRegistration.registerCommands();
      ClientReceiveMessageEvents.GAME.register((Game)(message, overlay) -> {
         if (message != null && !MarketFeedback.isLocal(message.getString())) {
            LobbyAutomationController.onChatMessage(message, overlay);
            SearchAutomationController.onChatMessage(message, overlay);
         }
      });
      HudRenderCallback.EVENT.register((HudRenderCallback)(drawContext, tickDelta) -> {
         if (SetupManager.isActive()) {
            String setupText = SetupManager.getSetupInstruction();
            Text renderedSetup = ColorUtils.translateColorCodes(setupText);
            int width = MinecraftClient.getInstance().getWindow().getScaledWidth();
            int height = MinecraftClient.getInstance().getWindow().getScaledHeight();
            int textWidth = MinecraftClient.getInstance().textRenderer.getWidth(renderedSetup);
            drawContext.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, renderedSetup, width / 2 - textWidth / 2, height - 70, 16777215);
         }

         ToastManager.render(drawContext);
         SearchHudOverlay.render(drawContext);
      });
      ScreenEvents.AFTER_INIT
         .register(
            (AfterInit)(client, screen, scaledWidth, scaledHeight) -> {
               if (screen instanceof DisconnectedScreen) {
                  ReconnectController.onDisconnectScreenInit(screen);
                  if (ReconnectController.isPending() && !ReconnectController.isCancelled()) {
                     boolean buttonExists = Screens.getButtons(screen)
                        .stream()
                        .anyMatch(b -> b.getMessage() != null && b.getMessage().getString().contains("STOP Auto-Reconnect"));
                     if (!buttonExists) {
                        Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("STOP Auto-Reconnect"), button -> {
                           ReconnectController.cancel();
                           button.setMessage(Text.literal("Anulowano"));
                           button.active = false;
                        }).dimensions(scaledWidth / 2 - 100, scaledHeight - 30, 200, 20).build());
                     }
                  }
               }
            }
         );
   }

   public static void reloadFromConfig(ServersConfig newConfig) {
      SearchAutomationController.cancel();
      serversConfig = newConfig;
      ClientPriceListManager.fullReloadMemory(newConfig);
      Messages.load(newConfig.language);
      updateProfileFromConnection();
      AutoMarketHistoryManager.getInstance().setWalletBalance(-1.0);
   }

   public static void updateProfileFromConnection() {
      if (serversConfig != null) {
         String address = getServerAddress();
         ServerEntry entry = findServerEntry(address);
         if (entry != null) {
            ClientPriceListManager.setActiveProfile(entry.profileName);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) {
               String msg = Messages.format("command.profile.change", Map.of("profile", entry.profileName));
               client.player.sendMessage(ColorUtils.translateColorCodes(msg), false);
            }
         } else {
            ClientPriceListManager.setActiveProfile(serversConfig.defaultProfile);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null) {
               String msg = Messages.format("command.profile.change", Map.of("profile", serversConfig.defaultProfile));
               client.player.sendMessage(ColorUtils.translateColorCodes(msg), false);
            }
         }
      }
   }

   public static String getServerAddress() {
      return MinecraftClient.getInstance().getCurrentServerEntry() != null ? MinecraftClient.getInstance().getCurrentServerEntry().address : "singleplayer";
   }

   public static ServerEntry findServerEntryByProfile(String profileName) {
      if (serversConfig != null && serversConfig.servers != null) {
         for (ServerEntry entry : serversConfig.servers) {
            if (profileName.equals(entry.profileName)) {
               return entry;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static ServerEntry findServerEntry(String address) {
      for (ServerEntry entry : serversConfig.servers) {
         for (String domain : entry.domains) {
            if (address.equalsIgnoreCase(domain) || address.toLowerCase().endsWith("." + domain.toLowerCase())) {
               return entry;
            }
         }
      }

      return null;
   }
}
