package pl.bkubiak.bkrynek.client.market.clean;

import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor.AbortPolicy;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.slf4j.LoggerFactory;



public final class ClientAsyncExecutor {
   private static final AtomicInteger THREAD_IDS = new AtomicInteger();
   private static final ThreadFactory THREAD_FACTORY = task -> {
      Thread thread = new Thread(task, "AK-Rynek Worker-" + THREAD_IDS.incrementAndGet());
      thread.setDaemon(true);
      thread.setUncaughtExceptionHandler((ignored, error) -> LoggerFactory.getLogger("AK-Rynek").error("Uncaught asynchronous client task error", error));
      return thread;
   };
   private static final ThreadPoolExecutor EXECUTOR = new ThreadPoolExecutor(
      1, 2, 30L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(64), THREAD_FACTORY, new AbortPolicy()
   );
   private static final ScheduledThreadPoolExecutor SCHEDULER = new ScheduledThreadPoolExecutor(1, THREAD_FACTORY);
   private static final Set<CompletableFuture<?>> PENDING = ConcurrentHashMap.newKeySet();

   private ClientAsyncExecutor() {
   }

   public static void execute(Runnable task) {
      if (task != null && !EXECUTOR.isShutdown()) {
         try {
            EXECUTOR.execute(task);
         } catch (RejectedExecutionException ignored) {
            LoggerFactory.getLogger("AK-Rynek").warn("Asynchronous client task rejected: queue full or executor shut down");
         }
      }
   }

   public static <T> CompletableFuture<T> supply(Supplier<T> task) {
      if (task != null && !EXECUTOR.isShutdown()) {
         CompletableFuture<T> result = new CompletableFuture<>();
         PENDING.add(result);
         result.whenComplete((value, error) -> PENDING.remove(result));

         try {
            EXECUTOR.execute(() -> {
               if (!result.isDone()) {
                  try {
                     result.complete(task.get());
                  } catch (Throwable error) {
                     result.completeExceptionally(error);
                  }
               }
            });
         } catch (RejectedExecutionException error) {
            result.completeExceptionally(error);
         }

         return result;
      } else {
         return CompletableFuture.failedFuture(new IllegalStateException("Client executor is shut down"));
      }
   }

   public static ScheduledFuture<?> schedule(Runnable task, long delay, TimeUnit unit) {
      if (task != null && unit != null && !SCHEDULER.isShutdown()) {
         try {
            return SCHEDULER.schedule(task, Math.max(0L, delay), unit);
         } catch (RejectedExecutionException ignored) {
            LoggerFactory.getLogger("AK-Rynek").warn("Delayed client task rejected during shutdown");
            return null;
         }
      } else {
         return null;
      }
   }

   public static void shutdown() {
      SCHEDULER.shutdownNow();
      EXECUTOR.shutdownNow();
      PENDING.forEach(future -> future.cancel(false));

      try {
         if (!EXECUTOR.awaitTermination(2L, TimeUnit.SECONDS)) {
            LoggerFactory.getLogger("AK-Rynek").warn("Asynchronous client workers did not stop within timeout");
         }
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
      }
   }

   static {
      EXECUTOR.allowCoreThreadTimeOut(true);
      SCHEDULER.setRemoveOnCancelPolicy(true);
      SCHEDULER.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
      SCHEDULER.setContinueExistingPeriodicTasksAfterShutdownPolicy(false);
   }
}
