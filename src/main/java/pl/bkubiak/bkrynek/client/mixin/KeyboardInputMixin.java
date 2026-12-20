package pl.bkubiak.bkrynek.client.mixin;

import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.bkubiak.bkrynek.client.util.AfkController;
import pl.bkubiak.bkrynek.client.util.LobbyAutomationController;



@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {
   @Inject(
      method = "tick",
      at = @At(
         value = "FIELD",
         target = "Lnet/minecraft/client/input/KeyboardInput;playerInput:Lnet/minecraft/util/PlayerInput;",
         opcode = 181,
         shift = Shift.AFTER
      )
   )
   private void bkrynek$injectForwardMovement(CallbackInfo ci) {
      boolean forward = LobbyAutomationController.shouldForceForward();
      boolean jump = AfkController.shouldJump();
      if (forward || jump) {
         Input self = (Input)(Object)this;
         if (self.playerInput != null) {
            self.playerInput = new PlayerInput(
               forward || self.playerInput.forward(),
               self.playerInput.backward(),
               self.playerInput.left(),
               self.playerInput.right(),
               jump || self.playerInput.jump(),
               self.playerInput.sneak(),
               self.playerInput.sprint()
            );
         } else {
            self.playerInput = new PlayerInput(forward, false, false, false, jump, false, false);
         }
      }
   }
}
