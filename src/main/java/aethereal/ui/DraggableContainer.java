package aethereal.ui;

import aethereal.event.InputEvent;
import aethereal.model.CursorMoveInput;
import aethereal.model.InputEventContext;
import aethereal.model.LayoutScaleContext;
import aethereal.model.MouseButtonInput;
import aethereal.render.ScreenResolution;
import aethereal.util.MathUtil;



public class DraggableContainer extends WidgetContainer {
   public boolean dragging;
   public float dragOffsetX;
   public float dragOffsetY;
   public ScreenResolution screenResolution;
   public float logicalWidth;
   public float logicalHeight;

   @Override
   public boolean handleInput(InputEventContext class688Var, boolean z) {
      InputEvent class691VarInputEvent = class688Var.inputEvent();
      if (z && !this.dragging) {
         return false;
      }

      if (class691VarInputEvent instanceof CursorMoveInput) {
         boolean zInArea = class688Var.inArea(this.x(), this.y(), this.width(), this.height());
         if (!this.dragging) {
            return zInArea;
         }

         float fX = class688Var.logicalMousePosition().x() - this.dragOffsetX;
         float fY = class688Var.logicalMousePosition().y() - this.dragOffsetY;
         if (this.shouldClampPosition(this.screenResolution.width(), this.screenResolution.height())) {
            float fWidth = this.logicalWidth - this.screenResolution.width();
            float fHeight = this.logicalHeight - this.screenResolution.height();
            fX = MathUtil.clamp(fX, 0.0F, fWidth);
            fY = MathUtil.clamp(fY, 0.0F, fHeight);
         }

         this.screenResolution.setPosition(fX, fY);
         return true;
      } else {
         if (class691VarInputEvent instanceof MouseButtonInput class693Var && class693Var.button() == 0) {
            if (class693Var.action().press()) {
               boolean zInArea2 = class688Var.inArea(this.x(), this.y(), this.width(), this.height());
               if (!z && zInArea2) {
                  this.dragging = true;
                  this.dragOffsetX = class688Var.logicalMousePosition().x() - this.screenResolution.x();
                  this.dragOffsetY = class688Var.logicalMousePosition().y() - this.screenResolution.y();
                  return true;
               }
            }

            if (class693Var.action().release() && this.dragging) {
               this.dragging = false;
               return true;
            }
         }

         return super.handleInput(class688Var, z);
      }
   }

   @Override
   public void layout(LayoutScaleContext class698Var) {
      this.screenResolution = class698Var.screenResolution();
      this.logicalWidth = class698Var.logicalWidth();
      this.logicalHeight = class698Var.logicalHeight();
      if (this.shouldClampPosition(this.screenResolution.width(), this.screenResolution.height())) {
         this.screenResolution
            .setPosition(
               MathUtil.clamp(this.screenResolution.x(), 0.0F, this.logicalWidth - this.screenResolution.width()),
               MathUtil.clamp(this.screenResolution.y(), 0.0F, this.logicalHeight - this.screenResolution.height())
            );
      }

      super.layout(class698Var);
   }

   public boolean shouldClampPosition(float f, float f2) {
      return this.screenResolution != null && this.logicalWidth > f && this.logicalHeight > f2;
   }

   public boolean isDragging() {
      return this.dragging;
   }

   public void setDragging(boolean z) {
      this.dragging = z;
   }
}
