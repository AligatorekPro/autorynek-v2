package pl.bkubiak.bkrynek.client.market.clean;

import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;



public final class LobbyController {
   private volatile long generation;
   private boolean guiScanPending = false;
   private long lastActionMs = 0L;
   private boolean flowRunning = false;
   public boolean isAutoReconnectedContext = false;
   private LobbyController.MoveState currentState = LobbyController.MoveState.IDLE;
   private int stateTicks = 0;
   private float initialYaw = 0.0F;
   private float initialPitch = 0.0F;
   private Runnable onFlowComplete;

   public void setOnFlowComplete(Runnable callback) {
      this.onFlowComplete = callback;
   }

   public void startLobbyFlow() {
      if (!this.flowRunning) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.player != null) {
            this.initialYaw = client.player.getYaw();
            this.initialPitch = client.player.getPitch();
         }

         this.flowRunning = true;
         this.currentState = LobbyController.MoveState.START_WAIT;
         this.stateTicks = 20;
      }
   }

   public void onAutoReconnectComplete() {
      this.stopAll();
      this.isAutoReconnectedContext = true;
      this.startLobbyFlow();
   }

   public void stopAll() {
      this.generation++;
      this.flowRunning = false;
      this.currentState = LobbyController.MoveState.IDLE;
      this.stateTicks = 0;
      this.guiScanPending = false;
      MinecraftClient client = MinecraftClient.getInstance();
      if (client != null && client.options != null) {
         client.options.forwardKey.setPressed(false);
      }
   }

   public boolean isFlowRunning() {
      return this.flowRunning;
   }

   public void onTick() {
      if (this.flowRunning) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client.player != null && client.currentScreen == null) {
            if (this.stateTicks > 0) {
               this.stateTicks--;
               if (this.currentState != LobbyController.MoveState.WALK_SHORT && this.currentState != LobbyController.MoveState.WALK_LONG) {
                  client.options.forwardKey.setPressed(false);
               } else {
                  client.options.forwardKey.setPressed(true);
                  if (this.currentState == LobbyController.MoveState.WALK_LONG) {
                     float yawOffset = (float)Math.sin(this.stateTicks * 0.2) * 10.0F;
                     float pitchOffset = (float)Math.cos(this.stateTicks * 0.1) * 5.0F;
                     client.player.setYaw(this.initialYaw + yawOffset);
                     client.player.setPitch(this.initialPitch + pitchOffset);
                  }
               }

               if (this.stateTicks == 0) {
                  switch (this.currentState) {
                     case START_WAIT:
                        this.currentState = LobbyController.MoveState.WALK_SHORT;
                        this.stateTicks = 20;
                        break;
                     case WALK_SHORT:
                        this.currentState = LobbyController.MoveState.STOP_WAIT;
                        this.stateTicks = 20;
                        break;
                     case STOP_WAIT:
                        if (client.player != null) {
                           this.initialYaw = client.player.getYaw();
                           this.initialPitch = client.player.getPitch();
                        }

                        this.currentState = LobbyController.MoveState.WALK_LONG;
                        this.stateTicks = 80;
                        break;
                     case WALK_LONG:
                        client.options.forwardKey.setPressed(false);
                        if (client.player != null) {
                           client.player.setYaw(this.initialYaw);
                           client.player.setPitch(this.initialPitch);
                        }

                        this.currentState = LobbyController.MoveState.IDLE;
                        break;
                     case CLICK_COMPASS:
                        if (client.player != null && client.interactionManager != null) {
                           client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
                           client.player.swingHand(Hand.MAIN_HAND);
                        }

                        this.guiScanPending = true;
                        this.lastActionMs = System.currentTimeMillis();
                        this.currentState = LobbyController.MoveState.IDLE;
                  }
               }
            }
         } else {
            if (client.options != null) {
               client.options.forwardKey.setPressed(false);
            }
         }
      }
   }

   public void onChatMessage(Text message, boolean overlay) {
      String text = message.getString().toLowerCase();
      if (!overlay || !text.contains("weryfikacja pozycji") && !text.contains("zacznij") && !text.contains("porusza")) {
         if (this.flowRunning) {
            if (text.contains("trwa przenoszenie")) {
               this.stopAll();
            } else {
               if (text.contains("wyboru trybu")
                  || text.contains("wybierz tryb")
                  || text.contains("wybierz serwer")
                  || text.contains("zapraszam do wyboru")
                  || text.contains("zweryfikowano czynnik zaufania")) {
                  this.useCompass();
               }
            }
         }
      } else if (this.isAutoReconnectedContext) {
         this.startLobbyFlow();
      }
   }

   private void useCompass() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player != null) {
         this.currentState = LobbyController.MoveState.IDLE;
         this.stateTicks = 0;
         if (client.options != null) {
            client.options.forwardKey.setPressed(false);
         }

         client.execute(() -> {
            int compassSlot = -1;

            for (int i = 0; i < 9; i++) {
               if (client.player.getInventory().getStack(i).isOf(Items.COMPASS)) {
                  compassSlot = i;
                  break;
               }
            }

            if (compassSlot != -1) {
               client.player.getInventory().selectedSlot = compassSlot;
               this.currentState = LobbyController.MoveState.CLICK_COMPASS;
               this.stateTicks = 10;
            }
         });
      }
   }

   public void onScreenRender(Text title, ScreenHandler handler, List<Slot> slots) {
      boolean canClick = this.flowRunning && this.guiScanPending || this.isAutoReconnectedContext;
      if (canClick && System.currentTimeMillis() - this.lastActionMs >= 500L) {
         for (Slot slot : slots) {
            if (slot.id <= 53 && slot.hasStack()) {
               ItemStack stack = slot.getStack();
               String name = stack.getName().getString().toLowerCase();
               if (stack.isOf(Items.RED_DYE) || name.contains("anarchia")) {
                  MinecraftClient client = MinecraftClient.getInstance();
                  client.interactionManager.clickSlot(handler.syncId, slot.id, 0, SlotActionType.PICKUP, client.player);
                  this.guiScanPending = false;
                  this.flowRunning = false;
                  this.isAutoReconnectedContext = false;
                  this.lastActionMs = System.currentTimeMillis();
                  long expectedGeneration = this.generation;
                  ClientAsyncExecutor.execute(() -> {
                     try {
                        Thread.sleep(8000L);
                        client.execute(() -> {
                           if (this.generation == expectedGeneration && client.player != null && this.onFlowComplete != null) {
                              this.onFlowComplete.run();
                           }
                        });
                     } catch (InterruptedException var5) {
                     }
                  });
                  break;
               }
            }
         }
      }
   }

   public boolean shouldForceForward() {
      return this.flowRunning
         && (this.currentState == LobbyController.MoveState.WALK_SHORT || this.currentState == LobbyController.MoveState.WALK_LONG)
         && this.stateTicks > 0;
   }

   public void reset() {
      this.stopAll();
      this.isAutoReconnectedContext = false;
   }

   private enum MoveState {
      IDLE,
      START_WAIT,
      WALK_SHORT,
      STOP_WAIT,
      WALK_LONG,
      CLICK_COMPASS;
   }
}
