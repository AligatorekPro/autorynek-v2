package aethereal.type;

import aethereal.model.Translation;



public enum SettingUnit {
   UNITS(""),
   BLOCKS("bloków"),
   TICKS("tick"),
   MILLISECONDS("ms"),
   SECONDS("s"),
   HITPOINTS("HP"),
   PERCENTS("%"),
   DEGREES("°"),
   PIXELS("px");

   public final Translation unitName;

   SettingUnit(String s) {
      this.unitName = Translation.clearText(s);
   }

   public String format(float v) {
      return this.unitName.effective();
   }

   public Translation getUnitName() {
      return this.unitName;
   }
}
