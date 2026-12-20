package pl.bkubiak.bkrynek.client.util;

import java.util.Random;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



public final class AntiAfkJumper {
   private static final MinecraftClient mc = MinecraftClient.getInstance();
   private static final Logger LOG = LoggerFactory.getLogger("AK-Rynek/AntiAfk");
   private static final long MIN_INTERVAL_MS = 120000L;
   private static final long MAX_INTERVAL_MS = 150000L;
   private static final long RETRY_MS = 5000L;
   private static final long CLOSE_TIMEOUT_MS = 10000L;
   private static final long CLOSE_RETRY_MS = 500L;
   private static final int HOLD_TICKS = 30;
   private static final int LANDING_TICKS = 40;
   private static final int FAST_RETRIES = 5;
   private final String owner;
   private final Random random = new Random();
   private AntiAfkJumper.Phase phase = AntiAfkJumper.Phase.IDLE;
   private long nextAt;
   private long phaseStart;
   private long lastClose;
   private int ticks;
   private int failures;
   private double startY;
   private boolean hadScreen;

   public AntiAfkJumper(String owner) {
      this.owner = owner;
   }

   public void reset() {
      this.phase = AntiAfkJumper.Phase.IDLE;
      this.nextAt = 0L;
      this.ticks = 0;
      this.failures = 0;
      this.hadScreen = false;
   }

   public boolean busy() {
      return this.phase != AntiAfkJumper.Phase.IDLE;
   }

   public boolean wantsJump() {
      return this.phase == AntiAfkJumper.Phase.JUMPING && mc.currentScreen == null;
   }

   public boolean tick(Runnable closeScreen) {
      if (mc.player == null) {
         this.reset();
         return false;
      }

      long now = System.currentTimeMillis();
      switch (this.phase) {
         case IDLE:
            if (this.nextAt == 0L) {
               this.schedule(now);
               return false;
            } else {
               if (now < this.nextAt) {
                  return false;
               }

               this.hadScreen = mc.currentScreen != null;
               this.phase = AntiAfkJumper.Phase.CLOSING;
               this.phaseStart = now;
               this.lastClose = now;
               closeScreen.run();
               return false;
            }
         case CLOSING:
            if (mc.currentScreen != null) {
               if (now - this.lastClose >= 500L) {
                  closeScreen.run();
                  this.lastClose = now;
               }

               if (now - this.phaseStart > 10000L) {
                  return this.fail(now, "screen did not close");
               }

               return false;
            }

            this.phase = AntiAfkJumper.Phase.JUMPING;
            this.ticks = 0;
            this.startY = mc.player.getY();
            return false;
         case JUMPING:
            if (mc.currentScreen != null) {
               if (now - this.lastClose >= 500L) {
                  closeScreen.run();
                  this.lastClose = now;
               }

               if (now - this.phaseStart > 15000L) {
                  return this.fail(now, "screen kept reopening");
               }

               return false;
            } else {
               this.ticks++;
               boolean airborne = !mc.player.isOnGround() && mc.player.getVelocity().y > 0.0
                  || mc.player.getY() - this.startY > 0.3;
               if (airborne) {
                  this.phase = AntiAfkJumper.Phase.LANDING;
                  this.ticks = 0;
                  this.failures = 0;
                  LOG.info("[{}] auto jump ok", this.owner);
                  return false;
               } else {
                  if (this.ticks >= 30) {
                     return this.fail(now, "player did not leave the ground");
                  }

                  return false;
               }
            }
         case LANDING:
            this.ticks++;
            if (!mc.player.isOnGround() && this.ticks < 40) {
               return false;
            }

            this.phase = AntiAfkJumper.Phase.IDLE;
            this.schedule(now);
            return this.consumeHadScreen();
         default:
            return false;
      }
   }

   private boolean fail(long now, String reason) {
      this.failures++;
      this.phase = AntiAfkJumper.Phase.IDLE;
      if (this.failures <= 5) {
         this.nextAt = now + 5000L;
         LOG.info("[{}] auto jump failed ({}), retry {} in {} s", new Object[]{this.owner, reason, this.failures, 5L});
      } else {
         this.failures = 0;
         this.schedule(now);
         LOG.info("[{}] auto jump failed ({}) {} times, next regular attempt", new Object[]{this.owner, reason, 6});
      }

      return this.consumeHadScreen();
   }

   private boolean consumeHadScreen() {
      boolean reopen = this.hadScreen;
      this.hadScreen = false;
      return reopen;
   }

   private void schedule(long now) {
      this.nextAt = now + 120000L + (long)(this.random.nextDouble() * 30000.0);
   }

   private enum Phase {
      IDLE,
      CLOSING,
      JUMPING,
      LANDING;
   }
}
