package aethereal.model;



public interface Translation {
   String effective();

   default String original() {
      return this.effective();
   }

   default String firstLetterUppercase() {
      return this.effective();
   }

   static Translation clearText(String s) {
      return () -> s;
   }

   static Translation unformatted(String s) {
      return clearText(s);
   }
}
