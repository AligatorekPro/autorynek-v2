package pl.bkubiak.bkrynek.client.keybinding;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;
import pl.bkubiak.bkrynek.client.market.PriceScanner;

public class PriceScanKey {
   public static KeyBinding key;

   public static void init() {
      key = KeyBindingHelper.registerKeyBinding(new KeyBinding("Skan cen (autoceny)", 74, "AK Rynek"));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         while (key.wasPressed()) {
            PriceScanner.start();
         }
      });
   }
}
