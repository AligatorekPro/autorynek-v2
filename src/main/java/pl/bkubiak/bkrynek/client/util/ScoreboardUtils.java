package pl.bkubiak.bkrynek.client.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import pl.bkubiak.bkrynek.core.util.ColorStripUtils;



public class ScoreboardUtils {
   public static String getBalance() {
      try {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.world == null || client.player == null) {
            return "---";
         }

         Scoreboard scoreboard = client.world.getScoreboard();
         ScoreboardObjective sidebarObj = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
         if (sidebarObj != null) {
            String result = extractFromObjective(scoreboard, sidebarObj);
            if (!result.equals("---")) {
               return result;
            }
         }

         for (ScoreboardObjective obj : scoreboard.getObjectives()) {
            if (obj != sidebarObj) {
               String result = extractFromObjective(scoreboard, obj);
               if (!result.equals("---")) {
                  return result;
               }
            }
         }
      } catch (Exception var6) {
      }

      return "---";
   }

   private static String extractFromObjective(Scoreboard scoreboard, ScoreboardObjective objective) {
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

         String clean = ColorStripUtils.stripAllColorsAndFormats(fullLine.toString());
         String lower = clean.toLowerCase();
         if (lower.contains("pieniądze") || lower.contains("pieniadze") || lower.contains("balance") || lower.contains("stan konta") || lower.contains("$")) {
            String filtered = clean.replaceAll("(?i)[^0-9.,kKmM$złLNP]", "").trim();
            Pattern p = Pattern.compile("([0-9.,]+)\\s?([$]|zł|PLN|k|m)?", 2);
            Matcher m = p.matcher(filtered);
            String bestMatch = null;

            while (m.find()) {
               String candidate = m.group(0).trim();
               if (candidate.matches(".*[0-9].*")) {
                  bestMatch = candidate;
               }
            }

            if (bestMatch != null) {
               if (!bestMatch.contains("$") && !bestMatch.contains("zł") && !bestMatch.contains("PLN")) {
                  bestMatch = bestMatch + "$";
               }

               return bestMatch;
            }
         }
      }

      return "---";
   }
}
