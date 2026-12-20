package aethereal.ui;

import pl.bkubiak.bkrynek.core.util.AutoPricer;
import pl.bkubiak.bkrynek.client.market.clean.PurchaseLog;
import pl.bkubiak.bkrynek.client.market.clean.AutoMarketHistoryManager;
import aethereal.event.InputEvent;
import aethereal.math.Easings;
import aethereal.model.CursorMoveInput;
import aethereal.model.InputEventContext;
import aethereal.model.KeyInput;
import aethereal.model.LayoutScaleContext;
import aethereal.model.MouseButtonInput;
import aethereal.model.PixelPoint;
import aethereal.model.ScrollInput;
import aethereal.render.ColorStack;
import aethereal.render.DrawCtx;
import aethereal.render.Fonts;
import aethereal.render.MsdfFont;
import aethereal.render.ToggleAnimator;
import java.lang.reflect.Field;
import java.net.URI;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.util.Util;
import pl.bkubiak.bkrynek.client.BkRynekClient;
import pl.bkubiak.bkrynek.client.gui.MarketDisplayNames;
import pl.bkubiak.bkrynek.client.gui.RynekUiContext;
import pl.bkubiak.bkrynek.client.gui.cloud.CloudMotion;
import pl.bkubiak.bkrynek.client.gui.modern.MarketSounds;
import pl.bkubiak.bkrynek.client.market.MarketFacade;
import pl.bkubiak.bkrynek.client.market.clean.MarketSearch;
import pl.bkubiak.bkrynek.client.util.SearchAutomationController;
import pl.bkubiak.bkrynek.core.config.HudOptions;
import pl.bkubiak.bkrynek.core.config.PriceEntry;
import pl.bkubiak.bkrynek.core.config.ServerEntry;
import pl.bkubiak.bkrynek.market.CloudLibrary;
import pl.bkubiak.bkrynek.market.EnchantmentRules;
import pl.bkubiak.bkrynek.market.ProfileCodec;
import pl.bkubiak.bkrynek.system.render.BrandLogo;
import pl.bkubiak.bkrynek.system.render.UiIcons;



public final class MenuWindow extends AbstractWindow {
   public static final float INNER_W = 1188.0F;
   public static final float INNER_H = 700.0F;
   public static final float SHELL = 16.0F;
   public static final float MENU_WIDTH = 1220.0F;
   public static final float MENU_HEIGHT = 732.0F;
   public static final float SIDEBAR_WIDTH = 224.0F;
   public static final float TOPBAR_H = 48.0F;
   public static final float PANEL_GAP = 16.0F;
   public static final float PAD = 22.0F;
   static final int BG = -16448251;
   static final int SURF = -16053493;
   static final int ELEV = -15132391;
   static final int BORDER = -13882324;
   static final int MUTED = -6184543;
   static final int FG = -328966;
   static final int PANEL_BORDER = -15329770;
   static final int DIVIDER = -15461356;
   static final int SUCCESS = -7934036;
   static final int DANGER = -1096636;
   public static final int TAB_MARKET = 0;
   public static final int TAB_HISTORY = 1;
   public static final int TAB_CONFIGS = 2;
   public static final int TAB_SETTINGS = 3;
   public static final int TAB_BOUGHT = 4;
   private static final String[] TAB_NAMES = new String[]{"AutoMarket", "Historia", "Configi", "Ustawienia", "Kupione"};
   private final MarketFacade market;
   private final Runnable closeScreen;
   private final ToggleAnimator opening = new ToggleAnimator(220, Easings.EASE_IN_OUT_CUBIC);
   private final ToggleAnimator transition = new ToggleAnimator(160, Easings.EASE_IN_OUT_CUBIC);
   private final CloudMotion navSlide = new CloudMotion(0.0F, 0.22F);
   private final List<MenuWindow.Hit> hits = new ArrayList<>();
   private final Map<String, float[]> targets = new LinkedHashMap<>();
   private final Deque<float[]> clips = new ArrayDeque<>();
   private final List<MenuWindow.InputBox> shownFields = new ArrayList<>();
   private final List<MenuWindow.ItemIcon> itemIcons = new ArrayList<>();
   private final java.util.Map<String, PriceEntry> boughtIcons = new java.util.HashMap<>();
   private boolean selectMode = false;
   private final java.util.Set<Integer> bulkSel = new java.util.HashSet<>();
   private final MenuWindow.BulkInput bulk = new MenuWindow.BulkInput();
   private final MenuWindow.Flags flags = new MenuWindow.Flags();

   public static class BulkInput {
      public String value = "";
   }

   public static class Flags {
      public Boolean newProfileAuto = false;
   }
   private String tooltip;
   private float tipX;
   private float tipY;
   private DrawCtx d;
   private float mx;
   private float my;
   private String dropdown;
   private float ddX;
   private float ddY;
   private float ddW;
   private List<String> ddOptions = List.of();
   private Consumer<String> ddPick;
   private String ddValue;
   private String dialog = "";
   private Runnable confirmed;
   private MenuWindow.InputBox dialogField;
   private CloudLibrary.Entry shared;
   private MarketColorPicker colorPicker;
   private String colorKey;
   private String colorLabel;
   private String captureKey;
   private ServerEntry draft;
   private HudOptions hudDraft;
   private PriceEntry item;
   private int itemIndex = -1;
   private int tab;
   private String status = "Gotowy";
   private String lastOperation = "Gotowy";
   private String selectedProfile = "";
   private boolean dirty;
   private boolean closing;
   private boolean dragging;
   private long saveAt;
   private float dragX;
   private float dragY;
   private final Set<String> invalid = new HashSet<>();
   private final Map<String, MenuWindow.InputBox> fields = new HashMap<>();
   private final Set<String> openFolds = new HashSet<>();
   private final MenuWindow.InputBox search = new MenuWindow.InputBox("Szukaj przedmiotu...", "", false, null);
   private final MenuWindow.InputBox newProfile = new MenuWindow.InputBox("Nazwa nowego profilu", "", false, null);
   private final MenuWindow.InputBox cloudCode = new MenuWindow.InputBox("BK-XXXXXXXXXXXX", "", false, null);
   private final Map<String, MenuWindow.Scroll> scrolls = new HashMap<>();
   private final Map<String, MenuWindow.SliderState> sliderStates = new HashMap<>();
   private String draggedSlider;

   private void openLink(String url) {
      if (url != null && !url.isBlank()) {
         try {
            Util.getOperatingSystem().open(URI.create(url));
            MarketSounds.tick();
         } catch (RuntimeException e) {
            this.status = "Nie udało się otworzyć linku";
         }
      } else {
         this.status = "Poradnik wideo pojawi się wkrótce";
      }
   }

   public Map<String, float[]> targets() {
      return Collections.unmodifiableMap(this.targets);
   }

   private void target(String key, float x, float y, float w, float h) {
      this.targets.put(key, new float[]{x, y, w, h});
   }

   public MenuWindow(MarketFacade market, Runnable closeScreen) {
      super(1220.0F, 732.0F);
      this.market = market;
      this.closeScreen = closeScreen;
      this.search.change = v -> this.scroll("market").target = 0.0F;
      this.opening.state(true);
      this.transition.force(true);
      this.reloadDraft();
   }

   public int tab() {
      return this.tab;
   }

   public void tab(int value) {
      this.flushChanges();
      this.tab = value;
      this.dropdown = null;
      this.transition.force(false);
      this.transition.state(true);
      MarketSounds.tick();
   }

   public List<MenuWindow.ItemIcon> itemIcons() {
      return this.dialog.isEmpty() && this.colorPicker == null ? List.copyOf(this.itemIcons) : List.of();
   }

   public boolean dismissDialog() {
      if (this.dropdown != null) {
         this.dropdown = null;
         return true;
      }

      if (this.colorPicker != null) {
         this.colorPicker = null;
         return true;
      }

      if (this.captureKey != null) {
         this.captureKey = null;
         return true;
      }

      if (this.dialog.isEmpty()) {
         return false;
      }

      this.dialog = "";
      return true;
   }

   public void editNew(PriceEntry entry) {
      this.tab = 0;
      this.item = entry;
      this.itemIndex = -1;
      this.resetItemFields();
   }

   public void refreshProfile() {
      this.reloadDraft();
   }

   public void closeAnimated() {
      this.flushChanges();
      this.closing = true;
      this.opening.state(false);
   }

   public boolean closingFinished() {
      return this.closing && this.opening.isZero();
   }

   public float itemClipX() {
      return this.ox() + 224.0F + 16.0F + 22.0F;
   }

   public float itemClipY() {
      return this.contentY();
   }

   public float itemClipBottom() {
      return this.contentY() + this.contentH();
   }

   private float ox() {
      return this.x() + 16.0F;
   }

   private float oy() {
      return this.y() + 16.0F;
   }

   private float contentX() {
      return this.ox() + 224.0F + 16.0F;
   }

   private float contentY() {
      return this.oy() + 48.0F + 16.0F;
   }

   private float contentW() {
      return 932.0F;
   }

   private float contentH() {
      return 620.0F;
   }

   private void reloadDraft() {
      this.hudDraft = (HudOptions)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(BkRynekClient.serversConfig.hud), HudOptions.class);
      if (this.hudDraft == null) {
         this.hudDraft = new HudOptions();
      }

      this.dirty = false;
      ServerEntry p = this.market.profile();
      this.draft = p == null ? null : (ServerEntry)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(p), ServerEntry.class);
      this.selectedProfile = p == null ? "" : p.profileName;
      if (this.draft != null && this.itemIndex >= 0 && this.itemIndex < this.draft.prices.size()) {
         this.item = this.draft.prices.get(this.itemIndex);
      } else {
         this.itemIndex = this.draft != null && !this.draft.prices.isEmpty() ? 0 : -1;
         this.item = this.itemIndex >= 0 ? this.draft.prices.get(this.itemIndex) : null;
      }

      this.fields.clear();
      this.invalid.clear();
   }

   private void selectItem(int index) {
      this.flushChanges();
      this.itemIndex = index;
      this.item = index >= 0 && this.draft != null && index < this.draft.prices.size() ? this.draft.prices.get(index) : null;
      this.resetItemFields();
      this.scroll("editor").target = 0.0F;
      MarketSounds.tick();
   }

   private void resetItemFields() {
      this.fields.keySet().removeIf(k -> k.startsWith("item:"));
      this.invalid.removeIf(k -> k.startsWith("item:"));
   }

   private ServerEntry copyDraft() {
      return (ServerEntry)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(this.draft), ServerEntry.class);
   }

   private void changed(Object target) {
      if (target != this.item || this.itemIndex >= 0) {
         this.dirty = true;
         this.saveAt = System.nanoTime() + 400000000L;
         this.status = "Zapisywanie...";
      }
   }

   public void flushChanges() {
      if (this.dirty && this.draft != null) {
         this.saveAt = Long.MAX_VALUE;
         if (!this.invalid.isEmpty()) {
            this.status = "Nie zapisano: popraw zaznaczone pola";
         } else {
            try {
               this.hudDraft.validate();
               this.market.update(this.copyDraft());
               BkRynekClient.serversConfig.hud = (HudOptions)ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(this.hudDraft), HudOptions.class);
               this.market.save();
               this.dirty = false;
               this.status = "Zapisano automatycznie";
            } catch (Exception error) {
               this.status = "Nie zapisano: " + Objects.toString(error.getMessage(), "błąd zapisu");
            }
         }
      }
   }

   private void addPendingItem() {
      if (!this.invalid.stream().noneMatch(k -> k.startsWith("item:"))) {
         throw new IllegalArgumentException("Popraw zaznaczone pola przedmiotu");
      }

      if (this.draft != null && this.item != null) {
         this.draft.prices.add(this.item);

         try {
            this.market.update(this.copyDraft());
            this.market.save();
         } catch (RuntimeException e) {
            this.draft.prices.remove(this.item);
            throw e;
         }

         this.itemIndex = this.draft.prices.size() - 1;
         this.resetItemFields();
         this.status = "Dodano przedmiot";
      }
   }

   private void action(MenuWindow.Work work) {
      try {
         work.run();
      } catch (Exception e) {
         this.status = Objects.toString(e.getMessage(), "Błąd operacji");
         MarketSounds.play("off");
      }
   }

   private static Field fieldOf(Object target, String key) {
      try {
         return target.getClass().getField(key);
      } catch (NoSuchFieldException e) {
         throw new IllegalStateException(key, e);
      }
   }

   private static Object get(Object target, String key) {
      try {
         return fieldOf(target, key).get(target);
      } catch (IllegalAccessException e) {
         return null;
      }
   }

   private boolean bool(Object target, String key) {
      return target != null && Boolean.TRUE.equals(get(target, key));
   }

   private void setBool(Object target, String key, boolean value) {
      if (target != null) {
         try {
            fieldOf(target, key).set(target, value);
         } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
         }

         this.changed(target);
         this.flushChanges();
      }
   }

   private float num(Object target, String key, float fallback) {
      return (target == null ? null : get(target, key)) instanceof Number n ? n.floatValue() : fallback;
   }

   private void setNum(Object target, String key, float value) {
      if (target != null) {
         Field f = fieldOf(target, key);

         try {
            if (f.getType() != Integer.class && f.getType() != int.class) {
               f.set(target, Math.round(value * 100.0F) / 100.0);
            } else {
               f.set(target, Math.round(value));
            }
         } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
         }

         this.invalid.remove(key);
         this.changed(target);
      }
   }

   private String textOf(Object target, String key) {
      Object value = get(target, key);
      if (key.equals("marketCommands")) {
         return this.draft == null ? "" : String.join("; ", this.draft.marketCommands);
      }

      if (target instanceof PriceEntry rule) {
         if (key.equals("name")) {
            return MarketDisplayNames.plain(Objects.toString(value, ""));
         }

         if (key.equals("enchants")) {
            return EnchantmentRules.format(rule.enchantments);
         }

         if (key.equals("excludedEnchants")) {
            return rule.bannedEnchantsList == null ? "" : String.join("; ", rule.bannedEnchantsList);
         }
      }

      if (value == null) {
         return "";
      } else {
         return value instanceof String s ? s : ProfileCodec.GSON.toJsonTree(value).toString();
      }
   }

   private MenuWindow.InputBox bound(String prefix, Object target, String key, String placeholder, boolean masked) {
      String id = prefix + ":" + key;
      return this.fields
         .computeIfAbsent(
            id,
            k -> {
               Field f = fieldOf(target, key);
               return new MenuWindow.InputBox(
                  placeholder,
                  this.textOf(target, key),
                  masked,
                  v -> {
                     try {
                        Object parsed = key.equals("marketCommands")
                           ? new ArrayList<>(Arrays.stream(v.split(";")).map(String::trim).filter(t -> !t.isEmpty()).toList())
                           : (f.getType() == String.class ? v : (v.isBlank() ? null : (f.getType() == double.class || f.getType() == Double.class ? (Object)AutoPricer.parseAmount(v) : ProfileCodec.GSON.fromJson(v.trim(), f.getGenericType()))));
                        if (parsed == null && f.getType().isPrimitive()) {
                           throw new IllegalArgumentException();
                        }

                        if (target instanceof PriceEntry rule) {
                           EnchantmentRules.apply(rule, key, parsed);
                        }

                        f.set(target, parsed);
                        this.invalid.remove(id);
                        this.changed(target);
                     } catch (Exception ex) {
                        this.invalid.add(id);
                     }
                  }
               );
            }
         );
   }

   private int col(int argb) {
      return this.d.colorStack().computeColor(argb, argb >>> 24);
   }

   private int col(int argb, float alpha) {
      return this.d.colorStack().computeColor(argb, (int)((argb >>> 24) * alpha));
   }

   private MsdfFont medium() {
      return Fonts.INTER_MEDIUM.get();
   }

   private MsdfFont semi() {
      return Fonts.INTER_SEMIBOLD.get();
   }

   private float width(String s, int size, boolean bold) {
      return this.d.textWidthPhysical(bold ? this.semi() : this.medium(), s, size);
   }

   private float lineH(int size) {
      return this.medium().getHeight(size);
   }

   private void text(String s, int size, float x, float y, int color) {
      this.d.text(this.medium(), s, size, x, y, this.col(color));
   }

   private void bold(String s, int size, float x, float y, int color) {
      this.d.text(this.semi(), s, size, x, y, this.col(color));
   }

   private void textMid(String s, int size, float x, float cy, int color, boolean b) {
      this.d.text(b ? this.semi() : this.medium(), s, size, x, cy - this.lineH(size) / 2.0F, this.col(color));
   }

   private void icon(String name, float x, float y, float size, int color) {
      UiIcons.draw(this.d, name, x, y, size, this.col(color));
   }

   private String fit(String value, float max, int size) {
      if (value == null) {
         return "";
      }

      while (value.length() > 3 && this.width(value, size, false) > max) {
         value = value.substring(0, Math.max(0, value.length() - 4)) + "...";
      }

      return value;
   }

   private boolean over(float x, float y, float w, float h) {
      if (!(this.mx < x) && !(this.my < y) && !(this.mx > x + w) && !(this.my > y + h)) {
         float[] c = this.clips.peek();
         return c == null || this.mx >= c[0] && this.my >= c[1] && this.mx <= c[0] + c[2] && this.my <= c[1] + c[3];
      } else {
         return false;
      }
   }

   private void hit(float x, float y, float w, float h, Runnable run) {
      float[] c = this.clips.peek();
      if (c != null) {
         float x2 = Math.min(x + w, c[0] + c[2]);
         float y2 = Math.min(y + h, c[1] + c[3]);
         x = Math.max(x, c[0]);
         y = Math.max(y, c[1]);
         w = x2 - x;
         h = y2 - y;
      }

      if (w > 0.0F && h > 0.0F) {
         this.hits.add(new MenuWindow.Hit(x, y, w, h, run));
      }
   }

   private void clip(float x, float y, float w, float h) {
      float[] c = this.clips.peek();
      float[] n = new float[]{x, y, w, h};
      if (c != null) {
         float x2 = Math.min(x + w, c[0] + c[2]);
         float y2 = Math.min(y + h, c[1] + c[3]);
         n[0] = Math.max(x, c[0]);
         n[1] = Math.max(y, c[1]);
         n[2] = Math.max(0.0F, x2 - n[0]);
         n[3] = Math.max(0.0F, y2 - n[1]);
      }

      this.clips.push(n);
      RynekUiContext.get().clip(x, y, w, h);
   }

   private void unclip() {
      this.clips.pop();
      RynekUiContext.get().unclip();
   }

   private void divider(float x, float y, float w) {
      this.d.fillRect(x, y, w, 1.0F, this.col(-15461356));
   }

   private MenuWindow.Scroll scroll(String key) {
      return this.scrolls.computeIfAbsent(key, k -> new MenuWindow.Scroll());
   }

   private MenuWindow.Scroll scrollArea(String key, float x, float y, float w, float h) {
      MenuWindow.Scroll s = this.scroll(key);
      s.x = x;
      s.y = y;
      s.w = w;
      s.h = h;
      s.target = Math.max(0.0F, Math.min(s.max, s.target));
      s.value = s.value + (s.target - s.value) * 0.35F;
      if (Math.abs(s.target - s.value) < 0.3F) {
         s.value = s.target;
      }

      return s;
   }

   private void endScroll(MenuWindow.Scroll s, float contentHeight) {
      s.max = Math.max(0.0F, contentHeight - s.h);
      if (!(s.max <= 0.0F)) {
         float thumb = Math.max(28.0F, s.h * s.h / (s.h + s.max));
         float ty = s.y + (s.h - thumb) * (s.value / s.max);
         this.d.fillRoundedRect(s.x + s.w - 3.0F, ty, 3.0F, thumb, 1.5F, this.col(-12961222));
      }
   }

   private float button(String label, String iconName, float x, float y, float h, int style, String tip, MenuWindow.Work run) {
      float w = style == 2 ? h : (iconName == null ? 0 : 22) + this.width(label, 13, true) + (label.isEmpty() ? h : 28.0F);
      boolean hov = this.over(x, y, w, h);
      int bg = style == 1 ? (hov ? -1 : -1447447) : (hov ? -14277082 : (style == 2 ? -16053493 : -15132391));
      this.d.fillRoundedRect(x, y, w, h, style == 2 ? 12.0F : 9.0F, this.col(bg));
      int fg = style == 1 ? -16119286 : (hov ? -328966 : -2829100);
      if (style == 2) {
         this.icon(iconName, x + (w - 16.0F) / 2.0F, y + (h - 16.0F) / 2.0F, 16.0F, fg);
      } else {
         float tx = x + 14.0F;
         if (iconName != null) {
            this.icon(iconName, tx, y + (h - 15.0F) / 2.0F, 15.0F, fg);
            tx += 22.0F;
         }

         this.textMid(label, 13, tx, y + h / 2.0F, fg, true);
      }

      if (hov && tip != null) {
         this.tooltip = tip;
         this.tipX = x + w / 2.0F;
         this.tipY = y + h + 6.0F;
      }

      this.hit(x, y, w, h, () -> this.action(() -> {
         run.run();
         MarketSounds.tick();
      }));
      this.target("btn:" + (label.isEmpty() ? tip : label), x, y, w, h);
      return w;
   }

   private float buttonWidth(String label, String iconName) {
      return (iconName == null ? 0 : 22) + this.width(label, 13, true) + 28.0F;
   }

   private void panel(float x, float y, float w, float h) {
      this.d.fillOutlinedRoundedRect(x, y, w, h, 14.0F, 1.0F, this.col(-15329770), this.col(-16448251));
   }

   private float header(float x, float y, String iconName, String title) {
      this.icon(iconName, x + 22.0F, y + 22.0F, 20.0F, -328966);
      this.bold(title, 17, x + 22.0F + 28.0F, y + 22.0F + 1.0F, -328966);
      return y + 22.0F + 34.0F;
   }

   private void checkRow(String label, String hint, float x, float y, float w, boolean on, Runnable toggle) {
      boolean hov = this.over(x - 6.0F, y, w + 12.0F, 26.0F);
      if (hov) {
         this.d.fillRoundedRect(x - 6.0F, y, w + 12.0F, 26.0F, 7.0F, this.col(-15724528));
      }

      this.textMid(label, 13, x, y + 13.0F, on ? -328966 : -3158065, true);
      if (hint != null) {
         this.textMid(hint, 11, x + this.width(label, 13, true) + 6.0F, y + 13.0F, -9737365, false);
      }

      float bx = x + w - 16.0F;
      float by = y + 5.0F;
      if (on) {
         this.d.fillRoundedRect(bx, by, 16.0F, 16.0F, 4.0F, this.col(-328966));
         this.icon("checkmark", bx + 2.0F, by + 2.0F, 12.0F, -16448251);
      } else {
         this.d.fillOutlinedRoundedRect(bx, by, 16.0F, 16.0F, 4.0F, 1.0F, this.col(hov ? -11184811 : -12961222), this.col(-16053493));
      }

      this.hit(x - 6.0F, y, w + 12.0F, 26.0F, () -> this.action(() -> {
         toggle.run();
         MarketSounds.tick();
      }));
      this.target("check:" + label, x - 6.0F, y, w + 12.0F, 26.0F);
   }

   private void checkRow(String label, String hint, Object target, String key, float x, float y, float w) {
      this.checkRow(label, hint, x, y, w, this.bool(target, key), () -> this.setBool(target, key, !this.bool(target, key)));
   }

   private void miniToggle(float x, float y, boolean on, Runnable run) {
      this.d.fillRoundedRect(x, y, 28.0F, 16.0F, 8.0F, this.col(on ? -328966 : -15132391));
      this.d.circle(on ? x + 20.0F : x + 8.0F, y + 8.0F, 5.0F, this.col(on ? -16448251 : -9474193));
      this.hit(x - 2.0F, y - 4.0F, 32.0F, 24.0F, () -> this.action(() -> {
         run.run();
         MarketSounds.tick();
      }));
   }

   private void slider(
      String id, String label, float x, float y, float w, float min, float max, float step, Function<Float, String> fmt, float value, Consumer<Float> set
   ) {
      String v = fmt.apply(value);
      this.textMid(label, 13, x, y + 8.0F, -2171170, true);
      this.textMid(v, 12, x + w - this.width(v, 12, false), y + 8.0F, -6184543, false);
      float tx = x;
      float ty = y + 22.0F;
      float frac = Math.max(0.0F, Math.min(1.0F, (value - min) / (max - min)));
      boolean hov = this.over(x - 4.0F, ty - 8.0F, w + 8.0F, 22.0F) || id.equals(this.draggedSlider);
      this.d.fillRoundedRect(tx, ty, w, 6.0F, 3.0F, this.col(-15132391));
      this.d.fillRoundedRect(tx, ty, Math.max(6.0F, w * frac), 6.0F, 3.0F, this.col(-328966, 0.7F));
      float thumbW = hov ? 14.0F : 12.0F;
      this.d.fillOutlinedRoundedRect(tx + w * frac - thumbW / 2.0F, ty - 1.0F, thumbW, 8.0F, 4.0F, 1.0F, this.col(-16448251), this.col(-328966));
      this.sliderStates.put(id, new MenuWindow.SliderState(tx, w, min, max, step, set));
      this.target("slider:" + id, tx, ty - 8.0F, w, 22.0F);
      float[] c = this.clips.peek();
      float hy = ty - 8.0F;
      float hh = 22.0F;
      if (c == null || hy >= c[1] - 2.0F && hy + hh <= c[1] + c[3] + 2.0F) {
         this.hits.add(new MenuWindow.Hit(x - 4.0F, hy, w + 8.0F, hh, () -> {
            this.draggedSlider = id;
            this.dragSlider(this.mx);
         }));
      }
   }

   private void slider(String label, Object target, String key, float x, float y, float w, float min, float max, float step, String unit) {
      float value = this.num(target, key, min);
      this.slider(
         key,
         label,
         x,
         y,
         w,
         min,
         max,
         step,
         v -> (step < 1.0F ? String.format(Locale.ROOT, "%.1f", v) : String.valueOf(Math.round(v))) + unit,
         value,
         v -> this.setNum(target, key, v)
      );
   }

   private void dragSlider(float mouseX) {
      MenuWindow.SliderState s = this.sliderStates.get(this.draggedSlider);
      if (s != null) {
         float v = s.min + (s.max - s.min) * Math.max(0.0F, Math.min(1.0F, (mouseX - s.x) / s.w));
         v = Math.round(v / s.step) * s.step;
         v = Math.max(s.min, Math.min(s.max, v));
         s.set.accept(v);
      }
   }

   private float labeledField(String label, MenuWindow.InputBox box, String invalidKey, float x, float y, float w) {
      this.text(label, 12, x + 1.0F, y, -4868683);
      this.drawField(box, x, y + 17.0F, w, 30.0F, null, this.invalid.contains(invalidKey));
      return y + 56.0F;
   }

   private float bindField(String label, String prefix, Object target, String key, String placeholder, boolean masked, float x, float y, float w) {
      this.target("field:" + prefix + ":" + key, x, y + 17.0F, w, 30.0F);
      return this.labeledField(label, this.bound(prefix, target, key, placeholder, masked), prefix + ":" + key, x, y, w);
   }

   private float bindPair(String l1, String k1, String l2, String k2, String prefix, Object target, float x, float y, float w) {
      float cw = (w - 10.0F) / 2.0F;
      this.bindField(l1, prefix, target, k1, "0", false, x, y, cw);
      return this.bindField(l2, prefix, target, k2, "0", false, x + cw + 10.0F, y, cw);
   }

   private void drawField(MenuWindow.InputBox f, float x, float y, float w, float h, String iconName, boolean bad) {
      float[] c = this.clips.peek();
      boolean visible = c == null || y >= c[1] - 1.0F && y + h <= c[1] + c[3] + 1.0F;
      if (visible) {
         this.shownFields.add(f);
      } else if (f.in.focused()) {
         f.in.focused(false);
      }

      boolean foc = f.in.focused();
      if (foc) {
         this.d.window().interceptKeyboard(true);
      }

      boolean hov = this.over(x, y, w, h);
      this.d.fillOutlinedRoundedRect(x, y, w, h, 8.0F, 1.0F, this.col(bad ? -1096636 : (foc ? -7697782 : (hov ? -13421773 : -14540254))), this.col(-16053493));
      float tx = x + 11.0F;
      if (iconName != null) {
         this.icon(iconName, x + 10.0F, y + (h - 14.0F) / 2.0F, 14.0F, -6184543);
         tx = x + 32.0F;
      }

      f.in.listen(x, y, w, h, w - (tx - x) - 10.0F, tx, this.d.layoutContext().scaleFactor());
      String raw = f.in.text();
      String shown = !foc && f.masked ? "•".repeat(Math.min(raw.length(), 40)) : raw;
      boolean placeholder = shown.isEmpty() && !foc;
      float start = tx - f.in.viewportOffset();
      float cy = y + h / 2.0F;
      float th = this.lineH(13);
      RynekUiContext.get().clip(tx - 1.0F, y, w - (tx - x) - 8.0F, h);
      if (foc && f.in.hasSelection() && !f.masked) {
         float a = start + this.width(raw.substring(0, f.in.selMin()), 13, false);
         float b = start + this.width(raw.substring(0, f.in.selMax()), 13, false);
         this.d.fillRoundedRect(a, cy - th / 2.0F - 1.0F, b - a + 1.0F, th + 2.0F, 3.0F, this.col(-12756352));
      }

      this.textMid(placeholder ? f.placeholder : shown, 13, start, cy, placeholder ? -10526881 : -1513240, false);
      if (foc && f.in.isCursorVisible() && !f.in.hasSelection()) {
         String before = f.masked ? shown.substring(0, Math.min(shown.length(), f.in.cursorIndex())) : raw.substring(0, f.in.cursorIndex());
         this.d.fillRect(start + this.width(before, 13, false), cy - th / 2.0F, 1.0F, th, this.col(-1118482));
      }

      RynekUiContext.get().unclip();
   }

   private void dropdownBox(String id, String value, List<String> options, float x, float y, float w, Consumer<String> pick) {
      boolean open = id.equals(this.dropdown);
      boolean hov = this.over(x, y, w, 32.0F);
      this.d.fillOutlinedRoundedRect(x, y, w, 32.0F, 8.0F, 1.0F, this.col(open ? -7697782 : (hov ? -13421773 : -14540254)), this.col(-16053493));
      this.textMid(value, 13, x + 12.0F, y + 16.0F, -328966, true);
      this.icon("arrow", x + w - 24.0F, y + 9.0F, 14.0F, -6184543);
      if (open) {
         this.ddX = x;
         this.ddY = y + 36.0F;
         this.ddW = w;
         this.ddOptions = options;
         this.ddPick = pick;
         this.ddValue = value;
      }

      this.hit(x, y, w, 32.0F, () -> {
         this.dropdown = id.equals(this.dropdown) ? null : id;
         MarketSounds.tick();
      });
      this.target("dd:" + id, x, y, w, 32.0F);
   }

   private float fold(String id, String label, float x, float y, float w) {
      boolean open = this.openFolds.contains(id);
      boolean hov = this.over(x - 6.0F, y, w + 12.0F, 30.0F);
      if (hov) {
         this.d.fillRoundedRect(x - 6.0F, y, w + 12.0F, 30.0F, 7.0F, this.col(-15724528));
      }

      this.textMid(label, 13, x, y + 15.0F, open ? -328966 : -3158065, true);
      String state = open ? "Ukryj" : "Pokaż";
      this.textMid(state, 11, x + w - this.width(state, 11, false) - 20.0F, y + 15.0F, -8947849, false);
      this.icon("arrow", x + w - 14.0F, y + 8.0F, 14.0F, -6184543);
      this.hit(x - 6.0F, y, w + 12.0F, 30.0F, () -> {
         if (!this.openFolds.remove(id)) {
            this.openFolds.add(id);
         }

         MarketSounds.tick();
      });
      this.target("fold:" + id, x - 6.0F, y, w + 12.0F, 30.0F);
      return y + 36.0F;
   }

   private void sectionLabel(String label, float x, float y) {
      this.text(label.toUpperCase(Locale.ROOT), 11, x, y, -9737365);
   }

   private void keyRow(String label, String key, float x, float y, float w) {
      int code = (int)this.num(this.draft, key, -1.0F);
      String name = key.equals(this.captureKey)
         ? "Naciśnij klawisz..."
         : (code < 0 ? "Brak" : Type.KEYSYM.createFromCode(code).getLocalizedText().getString());
      this.textMid(label, 13, x, y + 15.0F, -2171170, true);
      float bw = Math.max(70.0F, this.width(name, 12, true) + 24.0F);
      float bx = x + w - bw;
      boolean hov = this.over(bx, y + 2.0F, bw, 26.0F);
      this.d
         .fillOutlinedRoundedRect(
            bx, y + 2.0F, bw, 26.0F, 7.0F, 1.0F, this.col(key.equals(this.captureKey) ? -7697782 : -14013910), this.col(hov ? -15132391 : -16053493)
         );
      this.textMid(name, 12, bx + (bw - this.width(name, 12, true)) / 2.0F, y + 15.0F, -328966, true);
      this.hit(bx, y + 2.0F, bw, 26.0F, () -> {
         this.captureKey = key;
         MarketSounds.tick();
      });
      this.target("key:" + key, bx, y + 2.0F, bw, 26.0F);
   }

   @Override
   public void render(DrawCtx draw) {
      this.d = draw;
      PixelPoint m = this.d.logicalMousePosition();
      this.mx = m.x();
      this.my = m.y();
      if (this.dirty && System.nanoTime() >= this.saveAt) {
         this.flushChanges();
      }

      if (!this.market.operation().equals(this.lastOperation)) {
         this.lastOperation = this.market.operation();
         this.status = this.lastOperation;
         if (!this.market.busy()) {
            this.reloadDraft();
         }
      }

      this.hits.clear();
      this.targets.clear();
      this.shownFields.clear();
      this.itemIcons.clear();
      this.clips.clear();
      this.tooltip = null;
      RynekUiContext ui = RynekUiContext.get();
      this.opening.animate(ui.timing);
      this.transition.animate(ui.timing);
      ColorStack c = this.d.colorStack();
      c.push();
      c.alpha(this.opening.smoothAnimation());
      this.d.fillOutlinedRoundedRect(this.x(), this.y(), this.width(), this.height(), 32.0F, 1.0F, this.col(-15066598), this.col(-16053493));
      this.sidebar();
      this.topBar();
      c.push();
      c.alpha(this.transition.smoothAnimation());
      this.clip(this.contentX(), this.contentY() - 2.0F, this.contentW(), this.contentH() + 4.0F);
      switch (this.tab) {
         case 1:
            this.history();
            break;
         case 2:
            this.configs();
            break;
         case 3:
            this.settingsPage();
            break;
         case 4:
            this.bought();
            break;
         default:
            this.marketPage();
      }

      this.unclip();
      c.pop();
      if (this.dropdown != null) {
         this.dropdownPopup();
      }

      if (this.tooltip != null && this.dialog.isEmpty()) {
         float tw = this.width(this.tooltip, 12, false) + 20.0F;
         float tx = Math.min(this.tipX - tw / 2.0F, this.x() + this.width() - tw - 8.0F);
         this.d.fillOutlinedRoundedRect(tx, this.tipY, tw, 26.0F, 8.0F, 1.0F, this.col(-14013910), this.col(-15461356));
         this.textMid(this.tooltip, 12, tx + 10.0F, this.tipY + 13.0F, -328966, false);
      }

      if (!this.dialog.isEmpty()) {
         this.dialog();
      }

      if (this.colorPicker != null) {
         this.colorDialog();
      }

      c.pop();
   }

   private void sidebar() {
      float x = this.ox();
      float y = this.oy();
      this.d.fillRoundedRect(x, y, 224.0F, 700.0F, 18.0F, this.col(-16448251));
      BrandLogo.draw(this.d, x + 14.0F, y + 12.0F, 30.0F, this.col(-328966));
      this.bold("AK Rynek", 17, x + 52.0F, y + 15.0F, -328966);
      String[][] sections = new String[][]{{"Rynek", "0", "1", "4"}, {"Profile", "2"}, {"Klient", "3"}};
      String[] icons = new String[]{"items", "time", "folder_fill", "buttons", "items"};
      float yy = y + 60.0F;
      float[] rowY = new float[5];

      for (String[] section : sections) {
         this.text(section[0], 12, x + 16.0F, yy + 4.0F, -9737365);
         yy += 26.0F;

         for (int i = 1; i < section.length; i++) {
            rowY[Integer.parseInt(section[i])] = yy;
            yy += 34.0F;
         }

         yy += 8.0F;
      }

      this.navSlide.target(rowY[this.tab]);
      float sel = this.navSlide.update(RynekUiContext.get().timing.weight());
      this.d.fillRoundedRect(x + 8.0F, sel, 208.0F, 30.0F, 8.0F, this.col(-328966, 0.13F));

      for (int i = 0; i < 5; i++) {
         int target = i;
         float ry = rowY[i];
         boolean selected = this.tab == i;
         boolean hov = this.over(x + 8.0F, ry, 208.0F, 30.0F);
         if (hov && !selected) {
            this.d.fillRoundedRect(x + 8.0F, ry, 208.0F, 30.0F, 8.0F, this.col(-15132391, 0.6F));
         }

         int fg = selected ? -328966 : (hov ? -1710619 : -4342339);
         this.icon(icons[i], x + 16.0F, ry + 7.0F, 16.0F, fg);
         this.textMid(TAB_NAMES[i], 14, x + 40.0F, ry + 15.0F, fg, true);
         if (i == 0 && this.draft != null) {
            String n = String.valueOf(this.draft.prices.size());
            float bw = Math.max(24.0F, this.width(n, 11, true) + 12.0F);
            float bx = x + 224.0F - 16.0F - bw;
            this.d.fillRoundedRect(bx, ry + 7.0F, bw, 16.0F, 8.0F, this.col(selected ? -328966 : -15132391));
            this.textMid(n, 11, bx + (bw - this.width(n, 11, true)) / 2.0F, ry + 15.0F, selected ? -16448251 : -6184543, true);
         }

         this.hit(x + 8.0F, ry, 208.0F, 30.0F, () -> this.tab(target));
         this.target("tab:" + TAB_NAMES[i], x + 8.0F, ry, 208.0F, 30.0F);
      }

      float py = y + 700.0F - 50.0F;
      String sound = MarketSounds.enabled() ? "Dźwięki włączone" : "Dźwięki wyłączone";
      boolean sh = this.over(x + 224.0F - 46.0F, py + 6.0F, 30.0F, 30.0F);
      this.d.fillRoundedRect(x + 224.0F - 46.0F, py + 6.0F, 30.0F, 30.0F, 9.0F, this.col(sh ? -15132391 : -15987700));
      this.icon("audio", x + 224.0F - 39.0F, py + 13.0F, 16.0F, MarketSounds.enabled() ? -328966 : -11184811);
      if (sh) {
         this.tooltip = sound;
         this.tipX = x + 224.0F - 31.0F;
         this.tipY = py - 32.0F;
      }

      this.hit(x + 224.0F - 46.0F, py + 6.0F, 30.0F, 30.0F, MarketSounds::toggle);
   }

   private void topBar() {
      float x = this.contentX();
      float y = this.oy();
      float w = this.contentW();
      this.d.fillRoundedRect(x, y, w, 48.0F, 16.0F, this.col(-16448251));
      this.icon("display", x + 17.0F, y + 17.0F, 14.0F, -328966);
      this.bold(TAB_NAMES[this.tab], 14, x + 42.0F, y + 16.0F, -328966);
      String st = this.market.busy() ? this.market.operation() : this.status;
      if (!st.equals("Gotowy")) {
         this.text(
            this.fit(st, 230.0F, 12),
            12,
            x + 46.0F + this.width(TAB_NAMES[this.tab], 14, true) + 10.0F,
            y + 18.0F,
            !st.startsWith("Nie zapisano") && !st.startsWith("Popraw") ? -8947849 : -1096636
         );
      }

      float px = x + (w - 290.0F) / 2.0F + 40.0F;
      float py = y + 7.0F;
      this.d.fillRoundedRect(px, py, 290.0F, 34.0F, 12.0F, this.col(-16053493));
      this.d.circle(px + 16.0F, py + 17.0F, 4.0F, this.col(this.market.running() ? -7934036 : -10855846));
      this.textMid(
         this.fit(this.market.profile() == null ? "Brak profilu" : this.market.profile().profileName, 170.0F, 13), 13, px + 30.0F, py + 17.0F, -328966, true
      );
      String run = this.market.running() ? "Działa" : "Zatrzymany";
      float rw = this.width(run, 11, true) + 16.0F;
      this.d.fillRoundedRect(px + 290.0F - rw - 8.0F, py + 6.0F, rw, 22.0F, 10.0F, this.col(-15132391));
      this.textMid(run, 11, px + 290.0F - rw, py + 17.0F, this.market.running() ? -7934036 : -6184543, true);
      float cx = x + w - 46.0F;
      this.button("", "cross", cx, y + 7.0F, 34.0F, 2, "Zamknij", this.closeScreen::run);
      String label = this.market.running() ? "Stop" : "Start";
      float bw = this.buttonWidth(label, "x");
      this.button(label, this.market.running() ? "cross" : "dottedPlay", cx - 8.0F - bw, y + 7.0F, 34.0F, this.market.running() ? 0 : 1, null, () -> {
         if (this.market.running()) {
            this.market.stop();
         } else {
            this.flushChanges();
            if (this.dirty) {
               throw new IllegalArgumentException("Popraw zaznaczone pola przed startem");
            }

            this.market.start();
         }
      });
   }

   private void marketPage() {
      float pw = (this.contentW() - 32.0F) / 3.0F;
      float ph = this.contentH();
      float py = this.contentY();
      float p0 = this.contentX();
      float p1 = p0 + pw + 16.0F;
      float p2 = p1 + pw + 16.0F;
      this.panel(p0, py, pw, ph);
      this.panel(p1, py, pw, ph);
      this.panel(p2, py, pw, ph);
      if (this.draft == null) {
         this.bold("Brak aktywnego profilu", 17, p0 + 22.0F, py + 22.0F, -328966);
         this.text("Utwórz lub wczytaj profil w zakładce Configi.", 13, p0 + 22.0F, py + 22.0F + 30.0F, -6184543);
      } else {
         this.marketColumn(p0, py, pw, ph);
         if (this.selectMode) {
            this.bulkColumn(p1, py, pw, ph);
         } else {
            this.editorColumn(p1, py, pw, ph);
         }
         this.settingsColumn(p2, py, pw, ph);
      }
   }

   private void bulkApply(String kind) {
      double v = AutoPricer.parseAmount(this.bulk.value);
      if (!(v > 0.0)) {
         throw new IllegalArgumentException("Wpisz wartość większą od zera");
      }

      int n = 0;

      for (int idx : this.bulkSel) {
         if (idx >= 0 && idx < this.draft.prices.size()) {
            PriceEntry e = this.draft.prices.get(idx);
            e.apAuto = true;
            if (kind.equals("buyPct")) {
               e.apBuyPercent = v;
               e.apBuyAmount = 0.0;
            } else if (kind.equals("buyAmt")) {
               e.apBuyAmount = v;
               e.apBuyPercent = 0.0;
            } else if (kind.equals("sellPct")) {
               e.apSellPercent = v;
               e.apSellAmount = 0.0;
            } else {
               e.apSellAmount = v;
               e.apSellPercent = 0.0;
            }

            n++;
         }
      }

      this.resetItemFields();
      this.changed(this.draft);
      this.flushChanges();
      this.status = "Ustawiono dla " + n + " przedmiotów - zrób skan cen (bind)";
   }

   private void bulkLock(boolean lock) {
      for (int idx : this.bulkSel) {
         if (idx >= 0 && idx < this.draft.prices.size()) {
            this.draft.prices.get(idx).apLocked = lock;
         }
      }

      this.resetItemFields();
      this.changed(this.draft);
      this.flushChanges();
   }

   private void bulkDelete() {
      List<Integer> idx = new ArrayList<>(this.bulkSel);
      java.util.Collections.sort(idx, java.util.Collections.reverseOrder());

      for (int i : idx) {
         if (i >= 0 && i < this.draft.prices.size()) {
            this.draft.prices.remove(i);
         }
      }

      this.bulkSel.clear();
      this.itemIndex = -1;
      this.item = null;
      this.resetItemFields();
      this.changed(this.draft);
      this.flushChanges();
   }

   private void bulkColumn(float x, float y, float w, float h) {
      float cy = this.header(x, y, "items", "Zaznaczone: " + this.bulkSel.size());
      this.divider(x + 22.0F, cy, w - 44.0F);
      float cx = x + 22.0F;
      float cw = w - 44.0F;
      float yy = cy + 14.0F;
      this.text("Ustaw dla zaznaczonych (np. 500, 1.5k)", 12, cx + 1.0F, yy, -4868683);
      yy += 20.0F;
      yy = this.bindField("Wartość", "bulk", this.bulk, "value", "np. 500 albo 1.5k", false, cx, yy, cw);
      yy += 8.0F;
      String[][] rows = new String[][]{
         {"Kupuj X$ taniej", "buyAmt"}, {"Sprzedawaj X$ taniej", "sellAmt"}
      };
      float bx = cx;

      for (String[] r : rows) {
         final String kind = r[1];
         float bw = this.buttonWidth(r[0], null);
         if (bx + bw > cx + cw) {
            bx = cx;
            yy += 42.0F;
         }

         this.button(r[0], null, bx, yy, 32.0F, 1, null, () -> this.bulkApply(kind));
         bx += bw + 8.0F;
      }

      yy += 52.0F;
      bx = cx;
      String[] labels = new String[]{"Zablokuj ceny", "Odblokuj ceny", "Zaznacz wszystko", "Odznacz", "Usuń zaznaczone"};

      for (int k = 0; k < labels.length; k++) {
         final int which = k;
         float bw = this.buttonWidth(labels[k], null);
         if (bx + bw > cx + cw) {
            bx = cx;
            yy += 42.0F;
         }

         this.button(labels[k], null, bx, yy, 32.0F, 0, null, () -> {
            if (which == 0) {
               this.bulkLock(true);
            } else if (which == 1) {
               this.bulkLock(false);
            } else if (which == 2) {
               for (int i = 0; i < this.draft.prices.size(); i++) {
                  this.bulkSel.add(i);
               }
            } else if (which == 3) {
               this.bulkSel.clear();
            } else {
               this.confirm("Usunąć zaznaczone przedmioty (" + this.bulkSel.size() + ")?", this::bulkDelete);
            }
         });
         bx += bw + 8.0F;
      }
   }

   private void marketColumn(float x, float y, float w, float h) {
      List<Integer> shown = new ArrayList<>();

      for (int i = 0; i < this.draft.prices.size(); i++) {
         PriceEntry e = this.draft.prices.get(i);
         if (MarketSearch.matches(e.name, e.material, this.search.in.text())) {
            shown.add(i);
         }
      }

      float cy = this.header(x, y, "items", "Market (" + shown.size() + ")");
      this.button("", "plus", x + w - 22.0F - 32.0F, y + 22.0F - 6.0F, 32.0F, 2, "Dodaj przedmiot", () -> {
         PriceEntry p = new PriceEntry();
         p.material = "minecraft:diamond";
         p.name = "Diament";
         p.apAuto = Boolean.TRUE.equals(this.draft.autoPrice);
         this.editNew(p);
      });
      String selLabel = this.selectMode ? "Gotowe" : "Zaznacz";
      float selW = this.buttonWidth(selLabel, null);
      this.button(selLabel, null, x + w - 22.0F - 32.0F - 8.0F - selW, y + 22.0F - 6.0F, 32.0F, 0, null, () -> {
         this.selectMode = !this.selectMode;
         if (!this.selectMode) {
            this.bulkSel.clear();
         }
      });
      this.divider(x + 22.0F, cy, w - 44.0F);
      float cx = x + 22.0F;
      float cw = w - 44.0F;
      this.drawField(this.search, cx, cy + 12.0F, cw, 32.0F, "search", false);
      this.target("field:search", cx, cy + 12.0F, cw, 32.0F);
      float ly = cy + 56.0F;
      float lh = y + h - 22.0F - ly - 26.0F;
      MenuWindow.Scroll s = this.scrollArea("market", cx - 8.0F, ly - 4.0F, cw + 16.0F, lh + 4.0F);
      this.clip(cx - 8.0F, ly - 4.0F, cw + 16.0F, lh + 4.0F);
      float yy = ly - s.value;
      if (shown.isEmpty()) {
         this.text(this.draft.prices.isEmpty() ? "Brak przedmiotów - kliknij +" : "Brak wyników wyszukiwania", 13, cx + 2.0F, yy + 4.0F, -9737365);
      }

      for (int index : shown) {
         PriceEntry e = this.draft.prices.get(index);
         boolean ticked = this.selectMode && this.bulkSel.contains(index);
         boolean selected = !this.selectMode && index == this.itemIndex;
         if (yy + 28.0F >= ly - 4.0F && yy <= ly + lh) {
            boolean hov = this.over(cx - 6.0F, yy, cw + 12.0F, 26.0F);
            if (selected || hov || ticked) {
               this.d.fillRoundedRect(cx - 6.0F, yy, cw + 12.0F, 26.0F, 7.0F, this.col(ticked ? -15184597 : (selected ? -15329770 : -15790321)));
            }

            this.itemIcons.add(new MenuWindow.ItemIcon(e, cx - 2.0F, yy + 3.0F, 20.0F, cx - 8.0F, ly - 4.0F, cw + 16.0F, lh + 4.0F));
            this.textMid(
               this.fit(MarketDisplayNames.plain(Objects.toString(e.name, e.material)), cw - 96.0F, 13),
               13,
               cx + 24.0F,
               yy + 13.0F,
               selected ? -328966 : -2500135,
               true
            );
            this.hit(cx - 6.0F, yy, cw - 62.0F, 26.0F, () -> {
               if (this.selectMode) {
                  if (!this.bulkSel.remove(index)) {
                     this.bulkSel.add(index);
                  }
               } else {
                  this.selectItem(index);
               }
            });
            this.target("item:" + MarketDisplayNames.plain(Objects.toString(e.name, e.material)), cx - 6.0F, yy, cw - 62.0F, 26.0F);
            this.miniToggle(cx + cw - 56.0F, yy + 5.0F, !Boolean.FALSE.equals(e.buyEnabled), () -> {
               e.buyEnabled = Boolean.FALSE.equals(e.buyEnabled);
               this.changed(this.draft);
               this.flushChanges();
            });
            boolean th = this.over(cx + cw - 20.0F, yy + 3.0F, 20.0F, 20.0F);
            this.icon("trash", cx + cw - 18.0F, yy + 5.0F, 15.0F, th ? -1096636 : -9474193);
            this.hit(
               cx + cw - 22.0F,
               yy + 2.0F,
               24.0F,
               22.0F,
               () -> this.confirm("Usunąć „" + MarketDisplayNames.plain(Objects.toString(e.name, e.material)) + "”?", () -> {
                  this.draft.prices.remove(e);
                  if (this.itemIndex >= this.draft.prices.size()) {
                     this.itemIndex = this.draft.prices.size() - 1;
                  }

                  this.item = this.itemIndex >= 0 ? this.draft.prices.get(this.itemIndex) : null;
                  this.resetItemFields();
                  this.changed(this.draft);
                  this.flushChanges();
               })
            );
         }

         yy += 28.0F;
         if (selected) {
            if (yy + 190.0F >= ly && yy <= ly + lh) {
               this.details(e, cx, yy + 2.0F, cw);
            }

            yy += 194.0F;
         }
      }

      this.endScroll(s, yy + s.value - ly + 8.0F);
      this.unclip();
      int qa = (int)this.num(this.draft, "quickAddBind", -1.0F);
      String hint = "Szybkie dodanie: " + (qa < 0 ? "Ctrl+A" : Type.KEYSYM.createFromCode(qa).getLocalizedText().getString()) + " nad przedmiotem";
      this.text(this.fit(hint, cw, 11), 11, cx, y + h - 22.0F - 10.0F, -10526881);
   }

   private void details(PriceEntry e, float x, float y, float w) {
      this.d.fillOutlinedRoundedRect(x, y, w, 186.0F, 12.0F, 1.0F, this.col(-15329770), this.col(-16053493));
      float ix = x + 14.0F;
      float iw = w - 28.0F;
      this.text("CENY", 11, ix, y + 12.0F, -9737365);
      String unit = Boolean.TRUE.equals(e.unitMode) ? " / szt." : " / stos";
      float colW = (iw - 8.0F) / 2.0F;
      this.priceCell("Kupno do", e.belowMarketAmount > 0.0 ? "rynek -" + money(e.belowMarketAmount) : money(e.maxPrice) + unit, ix, y + 30.0F, colW, !Boolean.FALSE.equals(e.buyEnabled));
      this.priceCell("Sprzedaż za", money(e.sellPrice) + unit, ix + colW + 8.0F, y + 30.0F, colW, Boolean.TRUE.equals(e.sellEnabled));
      this.divider(ix, y + 72.0F, iw);
      this.text("LIMIT", 11, ix, y + 84.0F, -9737365);
      this.text(
         this.fit("Kup: " + Objects.toString(e.requiredCount, "1") + " szt.   Sprzedaj: " + Objects.toString(e.sellCount, "1") + " szt.", iw, 12),
         12,
         ix,
         y + 102.0F,
         -4342339
      );
      this.divider(ix, y + 126.0F, iw);
      this.text("ENCHANTY", 11, ix, y + 138.0F, -9737365);
      String ench = e.enchantments != null && !e.enchantments.isEmpty() ? EnchantmentRules.format(e.enchantments).replace("minecraft:", "") : "Bez wymagań";
      this.text(this.fit(ench, iw, 12), 12, ix, y + 156.0F, -4342339);
   }

   private static String money(double value) {
      return value % 1.0 == 0.0
         ? String.format(Locale.ROOT, "%,.0f $", value).replace(',', ' ')
         : String.format(Locale.ROOT, "%,.2f $", value).replace(',', ' ');
   }

   private void priceCell(String label, String value, float x, float y, float w, boolean active) {
      this.d.circle(x + 5.0F, y + 7.0F, 4.0F, this.col(active ? -7934036 : -12303292));
      this.text(label, 11, x + 16.0F, y, -7697782);
      this.bold(this.fit(value, w - 16.0F, 13), 13, x + 16.0F, y + 16.0F, active ? -328966 : -7697782);
   }

   private void editorColumn(float x, float y, float w, float h) {
      boolean pending = this.item != null && this.itemIndex < 0;
      float cy = this.header(x, y, "pencil", pending ? "Nowy przedmiot" : "Edycja przedmiotu");
      this.divider(x + 22.0F, cy, w - 44.0F);
      float cx = x + 22.0F;
      float cw = w - 44.0F;
      if (this.item == null) {
         this.text("Wybierz przedmiot z listy po lewej", 13, cx, cy + 16.0F, -9737365);
         this.text("albo dodaj nowy przyciskiem +.", 13, cx, cy + 36.0F, -9737365);
      } else {
         float top = cy + 10.0F;
         float bottom = y + h - 22.0F - (pending ? 44 : 0);
         MenuWindow.Scroll s = this.scrollArea("editor", cx - 6.0F, top, cw + 12.0F, bottom - top);
         this.clip(cx - 6.0F, top, cw + 12.0F, bottom - top);
         float yy = top + 6.0F - s.value;
         float start = yy;
         this.itemIcons.add(new MenuWindow.ItemIcon(this.item, cx - 2.0F, yy, 22.0F, cx - 6.0F, top, cw + 12.0F, bottom - top));
         this.bold(this.fit(MarketDisplayNames.plain(Objects.toString(this.item.name, "Przedmiot")), cw - 30.0F, 14), 14, cx + 26.0F, yy + 3.0F, -328966);
         yy += 30.0F;
         this.text(this.fit(Objects.toString(this.item.material, "minecraft:air"), cw, 11), 11, cx, yy, -8947849);
         yy += 20.0F;
         this.divider(cx, yy, cw);
         yy += 12.0F;
         yy = this.bindField("Nazwa przedmiotu", "item", this.item, "name", "Diament", false, cx, yy, cw);
         yy = this.bindField("Materiał (ID)", "item", this.item, "material", "minecraft:diamond", false, cx, yy, cw);
         if (Boolean.TRUE.equals(this.item.apAuto)) {
            yy = this.bindPair("Kupuj taniej o ($ / k)", "apBuyAmount", "Sprzedawaj taniej o ($ / k)", "apSellAmount", "item", this.item, cx, yy, cw);
            this.checkRow("Zablokuj cenę", "(skan jej nie zmieni)", this.item, "apLocked", cx, yy, cw);
            yy += 36.0F;
            this.text(
               "Cena ze skanu: " + (this.item.apScanPrice > 0.0 ? AutoMarketHistoryManager.formatPrice(this.item.apScanPrice) : "brak - zrób skan (bind)"),
               12,
               cx + 1.0F,
               yy,
               -4868683
            );
            yy += 22.0F;
         } else {
            yy = this.bindPair(
               "Kupuj taniej od rynku o ($ / k)", "belowMarketAmount", "Sprzedawaj taniej od rynku o ($ / k)", "sellBelowMarketAmount", "item", this.item, cx, yy, cw
            );
         }

         yy = this.bindPair("Cena kupna (max)", "maxPrice", "Ilość do kupna", "requiredCount", "item", this.item, cx, yy, cw);
         yy = this.bindPair("Cena sprzedaży (min)", "sellPrice", "Ilość do sprzedaży", "sellCount", "item", this.item, cx, yy, cw);
         this.checkRow("Cena za sztukę", "(nie za stos)", this.item, "unitMode", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Kupowanie", null, this.item, "buyEnabled", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Sprzedawanie", null, this.item, "sellEnabled", cx, yy, cw);
         yy += 34.0F;
         this.divider(cx, yy, cw);
         yy += 12.0F;
         yy = this.bindField("Wymagane lore (tekst; tekst)", "item", this.item, "lore", "np. Unikat", false, cx, yy, cw);
         yy = this.bindField("Zakazane lore", "item", this.item, "bannedLore", "np. Otrucie; Spowolnienie", false, cx, yy, cw);
         yy = this.bindField("Wymagane enchanty", "item", this.item, "enchants", "sharpness=5; unbreaking=3", false, cx, yy, cw);
         yy = this.bindField("Zakazane enchanty", "item", this.item, "excludedEnchants", "binding_curse", false, cx, yy, cw);
         yy = this.fold("item-adv", "Zaawansowane", cx, yy, cw);
         if (this.openFolds.contains("item-adv")) {
            yy = this.bindPair("Custom Model Data", "customModelData", "Min. dni ważności", "minDaysLeft", "item", this.item, cx, yy, cw);
            this.checkRow("Ignoruj Model Data", null, this.item, "ignoreCustomModelData", cx, yy, cw);
            yy += 32.0F;
            yy = this.bindField("Kolor barwnika (RGB int)", "item", this.item, "dyeColor", "", false, cx, yy, cw);
            yy = this.bindField("Tekstura główki", "item", this.item, "headTextureValue", "", false, cx, yy, cw);
            yy = this.bindField("Efekty mikstury (JSON)", "item", this.item, "potionEffects", "[]", false, cx, yy, cw);
         }

         this.endScroll(s, yy - start + 16.0F);
         this.unclip();
         if (pending) {
            float bw = this.buttonWidth("Dodaj do listy", "plus");
            this.button("Dodaj do listy", "plus", cx, bottom + 8.0F, 34.0F, 1, null, this::addPendingItem);
            this.button(
               "Anuluj",
               null,
               cx + bw + 8.0F,
               bottom + 8.0F,
               34.0F,
               0,
               null,
               () -> {
                  this.item = this.itemIndex >= 0 && this.draft != null && this.itemIndex < this.draft.prices.size()
                     ? this.draft.prices.get(this.itemIndex)
                     : null;
                  if (this.item == null && this.draft != null && !this.draft.prices.isEmpty()) {
                     this.itemIndex = 0;
                     this.item = this.draft.prices.get(0);
                  }

                  this.resetItemFields();
               }
            );
         }
      }
   }

   private String serverMode() {
      return this.bool(this.draft, "minestarMode")
         ? "MineStar"
         : (this.bool(this.draft, "rapyMode") ? "Rapy" : (this.bool(this.draft, "aggressiveAnarchiaMode") ? "Anarchia" : "Domyślny"));
   }

   private void setServerMode(String mode) {
      String key = switch (mode) {
         case "Anarchia" -> "aggressiveAnarchiaMode";
         case "Rapy" -> "rapyMode";
         case "MineStar" -> "minestarMode";
         default -> null;
      };
      if (key == null) {
         this.draft.aggressiveAnarchiaMode = false;
         this.draft.rapyMode = false;
         this.draft.minestarMode = false;
         this.draft.ignoreMarketTitle = false;
      } else {
         this.draft.aggressiveAnarchiaMode = key.equals("aggressiveAnarchiaMode");
         this.draft.rapyMode = key.equals("rapyMode");
         this.draft.minestarMode = key.equals("minestarMode");
         if (this.draft.aggressiveAnarchiaMode) {
            this.draft.refreshSlot = 0;
         }

         if (this.draft.rapyMode) {
            this.draft.confirmSlot = 11;
            this.draft.refreshSlot = 1;
            this.draft.ignoreMarketTitle = true;
         }

         if (this.draft.minestarMode) {
            this.draft.ignoreMarketTitle = true;
            this.draft.loreRegex = ProfileCodec.defaults("ref").loreRegex.replace("Koszt|Cena|Price", "Cena|Koszt|Price");
         }
      }

      this.fields.keySet().removeIf(k -> k.startsWith("set:"));
      this.changed(this.draft);
      this.flushChanges();
   }

   private void settingsColumn(float x, float y, float w, float h) {
      float cy = this.header(x, y, "buttons", "Ustawienia");
      this.divider(x + 22.0F, cy, w - 44.0F);
      float cx = x + 22.0F;
      float cw = w - 44.0F;
      float top = cy + 8.0F;
      float bottom = y + h - 22.0F;
      MenuWindow.Scroll s = this.scrollArea("settings", cx - 6.0F, top, cw + 12.0F, bottom - top);
      this.clip(cx - 6.0F, top, cw + 12.0F, bottom - top);
      float yy = top + 6.0F - s.value;
      float start = yy;
      this.textMid("Serwer", 13, cx, yy + 8.0F, -328966, true);
      yy += 20.0F;
      float ddy = yy;
      yy += 42.0F;
      this.checkRow("Auto Reconnect", null, this.draft, "autoReconnect", cx, yy, cw);
      yy += 28.0F;
      this.checkRow("Anti-AFK", "(skakanie)", this.draft, "autoJump", cx, yy, cw);
      yy += 28.0F;
      this.checkRow("Auto Repair", null, this.draft, "autoRepair", cx, yy, cw);
      yy += 28.0F;
      this.checkRow("Auto sprzedaż", null, this.draft, "autoSellEnabled", cx, yy, cw);
      yy += 34.0F;
      this.divider(cx, yy, cw);
      yy += 12.0F;
      boolean unit = this.bool(this.draft, "unitMode");
      this.textMid("Tryb ceny", 13, cx, yy + 8.0F, -328966, true);
      String badge = unit ? "Za sztukę" : "Za stos";
      float bw = this.width(badge, 11, true) + 14.0F;
      this.d.fillRoundedRect(cx + cw - bw, yy, bw, 18.0F, 6.0F, this.col(-15132391));
      this.textMid(badge, 11, cx + cw - bw + 7.0F, yy + 9.0F, -2171170, true);
      yy += 26.0F;
      this.d.fillRoundedRect(cx, yy, cw, 32.0F, 8.0F, this.col(-16053493));
      float half = (cw - 4.0F) / 2.0F;
      this.d.fillRoundedRect(cx + 2.0F + (unit ? 0.0F : half), yy + 2.0F, half, 28.0F, 7.0F, this.col(-14737633));
      this.textMid("Za sztukę", 12, cx + 2.0F + (half - this.width("Za sztukę", 12, true)) / 2.0F, yy + 16.0F, unit ? -328966 : -7697782, true);
      this.textMid("Za stos", 12, cx + 2.0F + half + (half - this.width("Za stos", 12, true)) / 2.0F, yy + 16.0F, !unit ? -328966 : -7697782, true);
      this.hit(cx, yy, cw / 2.0F, 32.0F, () -> {
         if (!unit) {
            this.setBool(this.draft, "unitMode", true);
         }
      });
      this.hit(cx + cw / 2.0F, yy, cw / 2.0F, 32.0F, () -> {
         if (unit) {
            this.setBool(this.draft, "unitMode", false);
         }
      });
      yy += 44.0F;
      this.divider(cx, yy, cw);
      yy += 14.0F;
      this.slider("Odświeżanie", this.draft, "marketNextDelayMs", cx, yy, cw, 1.0F, 1000.0F, 1.0F, " ms");
      yy += 40.0F;
      this.slider("Potwierdzenie", this.draft, "marketConfirmDelayMs", cx, yy, cw, 0.0F, 1000.0F, 1.0F, " ms");
      yy += 40.0F;
      this.slider("Restart rynku", this.draft, "marketRestartDelayMs", cx, yy, cw, 0.0F, 5000.0F, 10.0F, " ms");
      yy += 40.0F;
      this.slider("Auto-skan rynku co", this.draft, "autoScanMinutes", cx, yy, cw, 0.0F, 60.0F, 1.0F, " min");
      yy += 40.0F;
      this.checkRow("Tryb szybki", "(skraca delaye: 20 / 40 / 200 ms)", this.draft, "fastMode", cx, yy, cw);
      yy += 36.0F;
      this.checkRow("Automatyczne ceny (od skanu)", "(ceny z bindu J: skan całego rynku)", this.draft, "autoPrice", cx, yy, cw);
      yy += 36.0F;
      this.slider("Ceny ważne przez", this.draft, "apStaleMinutes", cx, yy, cw, 10.0F, 1440.0F, 10.0F, " min");
      yy += 40.0F;
      this.slider("Maks. skok ceny przy skanie", this.draft, "apJumpPercent", cx, yy, cw, 5.0F, 90.0F, 5.0F, " %");
      yy += 40.0F;
      this.slider("Pilnuj skoku ceny przez", this.draft, "apJumpWindowMinutes", cx, yy, cw, 30.0F, 2880.0F, 30.0F, " min");
      yy += 40.0F;
      this.checkRow("Odświeżanie stronami (następna / poprzednia)", "(zamiast klikania w siekierkę)", this.draft, "pageFlip", cx, yy, cw);
      yy += 36.0F;
      this.slider("Odstęp klików stron", this.draft, "flipDelayMs", cx, yy, cw, 10.0F, 300.0F, 5.0F, " ms");
      yy += 40.0F;
      this.checkRow("Sprawdź cenę w /ah po drogim zakupie", "(wpisuje /ah nazwa_przedmiotu)", this.draft, "ahLookup", cx, yy, cw);
      yy += 36.0F;
      this.slider("Próg drogiego zakupu", this.draft, "ahLookupThreshold", cx, yy, cw, 0.0F, 200000.0F, 1000.0F, " $");
      yy += 40.0F;
      this.checkRow("Odbieraj wygasłe i wystawiaj ponownie", "(z Rynku, Twoje przedmioty)", this.draft, "expiredRelist", cx, yy, cw);
      yy += 36.0F;
      this.slider("Sprawdzaj wygasłe co", this.draft, "expiredCheckMinutes", cx, yy, cw, 1.0F, 30.0F, 1.0F, " min");
      yy += 40.0F;
      this.slider("Zniżka przy ponownym wystawieniu", this.draft, "relistDiscountPercent", cx, yy, cw, 0.0F, 20.0F, 1.0F, " %");
      yy += 40.0F;
      this.slider("Odstęp sprzedaży", this.draft, "sellInterval", cx, yy, cw, 0.1F, 5.0F, 0.1F, " s");
      yy += 40.0F;
      this.slider("Podatek", this.draft, "sellTax", cx, yy, cw, 0.0F, 25.0F, 0.1F, " %");
      yy += 40.0F;
      this.slider("Reconnect po", this.draft, "reconnectDelayMs", cx, yy, cw, 0.0F, 30.0F, 1.0F, " s");
      yy += 42.0F;
      this.divider(cx, yy, cw);
      yy += 8.0F;
      yy = this.fold("set-adv", "Zaawansowane (sloty, komendy)", cx, yy, cw);
      if (this.openFolds.contains("set-adv")) {
         this.sectionLabel("Sloty w GUI rynku", cx, yy);
         yy += 20.0F;
         this.slider("Slot potwierdzenia", this.draft, "confirmSlot", cx, yy, cw, 0.0F, 53.0F, 1.0F, "");
         yy += 40.0F;
         this.slider("Slot odświeżania", this.draft, "refreshSlot", cx, yy, cw, 0.0F, 53.0F, 1.0F, "");
         yy += 40.0F;
         this.slider("Slot sortowania", this.draft, "sortingSlot", cx, yy, cw, 0.0F, 53.0F, 1.0F, "");
         yy += 40.0F;
         this.slider("Następna strona", this.draft, "marketNextPageSlot", cx, yy, cw, 0.0F, 53.0F, 1.0F, "");
         yy += 40.0F;
         if (this.bool(this.draft, "minestarMode")) {
            this.slider("MineStar - następna", this.draft, "minestarNextSlot", cx, yy, cw, 0.0F, 53.0F, 1.0F, "");
            yy += 40.0F;
            this.slider("MineStar - poprzednia", this.draft, "minestarPrevSlot", cx, yy, cw, 0.0F, 53.0F, 1.0F, "");
            yy += 40.0F;
         }

         this.slider("Próby potwierdzenia", this.draft, "confirmAttempts", cx, yy, cw, 1.0F, 5.0F, 1.0F, "");
         yy += 40.0F;
         this.slider("Mnożnik restartu", this.draft, "restartMultiplier", cx, yy, cw, 1.0F, 5.0F, 1.0F, "x");
         yy += 44.0F;
         this.sectionLabel("Komendy i rozpoznawanie", cx, yy);
         yy += 20.0F;
         this.checkRow("Ignoruj tytuł rynku", null, this.draft, "ignoreMarketTitle", cx, yy, cw);
         yy += 32.0F;
         yy = this.bindField("Komendy rynku (oddziel ;)", "set", this.draft, "marketCommands", "/ah; /market", false, cx, yy, cw);
         yy = this.bindField("Tytuł GUI rynku", "set", this.draft, "marketGuiTitle", "", false, cx, yy, cw);
         yy = this.bindField("Komenda sprzedaży", "set", this.draft, "sellCommand", "/wystaw {quantity} {price}", false, cx, yy, cw);
         yy = this.bindField("Regex ceny", "set", this.draft, "loreRegex", "Cena: (\\d+)", false, cx, yy, cw);
         yy = this.bindField("Regex sprzedawcy", "set", this.draft, "loreSellerRegex", "", false, cx, yy, cw);
         yy = this.bindField("Nazwa przycisku potwierdzenia", "set", this.draft, "confirmItemName", "", false, cx, yy, cw);
         yy = this.bindField("Tekst sortowania", "set", this.draft, "sortingKeyword", "najnowsz", false, cx, yy, cw);
      }

      this.dropdownBox("server", this.serverMode(), List.of("Domyślny", "Anarchia", "Rapy", "MineStar"), cx, ddy, cw, this::setServerMode);
      this.endScroll(s, yy - start + 16.0F);
      this.unclip();
   }

   private void dropdownPopup() {
      float h = this.ddOptions.size() * 30 + 8;
      this.d.fillOutlinedRoundedRect(this.ddX, this.ddY, this.ddW, h, 10.0F, 1.0F, this.col(-14013910), this.col(-15921907));
      float yy = this.ddY + 4.0F;

      for (String option : this.ddOptions) {
         boolean hov = this.over(this.ddX + 4.0F, yy, this.ddW - 8.0F, 30.0F);
         boolean sel = option.equals(this.ddValue);
         if (hov || sel) {
            this.d.fillRoundedRect(this.ddX + 4.0F, yy, this.ddW - 8.0F, 30.0F, 7.0F, this.col(hov ? -14869219 : -15395563));
         }

         this.textMid(option, 13, this.ddX + 14.0F, yy + 15.0F, sel ? -328966 : -3158065, sel);
         if (sel) {
            this.icon("checkmark", this.ddX + this.ddW - 28.0F, yy + 8.0F, 14.0F, -328966);
         }

         this.hits.add(new MenuWindow.Hit(this.ddX + 4.0F, yy, this.ddW - 8.0F, 30.0F, () -> {
            Consumer<String> pick = this.ddPick;
            this.dropdown = null;
            this.action(() -> pick.accept(option));
            MarketSounds.tick();
         }));
         this.target("opt:" + option, this.ddX + 4.0F, yy, this.ddW - 8.0F, 30.0F);
         yy += 30.0F;
      }
   }

   private void history() {
      float x = this.contentX();
      float y = this.contentY();
      float w = this.contentW();
      float h = this.contentH();
      this.panel(x, y, w, h);
      float cy = this.header(x, y, "time", "Historia rynku");
      this.divider(x + 22.0F, cy, w - 44.0F);
      float bw = this.buttonWidth("Reset sesji", "arrow_rotation");
      this.button(
         "Reset sesji",
         "arrow_rotation",
         x + w - 22.0F - bw,
         y + 22.0F - 6.0F,
         32.0F,
         0,
         null,
         () -> this.confirm("Wyzerować statystyki sesji?", this.market::resetHistory)
      );
      float cx = x + 22.0F;
      float cw = w - 44.0F;
      this.text(this.market.statistics(), 13, cx, cy + 16.0F, -4342339);
      this.text(this.market.finances(), 13, cx, cy + 38.0F, -2171170);
      float ty = cy + 70.0F;
      this.d.fillRoundedRect(cx, ty, cw, 32.0F, 8.0F, this.col(-16053493));
      this.text("PRZEDMIOT", 11, cx + 14.0F, ty + 11.0F, -8750470);
      this.text("ILOŚĆ", 11, cx + cw - 260.0F, ty + 11.0F, -8750470);
      this.text("CENA", 11, cx + cw - 140.0F, ty + 11.0F, -8750470);
      float ly = ty + 42.0F;
      float lh = y + h - 22.0F - ly;
      MenuWindow.Scroll s = this.scrollArea("history", cx, ly, cw, lh);
      this.clip(cx, ly, cw, lh);
      float yy = ly - s.value;

      for (SearchAutomationController.SnipeEntry entry : this.market.history()) {
         this.text(this.fit(MarketDisplayNames.plain(entry.name), cw - 320.0F, 13), 13, cx + 14.0F, yy + 8.0F, -2171170);
         this.text(String.valueOf(entry.count), 13, cx + cw - 260.0F, yy + 8.0F, -4342339);
         this.text(String.valueOf(entry.price), 13, cx + cw - 140.0F, yy + 8.0F, -4342339);
         this.divider(cx + 8.0F, yy + 34.0F, cw - 16.0F);
         yy += 36.0F;
      }

      if (this.market.history().isEmpty()) {
         this.bold("Jeszcze bez transakcji", 17, cx + (cw - this.width("Jeszcze bez transakcji", 17, true)) / 2.0F, ly + 120.0F, -328966);
         String t = "Potwierdzone zakupy pojawią się tutaj.";
         this.text(t, 13, cx + (cw - this.width(t, 13, false)) / 2.0F, ly + 150.0F, -8750470);
      }

      this.endScroll(s, yy + s.value - ly);
      this.unclip();
   }

   private void bought() {
      float x = this.contentX();
      float y = this.contentY();
      float w = this.contentW();
      float h = this.contentH();
      this.panel(x, y, w, h);
      float cy = this.header(x, y, "items", "Kupione przedmioty");
      this.divider(x + 22.0F, cy, w - 44.0F);
      float bw = this.buttonWidth("Wyczyść", "arrow_rotation");
      this.button(
         "Wyczyść",
         "arrow_rotation",
         x + w - 22.0F - bw,
         y + 22.0F - 6.0F,
         32.0F,
         0,
         null,
         () -> this.confirm("Wyczyścić listę kupionych przedmiotów?", PurchaseLog::clear)
      );
      float cx = x + 22.0F;
      float cw = w - 44.0F;
      List<PurchaseLog.Entry> list = PurchaseLog.all();
      this.text("Kupione: " + list.size() + "   Wydane razem: " + AutoMarketHistoryManager.formatPrice(PurchaseLog.totalSpent()) + "   Zysk netto: " + AutoMarketHistoryManager.formatPrice(PurchaseLog.totalProfit()), 13, cx, cy + 16.0F, -4342339);
      float ty = cy + 50.0F;
      this.d.fillRoundedRect(cx, ty, cw, 32.0F, 8.0F, this.col(-16053493));
      this.text("DATA", 11, cx + 44.0F, ty + 11.0F, -8750470);
      this.text("PRZEDMIOT", 11, cx + 150.0F, ty + 11.0F, -8750470);
      this.text("ILOŚĆ", 11, cx + cw - 470.0F, ty + 11.0F, -8750470);
      this.text("KUPIONO ZA", 11, cx + cw - 390.0F, ty + 11.0F, -8750470);
      this.text("SPRZEDANO", 11, cx + cw - 270.0F, ty + 11.0F, -8750470);
      this.text("ZYSK", 11, cx + cw - 130.0F, ty + 11.0F, -8750470);
      float ly = ty + 42.0F;
      float lh = y + h - 22.0F - ly;
      MenuWindow.Scroll s = this.scrollArea("bought", cx, ly, cw, lh);
      this.clip(cx, ly, cw, lh);
      float yy = ly - s.value;

      for (PurchaseLog.Entry entry : list) {
         this.text(entry.when(), 13, cx + 44.0F, yy + 8.0F, -8750470);
         if (entry.item != null && !entry.item.isEmpty()) {
            PriceEntry iconEntry = this.boughtIcons.computeIfAbsent(entry.item, k -> {
               PriceEntry pe = new PriceEntry();
               pe.material = k;
               return pe;
            });
            this.itemIcons.add(new MenuWindow.ItemIcon(iconEntry, cx + 14.0F, yy + 5.0F, 20.0F, cx, ly, cw, lh));
         }

         this.text(this.fit(MarketDisplayNames.plain(entry.name), cw - 700.0F, 13), 13, cx + 150.0F, yy + 8.0F, -2171170);
         this.text(String.valueOf(entry.count), 13, cx + cw - 470.0F, yy + 8.0F, -4342339);
         this.text(AutoMarketHistoryManager.formatPrice(entry.price), 13, cx + cw - 390.0F, yy + 8.0F, -4342339);
         this.text(entry.soldQty > 0 ? entry.soldQty + "/" + entry.count + "  " + AutoMarketHistoryManager.formatPrice(entry.soldNet) : "-", 13, cx + cw - 270.0F, yy + 8.0F, -4342339);
         this.text(entry.soldQty > 0 ? AutoMarketHistoryManager.formatPrice(entry.profit()) : "-", 13, cx + cw - 130.0F, yy + 8.0F, entry.soldQty <= 0 ? -8750470 : (entry.profit() >= 0.0 ? -11141291 : -43691));
         this.divider(cx + 8.0F, yy + 34.0F, cw - 16.0F);
         yy += 36.0F;
      }

      if (list.isEmpty()) {
         this.bold("Jeszcze nic nie kupiono", 17, cx + (cw - this.width("Jeszcze nic nie kupiono", 17, true)) / 2.0F, ly + 120.0F, -328966);
         String t = "Kupione przedmioty pojawią się tutaj i zostaną zapisane.";
         this.text(t, 13, cx + (cw - this.width(t, 13, false)) / 2.0F, ly + 150.0F, -8750470);
      }

      this.endScroll(s, yy + s.value - ly);
      this.unclip();
   }

   private void configs() {
      float x = this.contentX();
      float y = this.contentY();
      float h = this.contentH();
      float lw = 340.0F;
      float rw = this.contentW() - lw - 16.0F;
      float rx = x + lw + 16.0F;
      this.panel(x, y, lw, h);
      this.panel(rx, y, rw, h);
      float cy = this.header(x, y, "plus", "Utwórz lub importuj");
      this.divider(x + 22.0F, cy, lw - 44.0F);
      float cx = x + 22.0F;
      float cw = lw - 44.0F;
      float yy = cy + 16.0F;
      this.text("Nowy pusty profil", 12, cx + 1.0F, yy, -4868683);
      yy += 17.0F;
      this.drawField(this.newProfile, cx, yy, cw - 92.0F, 32.0F, "pencil", false);
      this.target("field:newProfile", cx, yy, cw - 92.0F, 32.0F);
      this.button("Utwórz", null, cx + cw - 84.0F, yy, 32.0F, 1, null, () -> {
         String n = this.newProfile.in.text().trim();
         if (n.isEmpty()) {
            throw new IllegalArgumentException("Wpisz nazwę profilu");
         }

         this.market.create(n);
         this.newProfile.in.clearText();
         this.reloadDraft();
         if (Boolean.TRUE.equals(this.flags.newProfileAuto) && this.draft != null) {
            this.draft.autoPrice = true;
            this.changed(this.draft);
            this.flushChanges();
         }

         this.status = "Utworzono profil " + n;
      });
      yy += 40.0F;
      this.checkRow("Automatyczne ceny", "(wpisujesz o ile taniej; ceny z bindu)", this.flags, "newProfileAuto", cx, yy, cw);
      yy += 40.0F;
      yy += 4.0F;
      this.divider(cx, yy, cw);
      yy += 14.0F;
      this.button("Import JSON ze schowka", "copy", cx, yy, 32.0F, 0, null, () -> {
         this.market.importProfile(MinecraftClient.getInstance().keyboard.getClipboard());
         this.reloadDraft();
         this.status = "Zaimportowano profil";
      });
      yy += 50.0F;
      this.text("Jak to działa", 12, cx, yy, -7697782);
      yy += 20.0F;

      for (String line : new String[]{
         "Profil = lista przedmiotów + ustawienia.",
         "Wczytaj profil przyciskiem z trójkątem.",
         "Hasła i webhooki zostają tylko u Ciebie."
      }) {
         this.text(line, 12, cx, yy, -9737365);
         yy += 19.0F;
      }

      List<ServerEntry> profiles = this.market.profiles();
      float hy = this.header(rx, y, "folder_fill", "Configi (" + profiles.size() + ")");
      this.divider(rx + 22.0F, hy, rw - 44.0F);
      float lx = rx + 22.0F;
      float lwid = rw - 44.0F;
      float ly = hy + 12.0F;
      float lh = y + h - 22.0F - ly;
      MenuWindow.Scroll s = this.scrollArea("configs", lx - 6.0F, ly, lwid + 12.0F, lh);
      this.clip(lx - 6.0F, ly, lwid + 12.0F, lh);
      float ry = ly - s.value;
      String active = this.market.profile() == null ? "" : this.market.profile().profileName;

      for (ServerEntry p : profiles) {
         if (ry + 60.0F >= ly && ry <= ly + lh) {
            this.configRow(p, lx, ry, lwid, p.profileName.equals(active));
         }

         ry += 66.0F;
      }

      List<CloudLibrary.Entry> shares = List.of();

      if (!shares.isEmpty()) {
         ry += 6.0F;
         this.sectionLabel("Twoje udostępnione configi", lx, ry);
         ry += 22.0F;

         for (CloudLibrary.Entry share : shares) {
            if (ry + 50.0F >= ly && ry <= ly + lh) {
               boolean hov = this.over(lx, ry, lwid, 48.0F);
               this.d.fillRoundedRect(lx, ry, lwid, 48.0F, 12.0F, this.col(hov ? -15592942 : -16053493));
               this.icon("cloud", lx + 16.0F, ry + 16.0F, 16.0F, -328966);
               this.bold(this.fit(share.name(), lwid - 200.0F, 13), 13, lx + 44.0F, ry + 9.0F, -328966);
               this.text(share.code(), 11, lx + 44.0F, ry + 28.0F, -8750470);
               CloudLibrary.Entry sh = share;
               this.hit(lx, ry, lwid, 48.0F, () -> this.shareDialog(sh));
            }

            ry += 54.0F;
         }
      }

      this.endScroll(s, ry + s.value - ly);
      this.unclip();
   }

   private void configRow(ServerEntry p, float x, float y, float w, boolean active) {
      boolean hov = this.over(x, y, w, 60.0F);
      this.d.fillOutlinedRoundedRect(x, y, w, 60.0F, 12.0F, 1.0F, this.col(active ? -12961222 : -15329770), this.col(hov ? -15658735 : -16053493));
      this.d.fillRoundedRect(x + 12.0F, y + 12.0F, 36.0F, 36.0F, 9.0F, this.col(-15132391));
      this.icon("folder_fill", x + 22.0F, y + 22.0F, 16.0F, -328966);
      this.bold(this.fit(p.profileName, w - 330.0F, 14), 14, x + 60.0F, y + 12.0F, -328966);
      this.text(p.prices.size() + " przedmiotów", 12, x + 60.0F, y + 33.0F, -8750470);
      if (active) {
         String a = "Aktywny";
         float aw = this.width(a, 11, true) + 14.0F;
         float ax = x + 60.0F + Math.min(w - 330.0F, this.width(p.profileName, 14, true)) + 10.0F;
         this.d.fillRoundedRect(ax, y + 12.0F, aw, 18.0F, 9.0F, this.col(-328966));
         this.textMid(a, 11, ax + 7.0F, y + 21.0F, -16448251, true);
      }

      String name = p.profileName;
      float bx = x + w - 12.0F - 34.0F;
      this.button("", "trash", bx, y + 13.0F, 34.0F, 2, "Usuń profil", () -> this.confirm("Usunąć profil „" + name + "”?", () -> this.action(() -> {
         this.market.delete(name);
         this.reloadDraft();
      })));
      bx -= 40.0F;
      this.button("", "pencil", bx, y + 13.0F, 34.0F, 2, "Zmień nazwę", () -> this.prompt("Zmień nazwę profilu", "Nowa nazwa", v -> {
         this.market.select(name);
         this.market.rename(v);
         this.reloadDraft();
      }));
      bx -= 40.0F;
      this.button("", "copy", bx, y + 13.0F, 34.0F, 2, "Kopiuj JSON", () -> {
         this.market.select(name);
         MinecraftClient.getInstance().keyboard.setClipboard(this.market.exportProfile());
         this.reloadDraft();
         this.status = "Skopiowano JSON profilu";
      });
      bx -= 40.0F;
      this.target("cfg:" + name, x, y, w, 60.0F);
      if (!active) {
         this.button("", "dottedPlay", bx, y + 13.0F, 34.0F, 2, "Wczytaj profil", () -> {
            this.flushChanges();
            this.market.select(name);
            this.selectedProfile = name;
            this.itemIndex = -1;
            this.reloadDraft();
            this.status = "Wczytano " + name;
         });
      }
   }

   private void settingsPage() {
      float pw = (this.contentW() - 32.0F) / 3.0F;
      float ph = this.contentH();
      float py = this.contentY();
      float p0 = this.contentX();
      float p1 = p0 + pw + 16.0F;
      float p2 = p1 + pw + 16.0F;
      this.panel(p0, py, pw, ph);
      this.panel(p1, py, pw, ph);
      this.panel(p2, py, pw, ph);
      if (this.draft == null) {
         this.bold("Brak aktywnego profilu", 17, p0 + 22.0F, py + 22.0F, -328966);
      } else {
         float cy = this.header(p0, py, "buttons", "Skróty i HUD");
         this.divider(p0 + 22.0F, cy, pw - 44.0F);
         float cx = p0 + 22.0F;
         float cw = pw - 44.0F;
         float top = cy + 8.0F;
         float bottom = py + ph - 22.0F;
         MenuWindow.Scroll s = this.scrollArea("set1", cx - 6.0F, top, cw + 12.0F, bottom - top);
         this.clip(cx - 6.0F, top, cw + 12.0F, bottom - top);
         float yy = top + 6.0F - s.value;
         float start = yy;
         this.sectionLabel("Skróty klawiszowe", cx, yy);
         yy += 20.0F;
         this.keyRow("Otwórz panel", "openBind", cx, yy, cw);
         yy += 34.0F;
         this.keyRow("Szybkie dodawanie", "quickAddBind", cx, yy, cw);
         yy += 34.0F;
         this.keyRow("Start / Stop rynku", "scanKey", cx, yy, cw);
         yy += 34.0F;
         this.text("Esc lub Backspace usuwa skrót.", 11, cx, yy, -10526881);
         yy += 24.0F;
         this.divider(cx, yy, cw);
         yy += 12.0F;
         this.sectionLabel("HUD na ekranie", cx, yy);
         yy += 20.0F;
         this.checkRow("Pokazuj także po zatrzymaniu", null, this.hudDraft, "hudAlwaysDisplay", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Status", null, this.hudDraft, "hudStatus", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Kupiono", null, this.hudDraft, "hudBought", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Sprzedano", null, this.hudDraft, "hudSold", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Wystawiono", null, this.hudDraft, "hudListed", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Zysk", null, this.hudDraft, "hudProfit", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Saldo", null, this.hudDraft, "hudWallet", cx, yy, cw);
         yy += 34.0F;
         this.slider("Ostatnie zakupy w HUD", this.hudDraft, "hudHistoryLimit", cx, yy, cw, 0.0F, 10.0F, 1.0F, "");
         yy += 40.0F;
         this.slider("Pozycja X", this.hudDraft, "hudX", cx, yy, cw, 0.0F, 2000.0F, 1.0F, " px");
         yy += 40.0F;
         this.slider("Pozycja Y", this.hudDraft, "hudY", cx, yy, cw, 0.0F, 1200.0F, 1.0F, " px");
         yy += 40.0F;
         this.endScroll(s, yy - start + 16.0F);
         this.unclip();
         cy = this.header(p1, py, "display", "Wygląd i powiadomienia");
         this.divider(p1 + 22.0F, cy, pw - 44.0F);
         cx = p1 + 22.0F;
         top = cy + 8.0F;
         s = this.scrollArea("set2", cx - 6.0F, top, cw + 12.0F, bottom - top);
         this.clip(cx - 6.0F, top, cw + 12.0F, bottom - top);
         yy = top + 6.0F - s.value;
         start = yy;
         this.sectionLabel("Podświetlanie okazji w GUI", cx, yy);
         yy += 20.0F;
         this.checkRow("Podświetlaj przedmioty", null, cx, yy, cw, !"None".equals(this.draft.highlightMode), () -> {
            this.draft.highlightMode = "None".equals(this.draft.highlightMode) ? "Border" : "None";
            this.changed(this.draft);
            this.flushChanges();
         });
         yy += 32.0F;
         yy = this.colorRow("Kolor okazji", "highlightColor", cx, yy, cw);
         yy = this.colorRow("Kolor limitu (stos)", "highlightColorStack", cx, yy, cw);
         this.checkRow("Historia zakupów w HUD", null, this.draft, "showHistory", cx, yy, cw);
         yy += 34.0F;
         this.divider(cx, yy, cw);
         yy += 12.0F;
         this.sectionLabel("Discord", cx, yy);
         yy += 20.0F;
         yy = this.bindField("Webhook URL", "set", this.draft, "webhookUrl", "https://discord.com/api/webhooks/...", true, cx, yy, cw);
         this.checkRow("Dołącz zrzut ekranu", null, this.draft, "webhookScreenshot", cx, yy, cw);
         yy += 34.0F;
         this.text("Webhook zostaje lokalnie, nie trafia do eksportu.", 11, cx, yy, -10526881);
         yy += 24.0F;
         this.endScroll(s, yy - start + 16.0F);
         this.unclip();
         cy = this.header(p2, py, "cloud", "Połączenie");
         this.divider(p2 + 22.0F, cy, pw - 44.0F);
         cx = p2 + 22.0F;
         top = cy + 8.0F;
         s = this.scrollArea("set3", cx - 6.0F, top, cw + 12.0F, bottom - top);
         this.clip(cx - 6.0F, top, cw + 12.0F, bottom - top);
         yy = top + 6.0F - s.value;
         start = yy;
         this.checkRow("Konto premium", null, this.draft, "usePremiumAccount", cx, yy, cw);
         yy += 32.0F;
         if (!this.bool(this.draft, "usePremiumAccount")) {
            yy = this.bindField("Komenda logowania", "set", this.draft, "loginCommand", "/login {password}", false, cx, yy, cw);
            yy = this.bindField("Hasło (tylko lokalnie)", "set", this.draft, "loginPassword", "", true, cx, yy, cw);
         } else {
            this.text("Wyłącz, jeśli grasz na koncie non-premium", 11, cx, yy, -10526881);
            yy += 16.0F;
            this.text("i serwer wymaga /login.", 11, cx, yy, -10526881);
            yy += 26.0F;
         }

         this.divider(cx, yy, cw);
         yy += 12.0F;
         yy = this.bindField("Adresy serwerów (JSON)", "set", this.draft, "domains", "[\"anarchia.gg\"]", false, cx, yy, cw);
         this.checkRow("Diagnostyka ekranu", null, this.draft, "debugScreenInfo", cx, yy, cw);
         yy += 28.0F;
         this.checkRow("Dźwięki panelu", null, cx, yy, cw, MarketSounds.enabled(), MarketSounds::toggle);
         yy += 34.0F;
         this.endScroll(s, yy - start + 16.0F);
         this.unclip();
      }
   }

   private float colorRow(String label, String key, float x, float y, float w) {
      String value = Objects.toString(get(this.draft, key), "#FFFFFFFF");

      int rgb;
      try {
         rgb = (int)Long.parseLong(value.substring(1), 16) | 0xFF000000;
      } catch (Exception e) {
         rgb = -1;
      }

      this.textMid(label, 13, x, y + 15.0F, -2171170, true);
      this.d.fillOutlinedRoundedRect(x + w - 112.0F, y + 3.0F, 24.0F, 24.0F, 6.0F, 1.0F, this.col(-13421773), this.col(rgb));
      float bw = this.buttonWidth("Zmień", null);
      this.button("Zmień", null, x + w - bw, y + 1.0F, 28.0F, 0, null, () -> {
         this.colorKey = key;
         this.colorLabel = label;
         this.colorPicker = new MarketColorPicker(value);
      });
      return y + 38.0F;
   }

   private void shareDialog(CloudLibrary.Entry share) {
      this.dialog = "Kod: " + share.code();
      this.dialogField = null;
      this.confirmed = () -> {};
      this.shared = share;
   }

   private void confirm(String title, Runnable yes) {
      this.dialog = title;
      this.confirmed = yes;
      this.dialogField = null;
      this.shared = null;
   }

   private void prompt(String title, String placeholder, MenuWindow.TextWork accept) {
      this.dialog = title;
      this.shared = null;
      this.dialogField = new MenuWindow.InputBox(placeholder, "", false, null);
      this.confirmed = () -> this.action(() -> accept.run(this.dialogField.in.text().trim()));
   }

   private void dialog() {
      this.hits.clear();
      this.shownFields.clear();
      this.d.fillRoundedRect(this.x(), this.y(), this.width(), this.height(), 32.0F, this.col(-1342177280));
      float w = 440.0F;
      float h = this.shared != null ? 250.0F : 200.0F;
      float xx = this.x() + (this.width() - w) / 2.0F;
      float yy = this.y() + (this.height() - h) / 2.0F;
      this.d.fillOutlinedRoundedRect(xx, yy, w, h, 16.0F, 1.0F, this.col(-14277082), this.col(-16053493));
      this.bold(this.fit(this.dialog, w - 48.0F, 17), 17, xx + 24.0F, yy + 24.0F, -328966);
      if (this.shared != null) {
         CloudLibrary.Entry s = this.shared;
         this.button("Kopiuj kod", "copy", xx + 24.0F, yy + 70.0F, 34.0F, 0, null, () -> MinecraftClient.getInstance().keyboard.setClipboard(s.code()));
         this.button(
            "Kopiuj klucz właściciela", "copy", xx + 24.0F, yy + 112.0F, 34.0F, 0, null, () -> MinecraftClient.getInstance().keyboard.setClipboard(s.ownerKey())
         );
         this.button(
            "Usuń z chmury",
            "trash",
            xx + 24.0F,
            yy + 154.0F,
            34.0F,
            0,
            null,
            () -> this.confirm("Usunąć własny config z chmury?", () -> this.market.deleteShare(s))
         );
      } else {
         if (this.dialogField != null) {
            this.drawField(this.dialogField, xx + 24.0F, yy + 70.0F, w - 48.0F, 34.0F, "pencil", false);
         } else {
            this.text("Tej operacji nie można cofnąć.", 13, xx + 24.0F, yy + 66.0F, -7697782);
         }

         this.button("Potwierdź", "checkmark", xx + 24.0F, yy + h - 58.0F, 34.0F, 1, null, () -> {
            Runnable run = this.confirmed;
            this.dialog = "";
            run.run();
         });
      }

      float cw = this.buttonWidth("Zamknij", "cross");
      this.button("Zamknij", "cross", xx + w - 24.0F - cw, yy + h - 58.0F, 34.0F, 0, null, () -> this.dialog = "");
   }

   private void colorDialog() {
      this.hits.clear();
      this.shownFields.clear();
      float w = 420.0F;
      float h = 440.0F;
      float xx = this.x() + (this.width() - w) / 2.0F;
      float yy = this.y() + (this.height() - h) / 2.0F;
      this.d.fillRoundedRect(this.x(), this.y(), this.width(), this.height(), 32.0F, this.col(-1342177280));
      this.d.fillOutlinedRoundedRect(xx, yy, w, h, 16.0F, 1.0F, this.col(-14277082), this.col(-16053493));
      this.bold(this.colorLabel, 17, xx + 24.0F, yy + 24.0F, -328966);
      this.colorPicker.draw(this.d, xx + 24.0F, yy + 60.0F);
      this.button("Zastosuj", "checkmark", xx + 24.0F, yy + 390.0F, 34.0F, 1, null, () -> {
         String value = this.colorPicker.value();
         fieldOf(this.draft, this.colorKey).set(this.draft, value);
         this.colorPicker = null;
         this.changed(this.draft);
         this.flushChanges();
      });
      float cw = this.buttonWidth("Anuluj", "cross");
      this.button("Anuluj", "cross", xx + w - 24.0F - cw, yy + 390.0F, 34.0F, 0, null, () -> this.colorPicker = null);
   }

   @Override
   public boolean handleInput(InputEventContext e, boolean blocked) {
      InputEvent ev = e.inputEvent();
      PixelPoint lm = e.logicalMousePosition();
      this.mx = lm.x();
      this.my = lm.y();
      if (ev instanceof MouseButtonInput mouse && mouse.action().press()) {
         this.flushChanges();
      }

      if (this.colorPicker != null) {
         boolean used = this.colorPicker.handleInput(e);
         if (!used) {
            this.clickHits(ev);
         }

         return true;
      } else if (this.captureKey != null && ev instanceof KeyInput key && key.keyAction().press()) {
         String k = this.captureKey;
         this.captureKey = null;
         this.action(() -> {
            fieldOf(this.draft, k).set(this.draft, key.keyCode() != 256 && key.keyCode() != 259 ? key.keyCode() : -1);
            this.changed(this.draft);
            this.flushChanges();
         });
         return true;
      } else {
         if (this.draggedSlider != null) {
            if (ev instanceof CursorMoveInput) {
               this.dragSlider(this.mx);
               return true;
            }

            if (ev instanceof MouseButtonInput m && m.button() == 0 && m.action().release()) {
               this.dragSlider(this.mx);
               this.draggedSlider = null;
               this.flushChanges();
               return true;
            }
         }

         boolean used = false;

         for (MenuWindow.InputBox f : List.copyOf(this.shownFields)) {
            used |= f.in.handleInput(e, false);
         }

         if (ev instanceof MouseButtonInput m && m.button() == 0 && m.action().press()) {
            if (this.captureKey != null) {
               this.captureKey = null;
            }

            if (this.dropdown != null) {
               boolean inPopup = this.mx >= this.ddX
                  && this.mx <= this.ddX + this.ddW
                  && this.my >= this.ddY
                  && this.my <= this.ddY + this.ddOptions.size() * 30 + 8.0F;
               if (!inPopup) {
                  this.dropdown = null;
                  this.clickHits(ev);
                  return true;
               }
            }

            if (this.clickHits(ev)) {
               return true;
            }

            if ((
                  used
                     || !this.dialog.isEmpty()
                     || !(this.mx >= this.contentX())
                     || !(this.mx <= this.contentX() + this.contentW())
                     || !(this.my >= this.oy())
                     || !(this.my <= this.oy() + 48.0F)
               )
               && (
                  used
                     || !this.dialog.isEmpty()
                     || !(this.mx >= this.ox())
                     || !(this.mx <= this.ox() + 224.0F)
                     || !(this.my >= this.oy())
                     || !(this.my <= this.oy() + 52.0F)
               )) {
               return used || this.mx >= this.x() && this.mx <= this.x() + this.width() && this.my >= this.y() && this.my <= this.y() + this.height();
            }

            this.dragging = true;
            this.dragX = this.mx - this.x();
            this.dragY = this.my - this.y();
            return true;
         } else {
            if (ev instanceof MouseButtonInput m && m.action().release()) {
               this.dragging = false;
               this.flushChanges();
            }

            if (ev instanceof CursorMoveInput && this.dragging) {
               LayoutScaleContext l = RynekUiContext.get().layout;
               this.setPosition(
                  Math.max(0.0F, Math.min(l.logicalWidth() - this.width(), this.mx - this.dragX)),
                  Math.max(0.0F, Math.min(l.logicalHeight() - this.height(), this.my - this.dragY))
               );
               return true;
            }

            if (ev instanceof ScrollInput wheel && this.dialog.isEmpty()) {
               for (MenuWindow.Scroll s : this.scrolls.values()) {
                  if (s.max > 0.0F && this.mx >= s.x && this.mx <= s.x + s.w && this.my >= s.y && this.my <= s.y + s.h) {
                     s.target = Math.max(0.0F, Math.min(s.max, s.target - (float)wheel.deltaY() * 48.0F));
                     return true;
                  }
               }
            }

            if (ev instanceof KeyInput key && key.keyCode() == 257) {
               this.flushChanges();
            }

            return used;
         }
      }
   }

   private boolean clickHits(InputEvent ev) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         MenuWindow.Hit h = this.hits.get(i);
         if (this.mx >= h.x && this.mx <= h.x + h.w && this.my >= h.y && this.my <= h.y + h.h) {
            h.run.run();
            return true;
         }
      }

      return false;
   }

   private record Hit(float x, float y, float w, float h, Runnable run) {
   }

   private static final class InputBox {
      final TextInputField in = new TextInputField(Fonts.INTER_MEDIUM.get(), 13);
      final String placeholder;
      final boolean masked;
      Consumer<String> change;

      InputBox(String placeholder, String initial, boolean masked, Consumer<String> change) {
         this.placeholder = placeholder;
         this.masked = masked;
         this.change = change;
         this.in.maxLength(32768);
         if (initial != null && !initial.isEmpty()) {
            this.in.append(initial);
         }

         this.in.changeText(v -> {
            if (this.change != null) {
               this.change.accept(v);
            }
         });
      }
   }

   public record ItemIcon(PriceEntry entry, float x, float y, float size, float clipX, float clipY, float clipW, float clipH) {
      public String material() {
         return this.entry.material;
      }
   }

   private static final class Scroll {
      float value;
      float target;
      float max;
      float x;
      float y;
      float w;
      float h;
   }

   private record SliderState(float x, float w, float min, float max, float step, Consumer<Float> set) {
   }

   @FunctionalInterface
   private interface TextWork {
      void run(String var1) throws Exception;
   }

   @FunctionalInterface
   private interface Work {
      void run() throws Exception;
   }
}
