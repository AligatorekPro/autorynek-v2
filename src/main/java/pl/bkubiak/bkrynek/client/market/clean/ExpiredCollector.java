package pl.bkubiak.bkrynek.client.market.clean;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

/**
 * Co kilka minut zaglada w Rynku do "Przedmioty, ktore wygasly" (slot 46), odbiera je do ekwipunku
 * i oddaje auto-sprzedazy, ktora wystawia je ponownie z dodatkowa znizka.
 */
public final class ExpiredCollector {
   private static final Pattern COUNT = Pattern.compile("posiadasz\\s+(\\d+)");
   private static final int EXPIRED_SLOT = 46;
   private static boolean enabled = true;
   private static long intervalMs = 180000L;
   private static long lastCheckMs = 0L;
   private static int state = 0;
   private static int marketSyncId = -1;
   private static long stateStartMs = 0L;
   private static long nextMs = 0L;
   private static int lastSlot = -1;
   private static int attempts = 0;
   private static final Set<Integer> SKIPPED = new HashSet<>();
   private static final List<ItemStack> TAKEN = new ArrayList<>();

   private ExpiredCollector() {
   }

   public static void setEnabled(boolean v) {
      enabled = v;
      if (!v) {
         reset();
      }
   }

   public static void setMinutes(int minutes) {
      intervalMs = Math.max(1, minutes) * 60000L;
   }

   public static void reset() {
      state = 0;
      lastSlot = -1;
      attempts = 0;
      SKIPPED.clear();
      TAKEN.clear();
   }

   private static int expiredCount(ItemStack stack) {
      LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.LORE);
      if (lore == null || lore.lines() == null) {
         return -1;
      }

      for (Text line : lore.lines()) {
         Matcher m = COUNT.matcher(line.getString().toLowerCase());
         if (m.find()) {
            try {
               return Integer.parseInt(m.group(1));
            } catch (Exception ignored) {
               return -1;
            }
         }
      }

      return -1;
   }

   /** Zwraca true, gdy ekran obsluzono tutaj i kontroler rynku ma go pominac. */
   public static boolean onScreenRender(AutoMarketController buy, Text title, ScreenHandler handler, List<Slot> slots) {
      if (enabled && handler != null && slots != null) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.player != null && mc.interactionManager != null) {
            long now = System.currentTimeMillis();
            if (state == 0) {
               String t = title.getString().toLowerCase();
               if (t.contains("rynek") && slots.size() > 46 && now - lastCheckMs >= intervalMs && buy.isIdleForExpired()) {
                  Slot s = slots.get(46);
                  if (s.hasStack()) {
                     int count = expiredCount(s.getStack());
                     if (count >= 0) {
                        lastCheckMs = now;
                        if (count > 0) {
                           reset();
                           marketSyncId = handler.syncId;
                           state = 1;
                           stateStartMs = now;
                           nextMs = now + 300L;
                           mc.interactionManager.clickSlot(handler.syncId, 46, 0, SlotActionType.PICKUP, mc.player);
                           buy.keepAlive();
                           return true;
                        }
                     }
                  }
               }

               return false;
            } else {
               buy.keepAlive();
               if (now - stateStartMs > 25000L) {
                  closeAndFinish(buy, mc, now);
                  return true;
               } else if (state == 1) {
                  if (handler.syncId != marketSyncId) {
                     state = 2;
                     nextMs = now + 400L;
                  }

                  return true;
               } else if (state == 2) {
                  if (now >= nextMs) {
                     int top = slots.size() - 36;
                     int pick = -1;

                     for (int i = 0; i < top; i++) {
                        if (slots.get(i).hasStack() && !SKIPPED.contains(i)) {
                           pick = i;
                           break;
                        }
                     }

                     if (pick < 0) {
                        closeAndFinish(buy, mc, now);
                     } else {
                        if (pick == lastSlot) {
                           attempts++;
                        } else {
                           lastSlot = pick;
                           attempts = 1;
                           TAKEN.add(slots.get(pick).getStack().copy());
                        }

                        if (attempts > 3) {
                           SKIPPED.add(pick);
                           nextMs = now + 50L;
                        } else {
                           mc.interactionManager.clickSlot(handler.syncId, pick, 0, SlotActionType.QUICK_MOVE, mc.player);
                           nextMs = now + 300L;
                        }
                     }
                  }

                  return true;
               } else {
                  closeAndFinish(buy, mc, now);
                  return true;
               }
            }
         } else {
            return false;
         }
      } else {
         if (state != 0) {
            reset();
         }

         return false;
      }
   }

   private static void closeAndFinish(AutoMarketController buy, MinecraftClient mc, long now) {
      int taken = TAKEN.size();

      for (ItemStack stack : TAKEN) {
         buy.markRelistFor(stack);
      }

      reset();
      lastCheckMs = now;
      mc.player.closeHandledScreen();
      if (taken > 0) {
         buy.notifyExpired(taken);
      }

      buy.requestRestart();
   }
}
