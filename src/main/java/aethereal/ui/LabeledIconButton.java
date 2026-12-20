package aethereal.ui;

import aethereal.model.InputEventContext;
import aethereal.model.LayoutScaleContext;
import aethereal.model.Translation;
import aethereal.render.ColorStack;
import aethereal.render.DrawCtx;
import aethereal.render.MsdfFont;
import aethereal.util.WeightedEngine;
import pl.bkubiak.bkrynek.client.gui.cloud.CloudMotion;
import pl.bkubiak.bkrynek.system.render.UiIcons;



public class LabeledIconButton extends AbstractWidget {
   public final MsdfFont font;
   public final float cornerRadius;
   public final float paddingX;
   public final float paddingY;
   public final int iconSize;
   public final Translation label;
   public final ClickableBehavior clickBehavior = new ClickableBehavior();
   public final int textSize = 13;
   public String systemIcon = "plus";
   public boolean navigation;
   public boolean selected;
   public boolean primary;
   public boolean segment;
   public boolean iconOnly;
   private final CloudMotion active = new CloudMotion(0.0F, 0.18F);

   public LabeledIconButton(Translation class254Var, Runnable runnable, MsdfFont class161Var, float f, float f2, float f3, int i) {
      this.label = class254Var;
      this.font = class161Var;
      this.cornerRadius = f;
      this.paddingX = f2;
      this.paddingY = f3;
      this.iconSize = i;
      this.clickBehavior.clickCallback(() -> {
         if (runnable != null) {
            runnable.run();
         }
      });
   }

   @Override
   public void render(DrawCtx class699Var) {
      ColorStack c = class699Var.colorStack();
      float hover = this.active.value();
      int bg = this.primary ? c.interpolate(-1644826, -1, hover) : c.interpolate(this.navigation ? 0 : -15527149, -14342875, hover);
      if (!this.navigation) {
         class699Var.fillRoundedRect(this.x(), this.y(), this.width(), this.height(), 9.0F, c.computeColor(bg));
      }

      int fg = c.computeColor(this.primary ? -15658735 : (this.selected ? -657931 : -5000269));
      float size = this.navigation ? 20.0F : 16.0F;
      if (!this.segment) {
         UiIcons.draw(
            class699Var, this.systemIcon, this.x() + (this.iconOnly ? (this.width() - size) / 2.0F : 14.0F), this.y() + (this.height() - size) / 2.0F, size, fg
         );
      }

      if (!this.iconOnly) {
         class699Var.text(
            this.font,
            this.label.effective(),
            this.navigation ? 15 : 13,
            this.x() + (this.segment ? 12 : (this.navigation ? 46 : 36)),
            this.y() + (this.height() - 15.0F) / 2.0F,
            fg
         );
      }
   }

   @Override
   public boolean handleInput(InputEventContext class688Var, boolean z) {
      return this.clickBehavior.handleInput(class688Var, z);
   }

   @Override
   public void layout(LayoutScaleContext class698Var) {
      this.setSize(
         this.navigation
            ? 192.0F
            : (!this.iconOnly && !this.label.effective().isEmpty() ? this.font.getWidth(this.label.effective(), 13.0F) + (this.segment ? 24 : 48) : 36.0F),
         this.navigation ? 44.0F : 36.0F
      );
      this.clickBehavior.setDimensions(this.x(), this.y(), this.width(), this.height());
   }

   @Override
   public void animation(WeightedEngine class141Var) {
      this.clickBehavior.animate(class141Var);
      this.active.target(this.selected ? 1.0F : this.clickBehavior.hoverAnimation().smoothAnimation() * 0.82F);
      this.active.update(class141Var.weight());
   }
}
