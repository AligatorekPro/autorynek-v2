package aethereal.ui.setting;

import aethereal.event.EventCallback;
import aethereal.event.LanguageChangeEvent;
import aethereal.math.Easings;
import aethereal.model.InputEventContext;
import aethereal.model.LayoutScaleContext;
import aethereal.model.Translation;
import aethereal.model.WidgetBounds;
import aethereal.render.ColorStack;
import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import aethereal.render.HighlightAnimation;
import aethereal.render.MsdfFont;
import aethereal.render.ThemePalette;
import aethereal.ui.ModuleFrame;
import aethereal.ui.TextInputField;
import aethereal.util.DrawEngine;
import aethereal.util.StringUtil;
import aethereal.util.WeightedEngine;
import java.util.function.Consumer;
import java.util.function.Supplier;
import pl.bkubiak.bkrynek.system.render.UiIcons;



public class TextFieldSettingElement extends ModuleFrame {
   public static final int nameFontSize = 14;
   public static final int descriptionFontSize = 13;
   public static final int inputFontSize = 14;
   public static final float T = 3.0F;
   public static final float U = 12.0F;
   public static final float V = 36.0F;
   public static final float W = 110.0F;
   public boolean fullWidth;
   public final Translation name;
   public final Translation placeholder;
   public final Translation description;
   public final boolean masked;
   public Consumer<String> changeCallback;
   public Supplier<Boolean> visibilitySupplier;
   public final MsdfFont nameFont = Fonts.INTER_MEDIUM.get();
   public final MsdfFont textFont = Fonts.INTER_MEDIUM.get();
   public final TextInputField inputField = new TextInputField(this.textFont, 14);
   public final HighlightAnimation highlightAnimation = new HighlightAnimation(300, Easings.EASE_IN_OUT_CUBIC);
   public final WidgetBounds inputBounds = new WidgetBounds(0.0F, 0.0F, 0.0F, 0.0F);
   public float scaleFactor = 1.0F;
   public String wrappedDescription = null;
   public boolean descriptionDirty = true;
   public float lastWrapWidth = -1.0F;
   public String lastDescription = null;
   public float descriptionHeight = 0.0F;
   public final EventCallback<LanguageChangeEvent> languageChangeCallback = class226Var -> {
      this.descriptionDirty = true;
      this.lastWrapWidth = -1.0F;
      this.lastDescription = null;
   };

   public TextFieldSettingElement(
      Translation class254Var, Translation class254Var2, Translation class254Var3, boolean z, int i, boolean z2, Supplier<String> supplier
   ) {
      this.name = class254Var;
      this.placeholder = class254Var3;
      this.description = class254Var2;
      this.masked = z2;
      if (supplier != null) {
         this.inputField.append(supplier.get());
      }

      this.inputField.numbersOnly(z);
      if (i != -1) {
         this.inputField.maxLength(i);
      }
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
      ThemePalette class764VarPalette = class699Var.theme().palette();
      DrawEngine class154VarDrawEngine = class699Var.drawEngine();
      ColorStack class115VarColorStack = class154VarDrawEngine.colorStack();
      float fY = this.y();
      float fValue = this.highlightAnimation.value();
      int iInterpolate = class115VarColorStack.interpolate(
         class115VarColorStack.computeColor(class764VarPalette.text().tone(200).argb()),
         class115VarColorStack.computeColor(class764VarPalette.text().tone(50).argb()),
         fValue
      );
      int iComputeColor = class115VarColorStack.computeColor(class764VarPalette.surfaceBackground().tone(600).argb());
      int iComputeColor2 = class115VarColorStack.computeColor(class764VarPalette.surfaceOutline().tone(400).argb());
      int iComputeColor3 = class115VarColorStack.computeColor(class764VarPalette.text().tone(300).argb());
      int iComputeColor4 = class115VarColorStack.computeColor(class764VarPalette.text().tone(500).argb());
      int iInterpolate2 = class115VarColorStack.interpolate(
         iComputeColor, class115VarColorStack.computeColor(class764VarPalette.surfaceBackground().tone(500).argb()), this.inputField.hoverAnimation()
      );
      int iInterpolate3 = class115VarColorStack.interpolate(
         iComputeColor2, class115VarColorStack.computeColor(class764VarPalette.surfaceOutline().tone(300).argb()), this.inputField.hoverAnimation()
      );
      String strText = !this.inputField.focused() && this.masked ? "*".repeat(this.inputField.text().length()) : this.inputField.text();
      if (this.placeholder != null && strText.isEmpty() && !this.inputField.focused()) {
         iComputeColor3 = class115VarColorStack.computeColor(class764VarPalette.text().tone(600).argb());
      }

      String strEffective;
      if (strText.isEmpty() && !this.inputField.focused()) {
         strEffective = this.placeholder != null ? this.placeholder.effective() : "";
      } else {
         strEffective = strText;
      }

      String str = strEffective;
      if (this.inputField.focused()) {
         class699Var.window().interceptKeyboard(true);
      }

      float fTextWidthPhysical = class699Var.textWidthPhysical(this.nameFont, this.name.effective(), 14);
      float f3 = f - 110.0F - 12.0F;
      if (!this.fullWidth && this.wrappedDescription == null && !(fTextWidthPhysical >= f3)) {
         this.inputBounds.withPosition(this.x() + f - 110.0F, this.y()).withSize(110.0F, 36.0F);
         class699Var.text(
            this.nameFont,
            this.name.effective(),
            14,
            this.x(),
            this.inputBounds.y() + this.inputBounds.height() / 2.0F - this.nameFont.getHeight(14.0F) / 2.0F,
            iInterpolate
         );
      } else {
         class699Var.text(this.nameFont, this.name.effective(), 14, this.x(), fY, iInterpolate);
         if (this.wrappedDescription != null) {
            fY += this.nameFont.getHeight(14.0F) + 3.0F;
            class699Var.text(
               this.textFont,
               this.wrappedDescription,
               13,
               this.x(),
               fY,
               class115VarColorStack.interpolate(
                  class115VarColorStack.computeColor(class764VarPalette.text().tone(500).argb()),
                  class115VarColorStack.computeColor(class764VarPalette.text().tone(300).argb()),
                  fValue
               )
            );
         }

         this.inputBounds
            .withPosition(
               this.x(),
               fY
                  + (this.description != null ? this.descriptionHeight : (this.name.effective().isEmpty() ? 0.0F : this.nameFont.getHeight(14.0F)))
                  + (this.name.effective().isEmpty() ? 0.0F : 12.0F)
            )
            .withSize(f, 36.0F);
      }

      float fX = this.inputBounds.x() + 8.0F;
      float fY2 = this.inputBounds.y() + this.inputBounds.height() / 2.0F;
      class699Var.fillOutlinedRoundedRect(
         this.inputBounds.x(),
         this.inputBounds.y(),
         this.inputBounds.width(),
         this.inputBounds.height(),
         9.0F,
         this.inputField.focused() ? 1.0F : 0.0F,
         class115VarColorStack.computeColor(-7829368),
         class115VarColorStack.computeColor(-15395563)
      );
      UiIcons.draw(class699Var, this.name.effective().isEmpty() ? "search" : "pencil", fX, fY2 - 7.0F, 14.0F, iComputeColor4);
      float fWidth = this.inputBounds.x() + 30.0F - this.inputField.viewportOffset();
      LayoutScaleContext scale = class699Var.layoutContext();
      class154VarDrawEngine.beginScissor(
         scale.toPhysical(this.inputBounds.x() + 28.0F),
         scale.toPhysical(this.inputBounds.y()),
         scale.toPhysical(this.inputBounds.width() - 36.0F),
         scale.toPhysical(this.inputBounds.height())
      );
      float height = this.textFont.getHeight(14.0F);
      if (this.inputField.hasSelection()) {
         int iSelMin = this.inputField.selMin();
         int iSelMax = this.inputField.selMax();
         float fTextWidthPhysical2 = fWidth + class699Var.textWidthPhysical(this.textFont, str.substring(0, iSelMin), 14);
         class699Var.fillRoundedRect(
            fTextWidthPhysical2,
            fY2 - height / 2.0F - 1.0F,
            fWidth + class699Var.textWidthPhysical(this.textFont, str.substring(0, iSelMax), 14) + 1.0F - fTextWidthPhysical2,
            height + 2.0F,
            4.0F,
            class115VarColorStack.computeColor(class764VarPalette.accent().argb(), 128)
         );
      }

      class699Var.text(this.textFont, str, 14, fWidth, fY2 - height / 2.0F, iComputeColor3);
      if (this.inputField.isCursorVisible() && !this.inputField.hasSelection()) {
         class699Var.fillRect(
            fWidth + class699Var.textWidthPhysical(this.textFont, str.substring(0, this.inputField.cursorIndex()), 14),
            fY2 - height / 2.0F,
            1.0F,
            height,
            class115VarColorStack.computeColor(-1118482)
         );
      }

      class154VarDrawEngine.endScissor();
      this.inputField.changeText(str2 -> {
         if (this.changeCallback != null) {
            this.changeCallback.accept(str2);
         }
      });
   }

   @Override
   public void layout(LayoutScaleContext class698Var) {
      this.scaleFactor = class698Var.scaleFactor();
      this.inputField
         .listen(
            this.inputBounds.x(),
            this.inputBounds.y(),
            this.inputBounds.width(),
            this.inputBounds.height(),
            this.inputBounds.width() - 40.0F,
            this.inputBounds.x() + 30.0F,
            this.scaleFactor
         );
   }

   @Override
   public boolean handleInput(InputEventContext class688Var, boolean z) {
      return this.inputField.handleInput(class688Var, z);
   }

   @Override
   public void animation(WeightedEngine class141Var) {
      if (this.visibilitySupplier != null) {
         this.visible(this.visibilitySupplier.get());
      }

      this.inputField.animate(class141Var);
      this.highlightAnimation.animate(class141Var);
      super.animation(class141Var);
   }

   @Override
   public float height() {
      if (this.description != null && this.descriptionDirty && this.parent != null) {
         this.updateDescription(this.parent.width() - 18.0F);
      }

      float fMethod003 = this.measureWidth(this.name.effective(), 14);
      float fWidth = this.parent.width() - 110.0F - 12.0F;
      float fMax;
      if ((this.description == null || this.wrappedDescription == null) && fMethod003 < fWidth) {
         fMax = Math.max(this.nameFont.getHeight(14.0F), 36.0F);
      } else {
         float height = 0.0F + this.nameFont.getHeight(14.0F);
         if (this.description != null && this.wrappedDescription != null) {
            height += 3.0F + this.descriptionHeight;
         }

         fMax = height + 35.0F;
      }

      return fMax;
   }

   public float measureWidth(String str, int i) {
      return !(this.scaleFactor <= 0.0F) && this.scaleFactor != 1.0F
         ? this.nameFont.getWidth(str, Math.max(1.0F, i * this.scaleFactor)) / this.scaleFactor
         : this.nameFont.getWidth(str, i);
   }

   @Override
   public void handleClose() {
      this.inputField.focused(false);
      super.handleClose();
   }

   public void updateDescription(float f) {
      if (this.description != null && this.description.effective() != null && !this.description.effective().equals("null")) {
         String strEffective = this.description.effective();
         if (this.descriptionDirty || f != this.lastWrapWidth || strEffective == null || !strEffective.equals(this.lastDescription)) {
            if (strEffective == null) {
               strEffective = "";
            }

            this.wrappedDescription = StringUtil.formatTextToFitWidth(strEffective, f, this.textFont, 13);
            this.descriptionHeight = this.textFont.getHeightWithLineBreaks(this.wrappedDescription, 13);
            this.lastWrapWidth = f;
            this.lastDescription = strEffective;
            this.descriptionDirty = false;
         }
      } else {
         this.wrappedDescription = null;
         this.descriptionHeight = 0.0F;
         this.descriptionDirty = false;
         this.lastWrapWidth = f;
         this.lastDescription = null;
      }
   }

   public void focusAtEnd() {
      this.inputField.focusAtEnd();
   }

   public Translation name() {
      return this.name;
   }

   public TextFieldSettingElement onChange(Consumer<String> consumer) {
      this.changeCallback = consumer;
      return this;
   }

   public TextFieldSettingElement visibleSupplier(Supplier<Boolean> supplier) {
      this.visibilitySupplier = supplier;
      return this;
   }
}
