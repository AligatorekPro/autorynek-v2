package aethereal.ui;

import aethereal.model.CursorMoveInput;
import aethereal.model.InputEventContext;
import aethereal.model.MouseButtonInput;
import aethereal.model.Translation;
import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import aethereal.ui.setting.TextFieldSettingElement;
import java.awt.Color;
import java.util.Locale;
import org.joml.Matrix4f;
import pl.bkubiak.bkrynek.client.gui.RynekUiContext;
import pl.bkubiak.bkrynek.system.render.ShapeShader;



public final class MarketColorPicker {
   public final TextFieldSettingElement hex;
   private float hue;
   private float saturation;
   private float brightness;
   private float x;
   private float y;
   private int alpha;
   private int drag;
   private boolean valid = true;

   public MarketColorPicker(String initial) {
      int argb = parse(initial);
      this.alpha = argb >>> 24;
      this.setRgb(argb);
      this.hex = new TextFieldSettingElement(Translation.clearText("Kolor HEX"), null, Translation.clearText("#RRGGBB"), false, 7, false, () -> this.rgbHex());
      this.hex.fullWidth = true;
      this.hex.onChange(value -> {
         try {
            if (!value.matches("#[0-9a-fA-F]{6}")) {
               throw new IllegalArgumentException();
            }

            this.setRgb(parse(value));
            this.valid = true;
         } catch (Exception e) {
            this.valid = false;
         }
      });
   }

   private static int parse(String value) {
      String v = value.replace("#", "");
      return (int)Long.parseLong(v, 16) | (v.length() == 6 ? -16777216 : 0);
   }

   private void setRgb(int value) {
      float[] hsv = Color.RGBtoHSB(value >> 16 & 0xFF, value >> 8 & 0xFF, value & 0xFF, null);
      this.hue = hsv[0];
      this.saturation = hsv[1];
      this.brightness = hsv[2];
   }

   private int rgb() {
      return Color.HSBtoRGB(this.hue, this.saturation, this.brightness);
   }

   private String rgbHex() {
      return String.format(Locale.ROOT, "#%06X", this.rgb() & 16777215);
   }

   public String value() {
      if (!this.valid) {
         throw new IllegalArgumentException("Wpisz kolor w formacie #RRGGBB");
      } else {
         return String.format(Locale.ROOT, "#%08X", this.alpha << 24 | this.rgb() & 16777215);
      }
   }

   public void draw(DrawCtx d, float x, float y) {
      this.x = x;
      this.y = y;
      float scale = d.layoutContext().scaleFactor();
      Matrix4f m = new Matrix4f();
      float a = d.colorStack().alphaMultiplier();
      ShapeShader.onFloatMatrix4fFloatFloatFloatFloatFloatInt(
         a, m, 160.0F * scale, 7.0F * scale, x * scale, 372.0F * scale, y * scale, Color.HSBtoRGB(this.hue, 1.0F, 1.0F)
      );
      ShapeShader.onFloatFloatMatrix4fFloatFloatFloatFloat(16.0F * scale, (y + 188.0F) * scale, m, 6.0F * scale, x * scale, 372.0F * scale, a);
      d.circle(x + this.saturation * 372.0F, y + (1.0F - this.brightness) * 160.0F, 6.0F, d.colorStack().computeColor(-15658735));
      d.circle(x + this.saturation * 372.0F, y + (1.0F - this.brightness) * 160.0F, 4.0F, d.colorStack().computeColor(-1));
      d.fillOutlinedRoundedRect(
         x + this.hue * 372.0F - 3.0F, y + 185.0F, 6.0F, 22.0F, 3.0F, 1.0F, d.colorStack().computeColor(-1), d.colorStack().computeColor(-15658735)
      );
      d.text(Fonts.INTER_MEDIUM.get(), "Barwa", 13, x, y + 168.0F, d.colorStack().computeColor(-4473925));
      this.hex.setPosition(x, y + 222.0F);
      this.hex.draw(d, 300.0F, 1.0F);
      this.hex.layout(d.layoutContext());
      this.hex.animation(RynekUiContext.get().timing);
      d.fillRoundedRect(x + 320.0F, y + 252.0F, 52.0F, 36.0F, 6.0F, d.colorStack().computeColor(this.rgb()));
      if (!this.valid) {
         d.text(Fonts.INTER_MEDIUM.get(), "Wpisz # i 6 cyfr szesnastkowych", 12, x, y + 295.0F, d.colorStack().computeColor(-2236963));
      }
   }

   public boolean handleInput(InputEventContext e) {
      float mx = e.logicalMousePosition().x();
      float my = e.logicalMousePosition().y();
      if (e.inputEvent() instanceof MouseButtonInput mouse && mouse.button() == 0) {
         if (mouse.action().release()) {
            boolean consumed = this.drag != 0;
            this.drag = 0;
            return consumed;
         }

         if (mouse.action().press()) {
            if (e.inArea(this.x, this.y, 372.0F, 160.0F)) {
               this.drag = 1;
            } else if (e.inArea(this.x, this.y + 182.0F, 372.0F, 28.0F)) {
               this.drag = 2;
            }

            if (this.drag != 0) {
               this.hex.inputField.focused(false);
               this.update(mx, my);
               return true;
            }
         }
      }

      if (e.inputEvent() instanceof CursorMoveInput && this.drag != 0) {
         this.update(mx, my);
         return true;
      } else {
         return this.hex.handleInput(e, false);
      }
   }

   private void update(float mx, float my) {
      if (this.drag == 1) {
         this.saturation = Math.clamp((mx - this.x) / 372.0F, 0.0F, 1.0F);
         this.brightness = 1.0F - Math.clamp((my - this.y) / 160.0F, 0.0F, 1.0F);
      } else {
         this.hue = Math.clamp((mx - this.x) / 372.0F, 0.0F, 1.0F);
      }

      this.valid = true;
      this.hex.inputField.clearText();
      this.hex.inputField.append(this.rgbHex());
      this.hex.inputField.cursorIndex = 7;
      this.valid = true;
   }
}
