package pl.bkubiak.bkrynek.client.gui;

import pl.bkubiak.bkrynek.core.util.AutoPricer;
import aethereal.event.InputEvent;
import aethereal.math.Easings;
import aethereal.model.CharInput;
import aethereal.model.CursorMoveInput;
import aethereal.model.InputEventContext;
import aethereal.model.KeyInput;
import aethereal.model.KeyModifiers;
import aethereal.model.MouseButtonInput;
import aethereal.model.MouseModifiers;
import aethereal.model.PixelPoint;
import aethereal.model.Translation;
import aethereal.render.ColorStack;
import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import aethereal.render.MsdfFont;
import aethereal.render.ToggleAnimator;
import aethereal.type.KeyInputAction;
import aethereal.type.MouseButtonAction;
import aethereal.ui.LabeledIconButton;
import aethereal.ui.setting.TextFieldSettingElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.Window;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import pl.bkubiak.bkrynek.client.gui.modern.MarketSounds;
import pl.bkubiak.bkrynek.client.market.MarketFacade;
import pl.bkubiak.bkrynek.client.market.MarketService;
import pl.bkubiak.bkrynek.client.market.clean.ItemStackExtractor;
import pl.bkubiak.bkrynek.client.mixin.HandledScreenAccessor;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.market.ProfileCodec;



public final class QuickAddScreen extends Screen {
   private static final float WIDTH = 340.0F;
   private static final float HEIGHT = 356.0F;
   private final Screen parentScreen;
   private final ItemStack stack;
   private final PriceEntry entry;
   private final MarketFacade market;
   private final String profileName;
   private final List<String> lore = new ArrayList<>();
   private final List<QuickAddScreen.Fld> flds = new ArrayList<>();
   private final boolean autoMode;

   private static final class Fld {
      final String key;
      final TextFieldSettingElement el;

      Fld(String key, TextFieldSettingElement el) {
         this.key = key;
         this.el = el;
      }
   }
   private final LabeledIconButton add;
   private final LabeledIconButton cancel;
   private final ToggleAnimator opening = new ToggleAnimator(150, Easings.EASE_IN_OUT_CUBIC);
   private float scale = 1.0F;
   private float x;
   private float y;
   private PixelPoint mouse = new PixelPoint(0, 0);
   private String error = "";
   private boolean submitted;

   public QuickAddScreen(Screen parent, ItemStack source) {
      this(parent, source, MarketService.shared());
   }

   public QuickAddScreen(Screen parent, ItemStack source, MarketFacade market) {
      super(Text.literal("Szybkie dodawanie"));
      if (source != null && !source.isEmpty()) {
         this.parentScreen = parent;
         this.stack = source.copy();
         this.market = market;
         this.profileName = market.profile() == null ? null : market.profile().profileName;
         pl.bkubiak.bkrynek.client.market.clean.PriceEntry extracted = ItemStackExtractor.extract(this.stack);
         this.entry = (PriceEntry)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(extracted), PriceEntry.class);
         this.entry.requiredCount = extracted.getMinBuyCount();
         this.entry.sellCount = extracted.getMinSellCount();
         LoreComponent component = (LoreComponent)this.stack.get(DataComponentTypes.LORE);
         if (component != null) {
            for (Text line : component.lines()) {
               if (!ItemStackExtractor.shouldSkipLoreLine(line) && this.lore.size() < 3) {
                  this.lore.add(ItemStackExtractor.toReadablePlain(line));
               }
            }
         }

         this.autoMode = this.market.profile() != null && Boolean.TRUE.equals(this.market.profile().autoPrice);
         String reqCount = String.valueOf(this.entry.requiredCount == null ? 1 : this.entry.requiredCount);
         String sellCnt = String.valueOf(this.entry.sellCount == null ? 1 : this.entry.sellCount);
         if (this.autoMode) {
            this.addField("apBuyAmount", "Kupuj taniej o ($ / k)", "", "np. 1.5k");
            this.addField("apSellAmount", "Sprzedawaj taniej o ($ / k)", "", "puste = nie sprzedawaj");
         } else {
            this.addField("maxPrice", "Cena kupna (max)", fmt(this.entry.maxPrice), "0");
            this.addField("sellPrice", "Cena sprzedaży (min)", fmt(this.entry.sellPrice), "0");
            this.addField("belowMarketAmount", "Kupuj taniej od rynku o ($)", fmt(this.entry.belowMarketAmount), "0");
            this.addField("sellBelowMarketAmount", "Sprzedawaj taniej od rynku o ($)", fmt(this.entry.sellBelowMarketAmount), "0");
         }

         this.addField("requiredCount", "Ilość do kupna", reqCount, "1");
         this.addField("sellCount", "Ilość do sprzedaży", sellCnt, "1");
         this.add = this.button("Dodaj do listy", "checkmark", this::submit);
         this.add.primary = true;
         this.cancel = this.button("Anuluj", "cross", this::close);
         this.opening.state(true);
      } else {
         throw new IllegalArgumentException("Wybierz przedmiot");
      }
   }

   private static String fmt(double v) {
      return v == Math.rint(v) ? String.valueOf((long)v) : Double.toString(v);
   }

   private void addField(String key, String label, String text, String placeholder) {
      TextFieldSettingElement f = new TextFieldSettingElement(
         Translation.clearText(label), null, Translation.clearText(placeholder), false, 32, false, () -> text
      );
      f.fullWidth = true;
      f.onChange(v -> this.error = "");
      this.flds.add(new QuickAddScreen.Fld(key, f));
   }

   private TextFieldSettingElement field(String label, double value) {
      TextFieldSettingElement f = new TextFieldSettingElement(
         Translation.clearText(label), null, Translation.clearText("0.00"), false, 32, false, () -> Double.toString(value)
      );
      f.fullWidth = true;
      f.onChange(v -> this.error = "");
      return f;
   }

   private LabeledIconButton button(String label, String icon, Runnable action) {
      LabeledIconButton b = new LabeledIconButton(Translation.clearText(label), action, Fonts.INTER_MEDIUM.get(), 6.0F, 10.0F, 8.0F, 12);
      b.systemIcon = icon;
      return b;
   }

   private float panelHeight() {
      return 196.0F + (this.flds.size() + 1) / 2 * 72.0F + this.lore.size() * 15;
   }

   protected void init() {
      if (this.parentScreen != null) {
         this.parentScreen.resize(this.client, this.width, this.height);
      }

      Window w = this.client.getWindow();
      this.scale = Math.max(0.25F, Math.min(1.0F, Math.min((w.getFramebufferWidth() - 24) / 340.0F, (w.getFramebufferHeight() - 24) / this.panelHeight())));
      float availableW = w.getFramebufferWidth() / this.scale;
      float availableH = w.getFramebufferHeight() / this.scale;
      this.x = (availableW - 340.0F) / 2.0F;
      this.y = (availableH - this.panelHeight()) / 2.0F;
      if (this.parentScreen instanceof HandledScreen<?> handled) {
         HandledScreenAccessor a = (HandledScreenAccessor)handled;
         float ratio = (float)w.getScaleFactor() / this.scale;
         this.x = (a.bkrynek$getX() + a.bkrynek$getBackgroundWidth()) * ratio + 12.0F;
         this.y = (a.bkrynek$getY() + a.bkrynek$getBackgroundHeight() / 2.0F) * ratio - this.panelHeight() / 2.0F;
         this.x = Math.clamp(this.x, 12.0F, Math.max(12.0F, availableW - 340.0F - 12.0F));
         this.y = Math.clamp(this.y, 12.0F, Math.max(12.0F, availableH - this.panelHeight() - 12.0F));
      }
   }

   private String fit(String text, int size, float width) {
      MsdfFont f = Fonts.INTER_MEDIUM.get();

      while (text.length() > 3 && f.getWidth(text, size) > width) {
         text = text.substring(0, text.length() - 4) + "...";
      }

      return text;
   }

   public void render(DrawContext ctx, int mx, int my, float delta) {
      if (this.parentScreen != null && this.client.player != null) {
         this.parentScreen.render(ctx, -1, -1, delta);
      }

      double mcScale = this.client.getWindow().getScaleFactor();
      this.mouse = new PixelPoint(mx * mcScale, my * mcScale);
      RynekUiContext ui = RynekUiContext.get();
      DrawCtx d = ui.begin(ctx, this.scale, this.mouse.x(), this.mouse.y());

      try {
         this.opening.animate(ui.timing);
         ColorStack c = d.colorStack();
         c.push();
         c.alpha(this.opening.smoothAnimation());
         d.fillRect(
            0.0F,
            0.0F,
            this.client.getWindow().getFramebufferWidth() / this.scale,
            this.client.getWindow().getFramebufferHeight() / this.scale,
            c.computeColor(0, 90)
         );
         d.fillRoundedRect(this.x, this.y, 340.0F, this.panelHeight(), 12.0F, c.computeColor(-16250872));
         d.text(Fonts.INTER_SEMIBOLD.get(), "Szybkie dodawanie", 17, this.x + 64.0F, this.y + 21.0F, c.computeColor(-1118482));
         d.text(
            Fonts.INTER_MEDIUM.get(),
            this.fit(MarketDisplayNames.plain(ItemStackExtractor.toLegacy(this.stack.getName())), 14, 252.0F),
            14,
            this.x + 64.0F,
            this.y + 48.0F,
            c.computeColor(-3355444)
         );
         d.text(
            Fonts.INTER_MEDIUM.get(),
            this.fit("Profil: " + Objects.toString(this.profileName, "brak"), 11, 300.0F),
            11,
            this.x + 20.0F,
            this.y + 80.0F,
            c.computeColor(-7829368)
         );

         for (int i = 0; i < this.lore.size(); i++) {
            d.text(Fonts.INTER_MEDIUM.get(), this.fit(this.lore.get(i), 11, 300.0F), 11, this.x + 20.0F, this.y + 101.0F + i * 15, c.computeColor(-6710887));
         }

         float baseY = this.y + 112.0F + this.lore.size() * 15;

         for (int fi = 0; fi < this.flds.size(); fi++) {
            this.drawField(d, this.flds.get(fi).el, this.x + 20.0F + fi % 2 * 156.0F, baseY + fi / 2 * 72.0F);
         }

         float fieldsBottom = baseY + (this.flds.size() + 1) / 2 * 72.0F;
         if (!this.error.isEmpty()) {
            d.text(
               Fonts.INTER_MEDIUM.get(),
               this.fit(this.error, 11, 300.0F),
               11,
               this.x + 20.0F,
               fieldsBottom - 5.0F,
               c.computeColor(-1118482)
            );
         }

         this.add.setPosition(this.x + 20.0F, fieldsBottom + 32.0F);
         this.cancel.setPosition(this.x + 235.0F, fieldsBottom + 32.0F);

         for (LabeledIconButton b : List.of(this.add, this.cancel)) {
            b.layout(d.layoutContext());
            b.animation(ui.timing);
            b.render(d);
         }

         c.pop();
      } finally {
         ui.end();
      }

      float var15 = (float)(this.scale / mcScale);
      ctx.getMatrices().push();
      ctx.getMatrices().scale(var15, var15, 1.0F);
      ctx.getMatrices().translate(this.x + 20.0F, this.y + 26.0F, 0.0F);
      ctx.getMatrices().scale(2.0F, 2.0F, 1.0F);
      ctx.drawItem(this.stack, 0, 0);
      ctx.getMatrices().pop();
   }

   private void drawField(DrawCtx d, TextFieldSettingElement f, float x, float y) {
      f.setPosition(x, y);
      f.draw(d, 144.0F, 1.0F);
      f.layout(d.layoutContext());
      f.animation(RynekUiContext.get().timing);
   }

   private static double price(TextFieldSettingElement field) {
      String value = field.inputField.text().trim().replace(',', '.');
      double result = Double.parseDouble(value);
      if (Double.isFinite(result) && !(result < 0.0)) {
         return result;
      } else {
         throw new IllegalArgumentException();
      }
   }

   private void submit() {
      if (!this.submitted) {
         try {
            if (this.profileName == null || this.market.profile() == null || !this.profileName.equals(this.market.profile().profileName)) {
               throw new IllegalStateException("Najpierw wybierz aktywny profil");
            }

            boolean sellSet = false;

            for (QuickAddScreen.Fld f : this.flds) {
               String raw = f.el.inputField.text().trim();
               if (raw.isEmpty()) {
                  if (f.key.startsWith("apSell")) {
                     continue;
                  }

                  raw = "0";
               }

               double v;
               try {
                  v = AutoPricer.parseAmount(raw);
               } catch (Exception ex) {
                  throw new IllegalArgumentException("Zła wartość w polu (np. 1500, 1.5k, 7)");
               }

               if (!(v >= 0.0)) {
                  throw new IllegalArgumentException("Wartości muszą być co najmniej 0");
               }

               switch (f.key) {
                  case "maxPrice":
                     this.entry.maxPrice = v;
                     break;
                  case "belowMarketAmount":
                     this.entry.belowMarketAmount = v;
                     break;
                  case "sellPrice":
                     this.entry.sellPrice = v;
                     break;
                  case "sellBelowMarketAmount":
                     this.entry.sellBelowMarketAmount = v;
                     break;
                  case "requiredCount":
                     this.entry.requiredCount = Math.max(1, (int)Math.round(v));
                     break;
                  case "sellCount":
                     this.entry.sellCount = Math.max(1, (int)Math.round(v));
                     break;
                  case "apBuyAmount":
                     this.entry.apBuyAmount = v;
                     break;
                  case "apSellAmount":
                     this.entry.apSellAmount = v;
                     sellSet = true;
                     break;
                  default:
                     break;
               }
            }

            this.entry.buyEnabled = true;
            if (this.autoMode) {
               this.entry.apAuto = true;
               this.entry.sellEnabled = sellSet;
            } else {
               this.entry.sellEnabled = this.entry.sellPrice > 0.0 || this.entry.sellBelowMarketAmount > 0.0;
            }

            ServerEntry candidate = (ServerEntry)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(this.market.profile()), ServerEntry.class);
            candidate.prices.add(this.entry);
            this.market.update(candidate);
            this.submitted = true;
            if (this.parentScreen instanceof BkRynekScreen panel) {
               panel.menu().refreshProfile();
            }

            MarketSounds.tick();
            this.close();
         } catch (Exception e) {
            this.error = Objects.toString(e.getMessage(), "Nie udało się dodać przedmiotu");
         }
      }
   }

   private boolean event(InputEvent event) {
      InputEventContext input = new InputEventContext(event, this.mouse, this.scale);
      boolean used = false;

      for (QuickAddScreen.Fld f : this.flds) {
         used |= f.el.handleInput(input, used);
      }

      used |= this.add.handleInput(input, used);
      return used | this.cancel.handleInput(input, used);
   }

   private void mouse(double x, double y) {
      double s = this.client.getWindow().getScaleFactor();
      this.mouse = new PixelPoint(x * s, y * s);
   }

   public void mouseMoved(double x, double y) {
      this.mouse(x, y);
      this.event(new CursorMoveInput(this.mouse));
   }

   public boolean mouseClicked(double x, double y, int button) {
      this.mouse(x, y);
      return this.event(new MouseButtonInput(button, new MouseButtonAction(1), new MouseModifiers(0)));
   }

   public boolean mouseReleased(double x, double y, int button) {
      this.mouse(x, y);
      return this.event(new MouseButtonInput(button, new MouseButtonAction(0), new MouseModifiers(0)));
   }

   public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      this.mouseMoved(x, y);
      return true;
   }

   public boolean charTyped(char chr, int modifiers) {
      return this.event(new CharInput(chr, modifiers));
   }

   public boolean keyPressed(int key, int scan, int modifiers) {
      if (key == 256) {
         this.close();
         return true;
      } else if (key == 257) {
         this.submit();
         return true;
      } else {
         return this.event(new KeyInput(key, scan, new KeyInputAction(1), new KeyModifiers(modifiers)));
      }
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext ctx, int x, int y, float delta) {
   }

   public void close() {
      this.client.setScreen(this.parentScreen);
   }
}
