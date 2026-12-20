package aethereal.util;

import aethereal.model.ScissorBounds;
import aethereal.render.ColorStack;
import aethereal.render.MsdfFont;
import com.mojang.blaze3d.systems.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import pl.bkubiak.bkrynek.system.gui.widget.ScissorStack;
import pl.bkubiak.bkrynek.system.render.RoundedTextureShader;
import pl.bkubiak.bkrynek.system.render.ShapeShader;
import pl.bkubiak.bkrynek.system.render.SystemFonts;
import pl.bkubiak.bkrynek.system.render.TextShader;



public final class DrawEngine {
   public final ColorStack colorStack = new ColorStack();
   private final ScissorBounds lastBounds = new ScissorBounds();
   private Matrix4f projection;
   private ProjectionType projectionType;
   private int clips;
   private boolean depth;
   private boolean cull;
   private boolean blend;

   public void begin() {
      Window window = MinecraftClient.getInstance().getWindow();
      this.projection = new Matrix4f(RenderSystem.getProjectionMatrix());
      this.projectionType = RenderSystem.getProjectionType();
      this.depth = GL11.glIsEnabled(2929);
      this.cull = GL11.glIsEnabled(2884);
      this.blend = GL11.glIsEnabled(3042);
      RenderSystem.getModelViewStack().pushMatrix();
      RenderSystem.getModelViewStack().identity();
      RenderSystem.setProjectionMatrix(
         new Matrix4f().setOrtho(0.0F, window.getFramebufferWidth(), window.getFramebufferHeight(), 0.0F, -1000.0F, 1000.0F), ProjectionType.ORTHOGRAPHIC
      );
      RenderSystem.disableDepthTest();
      RenderSystem.disableCull();
      RenderSystem.defaultBlendFunc();
      this.colorStack.begin();
      ScissorStack.update2();
   }

   public void end() {
      TextShader.update2();

      while (this.clips > 0) {
         this.endScissor();
      }

      RenderSystem.getModelViewStack().popMatrix();
      RenderSystem.setProjectionMatrix(this.projection, this.projectionType);
      if (this.depth) {
         RenderSystem.enableDepthTest();
      } else {
         RenderSystem.disableDepthTest();
      }

      if (this.cull) {
         RenderSystem.enableCull();
      } else {
         RenderSystem.disableCull();
      }

      RenderSystem.defaultBlendFunc();
      if (this.blend) {
         RenderSystem.enableBlend();
      } else {
         RenderSystem.disableBlend();
      }

      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   public void beginScissor(float x, float y, float w, float h) {
      ScissorStack.onFloatFloatFloatFloat(w, h, y, x);
      this.clips++;
   }

   public void endScissor() {
      if (this.clips > 0) {
         ScissorStack.update();
         this.clips--;
      }
   }

   public int bindTexture(int id) {
      return id;
   }

   public ColorStack colorStack() {
      return this.colorStack;
   }

   public ScissorBounds lastBounds() {
      return this.lastBounds;
   }

   public float transformX(MatrixStack m, float x) {
      return x + m.peek().getPositionMatrix().m30();
   }

   public float transformY(MatrixStack m, float y) {
      return y + m.peek().getPositionMatrix().m31();
   }

   public void rectangle(Matrix4f m, float x, float y, float w, float h, int color) {
      this.roundedRectangle(m, x, y, w, h, 0.0F, 0, 0, 0, color);
   }

   public void roundedRectangle(Matrix4f m, float x, float y, float w, float h, float r1, float r2, float r3, float r4, int color) {
      this.lastBounds.setGui(x, y, w, h);
      ShapeShader.rect(m, x, y, w, h, r1, 0.0F, 0, color);
   }

   public void roundedRectangle(Matrix4f m, float x, float y, float w, float h, float r, float edge, int border, int fill) {
      this.lastBounds.setGui(x, y, w, h);
      ShapeShader.rect(m, x, y, w, h, r, edge, border, fill);
   }

   public void roundedRectangle(Matrix4f m, float x, float y, float w, float h, float a, float b, float c, float d, float edge, int border, int fill) {
      this.roundedRectangle(m, x, y, w, h, a, edge, border, fill);
   }

   public void roundedRectangle(Matrix4f m, float x, float y, float w, float h, float r, int a, int b, int c, int d) {
      this.roundedRectangle(m, x, y, w, h, r, r, r, r, a);
   }

   public void roundedRectangle(Matrix4f m, float x, float y, float w, float h, float r, float edge, int a, int b, int c, int d, int e, int f, int g, int i) {
      this.roundedRectangle(m, x, y, w, h, r, edge, a, e);
   }

   public void radialRoundedRectangle(Matrix4f m, float x, float y, float w, float h, float r, int a, int b) {
      this.roundedRectangle(m, x, y, w, h, r, r, r, r, a);
   }

   public void roundedBlur(Matrix4f m, float x, float y, float w, float h, float a, float b, float c, float d, int color, int id) {
      this.roundedTexture(m, x, y, w, h, a, id, color);
   }

   public void texture(Matrix4f m, float x, float y, float w, float h, int id, int color) {
      this.texture(m, x, y, w, h, 0.0F, 0.0F, 1.0F, 1.0F, id, color);
   }

   public void texture(Matrix4f m, float x, float y, float w, float h, float u0, float v0, float u1, float v1, int id, int color) {
      RoundedTextureShader.texture(m, id, x, y, w, h, 0.0F, u0, v0, u1, v1, color);
   }

   public void roundedTexture(Matrix4f m, float x, float y, float w, float h, float r, int id, int color) {
      RoundedTextureShader.texture(m, id, x, y, w, h, r, 0.0F, 0.0F, 1.0F, 1.0F, color);
   }

   public void circle(Matrix4f m, float x, float y, float size, int color) {
      this.roundedRectangle(m, x - size, y - size, size * 2.0F, size * 2.0F, size, size, size, size, color);
   }

   public void circle(Matrix4f m, float x, float y, float size, float edge, int border, int fill) {
      this.roundedRectangle(m, x - size, y - size, size * 2.0F, size * 2.0F, size, edge, border, fill);
   }

   public void msdfFont(Matrix4f m, MsdfFont font, String text, float x, float y, float size, float weight, int color) {
      SystemFonts.draw(m, font.name(), text, x, y, size, color);
   }

   public void msdfFontWithHorizontalGradient(Matrix4f m, MsdfFont font, String text, float x, float y, float size, float weight, int a, int b) {
      this.msdfFont(m, font, text, x, y, size, weight, a);
   }

   public void textureMsdf(Matrix4f m, float x, float y, float w, float h, float u0, float v0, float u1, float v1, int id, int color) {
      this.texture(m, x, y, w, h, u0, v0, u1, v1, id, color);
   }

   public void textureMsdf(Matrix4f m, float x, float y, float w, float h, float u0, float v0, float u1, float v1, int id, int a, int b, int c, int d) {
      this.texture(m, x, y, w, h, u0, v0, u1, v1, id, a);
   }
}
