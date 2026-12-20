package pl.bkubiak.bkrynek.client.gui.cloud;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gl.Defines;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import pl.bkubiak.bkrynek.system.render.TextShader;



public final class CloudShapes {
   private static final ShaderProgramKey KEY = new ShaderProgramKey(Identifier.of("bkrynek", "core/cloud_sdf"), VertexFormats.POSITION_TEXTURE_COLOR, Defines.EMPTY);

   private CloudShapes() {
   }

   public static void rect(Matrix4f matrix, float x, float y, float w, float h, float radius, float borderWidth, int border, int fill) {
      draw(matrix, x, y, w, h, radius, borderWidth, border, fill, 0, 0.0F);
   }

   public static void draw(
      Matrix4f matrix, float x, float y, float w, float h, float radius, float borderWidth, int border, int fill, int shadow, float softness
   ) {
      if (!(w <= 0.0F) && !(h <= 0.0F)) {
         TextShader.update2();
         boolean depth = GL11.glIsEnabled(2929);
         boolean cull = GL11.glIsEnabled(2884);
         boolean blend = GL11.glIsEnabled(3042);

         try {
            ShaderProgram shader = RenderSystem.setShader(KEY);
            if (shader == null) {
               throw new IllegalStateException("Missing AK Rynek Cloud SDF shader");
            }

            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.enableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.disableCull();
            RenderSystem.blendFuncSeparate(1, 771, 1, 771);
            shader.getUniform("RectSize").set(w / 2.0F, h / 2.0F);
            shader.getUniform("Params").set(Math.min(radius, Math.min(w, h) / 2.0F), borderWidth, softness, 0.0F);
            color(shader, "BorderColor", borderWidth > 0.0F ? border : 0);
            color(shader, "ShadowColor", shadow);
            float pad = softness + 1.0F;
            float cx = x + w / 2.0F;
            float cy = y + h / 2.0F;
            BufferBuilder b = Tessellator.getInstance().begin(DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            vertex(b, matrix, x - pad, y - pad, cx, cy, fill);
            vertex(b, matrix, x - pad, y + h + pad, cx, cy, fill);
            vertex(b, matrix, x + w + pad, y + h + pad, cx, cy, fill);
            vertex(b, matrix, x + w + pad, y - pad, cx, cy, fill);
            BufferRenderer.drawWithGlobalProgram(b.end());
         } finally {
            RenderSystem.defaultBlendFunc();
            if (depth) {
               RenderSystem.enableDepthTest();
            } else {
               RenderSystem.disableDepthTest();
            }

            if (cull) {
               RenderSystem.enableCull();
            } else {
               RenderSystem.disableCull();
            }

            if (blend) {
               RenderSystem.enableBlend();
            } else {
               RenderSystem.disableBlend();
            }
         }
      }
   }

   private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, float cx, float cy, int c) {
      b.vertex(m, x, y, 0.0F).texture(x - cx, y - cy).color(c);
   }

   private static void color(ShaderProgram s, String name, int c) {
      s.getUniform(name).set((c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F, (c >>> 24) / 255.0F);
   }
}
