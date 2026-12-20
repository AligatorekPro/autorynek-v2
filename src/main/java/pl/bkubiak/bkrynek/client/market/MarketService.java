package pl.bkubiak.bkrynek.client.market;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager;
import pl.bkubiak.bkrynek.client.util.AfkController;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.core.config.ServersConfig;
import pl.bkubiak.bkrynek.core.manager.ClientPriceListManager;
import pl.bkubiak.bkrynek.market.CloudClient;
import pl.bkubiak.bkrynek.market.CloudLibrary;
import pl.bkubiak.bkrynek.market.ProfileCodec;



public final class MarketService implements MarketFacade {
   private final CloudClient cloud;
   private static final CloudLibrary library = new CloudLibrary(ConfigLoader.directory());
   private volatile boolean busy;
   private volatile String operation = "Gotowy";
   private static List<CloudLibrary.Entry> shares;

   public static MarketService shared() {
      return MarketService.Shared.INSTANCE;
   }

   @Override
   public ServerEntry profile() {
      return BkRynekClient.findServerEntryByProfile(ClientPriceListManager.getActiveProfile());
   }

   @Override
   public List<PriceEntry> items() {
      return ClientPriceListManager.getPriceListForProfile(ClientPriceListManager.getActiveProfile());
   }

   @Override
   public boolean running() {
      return SearchAutomationController.isActive();
   }

   @Override
   public void start() {
      if (MinecraftClient.getInstance().player == null) {
         throw new IllegalStateException("Dołącz do serwera przed uruchomieniem rynku");
      }

      if (this.profile() == null) {
         throw new IllegalStateException("Wybierz profil");
      }

      this.save();
      BkRynekClient.isSumMode = !Boolean.TRUE.equals(this.profile().unitMode);
      if (Boolean.TRUE.equals(this.profile().autoJump)) {
         AfkController.enable();
      }

      SearchAutomationController.start(-1);
   }

   @Override
   public void stop() {
      SearchAutomationController.cancel();
      AfkController.disable();
   }

   @Override
   public void select(String name) {
      this.stop();
      ClientPriceListManager.setActiveProfile(name);
      BkRynekClient.serversConfig.defaultProfile = name;
      this.save();
   }

   @Override
   public void save() {
      ClientPriceListManager.syncMemoryToConfig(BkRynekClient.serversConfig);
      ConfigLoader.saveAllConfigs(BkRynekClient.serversConfig);
   }

   @Override
   public void update(ServerEntry draft) {
      ProfileCodec.validate(draft);

      try {
         ConfigLoader.profiles().save(draft);
      } catch (IOException e) {
         throw new IllegalStateException("Nie udało się zapisać profilu", e);
      }

      ServersConfig config = BkRynekClient.serversConfig;

      for (int i = 0; i < config.servers.size(); i++) {
         if (Objects.equals(config.servers.get(i).profileName, draft.profileName)) {
            config.servers.set(i, draft);
            ClientPriceListManager.fullReloadMemory(config);
            this.save();
            SearchAutomationController.refreshSettings();
            return;
         }
      }
   }

   @Override
   public void create(String name) throws Exception {
      ServerEntry p = ProfileCodec.defaults(name);
      ProfileCodec.validate(p);
      if (BkRynekClient.findServerEntryByProfile(name) != null) {
         throw new IllegalArgumentException("Profil już istnieje");
      }

      ConfigLoader.profiles().save(p);
      BkRynekClient.serversConfig.servers.add(p);
      ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);
      this.select(name);
   }

   @Override
   public void importProfile(String text) throws Exception {
      ServerEntry p = ConfigLoader.profiles().importNew(text, BkRynekClient.serversConfig);
      ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);
      this.select(p.profileName);
   }

   @Override
   public String exportProfile() {
      this.save();
      return ProfileCodec.encode(this.profile());
   }

   public MarketService() {
      this(new CloudClient());
   }

   public MarketService(CloudClient cloud) {
      this.cloud = cloud;
   }

   @Override
   public List<ServerEntry> profiles() {
      return List.copyOf(BkRynekClient.serversConfig.servers);
   }

   @Override
   public void rename(String name) throws Exception {
      ServerEntry old = this.profile();
      if (old == null) {
         throw new IllegalArgumentException("Wybierz profil");
      }

      ConfigLoader.profiles().rename(old, name);
      this.stop();
      old.profileName = name;
      ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);
      this.select(name);
   }

   @Override
   public void delete(String name) throws Exception {
      if (this.profiles().size() < 2) {
         throw new IllegalArgumentException("Zostaw przynajmniej jeden profil");
      }

      ConfigLoader.profiles().remove(name);
      this.stop();
      BkRynekClient.serversConfig.servers.removeIf(p -> name.equals(p.profileName));
      ClientPriceListManager.fullReloadMemory(BkRynekClient.serversConfig);
      this.select(this.profiles().getFirst().profileName);
   }

   @Override
   public List<SearchAutomationController.SnipeEntry> history() {
      return SearchAutomationController.getSnipeHistory();
   }

   @Override
   public String statistics() {
      return "Kupiono: "
         + SearchAutomationController.getSessionBought()
         + "   Sprzedano: "
         + SearchAutomationController.getSessionSold()
         + "   Zysk: "
         + money(SearchAutomationController.getSessionProfit());
   }

   @Override
   public String finances() {
      AutoMarketHistoryManager h = AutoMarketHistoryManager.getInstance();
      double balance = h.getWalletBalance();
      return "Portfel: "
         + (balance < 0.0 ? "brak danych z serwera" : money(balance))
         + "   Wydano: "
         + money(h.getTotalSpent())
         + "   Przychód: "
         + money(h.getTotalRevenue());
   }

   private static String money(double value) {
      return AutoMarketHistoryManager.formatPrice(value) + " $";
   }

   @Override
   public void resetHistory() {
      SearchAutomationController.resetSessionStats();
   }

   @Override
   public boolean busy() {
      return this.busy;
   }

   @Override
   public String operation() {
      return this.operation;
   }

   @Override
   public List<CloudLibrary.Entry> shares() throws Exception {
      if (shares == null) {
         shares = library.entries();
      }

      return shares;
   }

   private <T> void async(String text, Supplier<CompletableFuture<T>> request, Consumer<T> success) {
      if (this.busy) {
         throw new IllegalStateException("Poczekaj na zakończenie operacji");
      }

      this.busy = true;
      this.operation = text;

      try {
         request.get().whenComplete((value, error) -> MinecraftClient.getInstance().execute(() -> {
            try {
               if (error != null) {
                  throw new IllegalStateException(error.getCause() == null ? error.getMessage() : error.getCause().getMessage());
               }

               success.accept((T)value);
               this.operation = "Gotowe";
            } catch (Exception e) {
               this.operation = Objects.toString(e.getMessage(), "Błąd operacji cloud");
            } finally {
               this.busy = false;
            }
         }));
      } catch (Exception e) {
         this.busy = false;
         this.operation = Objects.toString(e.getMessage(), "Błąd operacji cloud");
         throw e;
      }
   }

   @Override
   public void share() {
      String json = this.exportProfile();
      String name = this.profile().profileName;
      this.async("Udostępnianie…", () -> this.cloud.upload(json), share -> {
         try {
            library.remember(share, name);
            shares = null;
            MinecraftClient.getInstance().keyboard.setClipboard(share.code());
         } catch (Exception e) {
            throw new IllegalStateException("Udostępniono, ale nie zapisano klucza: " + e.getMessage(), e);
         }
      });
   }

   @Override
   public void importCode(String code) {
      this.async("Pobieranie…", () -> this.cloud.download(code), json -> {
         try {
            this.importProfile(json);
         } catch (Exception e) {
            throw new IllegalArgumentException(e.getMessage(), e);
         }
      });
   }

   @Override
   public void deleteShare(CloudLibrary.Entry e) {
      this.async("Usuwanie…", () -> this.cloud.delete(e.key(), e.ownerKey()), nothing -> {
         try {
            library.forget(e.key());
            shares = null;
         } catch (Exception ex) {
            throw new IllegalStateException(ex.getMessage(), ex);
         }
      });
   }

   private static class Shared {
      static final MarketService INSTANCE = new MarketService();
   }
}
