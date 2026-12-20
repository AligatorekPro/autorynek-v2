package aethereal.math;

import java.util.concurrent.TimeUnit;



public class Stopwatch {
   public boolean started;
   public long startTime;
   public long pausedTime;
   public boolean paused;

   public Stopwatch(boolean z) {
      if (z) {
         this.reset();
      }
   }

   public Stopwatch() {
      this.reset();
   }

   public void reset() {
      this.startTime = System.nanoTime();
      this.paused = false;
      this.pausedTime = 0L;
      this.started = true;
   }

   public boolean hasElapsed(long j) {
      return this.hasElapsed(j, TimeUnit.MILLISECONDS);
   }

   public boolean hasElapsed(long j, TimeUnit timeUnit) {
      if (this.getElapsedTime(timeUnit) < j) {
         return false;
      }

      this.started = false;
      return true;
   }

   public long getElapsedTime(TimeUnit timeUnit) {
      return timeUnit.convert(this.computeElapsedNanos(), TimeUnit.NANOSECONDS);
   }

   public long computeElapsedNanos() {
      return this.paused ? this.pausedTime - this.startTime : System.nanoTime() - this.startTime;
   }

   public Stopwatch setElapsedTime(long j, TimeUnit timeUnit) {
      this.startTime = System.nanoTime() - timeUnit.toNanos(j);
      return this;
   }

   public void overrideStartTime(long j, TimeUnit timeUnit) {
      this.startTime = timeUnit.toNanos(j);
   }

   public void adjustTime(long j, TimeUnit timeUnit) {
      this.startTime = this.startTime + timeUnit.toNanos(j);
   }

   public void pause() {
      if (!this.paused) {
         this.pausedTime = System.nanoTime();
         this.paused = true;
      }
   }

   public void resume() {
      if (this.paused) {
         this.startTime = this.startTime + (System.nanoTime() - this.pausedTime);
         this.paused = false;
      }
   }

   public boolean isStarted() {
      return this.started;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public long getPausedTime() {
      return this.pausedTime;
   }

   public boolean isPaused() {
      return this.paused;
   }
}
