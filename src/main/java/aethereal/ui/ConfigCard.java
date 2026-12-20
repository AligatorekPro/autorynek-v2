package aethereal.ui;

import aethereal.math.Easings;
import aethereal.model.InputEventContext;
import aethereal.model.LayoutScaleContext;
import aethereal.render.ColorStack;
import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import aethereal.render.ToggleAnimator;
import aethereal.util.WeightedEngine;
import pl.bkubiak.bkrynek.system.render.UiIcons;



public final class ConfigCard extends AbstractWidget {
   public final ClickableBehavior clickable = new ClickableBehavior();
   private final ToggleAnimator select = new ToggleAnimator(150, Easings.EASE_IN_OUT_CUBIC);
   public String name;
   public String description;
   public boolean selected;
   public boolean showFolder = true;

   public ConfigCard(String name, String description, Runnable action) {
      this.name = name;
      this.description = description;
      this.clickable.clickCallback(action);
   }

   @Override
   public void layout(LayoutScaleContext l) {
      this.clickable.setDimensions(this.x(), this.y(), this.width(), this.height());
   }

   @Override
   public void animation(WeightedEngine e) {
      this.select.state(this.selected);
      this.select.animate(e);
      this.clickable.animate(e);
   }

   @Override
   public boolean handleInput(InputEventContext e, boolean blocked) {
      return this.clickable.handleInput(e, blocked);
   }

   @Override
   public void render(DrawCtx d) {
      ColorStack c = d.colorStack();
      float t = Math.max(this.select.smoothAnimation(), this.clickable.hoverAnimation().smoothAnimation() * 0.5F);
      d.fillRoundedRect(this.x(), this.y(), this.width(), this.height(), 11.0F, c.computeColor(c.interpolate(-15987700, -14671840, t)));
      if (this.selected) {
         d.fillRoundedRect(this.x() + 1.0F, this.y() + 18.0F, 3.0F, this.height() - 36.0F, 1.5F, c.computeColor(-1118482));
      }

      d.fillRoundedRect(this.x() + 12.0F, this.y() + 14.0F, 36.0F, 36.0F, 9.0F, c.computeColor(-15724528, 255));
      if (this.showFolder) {
         UiIcons.draw(d, "folder_fill", this.x() + 22.0F, this.y() + 24.0F, 16.0F, c.computeColor(-2236963, 255));
      }

      d.text(
         Fonts.INTER_MEDIUM.get(), this.fit(this.description, this.width() - 76.0F, 10), 10, this.x() + 60.0F, this.y() + 15.0F, c.computeColor(-6710887, 255)
      );
      d.text(Fonts.INTER_SEMIBOLD.get(), this.fit(this.name, this.width() - 76.0F, 13), 13, this.x() + 60.0F, this.y() + 32.0F, c.computeColor(-1118482, 255));
   }

   private String fit(String text, float width, int size) {
      while (text.length() > 3 && Fonts.INTER_MEDIUM.get().getWidth(text, size) > width) {
         text = text.substring(0, Math.max(0, text.length() - 4)) + "...";
      }

      return text;
   }
}
