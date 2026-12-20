package pl.bkubiak.bkrynek.client.gui;

import aethereal.event.InputEvent;
import aethereal.model.CharInput;
import aethereal.model.CursorMoveInput;
import aethereal.model.InputEventContext;
import aethereal.model.KeyInput;
import aethereal.model.KeyModifiers;
import aethereal.model.LayoutScaleContext;
import aethereal.model.MouseButtonInput;
import aethereal.model.MouseModifiers;
import aethereal.model.PixelPoint;
import aethereal.model.ScrollInput;
import aethereal.render.DrawCtx;
import aethereal.render.ScreenResolution;
import aethereal.type.KeyInputAction;
import aethereal.type.MouseButtonAction;
import aethereal.ui.MenuWindow;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.gui.modern.MarketSounds;
import pl.bkubiak.bkrynek.client.market.MarketFacade;
import pl.bkubiak.bkrynek.client.market.MarketService;
import pl.bkubiak.bkrynek.core.config.PriceEntry;



public final class BkRynekScreen extends Screen {
   private MenuWindow menu;
   private Screen underlying;
   private final MarketFacade market;
   private PriceEntry pending;
   private float scale = 1.0F;
   private PixelPoint mouse = new PixelPoint(0, 0);

   public BkRynekScreen() {
      this(MarketService.shared());
   }

   public BkRynekScreen(MarketFacade market) {
      super(Text.literal("AK Rynek"));
      this.market = market;
      Screen current = MinecraftClient.getInstance().currentScreen;
      if (current instanceof HandledScreen || current instanceof ChatScreen) {
         this.underlying = current;
      }
   }

   public static BkRynekScreen editNew(PriceEntry entry) {
      BkRynekScreen s = new BkRynekScreen();
      s.pending = entry;
      return s;
   }

   public MenuWindow menu() {
      return this.menu;
   }

   protected void init() {
      if (this.menu == null) {
         this.menu = new MenuWindow(this.market, this::close);
         if (this.pending != null) {
            this.menu.editNew(this.pending);
         }

         MarketSounds.play("open");
      }

      Window w = this.client.getWindow();
      this.scale = Math.min(1.0F, Math.min((w.getFramebufferWidth() - 40) / 1220.0F, (w.getFramebufferHeight() - 40) / 732.0F));
      this.scale = Math.max(0.1F, this.scale);
      this.menu.center(new LayoutScaleContext(new ScreenResolution(w.getFramebufferWidth(), w.getFramebufferHeight()), this.scale));
   }

   public void render(DrawContext ctx, int mx, int my, float delta) {
      if (this.underlying != null && this.client.player != null) {
         this.underlying.render(ctx, mx, my, delta);
      }

      double mcScale = this.client.getWindow().getScaleFactor();
      this.mouse = new PixelPoint(mx * mcScale, my * mcScale);
      RynekUiContext ui = RynekUiContext.get();
      DrawCtx draw = ui.begin(ctx, this.scale, this.mouse.x(), this.mouse.y());

      try {
         this.menu.render(draw);
      } finally {
         ui.end();
      }

      if (this.menu.closingFinished()) {
         this.client.setScreen(this.underlying);
      } else {
         float factor = (float)(this.scale / mcScale);

         for (MenuWindow.ItemIcon icon : this.menu.itemIcons()) {
            ctx.enableScissor(
               (int)Math.floor(icon.clipX() * factor),
               (int)Math.floor(icon.clipY() * factor),
               (int)Math.ceil((icon.clipX() + icon.clipW()) * factor),
               (int)Math.ceil((icon.clipY() + icon.clipH()) * factor)
            );

            try {
               ctx.getMatrices().push();
               ctx.getMatrices().scale(factor, factor, 1.0F);
               ctx.getMatrices().translate(icon.x(), icon.y(), 0.0F);
               ctx.getMatrices().scale(icon.size() / 16.0F, icon.size() / 16.0F, 1.0F);
               ctx.drawItem(MarketItemIcons.of(icon.entry()), 0, 0);
               ctx.getMatrices().pop();
            } finally {
               ctx.disableScissor();
            }
         }
      }
   }

   private boolean event(InputEvent event) {
      return this.menu != null && this.menu.handleInput(new InputEventContext(event, this.mouse, this.scale), false);
   }

   private void mouse(double x, double y) {
      double s = this.client.getWindow().getScaleFactor();
      this.mouse = new PixelPoint(x * s, y * s);
   }

   public void mouseMoved(double x, double y) {
      this.mouse(x, y);
      this.event(new CursorMoveInput(this.mouse));
   }

   public boolean mouseClicked(double x, double y, int b) {
      this.mouse(x, y);
      return this.event(new MouseButtonInput(b, new MouseButtonAction(1), new MouseModifiers(0)));
   }

   public boolean mouseReleased(double x, double y, int b) {
      this.mouse(x, y);
      return this.event(new MouseButtonInput(b, new MouseButtonAction(0), new MouseModifiers(0)));
   }

   public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
      this.mouseMoved(x, y);
      return true;
   }

   public boolean mouseScrolled(double x, double y, double h, double v) {
      this.mouse(x, y);
      return this.event(new ScrollInput(v));
   }

   public boolean charTyped(char c, int modifiers) {
      return this.event(new CharInput(c, modifiers));
   }

   public boolean keyPressed(int key, int scan, int modifiers) {
      if (key == 256) {
         if (this.menu.dismissDialog()) {
            return true;
         }

         this.close();
         return true;
      } else {
         return this.event(new KeyInput(key, scan, new KeyInputAction(1), new KeyModifiers(modifiers))) || super.keyPressed(key, scan, modifiers);
      }
   }

   public boolean keyReleased(int key, int scan, int modifiers) {
      return this.event(new KeyInput(key, scan, new KeyInputAction(0), new KeyModifiers(modifiers)));
   }

   public void removed() {
      if (this.menu != null) {
         this.menu.flushChanges();
      }
   }

   public boolean shouldPause() {
      return false;
   }

   public void close() {
      MarketSounds.play("close");
      if (this.menu == null) {
         super.close();
      } else {
         this.menu.closeAnimated();
      }
   }

   public void renderBackground(DrawContext ctx, int x, int y, float delta) {
   }
}
