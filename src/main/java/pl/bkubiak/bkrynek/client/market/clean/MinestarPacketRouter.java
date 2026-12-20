package pl.bkubiak.bkrynek.client.market.clean;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.function.Consumer;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.text.Text;



public final class MinestarPacketRouter {
   private WeakReference<Object> connection = new WeakReference<>(null);
   private final IdentityHashMap<Packet<?>, Boolean> seen = new IdentityHashMap<>();
   private final ArrayDeque<Packet<?>> order = new ArrayDeque<>();

   public void accept(Packet<?> packet, Object connection, Consumer<MinestarPacketRouter.Message> consumer) {
      if (connection != null) {
         if (this.connection.get() != connection) {
            this.connection = new WeakReference<>(connection);
            this.seen.clear();
            this.order.clear();
         }

         boolean chat = false;
         Text text;
         if (packet instanceof GameMessageS2CPacket game) {
            text = game.content();
            chat = !game.overlay();
         } else if (packet instanceof TitleS2CPacket title) {
            text = title.text();
         } else {
            if (!(packet instanceof SubtitleS2CPacket subtitle)) {
               return;
            }

            text = subtitle.text();
         }

         if (this.seen.put(packet, Boolean.TRUE) == null) {
            this.order.addLast(packet);
            if (this.order.size() > 256) {
               this.seen.remove(this.order.removeFirst());
            }

            MinestarMessages.Event event = MinestarMessages.parse(text.getString());
            if (chat || event != null && event.kind() == MinestarMessages.Kind.LIMIT) {
               consumer.accept(new MinestarPacketRouter.Message(text, chat, event));
            }
         }
      }
   }

   public record Message(Text text, boolean chat, MinestarMessages.Event event) {
   }
}
