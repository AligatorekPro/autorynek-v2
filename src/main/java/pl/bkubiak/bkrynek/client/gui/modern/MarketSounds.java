package pl.bkubiak.bkrynek.client.gui.modern;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import pl.bkubiak.bkrynek.client.config.ConfigLoader;
import pl.bkubiak.bkrynek.market.ProfileCodec;



public final class MarketSounds {
   private static boolean enabled = read();
   private static long lastTick;

   private static boolean read() {
      try {
         Path p = ConfigLoader.directory().resolve("gui-sound.txt");
         return !Files.exists(p) || !Files.readString(p).trim().equals("off");
      } catch (Exception ignored) {
         return true;
      }
   }

   public static boolean enabled() {
      return enabled;
   }

   public static void toggle() {
      enabled = !enabled;

      try {
         ProfileCodec.atomicWrite(ConfigLoader.directory().resolve("gui-sound.txt"), enabled ? "on" : "off");
      } catch (Exception e) {
         enabled = !enabled;
         throw new IllegalStateException("Nie zapisano ustawienia dźwięku", e);
      }

      if (enabled) {
         play("on");
      }
   }

   public static void play(String name) {
      if (enabled) {
         MinecraftClient.getInstance()
            .getSoundManager()
            .play(PositionedSoundInstance.master(SoundEvent.of(Identifier.of("bkrynek", "gui." + name)), 1.0F, 0.32F));
      }
   }

   public static void tick() {
      long now = System.nanoTime();
      if (now - lastTick >= 65000000L) {
         lastTick = now;
         play("tick");
      }
   }

   private MarketSounds() {
   }
}
