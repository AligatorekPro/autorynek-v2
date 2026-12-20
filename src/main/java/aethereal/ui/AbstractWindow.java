package aethereal.ui;

import aethereal.event.WindowVisibilityListener;
import aethereal.model.LayoutScaleContext;



public abstract class AbstractWindow extends WidgetContainer {
   public WindowVisibilityListener windowVisibilityListener;

   public void visibilityListener(WindowVisibilityListener class685Var) {
      this.windowVisibilityListener = class685Var;
   }

   public void onVisibilityChanged(boolean z) {
      if (this.windowVisibilityListener != null) {
         this.windowVisibilityListener.onWindowVisibilityChanged(this, z);
      }
   }

   public void open() {
      this.visible(true);
      this.onVisibilityChanged(true);
   }

   public void close() {
      this.visible(false);
      this.onVisibilityChanged(false);
      this.handleClose();
   }

   public void toggle() {
      if (this.visible) {
         this.close();
      } else {
         this.open();
      }
   }

   public AbstractWindow(float f, float f2) {
      this.setSize(f, f2);
   }

   public void center(LayoutScaleContext class698Var) {
      this.setPosition(
         class698Var.alignToScale((class698Var.logicalWidth() - this.width()) / 2.0F),
         class698Var.alignToScale((class698Var.logicalHeight() - this.height()) / 2.0F)
      );
   }
}
