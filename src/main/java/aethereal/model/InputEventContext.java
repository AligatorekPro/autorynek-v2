package aethereal.model;

import aethereal.event.InputEvent;



public class InputEventContext {
   public final InputEvent inputEvent;
   public final float scaleFactor;
   public PixelPoint currentMousePosition;

   public InputEventContext(InputEvent class691Var, PixelPoint class708Var, float f) throws MatchException {
      this.inputEvent = class691Var;
      this.scaleFactor = f;
      this.currentMousePosition = class708Var;
      if (class691Var instanceof CursorMoveInput) {
         try {
            this.currentMousePosition = ((CursorMoveInput)class691Var).mousePosition();
         } catch (Throwable th) {
            throw new MatchException(th.toString(), th);
         }
      }
   }

   public PixelPoint currentMousePosition() {
      return this.currentMousePosition;
   }

   public InputEventContext withMouseOffset(float f, float f2) {
      return new OffsetInputContext(this, f, f2);
   }

   public PixelPoint logicalMousePosition() {
      return this.toLogical(this.currentMousePosition, this.scaleFactor);
   }

   public boolean inArea(float f, float f2, float f3, float f4) {
      PixelPoint class708VarLogicalMousePosition = this.logicalMousePosition();
      return class708VarLogicalMousePosition.x() >= f
         && class708VarLogicalMousePosition.y() >= f2
         && class708VarLogicalMousePosition.x() <= f + f3
         && class708VarLogicalMousePosition.y() <= f2 + f4;
   }

   public boolean inArea(PixelPoint class708Var, float f, float f2, float f3, float f4) {
      PixelPoint logical = this.toLogical(class708Var, this.scaleFactor);
      return logical.x() >= f && logical.y() >= f2 && logical.x() <= f + f3 && logical.y() <= f2 + f4;
   }

   public boolean inPhysicalArea(PixelPoint class708Var, float f, float f2, float f3, float f4) {
      return class708Var.x() >= f && class708Var.y() >= f2 && class708Var.x() <= f + f3 && class708Var.y() <= f2 + f4;
   }

   public PixelPoint toLogical(PixelPoint class708Var, float f) {
      return !(f <= 0.0F) && f != 1.0F ? new PixelPoint(class708Var.x() / f, class708Var.y() / f) : class708Var;
   }

   public InputEvent inputEvent() {
      return this.inputEvent;
   }

   public float scaleFactor() {
      return this.scaleFactor;
   }
}
