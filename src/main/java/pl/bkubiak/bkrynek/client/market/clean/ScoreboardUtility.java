package pl.bkubiak.bkrynek.client.market.clean;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;



public final class ScoreboardUtility {
   private static final Pattern BALANCE_LINE_PATTERN = Pattern.compile(
      "(?i)(?:pieniądze|pieniadze|balance|stan konta|portfel|wallet|saldo|finanse|konto|^\\s*[»>]?\\s*\\$)\\s*[:=\\-»]*[^0-9.,]*([0-9][0-9., \\u00a0\\u202f]*)(mld|[kmbt])?"
   );

   public static double parseBalanceLine(String raw) {
      if (raw == null) {
         return -1.0;
      }

      String clean = ItemStackExtractor.toReadablePlain(raw);
      Matcher m = BALANCE_LINE_PATTERN.matcher(clean);
      return !m.find() ? -1.0 : AutoMarketScanner.parsePriceWithSuffix(m.group(1).trim() + (m.group(2) == null ? "" : m.group(2)));
   }

   private ScoreboardUtility() {
   }

   public static double getBalance() {
      try {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.world == null || client.player == null) {
            return -1.0;
         }

         Scoreboard scoreboard = client.world.getScoreboard();
         ScoreboardObjective sidebarObj = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
         if (sidebarObj != null) {
            double result = extractFromObjective(scoreboard, sidebarObj);
            if (result >= 0.0) {
               return result;
            }
         }

         for (ScoreboardObjective obj : scoreboard.getObjectives()) {
            if (obj != sidebarObj) {
               double result = extractFromObjective(scoreboard, obj);
               if (result >= 0.0) {
                  return result;
               }
            }
         }
      } catch (Exception var7) {
      }

      return -1.0;
   }

   private static double extractFromObjective(Scoreboard scoreboard, ScoreboardObjective objective) {
      for (ScoreboardEntry entry : scoreboard.getScoreboardEntries(objective)) {
         String owner = entry.owner();
         StringBuilder fullLine = new StringBuilder();
         Team team = scoreboard.getScoreHolderTeam(owner);
         if (team != null) {
            fullLine.append(team.getPrefix().getString());
            fullLine.append(owner);
            fullLine.append(team.getSuffix().getString());
         } else {
            fullLine.append(owner);
         }

         if (entry.display() != null) {
            fullLine.append(" ").append(entry.display().getString());
         }

         double value = parseBalanceLine(fullLine.toString());
         if (value >= 0.0) {
            return value;
         }
      }

      return -1.0;
   }

   public static String getFormattedBalance() {
      double bal = getBalance();
      return bal < 0.0 ? "---" : TextUtility.formatMoney(bal) + "$";
   }
}
