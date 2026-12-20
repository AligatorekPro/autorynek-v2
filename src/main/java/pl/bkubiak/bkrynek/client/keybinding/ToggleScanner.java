package pl.bkubiak.bkrynek.client.keybinding;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;
import pl.bkubiak.bkrynek.client.util.ColorUtils;
import pl.bkubiak.bkrynek.core.util.Messages;



public class ToggleScanner {
   public static KeyBinding toggleScanningKey;
   public static boolean scanningEnabled = true;

   public static void init() {
      toggleScanningKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Włączenie podświetlenia itemów", 82, "AK Rynek"));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (toggleScanningKey.wasPressed()) {
            long window = client.getWindow().getHandle();
            boolean ctrlPressed = GLFW.glfwGetKey(window, 341) == 1 || GLFW.glfwGetKey(window, 345) == 1;
            if (ctrlPressed) {
               scanningEnabled = !scanningEnabled;
               String msgKey = scanningEnabled ? "command.scanner.toggle.on" : "command.scanner.toggle.off";
               String msg = Messages.get(msgKey);
               if (client.player != null) {
                  client.player.sendMessage(ColorUtils.translateColorCodes(msg), false);
               }
            }
         }
      });
   }
}
