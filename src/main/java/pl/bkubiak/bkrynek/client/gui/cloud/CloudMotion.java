package pl.bkubiak.bkrynek.client.gui.cloud;



public final class CloudMotion {
   private float value;
   private float target;
   private float start;
   private float elapsed;
   private final float duration;

   public CloudMotion(float initial, float seconds) {
      this.value = this.target = this.start = initial;
      this.duration = Math.max(1.0E-4F, seconds);
      this.elapsed = this.duration;
   }

   public void target(float next) {
      if (this.target != next) {
         this.start = this.value;
         this.elapsed = 0.0F;
         this.target = next;
      }
   }

   public float value() {
      return this.value;
   }

   public float update(float delta) {
      this.elapsed = this.elapsed + Math.max(0.0F, delta);
      float progress = Math.min(1.0F, this.elapsed / this.duration);
      float lo = 0.0F;
      float hi = 1.0F;
      float t = progress;

      for (int i = 0; i < 14; i++) {
         t = (lo + hi) / 2.0F;
         float u = 1.0F - t;
         float x = 3.0F * u * u * t * 0.2F + 3.0F * u * t * t * 0.2F + t * t * t;
         if (x < progress) {
            lo = t;
         } else {
            hi = t;
         }
      }

      float u = 1.0F - t;
      float ease = 3.0F * u * u * t * 0.8F + 3.0F * u * t * t + t * t * t;
      return this.value = progress >= 1.0F ? this.target : this.start + (this.target - this.start) * ease;
   }
}
