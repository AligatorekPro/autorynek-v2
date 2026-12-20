package aethereal.ui.setting;

import aethereal.event.EventCallback;
import aethereal.event.LanguageChangeEvent;
import aethereal.math.Easings;
import aethereal.model.CursorMoveInput;
import aethereal.model.InputEventContext;
import aethereal.model.LayoutScaleContext;
import aethereal.model.MouseButtonInput;
import aethereal.model.Translation;
import aethereal.model.WidgetBounds;
import aethereal.render.AnimatedFloat;
import aethereal.render.ColorStack;
import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import aethereal.render.HighlightAnimation;
import aethereal.render.MsdfFont;
import aethereal.render.ToggleAnimator;
import aethereal.type.MouseButtonAction;
import aethereal.type.SettingUnit;
import aethereal.ui.ModuleFrame;
import aethereal.util.MathUtil;
import aethereal.util.StringUtil;
import aethereal.util.WeightedEngine;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;



public class SliderSettingElement extends ModuleFrame {
   public static final float p = 3.0F;
   public static final float q = 12.0F;
   public static final int titleFontSize = 15;
   public static final int descFontSize = 13;
   public static final float r = 3.0F;
   public static final float s = 7.0F;
   public static final float t = 1.5F;
   public static final float u = 2.0F;
   public final Translation name;
   public final Translation description;
   public final SettingUnit unit;
   public final float v;
   public final float z;
   public final float A;
   public float currentValue;
   public Supplier<Float> valueSupplier;
   public Supplier<Boolean> visibleCondition;
   public Consumer<Float> changeConsumer;
   public float B;
   public final MsdfFont titleFont = Fonts.INTER_MEDIUM.get();
   public final MsdfFont descFont = Fonts.INTER_MEDIUM.get();
   public final AnimatedFloat valueAnimation = new AnimatedFloat(140, Easings.LINEAR);
   public final HighlightAnimation highlightAnimation = new HighlightAnimation(300, Easings.EASE_IN_OUT_CUBIC);
   public String wrappedDescription = null;
   public boolean dragging = false;
   public final WidgetBounds trackBounds = new WidgetBounds(0.0F, 0.0F, 0.0F, 0.0F);
   public final WidgetBounds interactionBounds = new WidgetBounds(0.0F, 0.0F, 0.0F, 0.0F);
   public final ToggleAnimator hoverAnimator = new ToggleAnimator(200, Easings.EASE_IN_OUT_CUBIC);
   public boolean descriptionDirty = true;
   public float lastLayoutWidth = -1.0F;
   public String lastDescription = null;
   public float descriptionHeight = 0.0F;
   public final EventCallback<LanguageChangeEvent> languageChangeCallback = class226Var -> {
      this.descriptionDirty = true;
      this.lastLayoutWidth = -1.0F;
      this.lastDescription = null;
   };

   public SliderSettingElement(Translation class254Var, Translation class254Var2, SettingUnit class614Var, float f, float f2, float f3) {
      this.name = class254Var;
      this.description = class254Var2;
      this.unit = class614Var;
      this.v = f;
      this.z = f2;
      this.A = f3;
   }

   @Override
   public void highlight() {
      this.highlightAnimation.trigger();
   }

   @Override
   public void clearHighlight() {
      this.highlightAnimation.clearHighlight();
   }

   @Override
   public void draw(DrawCtx class699Var, float f, float f2) {
      this.updateDescription(f);
      ColorStack colors = class699Var.colorStack();
      String value = this.currentValue % 1.0F == 0.0F ? String.valueOf((int)this.currentValue) : String.format(Locale.ROOT, "%.2f", this.currentValue);
      String suffix = this.unit.format(this.currentValue);
      if (!suffix.isBlank()) {
         value = value + " " + suffix;
      }

      float badge = Math.max(34.0F, this.titleFont.getWidth(value, 14.0F) + 18.0F);
      String label = this.name.effective();

      while (label.length() > 3 && this.titleFont.getWidth(label, 15.0F) > f - badge - 20.0F) {
         label = label.substring(0, label.length() - 4) + "...";
      }

      class699Var.text(this.titleFont, label, 15, this.x(), this.y() + 3.0F, colors.computeColor(-2236963));
      class699Var.fillRoundedRect(this.x() + f - badge, this.y(), badge, 24.0F, 6.0F, colors.computeColor(-15987700));
      class699Var.text(
         this.titleFont,
         value,
         14,
         this.x() + f - badge + (badge - this.titleFont.getWidth(value, 14.0F)) / 2.0F,
         this.y() + 4.0F,
         colors.computeColor(-1118482)
      );
      float trackY = this.y() + this.titleFont.getHeight(15.0F) + 22.0F;
      if (this.wrappedDescription != null) {
         class699Var.text(this.descFont, this.wrappedDescription, 13, this.x(), this.y() + 26.0F, colors.computeColor(-6710887));
         trackY += this.descriptionHeight + 8.0F;
      }

      this.trackBounds.withPosition(this.x() + 8.0F, trackY).withSize(Math.max(1.0F, f - 16.0F), 4.0F);
      this.interactionBounds.withPosition(this.x(), trackY - 12.0F).withSize(f, 28.0F);
      float fraction = MathUtil.clamp((this.valueAnimation.animatedValue() - this.z) / (this.v - this.z), 0.0F, 1.0F);
      float thumbX = this.trackBounds.x() + fraction * this.trackBounds.width();
      float thumbY = trackY + 2.0F;
      class699Var.fillRoundedRect(this.trackBounds.x(), trackY, this.trackBounds.width(), 4.0F, 2.0F, colors.computeColor(-14408668));
      class699Var.fillRoundedRect(this.trackBounds.x(), trackY, this.trackBounds.width() * fraction, 4.0F, 2.0F, colors.computeColor(-2171170));
      class699Var.circle(thumbX, thumbY, 6.0F + this.hoverAnimator.smoothAnimation(), colors.computeColor(-1118482));
   }

   @Override
   public void layout(LayoutScaleContext class698Var) {
   }

   @Override
   public boolean handleInput(InputEventContext class688Var, boolean z) {
      if (super.handleInput(class688Var, z)) {
         return true;
      }

      if (z) {
         return false;
      }

      if (class688Var.inputEvent() instanceof MouseButtonInput class693Var) {
         if (class693Var.button() != 0) {
            return false;
         }

         MouseButtonAction class706VarAction = class693Var.action();
         if (class706VarAction.press()
            && class688Var.inArea(this.interactionBounds.x(), this.interactionBounds.y(), this.interactionBounds.width(), this.interactionBounds.height())) {
            this.dragging = true;
            float fMethod002 = this.roundToStep(
               this.positionToValue(this.z, this.v, this.trackBounds.x(), this.trackBounds.width(), class688Var.logicalMousePosition().x()), this.A
            );
            if (fMethod002 == this.currentValue) {
               return true;
            }

            this.currentValue = fMethod002;
            if (this.changeConsumer == null) {
               return true;
            }

            this.changeConsumer.accept(this.currentValue);
            return true;
         } else if (class706VarAction.release() && this.dragging) {
            this.dragging = false;
            return true;
         } else {
            return false;
         }
      } else {
         if (!(class688Var.inputEvent() instanceof CursorMoveInput)) {
            return false;
         }

         if (this.dragging) {
            float fMethod001 = this.roundToStep(
               this.positionToValue(this.z, this.v, this.trackBounds.x(), this.trackBounds.width(), class688Var.logicalMousePosition().x()), this.A
            );
            if (fMethod001 != this.currentValue) {
               this.currentValue = fMethod001;
               if (this.changeConsumer != null) {
                  this.changeConsumer.accept(this.currentValue);
               }
            }
         }

         boolean z2 = class688Var.inArea(
               this.interactionBounds.x(), this.interactionBounds.y(), this.interactionBounds.width(), this.interactionBounds.height()
            )
            || this.dragging;
         this.hoverAnimator.state(z2);
         return z2;
      }
   }

   @Override
   public void animation(WeightedEngine class141Var) {
      if (this.valueSupplier != null) {
         Float f = this.valueSupplier.get();
         if (Math.abs(f - this.B) > 1.0E-6F) {
            this.currentValue = f;
            this.B = f;
         }
      }

      if (this.visibleCondition != null) {
         this.visible(this.visibleCondition.get());
      }

      this.highlightAnimation.animate(class141Var);
      this.valueAnimation.destination(this.currentValue);
      this.valueAnimation.animate(class141Var);
      this.hoverAnimator.animate(class141Var);
      super.animation(class141Var);
   }

   @Override
   public void handleClose() {
      this.dragging = false;
      super.handleClose();
   }

   @Override
   public float height() {
      return this.titleFont.getHeight(15.0F) + 40.0F + (this.wrappedDescription == null ? 0.0F : this.descriptionHeight + 8.0F);
   }

   public void updateDescription(float f) {
      if (this.description != null && this.description.effective() != null && !this.description.effective().equals("null")) {
         String strEffective = this.description.effective();
         if (this.descriptionDirty || f != this.lastLayoutWidth || strEffective == null || !strEffective.equals(this.lastDescription)) {
            if (strEffective == null) {
               strEffective = "";
            }

            this.wrappedDescription = StringUtil.formatTextToFitWidth(strEffective, f, this.descFont, 13);
            this.descriptionHeight = this.descFont.getHeightWithLineBreaks(this.wrappedDescription, 13);
            this.lastLayoutWidth = f;
            this.lastDescription = strEffective;
            this.descriptionDirty = false;
         }
      } else {
         this.wrappedDescription = null;
         this.descriptionHeight = 0.0F;
         this.descriptionDirty = false;
         this.lastLayoutWidth = f;
         this.lastDescription = null;
      }
   }

   public float positionToValue(float f, float f2, float f3, float f4, double d) {
      return Math.clamp((float)((d - f3) / f4), 0.0F, 1.0F) * (f2 - f) + f;
   }

   public float roundToStep(float f, float f2) {
      return MathUtil.clamp(Math.round(f / f2) * f2, this.z, this.v);
   }

   public Translation name() {
      return this.name;
   }

   public SliderSettingElement currentValueSupplier(Supplier<Float> supplier) {
      this.valueSupplier = supplier;
      return this;
   }

   public SliderSettingElement visibleSupplier(Supplier<Boolean> supplier) {
      this.visibleCondition = supplier;
      return this;
   }

   public SliderSettingElement onValueChanged(Consumer<Float> consumer) {
      this.changeConsumer = consumer;
      return this;
   }
}
