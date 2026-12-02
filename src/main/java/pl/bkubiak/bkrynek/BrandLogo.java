package pl.bkubiak.bkrynek.system.render;

import aethereal.model.LayoutScaleContext;
import aethereal.render.DrawCtx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;



public final class BrandLogo {
   private static final Identifier ID = Identifier.of("bkrynek", "textures/gui/bk-logo.png");
   private static AbstractTexture filtered;

   public static void draw(DrawCtx d, float x, float y, float size, int color) {
      TextShader.update2();
      AbstractTexture texture = MinecraftClient.getInstance().getTextureManager().getTexture(ID);
      if (filtered != texture) {
         texture.setFilter(true, false);
         filtered = texture;
      }

      LayoutScaleContext l = d.layoutContext();
      d.drawEngine()
         .texture(
            d.matrixStack().peek().getPositionMatrix(),
            l.toPhysical(x),
            l.toPhysical(y),
            l.toPhysical(size),
            l.toPhysical(size),
            texture.getGlId(),
            color
         );
   }
}
