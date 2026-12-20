package pl.bkubiak.bkrynek.client.keybinding;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.core.util.Messages;



public class ToggleAutomation {
   public static KeyBinding toggleAutomationKey;

   public static void init() {
      toggleAutomationKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Włączenie/Wyłączenie bota", 72, "AK Rynek"));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (toggleAutomationKey.wasPressed()) {
            long window = client.getWindow().getHandle();
            boolean ctrlPressed = GLFW.glfwGetKey(window, 341) == 1 || GLFW.glfwGetKey(window, 345) == 1;
            if (ctrlPressed) {
               if (SearchAutomationController.isActive()) {
                  SearchAutomationController.cancel();
                  SearchAutomationController.sendFeedback(Messages.get("command.automation.toggle.off"), 16733525);
               } else {
                  SearchAutomationController.start(3);
                  SearchAutomationController.sendFeedback(Messages.get("command.automation.toggle.on"), 5635925);
               }
            }
         }
      });
   }
}
