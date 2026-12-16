package com.hendrilillo.fiskcompat.client.power;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.ClientKeys;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.pack.PackLang;
import com.hendrilillo.fiskcompat.power.Spells;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class SpellClient {
   private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/gui/icons.png");
   private static Spells.Spell casting;
   private static int index;
   private static int timeout;
   private static final boolean[] wasDown = new boolean[4];

   private SpellClient() {
   }

   public static void init() {
      Spells.clientFx = SpellClient::castFx;
   }

   public static int color(LivingEntity e, String name, int def) {
      ActiveHero hero = e == null ? null : ActiveHero.of(e);
      HeroRendererScript r = hero == null ? null : ClientHeroes.renderer(hero.suitId);
      if (r != null) {
         for (Object o : r.properties()) {
            if (o instanceof PropertyBinding pb && pb.type.equals("fiskheroes:spellcasting")) {
               return pb.namedColor(name, def);
            }
         }
      }

      return def;
   }

   public static void openMenu(Player p) {
      List<Spells.Spell> list = Spells.spells(p);
      if (!list.isEmpty()) {
         Minecraft.getInstance().setScreen(new SpellClient.Menu(list));
      }
   }

   private static boolean menuKeyDown(Player p) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero == null) {
         return false;
      } else {
         JSEntity js = JSEntity.of(p);

         for (int slot = 1; slot <= 5; slot++) {
            if (hero.keysInSlot(js, slot).contains("SPELL_MENU")) {
               KeyMapping k = ClientKeys.ABILITIES[slot - 1];
               Key key = k.getKey();
               long win = Minecraft.getInstance().getWindow().getWindow();
               if (key.getType() == Type.MOUSE) {
                  return GLFW.glfwGetMouseButton(win, key.getValue()) == 1;
               }

               return key.getValue() != -1 && InputConstants.isKeyDown(win, key.getValue());
            }
         }

         return false;
      }
   }

   private static KeyMapping key(char c) {
      Options o = Minecraft.getInstance().options;

      return switch (c) {
         case 'a' -> o.keyLeft;
         case 'd' -> o.keyRight;
         case 's' -> o.keyDown;
         default -> o.keyUp;
      };
   }

   public static void startSequence(Spells.Spell s) {
      if (s.sequence().isEmpty()) {
         result(s, true);
      } else {
         casting = s;
         index = 0;
         timeout = 0;
         String keys = "wasd";

         for (int i = 0; i < 4; i++) {
            wasDown[i] = key(keys.charAt(i)).isDown();
         }
      }
   }

   public static void testKeepOpen(boolean b) {
      SpellClient.Menu.keepOpen = b;
   }

   public static boolean testChoose(int index) {
      if (Minecraft.getInstance().screen instanceof SpellClient.Menu menu) {
         menu.choose(index);
         return true;
      } else {
         return false;
      }
   }

   public static void testPress(char c) {
      if (casting != null) {
         press(c);
      }
   }

   private static void press(char c) {
      Player p = Minecraft.getInstance().player;
      if (casting != null && p != null) {
         timeout = 0;
         if (casting.sequence().charAt(index) == c) {
            index++;
            setFraction(p, (float)index / (float)casting.sequence().length());
            if (index >= casting.sequence().length()) {
               result(casting, true);
            }
         } else {
            result(casting, false);
         }
      }
   }

   private static void setFraction(Player p, float f) {
      DataStore.set(p, "fiskheroes:spell_fraction", f);
      Sync.setLocal(p, "fiskheroes:spell_fraction", f);
   }

   private static void result(Spells.Spell s, boolean ok) {
      Player p = Minecraft.getInstance().player;
      casting = null;
      if (p != null) {
         if (ok) {
            PacketDistributor.sendToServer(new Spells.Cast(s.index()), new CustomPacketPayload[0]);
         }

         Net.clientSound(p, "fiskheroes:spellcasting", ok ? "CAST" : "CAST_FAIL");
         setFraction(p, 0.0F);
      }
   }

   @SubscribeEvent
   public static void tick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      Player p = mc.player;
      if (casting != null && p != null && !mc.isPaused()) {
         if (++timeout <= 100 && p.isAlive() && (!(DataStore.get(p, "fiskheroes:shield_blocking") instanceof Boolean b) || !b) && Spells.modifier(p) != null) {
            String keys = "wasd";

            for (int i = 0; i < 4; i++) {
               boolean down = mc.screen == null && key(keys.charAt(i)).isDown();
               if (down && !wasDown[i]) {
                  press(keys.charAt(i));
               }

               wasDown[i] = down;
               if (casting == null) {
                  break;
               }
            }
         } else {
            casting = null;
            setFraction(p, 0.0F);
         }
      }
   }

   @SubscribeEvent
   public static void hud(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (casting != null && mc.player != null) {
         GuiGraphics g = event.getGuiGraphics();
         int hex = color(mc.player, "colorGeneric", 16777215);
         StringBuilder plain = new StringBuilder();
         MutableComponent text = Component.empty();
         String seq = casting.sequence();

         for (int j = 0; j < seq.length(); j++) {
            String name = key(seq.charAt(j)).getTranslatedKeyMessage().getString();
            if (j > 0) {
               text.append(Component.literal(" > ").withColor(16777215));
               plain.append(" > ");
            }

            int c = j == index ? hex : (j < index ? 5592405 : 16777215);
            text.append(Component.literal(name).withColor(c));
            plain.append(name);
         }

         int w = mc.font.width(plain.toString());
         int x = g.guiWidth() / 2 - w / 2;
         int y = g.guiHeight() / 2 - 20;
         g.fill(x - 2, y - 2, x + w + 2, y + 9 + 2, 855638016);

         for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            g.drawString(mc.font, plain.toString(), x + d[0], y + d[1], -16777216, false);
         }

         g.drawString(mc.font, text, x, y, 16777215, false);
      }
   }

   private static void castFx(LivingEntity caster, Spells.Spell s) {
      if (s.type() == Spells.Type.ATMOSPHERIC) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            int hex = color(Spells.realCaster(caster), "colorAtmosphere", 16744448);
            Vector3f rgb = new Vector3f((float)(hex >> 16 & 0xFF) / 255.0F, (float)(hex >> 8 & 0xFF) / 255.0F, (float)(hex & 0xFF) / 255.0F);
            Vec3 look = caster.getViewVector(1.0F);
            Vec3 eye = caster.getEyePosition();
            RandomSource rand = caster.getRandom();

            for (int i = 0; i < 80; i++) {
               Vec3 dir = look.add((rand.nextDouble() - 0.5) * 0.6, (rand.nextDouble() - 0.5) * 0.6, (rand.nextDouble() - 0.5) * 0.6).normalize();
               double sp = 0.8 + rand.nextDouble() * 0.8;
               mc.level.addParticle(new DustParticleOptions(rgb, 1.5F), eye.x + look.x, eye.y + look.y, eye.z + look.z, dir.x * sp, dir.y * sp, dir.z * sp);
            }
         }
      }
   }

   static final class Menu extends Screen {
      private final List<Spells.Spell> spells;
      private int ticks;
      private int selected = -1;
      static boolean keepOpen;

      Menu(List<Spells.Spell> spells) {
         super(Component.literal("Spells"));
         this.spells = spells;
      }

      public void tick() {
         this.ticks++;
         Player p = Minecraft.getInstance().player;
         if (p != null && Spells.modifier(p) != null) {
            if (!keepOpen && !SpellClient.menuKeyDown(p)) {
               this.onClose();
            }
         } else {
            this.onClose();
         }
      }

      public boolean isPauseScreen() {
         return false;
      }

      public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
      }

      private float radius(int index, float pt) {
         return Math.max(0.0F, Math.min(((float)this.ticks + pt - (float)index * 4.0F / (float)this.spells.size()) * 40.0F, 80.0F));
      }

      public void render(GuiGraphics g, int mx, int my, float pt) {
         Player p = Minecraft.getInstance().player;
         if (p != null) {
            int x = this.width / 2;
            int y = this.height / 2;
            float incr = 360.0F / (float)this.spells.size();
            float angle = (float)(Math.toDegrees(Math.atan2((double)(my - y), (double)(mx - x))) + 360.0 + 90.0) % 360.0F;
            float distSq = (float)((mx - x) * (mx - x) + (my - y) * (my - y));
            this.selected = -1;
            int generic = SpellClient.color(p, "colorGeneric", 16744448);
            Matrix4f m = g.pose().last().pose();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);

            for (int i = 0; i < this.spells.size(); i++) {
               Spells.Spell s = this.spells.get(i);
               boolean sel = distSq >= 300.0F && angle >= (float)i * incr && angle < (float)(i + 1) * incr;
               if (sel) {
                  this.selected = i;
               }

               int cd = Spells.cooldown(p, s);
               int col = cd == 0 ? (sel ? generic : 2105376) : 5329233;
               float r = this.radius(i, pt);
               BufferBuilder bb = Tesselator.getInstance().begin(Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
               float cr = (float)(col >> 16 & 0xFF) / 255.0F;
               float cg = (float)(col >> 8 & 0xFF) / 255.0F;
               float cb = (float)(col & 0xFF) / 255.0F;
               bb.addVertex(m, (float)x, (float)y, 0.0F).setColor(cr, cg, cb, 0.4F);

               for (float j = incr; j >= 0.0F; j--) {
                  float rad = (float)Math.toRadians((double)(-90.0F + (float)i * incr + j));
                  bb.addVertex(m, (float)x + Mth.cos(rad) * r, (float)y + Mth.sin(rad) * r, 0.0F).setColor(cr, cg, cb, 0.4F);
               }

               BufferUploader.drawWithShader(bb.buildOrThrow());
               float f = Spells.renderCooldown(p, s, pt);
               if (f > 0.0F) {
                  float slice = incr;
                  float offset = incr * ((float)i - (1.0F + f) / 2.0F) + incr / 2.0F;
                  float r1 = r;
                  float r0 = r * 0.95F;
                  BufferBuilder arc = Tesselator.getInstance().begin(Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);

                  for (int k = 0; k <= (int)slice; k++) {
                     float rad = (float)Math.toRadians((double)(offset + f * (float)k - 90.0F + incr / 2.0F));
                     arc.addVertex(m, (float)x + Mth.cos(rad) * r0, (float)y + Mth.sin(rad) * r0, 0.0F).setColor(1.0F, 1.0F, 1.0F, 0.8F);
                     arc.addVertex(m, (float)x + Mth.cos(rad) * r1, (float)y + Mth.sin(rad) * r1, 0.0F).setColor(1.0F, 1.0F, 1.0F, 0.8F);
                  }

                  BufferUploader.drawWithShader(arc.buildOrThrow());
               }
            }

            RenderSystem.disableBlend();

            for (int i = 0; i < this.spells.size(); i++) {
               Spells.Spell sx = this.spells.get(i);
               float r = this.radius(i, pt);
               float rad = (float)Math.toRadians((double)(-90.0F + (float)i * incr + incr / 2.0F));
               float xPos = (float)x + Mth.cos(rad) * r;
               float yPos = (float)y + Mth.sin(rad) * r;
               int x1 = (int)((xPos - (float)x) * 0.6F + (float)x);
               int y1 = (int)((yPos - (float)y) * 0.6F + (float)y);
               int cd = Spells.cooldown(p, sx);
               if (cd > 0) {
                  g.drawCenteredString(this.font, ChatFormatting.GRAY + StringUtil.formatTickDuration(cd, 20.0F), x1, y1 - 9 / 2, 16777215);
               } else {
                  g.blit(SpellClient.ICONS, x1 - 9, y1 - 9, sx.type().ordinal() * 18, 83, 18, 18);
               }

               if (i == this.selected) {
                  Component name = Component.literal(PackLang.get("spell." + sx.type().id.replace(':', '.') + ".name"));
                  if (cd > 0) {
                     name = name.copy().withStyle(new ChatFormatting[]{ChatFormatting.GRAY, ChatFormatting.STRIKETHROUGH});
                  }

                  int tx = (int)xPos - 4;
                  int ty = (int)yPos;
                  if (tx < x) {
                     tx -= this.font.width(name) - 8;
                  }

                  if (ty < y) {
                     ty -= 9;
                  }

                  g.drawString(this.font, name, tx, ty, 16777215);
               }
            }
         }
      }

      public boolean mouseClicked(double mx, double my, int button) {
         if (button == 0 && this.selected >= 0) {
            this.choose(this.selected);
         }

         return true;
      }

      void choose(int index) {
         Player p = Minecraft.getInstance().player;
         Spells.Spell s = this.spells.get(index);
         if (p != null && Spells.cooldown(p, s) <= 0) {
            keepOpen = false;
            this.onClose();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            SpellClient.startSequence(s);
         }
      }
   }
}
