package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.content.LegacyItems;
import com.hendrilillo.fiskcompat.fab.Fab;
import com.hendrilillo.fiskcompat.fab.FabCondition;
import com.hendrilillo.fiskcompat.fab.FabData;
import com.hendrilillo.fiskcompat.fab.FabNet;
import com.hendrilillo.fiskcompat.fab.FabNode;
import com.hendrilillo.fiskcompat.fab.FabRegistry;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.pack.PackLang;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Rotations;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class SuitDatabaseScreen extends Screen {
   static final int BG1 = 4615027;
   static final int BG2 = 2107434;
   static final int TEXT = 11400191;
   static final int CRIT_DONE = 3270730;
   static final int NAV_LOCKED = 3033164;
   static final int NODE_UNL2H = 7054253;
   static final int NODE_HL1 = 16179847;
   static final int NODE_HL2 = 6511678;
   static final int RDY1_0 = 10606234;
   static final int RDY1_1 = 4683585;
   static final int RDY2 = 3358513;
   static final int RDY2H = 7440748;
   static final int LKD1 = 3556423;
   static final int LKD2H = 5334120;
   static final int LINE_UNL = 7581884;
   static final float HEX_W = 12.0F;
   static final float HEX_H = 13.856406F;
   static final float ROW = 20.784609F;
   static final ResourceLocation WIDGETS = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/gui/widgets.png");
   private static final Pattern DOMAIN = Pattern.compile("(?<=^| )@(\\w+)(?=$| )");
   private static boolean prune = true;
   private static String lastOpened;
   private static String lastSearch;
   private static SuitDatabaseScreen.Overview lastOverview;
   private int branchSeq;
   private final List<SuitDatabaseScreen.TNode> allNodes = new ArrayList<>();
   private final TreeSet<SuitDatabaseScreen.TNode> nodes = new TreeSet<>();
   private final List<SuitDatabaseScreen.Line> lines = new ArrayList<>();
   private final LinkedList<Object[]> history = new LinkedList<>();
   private SuitDatabaseScreen.TNode focused;
   private SuitDatabaseScreen.TNode hovered;
   private float[] bounds;
   private SuitDatabaseScreen.Overview overview;
   private float panX;
   private float prevPanX;
   private float panY;
   private float prevPanY;
   private float panTargetX;
   private float panTargetY;
   private float zoom = 1.0F;
   private float prevZoom = 1.0F;
   private int zoomTarget;
   private boolean navigating;
   private float navTimer = 1.0F;
   private float prevNavTimer = 1.0F;
   private SuitDatabaseScreen.TNode selected;
   private SuitDatabaseScreen.TNode nextSelected;
   private boolean hasNext;
   private boolean showPreview;
   private boolean unlockHovered;
   private float openTimer;
   private float prevOpenTimer;
   private float previewTimer;
   private float prevPreviewTimer;
   private final SuitDatabaseScreen.Hover previewButton = new SuitDatabaseScreen.Hover();
   private final SuitDatabaseScreen.Hover unlockButton = new SuitDatabaseScreen.Hover();
   private final List<SuitDatabaseScreen.Particle> sideParticles = new ArrayList<>();
   private boolean unlocking;
   private int unlockAmount;
   private float unlockTimer;
   private float prevUnlockTimer;
   private final float[] buttonHover = new float[5];
   private final float[] prevButtonHover = new float[5];
   private static final int[] BUTTON_X = new int[]{15, 33, 51, 111, 81};
   private EditBox search;
   private float searchHover;
   private float prevSearchHover;
   private boolean dragging;
   private double dragDist;
   private ArmorStand preview;
   private String previewHero;
   private float pt;
   private double lastMouseX;
   private double lastMouseY;

   public SuitDatabaseScreen() {
      super(Component.translatable("gui.fiskcompat.database.title"));
   }

   private static Player player() {
      return Minecraft.getInstance().player;
   }

   private static FabData data() {
      return Fab.client;
   }

   static String tr(String key, Object... args) {
      String s = PackLang.get(key);
      if (s == null || s.equals(key)) {
         s = I18n.exists(key) ? I18n.get(key, new Object[0]) : key;
      }

      try {
         return args.length == 0 ? s : String.format(s, args);
      } catch (Exception var4) {
         return s;
      }
   }

   static int blend(int c1, int c2, float f) {
      f = Mth.clamp(f, 0.0F, 1.0F);
      int a = (int)Mth.lerp(f, (float)(c1 >>> 24), (float)(c2 >>> 24));
      int r = (int)Mth.lerp(f, (float)(c1 >> 16 & 0xFF), (float)(c2 >> 16 & 0xFF));
      int g = (int)Mth.lerp(f, (float)(c1 >> 8 & 0xFF), (float)(c2 >> 8 & 0xFF));
      int b = (int)Mth.lerp(f, (float)(c1 & 0xFF), (float)(c2 & 0xFF));
      return a << 24 | r << 16 | g << 8 | b;
   }

   static float curve(float f) {
      return (Mth.sin((f * 2.0F - 1.0F) * (float) Math.PI / 2.0F) + 1.0F) / 2.0F;
   }

   private static ItemStack icon(FabNode n) {
      HeroDefinition hero = n.hero();
      if (n.iconItem != null) {
         LegacyItems.Ref ref = LegacyItems.parse(n.iconItem);
         if (ref != null) {
            ItemStack s = ref.display(1);
            if (!s.isEmpty()) {
               return s;
            }
         }
      }

      if (hero != null) {
         for (int i : new int[]{1, 0, 2, 3}) {
            ItemStack s = ModItems.suitItems()[i].create(hero.id());
            if (!s.isEmpty()) {
               return s;
            }
         }
      }

      return ItemStack.EMPTY;
   }

   private static boolean matches(FabNode node, String s) {
      if (s.isEmpty()) {
         return true;
      } else {
         s = s.trim().replaceAll(" {2,}", " ").toLowerCase(Locale.ROOT);
         String domain = node.suit != null ? node.suit : node.id;
         domain = domain.contains(":") ? domain.substring(0, domain.indexOf(58)) : "fiskheroes";
         Matcher m = DOMAIN.matcher(s);
         if (m.find()) {
            if (!domain.toLowerCase(Locale.ROOT).startsWith(s.substring(m.start() + 1, m.end()))) {
               return false;
            }

            s = (s.substring(0, m.start()) + s.substring(m.end())).trim().replaceAll(" {2,}", " ");
            if (s.isEmpty()) {
               return true;
            }
         }

         if (node.displayName().toLowerCase(Locale.ROOT).contains(s)) {
            return true;
         } else {
            HeroDefinition h = node.hero();
            return h != null && h.version() != null && tr(h.version()).toLowerCase(Locale.ROOT).contains(s);
         }
      }
   }

   private void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
   }

   private static void sound(String name, float pitch) {
      Minecraft.getInstance()
         .getSoundManager()
         .play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("fiskheroes", name)), pitch));
   }

   private void initNodes() {
      this.nodes.forEach(nx -> nx.positions.clear());
      this.nodes.clear();
      this.lines.clear();
      float minX = 0.0F;
      float minY = 13.856406F;
      float maxX = 0.0F;
      float maxY = 0.0F;
      this.bounds = null;
      if (this.focused != null && this.overview == null) {
         SuitDatabaseScreen.P p = new SuitDatabaseScreen.P(0.0F, 0.0F);
         this.nodes.add(this.focused);
         this.focused.positions.add(p);
         this.parentPositions(this.focused, p);
         this.childPositions(this.focused);

         for (SuitDatabaseScreen.TNode n : this.nodes) {
            for (SuitDatabaseScreen.P q : n.positions) {
               minX = Math.min(minX, q.x + 12.0F);
               minY = Math.min(minY, q.y + 13.856406F);
               maxX = Math.max(maxX, q.x - 12.0F);
               maxY = Math.max(maxY, q.y - 13.856406F);
            }
         }
      } else {
         Map<String, SuitDatabaseScreen.TNode> map = new HashMap<>();
         this.allNodes.clear();

         for (FabNode fn : FabRegistry.nodes()) {
            if (!fn.hideUntilAvailable || data().isUnlocked(fn.id) || data().canUnlock(player(), fn)) {
               SuitDatabaseScreen.TNode n = new SuitDatabaseScreen.TNode(fn);
               this.allNodes.add(n);
               map.put(fn.id, n);
            }
         }

         Collections.sort(this.allNodes);

         for (SuitDatabaseScreen.TNode n : this.allNodes) {
            for (String req : n.node.requirements) {
               SuitDatabaseScreen.TNode parent = map.get(req);
               if (parent != null) {
                  parent.addChild(n);
               }
            }

            boolean show = this.overview == null
               ? n.node.levelable
               : this.overview.pred.test(n) && matches(n.node, this.search == null ? "" : this.search.getValue());
            if (show) {
               this.nodes.add(n);
            }
         }

         if (this.overview != null) {
            float size = (float)this.nodes.size();
            int num = 1;

            while (num < 15 && Math.min(size / (float)num * 3.0F, size) > (float)num) {
               num++;
            }

            float maxW = (float)(num * 24) / 2.0F + 6.0F;
            float y = 0.0F;
            boolean odd = false;
            int i = 0;
            minX = -maxW + 12.0F;
            minY = y + 13.856406F;
            maxX = maxW - 12.0F;

            for (SuitDatabaseScreen.TNode n : this.nodes) {
               n.positions.add(new SuitDatabaseScreen.P(((float)i + (odd ? 1.0F : 0.5F)) * 24.0F - maxW, y));
               if (++i >= num) {
                  i = 0;
                  y += 20.784609F;
                  odd = !odd;
               }
            }

            maxY = y - 13.856406F;
         } else {
            float s = 30.0F;
            float dist = (float)Math.max((double)(s * (float)this.nodes.size() / 2.0F) / Math.PI, (double)s);
            int i = 0;

            for (SuitDatabaseScreen.TNode nx : this.nodes) {
               float a = (float)Math.toRadians((double)((float)i * 360.0F / (float)this.nodes.size() - 90.0F));
               float x = Mth.cos(a) * dist;
               float y = Mth.sin(a) * dist;
               nx.positions.add(new SuitDatabaseScreen.P(x, y));
               minX = Math.min(minX, x + 12.0F);
               minY = Math.min(minY, y + 13.856406F);
               maxX = Math.max(maxX, x - 12.0F);
               maxY = Math.max(maxY, y - 13.856406F);
               i++;
            }
         }
      }

      this.bounds = new float[]{minX, minY, maxX - minX, maxY - minY};
      this.panTargetX = 0.0F;
      this.panTargetY = Mth.clamp(-this.bounds[1] - this.bounds[3] / 2.0F, (float)(-this.height) / 3.0F, (float)this.height / 3.0F);
      this.resized();
   }

   private void resized() {
      if (this.bounds != null) {
         this.panTargetY = Mth.clamp(this.panTargetY, (float)(-this.height) / 3.0F, (float)this.height / 3.0F);
         if (this.panTargetY < (float)(-this.height) / 2.0F + 54.0F) {
            this.panTargetY = (float)(-this.height) / 2.0F + 54.0F;
         }
      }
   }

   private void parentPositions(SuitDatabaseScreen.TNode node, SuitDatabaseScreen.P at) {
      Map<SuitDatabaseScreen.TNode, Object[]> map = null;
      List<SuitDatabaseScreen.TNode> clip = null;
      if (prune) {
         map = new HashMap<>();
         clip = new ArrayList<>();
         node.treeWidth(map, clip);
      }

      this.parentPositions(node, at, map, clip);
   }

   private void parentPositions(
      SuitDatabaseScreen.TNode node, SuitDatabaseScreen.P at, Map<SuitDatabaseScreen.TNode, Object[]> map, List<SuitDatabaseScreen.TNode> clip
   ) {
      if (!node.parents.isEmpty()) {
         float s = 30.0F;
         float y = 43.0F;
         float total = 0.0F;
         List<SuitDatabaseScreen.TNode> parents;
         if (prune) {
            Map<SuitDatabaseScreen.TNode, Object[]> copy = new HashMap<>(map);
            parents = new ArrayList<>();

            for (SuitDatabaseScreen.TNode p : node.parents) {
               Object[] e = copy.remove(p);
               if (e != null) {
                  parents.add(p);
                  p.forEachGrandparent(copy::remove);
                  total += (float)((Integer)e[0]).intValue() * s;
               }
            }

            if (clip != null && !clip.isEmpty()) {
               total += s;
            }
         } else {
            parents = node.parents;

            for (SuitDatabaseScreen.TNode px : parents) {
               total += (float)px.treeWidth() * s;
            }
         }

         float x = -total / 2.0F;

         for (SuitDatabaseScreen.TNode parent : parents) {
            Object[] e = null;
            int n;
            if (prune) {
               e = map.remove(parent);
               n = e == null ? 1 : (Integer)e[0];
            } else {
               n = parent.treeWidth();
            }

            float w = (float)n * s / 2.0F;
            x += w;
            SuitDatabaseScreen.P px = new SuitDatabaseScreen.P(at.x + x, at.y + y);
            this.lines.add(new SuitDatabaseScreen.Line(parent, node, at, px));
            this.nodes.add(parent);
            parent.positions.add(px);
            this.parentPositions(parent, px, map, e != null ? (List)e[1] : Collections.emptyList());
            x += w;
         }

         if (clip != null && !clip.isEmpty()) {
            SuitDatabaseScreen.TNode b = new SuitDatabaseScreen.TNode(clip);
            SuitDatabaseScreen.P px = new SuitDatabaseScreen.P(at.x + x + s / 2.0F, at.y + y);
            this.lines.add(new SuitDatabaseScreen.Line(b, node, at, px));
            this.nodes.add(b);
            b.positions.add(px);
         }
      }
   }

   private void childPositions(SuitDatabaseScreen.TNode node) {
      int count = node.children.size();
      if (count != 0) {
         if (count > (node.parents.isEmpty() ? 16 : 8)) {
            float maxW = (float)(Mth.floor(Mth.sqrt((float)count)) * 24) / 2.0F;
            float left = -maxW - 6.0F;
            float x = left;
            float y = -43.0F;
            boolean odd = false;

            for (SuitDatabaseScreen.TNode c : node.children) {
               SuitDatabaseScreen.P p = new SuitDatabaseScreen.P(x + (float)(odd ? 12 : 0), y);
               c.positions.add(p);
               this.lines.add(new SuitDatabaseScreen.Line(node, c, p, new SuitDatabaseScreen.P(0.0F, 0.0F)));
               this.nodes.add(c);
               if ((x += 24.0F) > maxW) {
                  x = left;
                  y -= 20.784609F;
                  odd = !odd;
               }
            }
         } else {
            float s = 30.0F;
            float maxAngle = node.parents.isEmpty() && count > 4 ? 360.0F : 112.5F * (float)Math.min(count, 4) / 3.0F;
            float offset = 90.0F + maxAngle / 2.0F;
            float dist = (float)Math.max((double)(s * (float)count) / Math.PI * 180.0 / (double)maxAngle, (double)s);

            for (int i = 0; i < count; i++) {
               SuitDatabaseScreen.TNode cx = node.children.get(i);
               float a = (float)Math.toRadians((double)(((float)i + 0.5F) * maxAngle / (float)count - offset));
               SuitDatabaseScreen.P p = new SuitDatabaseScreen.P(Mth.cos(a) * dist, Mth.sin(a) * dist);
               cx.positions.add(p);
               this.lines.add(new SuitDatabaseScreen.Line(node, cx, p, new SuitDatabaseScreen.P(0.0F, 0.0F)));
               this.nodes.add(cx);
            }
         }
      }
   }

   private void resetNavigation(SuitDatabaseScreen.Overview type) {
      if (!this.navigating && (this.overview != type || type == null && this.focused != null)) {
         this.focus(null, true);
         this.overview = type;
         this.select(null);
      }
   }

   private boolean navigateTo(SuitDatabaseScreen.TNode node) {
      if (!this.navigating && node != this.focused) {
         this.focus(node, true);
         this.overview = null;
         return true;
      } else {
         return false;
      }
   }

   private void navigateBack() {
      if (!this.history.isEmpty()) {
         Object[] e = this.history.pollLast();
         this.focus((SuitDatabaseScreen.TNode)e[0], false);
         this.overview = (SuitDatabaseScreen.Overview)e[1];
         if (this.overview != null) {
            this.select(null);
         }
      }
   }

   private void focus(SuitDatabaseScreen.TNode node, boolean save) {
      if (save) {
         this.history.add(new Object[]{this.focused, this.overview});
      }

      this.focused = node;
      this.navigating = true;
      this.zoomTarget = 0;
   }

   private SuitDatabaseScreen.TNode find(String id) {
      for (SuitDatabaseScreen.TNode n : this.allNodes) {
         if (n.node.id.equals(id)) {
            return n;
         }
      }

      return null;
   }

   private boolean select(SuitDatabaseScreen.TNode node) {
      if (this.hasNext || node == this.selected || node != null && node.branch()) {
         return false;
      } else {
         this.nextSelected = node;
         this.hasNext = true;
         return true;
      }
   }

   private SuitDatabaseScreen.TNode selected() {
      return this.hasNext ? this.nextSelected : this.selected;
   }

   protected void init() {
      String prev = this.search != null ? this.search.getValue() : (lastSearch != null ? lastSearch : "");
      lastSearch = null;
      this.search = new EditBox(this.font, 162, 18, 134, 10, Component.empty());
      this.search.setBordered(false);
      this.search.setMaxLength(64);
      this.search.setTextColor(14737632);
      this.search.setValue(prev);
      this.search.setResponder(s -> this.initNodes());
      this.addRenderableWidget(this.search);
      if (this.allNodes.isEmpty()) {
         this.initNodes();
         if (lastOverview != null) {
            this.resetNavigation(lastOverview);
         } else if (lastOpened != null) {
            SuitDatabaseScreen.TNode n = this.find(lastOpened);
            if (n != null) {
               this.navigateTo(n);
            }
         }

         this.history.clear();
         lastOpened = null;
         lastOverview = null;
      } else {
         this.resized();
      }
   }

   public void tick() {
      super.tick();
      this.prevUnlockTimer = this.unlockTimer;
      if (this.unlocking) {
         if (this.unlockAmount > -6) {
            if (--this.unlockAmount >= 0) {
               this.sideParticles.add(new SuitDatabaseScreen.Particle(this.unlockAmount, 8));
            }
         } else {
            this.unlockTimer += 0.071428575F;
            if (this.prevUnlockTimer <= 0.0F) {
               sound("block.suitdatabase.unlock", 0.9F + (float)Math.random() * 0.2F);
            }

            if (this.unlockTimer > 1.0F) {
               SuitDatabaseScreen.TNode s = this.selected();
               if (s != null && !s.branch() && data().canUnlock(player(), s.node)) {
                  PacketDistributor.sendToServer(new FabNet.Unlock(s.node.id), new CustomPacketPayload[0]);
               }

               this.unlockTimer = 0.0F;
               this.unlocking = false;
            }
         }
      }

      this.prevNavTimer = this.navTimer;
      this.prevPanX = this.panX;
      this.prevPanY = this.panY;
      this.prevZoom = this.zoom;
      float f = 0.16666667F;
      if (this.navigating) {
         if (this.navTimer >= 1.0F) {
            this.navigating = false;
            this.initNodes();
         }

         if (this.navTimer < 1.0F) {
            this.navTimer += f;
         }
      } else if (this.navTimer > 0.0F) {
         this.navTimer -= f;
      }

      this.zoom = this.zoom + (1.0F + (float)this.zoomTarget * 0.25F - this.zoom) / 4.0F;
      this.panX = this.panX + (this.panTargetX - this.panX) / 3.0F;
      this.panY = this.panY + (this.panTargetY - this.panY) / 3.0F;
      this.nodes.forEach(SuitDatabaseScreen.TNode::tick);
      this.prevOpenTimer = this.openTimer;
      this.prevPreviewTimer = this.previewTimer;
      if (this.hasNext) {
         if (this.openTimer <= 0.0F) {
            this.selected = this.nextSelected;
            this.nextSelected = null;
            this.hasNext = false;
            if (this.showPreview && (this.selected == null || this.selected.node.suit == null)) {
               this.showPreview = false;
            }
         }

         if (this.openTimer > 0.0F) {
            this.openTimer -= f;
         }
      } else if (this.selected != null && this.openTimer < 1.0F) {
         this.openTimer += f;
      }

      if (this.showPreview && this.previewTimer < 1.0F) {
         this.previewTimer += f;
      } else if (!this.showPreview && this.previewTimer > 0.0F) {
         this.previewTimer -= f;
      }

      this.previewButton.tick();
      this.unlockButton.tick();
      this.sideParticles.removeIf(p -> {
         if (p.tick()) {
            if (this.selected != null) {
               this.selected.particles.add(new SuitDatabaseScreen.Particle(-1, 10));
            }

            sound("block.suitaugmentor.invest", 1.0F);
            return true;
         } else {
            return false;
         }
      });

      for (int i = 0; i < this.buttonHover.length; i++) {
         this.prevButtonHover[i] = this.buttonHover[i];
         boolean enabled = i != 3 || !this.history.isEmpty();
         float target = enabled ? (float)(this.buttonHovered(i) ? 1 : 0) : -1.0F;
         this.buttonHover[i] = this.buttonHover[i] + (target - this.buttonHover[i]) / 4.0F;
      }

      this.prevSearchHover = this.searchHover;
      float st = this.overview == null ? -1.0F : (!this.search.isHovered() && !this.search.isFocused() ? 0.0F : 1.0F);
      this.searchHover = this.searchHover + (st - this.searchHover) / 4.0F;
      this.search.setEditable(this.overview != null);
      if (this.overview == null && this.search.isFocused()) {
         this.search.setFocused(false);
      }
   }

   private boolean buttonHovered(int i) {
      int x = buttonX(i);
      return this.lastMouseX >= (double)x && this.lastMouseY >= 15.0 && this.lastMouseX < (double)(x + 14) && this.lastMouseY < 29.0;
   }

   private static int buttonX(int i) {
      return BUTTON_X[i];
   }

   private boolean overSearch(double mx, double my) {
      return mx >= 15.0 && mx < 301.0 && my >= 15.0 && my < 29.0;
   }

   public void removed() {
      lastOpened = this.focused != null && !this.focused.branch() ? this.focused.node.id : null;
      lastSearch = this.search == null ? null : this.search.getValue();
      lastOverview = this.overview;
      SuitDatabaseOpen.close();
      super.removed();
   }

   public void refresh() {
   }

   public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float pt) {
      this.renderTransparentBackground(g);
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.pt = partialTick;
      this.lastMouseX = (double)mouseX;
      this.lastMouseY = (double)mouseY;
      this.renderBackground(g, mouseX, mouseY, partialTick);
      int mx = mouseX;
      int my = mouseY;
      if (this.overSearch((double)mouseX, (double)mouseY)) {
         my = -1073741824;
         mx = -1073741824;
      }

      this.drawTree(g, mx, my);
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 700.0F);
      this.drawButtons(g);
      this.drawSearch(g);
      this.drawSidebar(g, mx, my);

      for (Renderable r : this.renderables) {
         r.render(g, mouseX, mouseY, partialTick);
      }

      List<Component> tip = this.hoverText();
      if (!tip.isEmpty()) {
         g.renderComponentTooltip(this.font, tip, mouseX, mouseY);
      }

      g.pose().popPose();
   }

   private float treeX() {
      return (float)this.width / 2.0F + Mth.lerp(this.pt, this.prevPanX, this.panX);
   }

   private float treeY() {
      return (float)this.height / 2.0F + Mth.lerp(this.pt, this.prevPanY, this.panY);
   }

   private float zoomScale() {
      return Mth.lerp(this.pt, this.prevZoom, this.zoom);
   }

   private void drawTree(GuiGraphics g, int mouseX, int mouseY) {
      Minecraft mc = Minecraft.getInstance();
      float ticks = (float)(mc.player == null ? 0 : mc.player.tickCount) + this.pt;
      float nav = 1.0F - curve(Mth.lerp(this.pt, this.prevNavTimer, this.navTimer));
      float x = this.treeX();
      float y = this.treeY();
      float scale = this.zoomScale();
      this.hovered = null;
      if (!this.isUnlockHovered()) {
         for (SuitDatabaseScreen.TNode n : this.nodes) {
            if (n.calcHover(((float)mouseX - x) / scale, ((float)mouseY - y) / scale)) {
               this.hovered = n;
               break;
            }
         }
      }

      for (SuitDatabaseScreen.TNode nx : this.nodes) {
         nx.hovering = nx == this.hovered;
         nx.highlightedBy = null;
      }

      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      float lw = 3.0F * scale / (float)mc.getWindow().getGuiScale();

      for (SuitDatabaseScreen.Line l : this.lines) {
         this.drawLine(g, l, nav, ticks, Math.max(lw, 0.5F) / scale);
      }

      for (SuitDatabaseScreen.TNode nx : this.nodes) {
         if (nx.branch()) {
            this.drawNode(g, nx, nav, ticks);
         }
      }

      for (SuitDatabaseScreen.TNode nxx : this.nodes) {
         if (!nxx.branch()) {
            this.drawNode(g, nxx, nav, ticks);
         }
      }

      this.drawLabel(g, x, nav, scale);
      g.pose().popPose();
   }

   private void drawLine(GuiGraphics g, SuitDatabaseScreen.Line l, float nav, float ticks, float width) {
      int color = 3556423;
      if (l.child.unlocked()) {
         color = 7581884;
      } else if (l.child.canUnlock()) {
         color = blend(10606234, 4683585, Mth.sin((ticks + 7.0F) / 20.0F * (float) Math.PI) / 2.0F + 0.5F);
      }

      double a = Math.atan2((double)(l.p2.x - l.p1.x), (double)(l.p2.y - l.p1.y));
      float sa = (float)Math.sin(a);
      float ca = (float)Math.cos(a);
      float sa2 = (float)Math.sin(a + (Math.PI / 2)) * 0.5F;
      float ca2 = (float)Math.cos(a + (Math.PI / 2)) * 0.5F;
      float f = 5.0F;
      float p30x = l.p1.x + sa * 13.856406F;
      float p30y = l.p1.y + ca * 13.856406F;
      float p31x = p30x + (sa + sa2) * f;
      float p31y = p30y + (ca + ca2) * f;
      float p32x = p30x + (sa - sa2) * f;
      float p32y = p30y + (ca - ca2) * f;
      Matrix4f m = g.pose().last().pose();
      BufferBuilder b = begin(Mode.QUADS);
      float x1 = l.p1.x * nav;
      float y1 = l.p1.y * nav;
      float x2 = l.p2.x * nav;
      float y2 = l.p2.y * nav;
      float dx = x2 - x1;
      float dy = y2 - y1;
      float len = (float)Math.sqrt((double)(dx * dx + dy * dy));
      if (len > 0.001F) {
         float nx = -dy / len * width / 2.0F;
         float ny = dx / len * width / 2.0F;
         int c = 0xFF000000 | color;
         b.addVertex(m, x1 + nx, y1 + ny, 0.0F).setColor(c);
         b.addVertex(m, x2 + nx, y2 + ny, 0.0F).setColor(c);
         b.addVertex(m, x2 - nx, y2 - ny, 0.0F).setColor(c);
         b.addVertex(m, x1 - nx, y1 - ny, 0.0F).setColor(c);
      }

      int c = 0xFF000000 | color;
      b.addVertex(m, p32x * nav, p32y * nav, 0.0F).setColor(c);
      b.addVertex(m, p31x * nav, p31y * nav, 0.0F).setColor(c);
      b.addVertex(m, p30x * nav, p30y * nav, 0.0F).setColor(c);
      b.addVertex(m, p30x * nav, p30y * nav, 0.0F).setColor(c);
      end(b);
   }

   private void drawNode(GuiGraphics g, SuitDatabaseScreen.TNode n, float nav, float ticks) {
      boolean unlocked = n.unlocked();
      boolean unlockable = !unlocked && n.canUnlock();
      if (n.branch() && n.hovering) {
         for (SuitDatabaseScreen.TNode c : n.clipped) {
            c.highlightedBy = n;
         }
      }

      int[] colors = n.colors(unlockable ? 1 : (unlocked ? 2 : 0), ticks, this.pt);
      colors[0] = n == this.selected() ? blend(-1, -7237231, Mth.sin(ticks / 10.0F * (float) Math.PI) / 2.0F + 0.5F) & 16777215 : 0;
      float hover = n.hoverTime(this.pt);
      if (n.highlightedBy != null) {
         float f = n.highlightedBy.hoverTime(this.pt);
         colors[1] = blend(colors[1], 16179847, f);
         colors[2] = blend(colors[2], 6511678, f);
         hover = Math.max(hover, f);
      }

      float s = 1.0F + 0.15F * hover;

      for (SuitDatabaseScreen.P p : n.positions) {
         float f1 = 0.0F;
         float f2 = 0.0F;
         int[] af = null;
         if (unlockable && n == this.selected()) {
            float t = Mth.lerp(this.pt, this.prevUnlockTimer, this.unlockTimer);
            if (t > 0.0F) {
               af = n.colors(2, ticks, this.pt);
               s -= Mth.sin((float) Math.PI * t) * 0.1F;
               f2 = curve(Math.max(t - 0.333F, 0.0F) * 1.5F);
               f1 = curve(Math.min(t * 2.0F, 1.0F));
            }
         }

         g.pose().pushPose();
         g.pose().translate(p.x * nav, p.y * nav, (float)(n == this.focused ? 100 : 0) + (float)(s > 1.0F ? (n.hovering ? 200 : 100) : 0) * nav);
         if (s != 1.0F) {
            g.pose().scale(s, s, s);
         }

         Matrix4f m = g.pose().last().pose();
         float[] scales = new float[]{1.0F, 0.9F, 0.8F};

         for (int i = 0; i < 3; i++) {
            hexagon(m, scales[i], colors[i], blend(colors[i], 0, 0.33F), 255, 255);
            if (i > 0 && af != null) {
               hexagon(m, scales[i] * f1, af[i], blend(af[i], 0, 0.33F), (int)(255.0F * f2), 255);
            }
         }

         for (SuitDatabaseScreen.Particle gp : n.particles) {
            float f = gp.time(this.pt);
            hexagon(m, f * 1.5F, 11400191, 11400191, Math.round(127.0F * Mth.sin((float) Math.PI * f)), 0);
         }

         g.pose().translate(0.0F, 0.0F, 300.0F * nav);
         this.drawIcon(g, n, unlockable || unlocked);
         if (!unlocked) {
            if (f1 > 0.0F) {
               RenderSystem.enableBlend();
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F - f1 * f1);
               g.pose().pushPose();
               g.pose().translate(5.0F + f1 * 8.0F, 4.0F - f1 * 4.0F, 0.0F);
               g.pose().mulPose(Axis.ZP.rotationDegrees(65.0F * f1));
               g.blit(WIDGETS, 0, 0, 36, 42, 7, 3);
               g.pose().popPose();
               g.pose().pushPose();
               g.pose().translate(5.0F + f1 * 2.0F, 7.0F + f1 * 4.0F, 0.0F);
               g.pose().mulPose(Axis.ZP.rotationDegrees(-20.0F * f1));
               g.blit(WIDGETS, 0, 0, 36, 45, 7, 4);
               g.pose().popPose();
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            } else {
               g.blit(WIDGETS, 5, 4, 36, 42, 7, 7);
            }
         }

         g.pose().popPose();
      }
   }

   private void drawIcon(GuiGraphics g, SuitDatabaseScreen.TNode n, boolean shown) {
      if (n.branch()) {
         g.drawCenteredString(this.font, "...", 0, -4, shown ? 16777215 : 8421504);
      } else {
         FabNode node = n.node;
         if (!n.icon.isEmpty()) {
            float f = shown ? 1.0F : 0.5F;
            g.flush();
            RenderSystem.setShaderColor(f, f, f, 1.0F);
            g.renderItem(n.icon, -8, -8);
            g.flush();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         } else if (node.iconTexture != null) {
            ResourceLocation rl = ResourceLocation.tryParse(node.iconTexture.contains(".png") ? node.iconTexture : textureOf(node.iconTexture));
            if (rl != null) {
               float f = shown ? 1.0F : 0.5F;
               RenderSystem.enableBlend();
               RenderSystem.setShaderColor(f, f, f, 1.0F);
               g.blit(rl, -8, -8, 0.0F, 0.0F, 16, 16, 16, 16);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
         } else {
            String t = node.iconText != null ? node.iconText : node.displayName().substring(0, 1);
            g.drawCenteredString(this.font, t, 0, -4, shown ? 16777215 : 8421504);
         }
      }
   }

   private static String textureOf(String s) {
      int i = s.indexOf(58);
      return i < 0 ? s : s.substring(0, i + 1) + s.substring(i + 1);
   }

   private void drawLabel(GuiGraphics g, float x, float nav, float scale) {
      if (this.hovered != null && nav == 1.0F && this.hovered.hoverIndex >= 0 && this.hovered.hoverIndex < this.hovered.positions.size()) {
         SuitDatabaseScreen.P p = this.hovered.positions.get(this.hovered.hoverIndex);
         float hl = this.hovered.hoverTime(this.pt);
         if (!(hl <= 0.0F)) {
            String full = ChatFormatting.stripFormatting(this.hovered.name());
            int textWidth = this.font.width(full);
            String s = full.substring(0, Math.round((float)full.length() * Math.min(hl, 1.0F)));
            if (!s.isEmpty()) {
               float xOffset = 12.0F;
               boolean flip = x + (xOffset * 1.15F + p.x * nav + (float)textWidth + 1.0F) * scale >= (float)this.width;
               xOffset *= 1.0F + 0.15F * hl;
               float maxY = (float)(9 + 4);
               float x0 = 4.0F + (float)textWidth * hl;
               float minX = flip ? -x0 : 0.0F;
               float maxX = flip ? 0.0F : x0;
               float extra = (maxX - minX) / 3.0F;
               int i0 = 0;
               int i1 = 128;
               if (flip) {
                  xOffset = -xOffset;
                  i0 = 128;
                  i1 = 0;
               }

               g.pose().pushPose();
               g.pose().translate(p.x * nav + xOffset, p.y * nav - 9.0F / 2.0F - 2.0F, 1000.0F);
               Matrix4f m = g.pose().last().pose();
               BufferBuilder b = begin(Mode.QUADS);
               b.addVertex(m, maxX, 0.0F, 0.0F).setColor(i0 << 24 | 11400191);
               b.addVertex(m, minX, 0.0F, 0.0F).setColor(i1 / 2 << 24 | 11400191);
               b.addVertex(m, minX, maxY, 0.0F).setColor(i1 / 2 << 24 | 11400191);
               b.addVertex(m, maxX, maxY, 0.0F).setColor(i0 << 24 | 11400191);
               float minX2 = minX + (flip ? -extra : 0.0F);
               float maxX2 = maxX + (flip ? 0.0F : extra);
               b.addVertex(m, maxX2, 1.0F, 0.0F).setColor(i0 << 24 | 11400191);
               b.addVertex(m, minX2, 1.0F, 0.0F).setColor(i1 << 24 | 11400191);
               b.addVertex(m, minX2, maxY - 1.0F, 0.0F).setColor(i1 << 24 | 11400191);
               b.addVertex(m, maxX2, maxY - 1.0F, 0.0F).setColor(i0 << 24 | 11400191);
               end(b);
               g.pose().translate(flip ? -2.0F - (float)textWidth * hl : 2.0F, 0.0F, 0.0F);
               g.drawString(this.font, s, 1, 3, 4615027, false);
               g.drawString(this.font, s, 0, 2, 16777215, false);
               g.pose().popPose();
            }
         }
      }
   }

   private static BufferBuilder begin(Mode mode) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      return Tesselator.getInstance().begin(mode, DefaultVertexFormat.POSITION_COLOR);
   }

   private static void end(BufferBuilder b) {
      MeshData mesh = b.build();
      if (mesh != null) {
         BufferUploader.drawWithShader(mesh);
      }

      RenderSystem.enableCull();
   }

   static void hexagon(Matrix4f m, float scale, int c1, int c2, int a1, int a2) {
      if (!(scale <= 0.0F)) {
         BufferBuilder b = begin(Mode.TRIANGLES);
         float[][] v = new float[][]{
            {0.0F, -13.856406F}, {12.0F, -6.928203F}, {12.0F, 6.928203F}, {0.0F, 13.856406F}, {-12.0F, 6.928203F}, {-12.0F, -6.928203F}
         };
         int rim = (a1 & 0xFF) << 24 | c1 & 16777215;
         int mid = (a2 & 0xFF) << 24 | c2 & 16777215;

         for (int i = 0; i < 6; i++) {
            float[] p = v[i];
            float[] q = v[(i + 1) % 6];
            b.addVertex(m, p[0] * scale, p[1] * scale, 0.0F).setColor(rim);
            b.addVertex(m, 0.0F, 0.0F, 0.0F).setColor(mid);
            b.addVertex(m, q[0] * scale, q[1] * scale, 0.0F).setColor(rim);
         }

         end(b);
      }
   }

   private void drawButtons(GuiGraphics g) {
      int[] ids = new int[]{0, 1, 2, 3, prune ? 4 : 5};

      for (int k = 0; k < 5; k++) {
         float h = Mth.lerp(this.pt, this.prevButtonHover[k], this.buttonHover[k]);
         int color = h < 0.0F ? blend(4615027, 3033164, -h) : blend(4615027, 11400191, h);
         RenderSystem.enableBlend();
         RenderSystem.setShaderColor((float)(color >> 16 & 0xFF) / 255.0F, (float)(color >> 8 & 0xFF) / 255.0F, (float)(color & 0xFF) / 255.0F, 1.0F);
         g.blit(WIDGETS, buttonX(k), 15, ids[k] * 14, 102, 14, 14);
      }

      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private void drawSearch(GuiGraphics g) {
      int x = 141;
      int y = 15;
      int w = 160;
      int h = 14;
      int off = 18;
      int xs = x + off - 1;
      float f = Mth.lerp(this.pt, this.prevSearchHover, this.searchHover);
      int alpha = 255;
      if (f > 0.0F) {
         g.fill(xs, y, xs + w - off, y + h, Math.max(Math.round(f * 127.0F), 3) << 24 | 13684944);
      }

      if (f < 0.0F) {
         alpha = Math.max(Math.round(255.0F + f * 127.0F), 3);
      }

      g.fill(xs + 1, y + 1, xs + w - off - 1, y + h - 1, alpha << 24);
      this.search.setTextColor(this.overview == null ? 7368816 : 14737632);
      int color = f < 0.0F ? blend(4615027, 3033164, -f) : blend(4615027, 11400191, f);
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor((float)(color >> 16 & 0xFF) / 255.0F, (float)(color >> 8 & 0xFF) / 255.0F, (float)(color & 0xFF) / 255.0F, 1.0F);
      g.blit(WIDGETS, x, y, 84, 102, 14, 14);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private boolean isUnlockHovered() {
      return (this.unlockButton.hovering || this.unlockHovered) && this.openTimer > 0.0F;
   }

   private void drawSidebar(GuiGraphics g, int mouseX, int mouseY) {
      this.unlockHovered = false;
      if (this.selected != null) {
         float open = curve(Mth.lerp(this.pt, this.prevOpenTimer, this.openTimer));
         float prev = curve(Mth.lerp(this.pt, this.prevPreviewTimer, this.previewTimer));
         int w = Math.min(160, Math.round((float)this.width / 2.0F));
         float xOffset = (float)this.width - (float)w * open;
         this.unlockButton.x = xOffset;
         this.unlockButton.y = 0.0F;
         this.unlockButton.h = 16.0F;
         this.unlockButton.w = (float)(w - 20);
         SuitDatabaseScreen.Hover pb = this.previewButton;
         pb.h = 10.0F + 10.0F * curve(pb.time(this.pt));
         pb.w = (float)w;
         pb.x = xOffset;
         pb.y = ((float)this.height - pb.h) * (1.0F - prev);
         pb.check((double)mouseX, (double)mouseY);
         g.pose().pushPose();
         g.pose().translate(xOffset, 0.0F, 0.0F);
         if (prev < 1.0F) {
            g.pose().pushPose();
            if (prev > 0.0F) {
               g.pose().translate(0.0F, (float)(-this.height) * prev, 0.0F);
            }

            g.fillGradient(0, 0, w, this.height, -2142868621, 2107434);
            g.fillGradient(-2, 0, 0, this.height, -1438225549, 270542890);
            this.renderDescription(g, 10, 15, w, xOffset, mouseX, mouseY);
            g.pose().popPose();
         }

         if (prev > 0.0F) {
            g.pose().pushPose();
            if (prev < 1.0F) {
               g.pose().translate(0.0F, (float)this.height * (1.0F - prev), 0.0F);
            }

            g.fillGradient(0, 0, w, this.height, 2107434, -2142868621);
            g.fillGradient(-2, 0, 0, this.height, 270542890, -1438225549);
            HeroDefinition hero = this.selected.node.hero();
            if (hero != null) {
               this.renderPreview(g, hero, w / 2, this.height / 2 + 80, 70);
            }

            g.pose().popPose();
         }

         if (this.selected.node.suit != null) {
            Matrix4f m = g.pose().last().pose();
            BufferBuilder b = begin(Mode.TRIANGLES);
            if (prev < 1.0F) {
               dynamicButton(b, m, 0.0F, (float)this.height - pb.h, pb.w, pb.h, 0, 11400191, 1.0F - prev);
            }

            if (prev > 0.0F) {
               dynamicButton(b, m, 0.0F, 0.0F, pb.w, pb.h, 1, 11400191, prev);
            }

            end(b);
            g.pose().pushPose();
            g.pose().translate((float)w / 2.0F, pb.y + pb.h / 2.0F, 0.0F);
            g.pose().mulPose(Axis.ZP.rotationDegrees(180.0F * prev));
            Matrix4f m2 = g.pose().last().pose();
            BufferBuilder a = begin(Mode.TRIANGLES);
            float size = 5.0F;
            a.addVertex(m2, 0.0F, -size, 0.0F).setColor(11400191);
            a.addVertex(m2, -size, size / 2.0F, 0.0F).setColor(-2136083457);
            a.addVertex(m2, size, size / 2.0F, 0.0F).setColor(-2136083457);
            end(a);
            g.pose().popPose();
         }

         g.pose().popPose();
      }
   }

   private static void dynamicButton(BufferBuilder b, Matrix4f m, float x, float y, float w, float h, int side, int color, float timer) {
      float maxX = x + w;
      float maxY = y + h;
      float cx = (x + maxX) / 2.0F;
      int a1 = (int)(128.0F * timer);
      if (side == 0) {
         b.addVertex(m, cx, maxY, 0.0F).setColor(a1 << 24 | color);
         b.addVertex(m, maxX, maxY, 0.0F).setColor(color);
         b.addVertex(m, cx, y, 0.0F).setColor(color);
         b.addVertex(m, cx, maxY, 0.0F).setColor(a1 << 24 | color);
         b.addVertex(m, cx, y, 0.0F).setColor(color);
         b.addVertex(m, x, maxY, 0.0F).setColor(color);
      } else {
         b.addVertex(m, cx, maxY, 0.0F).setColor(color);
         b.addVertex(m, maxX, y, 0.0F).setColor(color);
         b.addVertex(m, cx, y, 0.0F).setColor(a1 << 24 | color);
         b.addVertex(m, cx, maxY, 0.0F).setColor(color);
         b.addVertex(m, cx, y, 0.0F).setColor(a1 << 24 | color);
         b.addVertex(m, x, y, 0.0F).setColor(color);
      }
   }

   private int wrapped(GuiGraphics g, String s, int x, int y, int w, int color) {
      int h = 0;

      for (FormattedCharSequence line : this.font.split(Component.literal(s), w)) {
         g.drawString(this.font, line, x, y + h, color, false);
         h += 9;
      }

      return h;
   }

   private void renderDescription(GuiGraphics g, int x, int y, int w, float xOffset, int mouseX, int mouseY) {
      FabNode node = this.selected.node;
      HeroDefinition hero = node.hero();
      String s = node.displayName();
      boolean hasName = false;
      int maxWidth = w - 20;
      if (hero != null) {
         s = hero.plainName();
         int i = s.indexOf(47);
         if (i != -1) {
            String name = s.substring(i + 1);
            s = s.substring(0, i);
            g.drawString(this.font, name, (w - this.font.width(name)) / 2, y + 9, 11400191, false);
            hasName = true;
         }

         if (hero.version() != null) {
            s = s + String.format(" (%s)", tr(hero.version()));
         }
      }

      Component title = Component.literal(s).withStyle(ChatFormatting.BOLD);
      g.drawString(this.font, title, (w - this.font.width(title)) / 2, y, 11400191, false);
      y += 15;
      if (hasName) {
         y += 9;
      }

      FabData d = data();
      int left = x;
      boolean empty = true;
      String desc = node.displayDescription();
      if (desc != null) {
         y += this.wrapped(g, desc, x, y, maxWidth, 11400191);
         empty = false;
      }

      if (hero != null) {
         if (!empty) {
            y += 6;
         }

         g.drawString(this.font, tr("tooltip.suit.tier", hero.tier()), x, y, 11400191, false);
         y += 9;
         if (hero.cosmic()) {
            y += 4;
            y += this.wrapped(g, tr("gui.suit_database.cosmic"), x, y, maxWidth, 16733695) + 4;
         }

         empty = false;
      }

      FabData.Entry e = d.peek(node.id);
      int filled = 0;
      if (!node.conditions.isEmpty()) {
         x += 7;
         if (!empty) {
            y += 10;
         }

         for (FabCondition c : node.conditions) {
            int count = e == null ? 0 : e.count(c.key);
            boolean ok = count >= c.minSuccessCount;
            if (ok) {
               filled++;
            }

            tint(ok ? 3270730 : 11400191);
            g.blit(WIDGETS, x - 13, y - 1, 36, ok ? 24 : 33, 9, 9);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            String t = c.displayDescription();
            if (c.minSuccessCount > 1) {
               t = t + String.format(" (%s/%s)", Math.min(count, c.minSuccessCount), c.minSuccessCount);
            }

            y += this.wrapped(g, t, x, y, maxWidth - 7, ok ? 3270730 : 11400191) + 4;
         }

         x = x;
      }

      y += 6;
      if (!d.isUnlocked(node.id)) {
         List<int[]> icons = new ArrayList<>();
         if (!node.conditions.isEmpty()) {
            icons.add(new int[]{36, 24, filled, node.conditions.size()});
         }

         for (FabNode.Price price : FabNode.Price.values()) {
            int max = node.price(price);
            if (max > 0) {
               icons.add(new int[]{price.ordinal() * 9, 116, Math.min(FabData.available(player(), price), max), max});
            }
         }

         int index = 0;

         for (int[] icon : icons) {
            if (icon[1] < 116) {
               tint(11400191);
            }

            this.drawObjectiveIcon(g, x, y - 1, icon[0], icon[1], index, icon[2], xOffset);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            int ix = icon[2];
            index += ix;
            if (this.unlocking) {
               ix = Mth.clamp(ix - index + this.unlockAmount, 0, icon[3]);
            }

            String t = ix + "/" + icon[3];
            g.drawString(this.font, t, x + 12, y, 11400191, false);
            x += this.font.width(t) + 18;
         }

         if (icons.isEmpty()) {
            y -= 12;
         }

         y += 9 + 2;
         this.unlockButton.x += (float)left;
         this.unlockButton.y += (float)y;
         this.unlockButton.check((double)mouseX, (double)mouseY);
         float minX = (float)left;
         float minY = (float)y;
         float maxX = minX + this.unlockButton.w;
         float maxY = minY + this.unlockButton.h;
         int ix = 0;
         int bc0 = 4615027;
         int bc1 = 2107434;
         int tc = 4615027;
         if (!this.unlocking && d.canUnlock(player(), node)) {
            float hv = this.unlockButton.time(this.pt);
            bc1 = 11400191;
            bc0 = 11400191;
            tc = 16777215;
            if (hv > 0.0F) {
               ix = Math.round(200.0F * hv);
               bc0 = blend(11400191, 4615027, hv);
            }
         } else {
            this.unlockHovered = this.unlockButton.hovering;
            this.unlockButton.hovering = false;
         }

         Matrix4f m = g.pose().last().pose();
         BufferBuilder b = begin(Mode.QUADS);
         b.addVertex(m, maxX, minY, 0.0F).setColor(-2147483648 | bc0);
         b.addVertex(m, minX, minY, 0.0F).setColor(-2147483648 | bc0);
         b.addVertex(m, minX, maxY, 0.0F).setColor(268435456 | bc0);
         b.addVertex(m, maxX, maxY, 0.0F).setColor(268435456 | bc0);
         b.addVertex(m, maxX - 1.0F, minY + 1.0F, 0.0F).setColor(200 - ix << 24 | bc1);
         b.addVertex(m, minX + 1.0F, minY + 1.0F, 0.0F).setColor(200 - ix << 24 | bc1);
         b.addVertex(m, minX + 1.0F, maxY - 1.0F, 0.0F).setColor(ix << 24 | bc1);
         b.addVertex(m, maxX - 1.0F, maxY - 1.0F, 0.0F).setColor(ix << 24 | bc1);
         end(b);
         String t = tr("gui.suit_database.unlock");
         g.drawString(this.font, t, left + (int)(this.unlockButton.w - (float)this.font.width(t)) / 2, y + 4, tc, false);
      } else {
         this.unlockButton.hovering = false;
         if (node.conditions.isEmpty() && desc != null) {
            y += 9;
         }

         String t = tr("gui.suit_database.unlocked");
         g.drawString(this.font, t, x + (int)(this.unlockButton.w - (float)this.font.width(t)) / 2, y, 7054253, false);
      }
   }

   private static void tint(int c) {
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor((float)(c >> 16 & 0xFF) / 255.0F, (float)(c >> 8 & 0xFF) / 255.0F, (float)(c & 0xFF) / 255.0F, 1.0F);
   }

   private void drawObjectiveIcon(GuiGraphics g, int x, int y, int u, int v, int index, int filled, float xOffset) {
      g.blit(WIDGETS, x, y, u, v, 9, 9);
      if (!this.selected.positions.isEmpty()) {
         float xOff = this.treeX();
         float yOff = this.treeY();
         float scale = this.zoomScale();

         for (SuitDatabaseScreen.Particle gp : this.sideParticles) {
            if (gp.index >= index && gp.index < index + filled) {
               float f = 1.0F - gp.time(this.pt);
               float tx = Mth.cos(f * (float) Math.PI / 2.0F);
               float ty = 1.0F - Mth.sin(f * (float) Math.PI / 2.0F);

               for (SuitDatabaseScreen.P p : this.selected.positions) {
                  g.pose().pushPose();
                  g.pose().translate((xOff + p.x * scale - (float)x - 4.5F - xOffset) * tx, (yOff + p.y * scale - (float)y - 4.5F) * ty, 0.0F);
                  g.blit(WIDGETS, x, y, u, v, 9, 9);
                  g.pose().popPose();
               }
            }
         }
      }
   }

   private void renderPreview(GuiGraphics g, HeroDefinition hero, int x, int y, int scale) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (this.preview == null || !hero.id().equals(this.previewHero)) {
            this.preview = new ArmorStand(mc.level, 0.0, 0.0, 0.0);
            this.preview.setInvisible(true);
            this.preview.addTag("fiskcompat_preview");
            this.preview.setShowArms(true);
            this.preview.setNoBasePlate(true);
            Rotations zero = new Rotations(0.0F, 0.0F, 0.0F);
            this.preview.setLeftArmPose(new Rotations(0.0F, 0.0F, -5.0F));
            this.preview.setRightArmPose(new Rotations(0.0F, 0.0F, 5.0F));
            this.preview.setHeadPose(zero);
            this.preview.setLeftLegPose(zero);
            this.preview.setRightLegPose(zero);
            EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

            for (int i = 0; i < 4; i++) {
               this.preview.setItemSlot(slots[i], ModItems.suitItems()[i].create(hero.id()));
            }

            this.previewHero = hero.id();
         }

         float angle = ((float)(mc.player == null ? 0 : mc.player.tickCount) + this.pt) * 2.0F;
         this.preview.yBodyRot = angle;
         this.preview.yBodyRotO = angle;
         this.preview.setYRot(angle);
         this.preview.yHeadRot = angle;
         this.preview.yHeadRotO = angle;
         Quaternionf q = new Quaternionf().rotateZ((float) Math.PI).mul(new Quaternionf().rotateX((float)Math.toRadians(-10.0)));
         InventoryScreen.renderEntityInInventory(g, (float)x, (float)y, (float)scale, new Vector3f(0.0F, 0.0F, 0.0F), q, null, this.preview);
      }
   }

   private List<Component> hoverText() {
      if (this.unlockHovered && this.selected != null && !(this.openTimer <= 0.0F)) {
         FabData d = data();
         FabNode node = this.selected.node;
         if (d.isUnlocked(node.id)) {
            return List.of();
         } else {
            List<Component> list = new ArrayList<>();
            FabData.Entry e = d.peek(node.id);
            int missing = node.conditions.size();

            for (FabCondition c : node.conditions) {
               if ((e == null ? 0 : e.count(c.key)) >= c.minSuccessCount) {
                  missing--;
               }
            }

            if (missing > 0) {
               list.add(
                  Component.literal(
                     ChatFormatting.GRAY + tr("gui.suit_database.missing.objective", ChatFormatting.AQUA.toString() + missing + ChatFormatting.GRAY)
                  )
               );
            }

            for (FabNode.Price price : FabNode.Price.values()) {
               int i = node.price(price) - FabData.available(player(), price);
               if (i > 0) {
                  list.add(
                     Component.literal(
                        ChatFormatting.GRAY
                           + tr("gui.suit_database.missing." + price.name().toLowerCase(Locale.ROOT), ChatFormatting.AQUA.toString() + i + ChatFormatting.GRAY)
                     )
                  );
               }
            }

            if (!list.isEmpty()) {
               list.add(0, Component.literal(tr("gui.suit_database.missing")));
            }

            List<SuitDatabaseScreen.TNode> reqs = this.selected.parents.stream().filter(t -> !t.unlocked()).toList();
            if (!reqs.isEmpty()) {
               if (!list.isEmpty()) {
                  list.add(Component.empty());
               } else {
                  list.add(0, Component.literal(tr("gui.suit_database.missing")));
               }

               list.add(Component.literal(ChatFormatting.GRAY + tr("gui.suit_database.missing.nodes")));

               for (SuitDatabaseScreen.TNode n : reqs) {
                  list.add(Component.literal(ChatFormatting.AQUA + n.name()));
               }
            }

            return list;
         }
      } else {
         return List.of();
      }
   }

   public boolean mouseClicked(double mx, double my, int button) {
      if (this.unlocking) {
         return true;
      } else {
         if (button == 0) {
            for (int i = 0; i < 5; i++) {
               int x = buttonX(i);
               if (mx >= (double)x && my >= 15.0 && mx < (double)(x + 14) && my < 29.0) {
                  if (i == 3 && this.history.isEmpty()) {
                     return true;
                  }

                  this.click();
                  switch (i) {
                     case 0:
                        this.resetNavigation(null);
                        break;
                     case 1:
                        this.resetNavigation(SuitDatabaseScreen.Overview.NODES);
                        break;
                     case 2:
                        this.resetNavigation(SuitDatabaseScreen.Overview.SUITS);
                        break;
                     case 3:
                        this.navigateBack();
                        break;
                     case 4:
                        prune = !prune;
                        this.initNodes();
                  }

                  return true;
               }
            }
         }

         if (this.overSearch(mx, my)) {
            boolean r = super.mouseClicked(mx, my, button);
            if (this.overview != null) {
               this.setFocused(this.search);
               this.search.setFocused(true);
            }

            if (!r) {
            }

            return true;
         } else {
            this.search.setFocused(false);
            this.setFocused(null);
            if (button == 0 && this.openTimer > 0.0F) {
               if (this.previewButton.hovering && this.selected != null && this.selected.node.suit != null) {
                  this.showPreview = !this.showPreview;
                  this.click();
                  return true;
               }

               if (this.unlockButton.hovering && this.selected != null && !data().isUnlocked(this.selected.node.id)) {
                  int sum = 0;
                  FabData.Entry e = data().peek(this.selected.node.id);

                  for (FabCondition c : this.selected.node.conditions) {
                     if ((e == null ? 0 : e.count(c.key)) >= c.minSuccessCount) {
                        sum++;
                     }
                  }

                  for (FabNode.Price price : FabNode.Price.values()) {
                     sum += this.selected.node.price(price);
                  }

                  this.unlocking = true;
                  this.unlockAmount = sum;
                  this.click();
                  return true;
               }
            }

            int w = Math.min(160, Math.round((float)this.width / 2.0F));
            boolean overSidebar = this.selected != null && mx >= (double)((float)this.width - (float)w * curve(this.openTimer));
            if (button == 1 && !overSidebar) {
               if (this.select(this.hovered) && this.hovered != null) {
                  this.click();
               }

               return true;
            } else if (button == 2) {
               this.zoomTarget = 0;
               return true;
            } else if (button == 0 && !overSidebar) {
               if (this.hovered != null && !this.hovered.branch() && this.navigateTo(this.hovered)) {
                  this.click();
               }

               this.dragging = true;
               this.dragDist = 0.0;
               return true;
            } else {
               return super.mouseClicked(mx, my, button);
            }
         }
      }
   }

   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (this.dragging) {
         this.panTargetX += (float)dx;
         this.panTargetY += (float)dy;
         this.dragDist = this.dragDist + Math.abs(dx) + Math.abs(dy);
         this.limitPanning(this.zoomScale());
         return true;
      } else {
         return super.mouseDragged(mx, my, button, dx, dy);
      }
   }

   public boolean mouseReleased(double mx, double my, int button) {
      if (this.dragging && button == 0) {
         this.dragging = false;
         return true;
      } else {
         return super.mouseReleased(mx, my, button);
      }
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      int w = Math.min(160, Math.round((float)this.width / 2.0F));
      if (this.selected != null
         && this.selected.node.suit != null
         && this.openTimer > 0.0F
         && mx >= (double)((float)this.width - (float)w * curve(this.openTimer))) {
         this.showPreview = sy > 0.0;
         return true;
      } else {
         if (sy != 0.0) {
            this.zoomTarget = Mth.clamp(this.zoomTarget + (sy > 0.0 ? 1 : -1), -2, 2);
            this.limitPanning(1.0F + (float)this.zoomTarget * 0.25F);
         }

         return true;
      }
   }

   private void limitPanning(float scale) {
      if (this.bounds != null) {
         this.panTargetX = Mth.clamp(
            this.panTargetX, -(this.bounds[0] + this.bounds[2]) * scale - (float)this.width / 2.0F, (float)this.width / 2.0F - this.bounds[0] * scale
         );
         this.panTargetY = Mth.clamp(
            this.panTargetY, -(this.bounds[1] + this.bounds[3]) * scale - (float)this.height / 2.0F, (float)this.height / 2.0F - this.bounds[1] * scale
         );
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (this.search.isFocused() && key != 256) {
         return this.search.keyPressed(key, scan, mods) || this.search.canConsumeInput() || super.keyPressed(key, scan, mods);
      } else if (Minecraft.getInstance().options.keyInventory.matches(key, scan)) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(key, scan, mods);
      }
   }

   public void resize(Minecraft mc, int w, int h) {
      super.resize(mc, w, h);
      this.resized();
   }

   public void selectForTest(String id) {
      SuitDatabaseScreen.TNode n = this.find(id);
      if (n != null) {
         this.navigateTo(n);
         this.select(n);
      }
   }

   public void previewForTest(String id) {
      SuitDatabaseScreen.TNode n = this.find(id);
      if (n != null) {
         this.selected = n;
         this.hasNext = false;
         this.nextSelected = null;
         this.showPreview = true;
         this.openTimer = this.prevOpenTimer = this.previewTimer = this.prevPreviewTimer = 1.0F;
      }
   }

   public void overviewForTest(int i) {
      this.resetNavigation(i < 0 ? null : SuitDatabaseScreen.Overview.values()[i]);
   }

   public boolean isPauseScreen() {
      return false;
   }

   static final class Hover {
      float x;
      float y;
      float w;
      float h;
      boolean hovering;
      float hover;
      float prevHover;

      Hover() {
      }

      void tick() {
         this.prevHover = this.hover;
         this.hover = this.hover + ((float)(this.hovering ? 1 : 0) - this.hover) / 4.0F;
      }

      float time(float pt) {
         return Mth.lerp(pt, this.prevHover, this.hover);
      }

      void check(double mx, double my) {
         this.hovering = mx >= (double)this.x && my >= (double)this.y && mx < (double)(this.x + this.w) && my < (double)(this.y + this.h);
      }
   }

   static record Line(SuitDatabaseScreen.TNode parent, SuitDatabaseScreen.TNode child, SuitDatabaseScreen.P p1, SuitDatabaseScreen.P p2) {
   }

   static enum Overview {
      NODES(n -> n.node.suit == null),
      SUITS(n -> n.node.suit != null);

      final Predicate<SuitDatabaseScreen.TNode> pred;

      private Overview(Predicate<SuitDatabaseScreen.TNode> p) {
         this.pred = p;
      }
   }

   static record P(float x, float y) {
   }

   static final class Particle {
      final int index;
      final int max;
      int timer;

      Particle(int index, int max) {
         this.index = index;
         this.max = max;
      }

      boolean tick() {
         return ++this.timer > this.max;
      }

      float time(float pt) {
         return ((float)this.timer + pt - 1.0F) / (float)this.max;
      }
   }

   class TNode implements Comparable<SuitDatabaseScreen.TNode> {
      final FabNode node;
      final List<SuitDatabaseScreen.TNode> parents = new ArrayList<>();
      final List<SuitDatabaseScreen.TNode> children = new ArrayList<>();
      final List<SuitDatabaseScreen.P> positions = new ArrayList<>();
      final List<SuitDatabaseScreen.Particle> particles = new ArrayList<>();
      final List<SuitDatabaseScreen.TNode> clipped;
      ItemStack icon = ItemStack.EMPTY;
      boolean hovering;
      float hover;
      float prevHover;
      int hoverIndex = -1;
      SuitDatabaseScreen.TNode highlightedBy;
      private final int seq;

      TNode(FabNode node) {
         this.node = node;
         this.clipped = null;
         this.seq = 0;
         this.icon = SuitDatabaseScreen.icon(node);
      }

      TNode(List<SuitDatabaseScreen.TNode> clipped) {
         this.node = null;
         this.clipped = clipped;
         this.seq = ++SuitDatabaseScreen.this.branchSeq;
      }

      boolean branch() {
         return this.clipped != null;
      }

      String name() {
         return this.branch() ? SuitDatabaseScreen.tr("gui.suit_database.branch", this.clipped.size()) : this.node.displayName();
      }

      void addChild(SuitDatabaseScreen.TNode child) {
         child.parents.add(this);
         Collections.sort(child.parents);
         this.children.add(child);
         Collections.sort(this.children);
      }

      int treeWidth() {
         return this.parents.isEmpty() ? 1 : this.parents.stream().mapToInt(SuitDatabaseScreen.TNode::treeWidth).sum();
      }

      int treeWidth(Map<SuitDatabaseScreen.TNode, Object[]> width, List<SuitDatabaseScreen.TNode> clip) {
         if (width.containsKey(this)) {
            clip.add(this);
            return 0;
         } else if (this.parents.isEmpty()) {
            width.put(this, new Object[]{1, Collections.emptyList()});
            return 1;
         } else {
            List<SuitDatabaseScreen.TNode> list = new ArrayList<>();
            int i = 0;

            for (SuitDatabaseScreen.TNode p : this.parents) {
               i += p.treeWidth(width, list);
            }

            if (!list.isEmpty()) {
               i++;
            }

            width.put(this, new Object[]{i, list});
            return i;
         }
      }

      void forEachGrandparent(Consumer<SuitDatabaseScreen.TNode> c) {
         for (SuitDatabaseScreen.TNode p : this.parents) {
            c.accept(p);
            p.forEachGrandparent(c);
         }
      }

      void tick() {
         this.prevHover = this.hover;
         this.hover = this.hover + ((float)(this.hovering ? 1 : 0) - this.hover) / 2.5F;
         this.particles.removeIf(SuitDatabaseScreen.Particle::tick);
      }

      float hoverTime(float pt) {
         return Mth.lerp(pt, this.prevHover, this.hover);
      }

      boolean calcHover(float mx, float my) {
         this.hoverIndex = -1;

         for (int i = 0; i < this.positions.size(); i++) {
            SuitDatabaseScreen.P p = this.positions.get(i);
            if (mx >= p.x - 12.0F && mx < p.x + 12.0F && my >= p.y - 13.856406F && my < p.y + 13.856406F) {
               this.hoverIndex = i;
               return true;
            }
         }

         return false;
      }

      boolean unlocked() {
         return this.branch() ? this.clipped.stream().allMatch(SuitDatabaseScreen.TNode::unlocked) : SuitDatabaseScreen.data().isUnlocked(this.node.id);
      }

      boolean canUnlock() {
         return this.branch()
            ? this.clipped.stream().anyMatch(n -> !n.unlocked() && n.canUnlock())
            : SuitDatabaseScreen.data().canUnlock(SuitDatabaseScreen.player(), this.node);
      }

      int[] colors(int status, float ticks, float pt) {
         int[] c = new int[3];
         float h = this.hoverTime(pt);
         if (status == 2) {
            c[1] = 11400191;
            c[2] = SuitDatabaseScreen.blend(4615027, 7054253, h);
         } else if (status == 1) {
            c[1] = SuitDatabaseScreen.blend(10606234, 4683585, Mth.sin(ticks / 20.0F * (float) Math.PI) / 2.0F + 0.5F);
            c[2] = SuitDatabaseScreen.blend(3358513, 7440748, h);
         } else {
            c[1] = 3556423;
            c[2] = SuitDatabaseScreen.blend(2107434, 5334120, h);
         }

         return c;
      }

      public int compareTo(SuitDatabaseScreen.TNode o) {
         if (this.branch() != o.branch()) {
            return this.branch() ? -1 : 1;
         } else if (this.branch()) {
            return Integer.compare(this.seq, o.seq);
         } else {
            HeroDefinition a = this.node.hero();
            HeroDefinition b = o.node.hero();
            if (a != null && b != null) {
               int c = a.plainName().compareTo(b.plainName());
               if (c != 0) {
                  return c;
               }

               c = a.id().compareTo(b.id());
               if (c != 0) {
                  return c;
               }
            } else if (a != b) {
               return a == null ? -1 : 1;
            }

            int cx = this.node.displayName().compareTo(o.node.displayName());
            return cx != 0 ? cx : this.node.id.compareTo(o.node.id);
         }
      }
   }
}
