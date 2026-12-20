package pl.bkubiak.bkrynek.client.market;

import java.util.List;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.market.CloudLibrary;



public interface MarketFacade {
   ServerEntry profile();

   List<PriceEntry> items();

   boolean running();

   void start();

   void stop();

   void select(String var1);

   void save();

   List<ServerEntry> profiles();

   void update(ServerEntry var1);

   void create(String var1) throws Exception;

   void rename(String var1) throws Exception;

   void delete(String var1) throws Exception;

   void importProfile(String var1) throws Exception;

   String exportProfile();

   List<SearchAutomationController.SnipeEntry> history();

   String statistics();

   String finances();

   void resetHistory();

   boolean busy();

   String operation();

   List<CloudLibrary.Entry> shares() throws Exception;

   void share();

   void importCode(String var1);

   void deleteShare(CloudLibrary.Entry var1);
}
