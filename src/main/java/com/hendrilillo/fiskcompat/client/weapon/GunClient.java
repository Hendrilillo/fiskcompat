package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.beam.BeamRender;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskDraw;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskModel;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.gun.AmmoBagItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.AmmoBagMenu;
import com.hendrilillo.fiskcompat.content.weapon.gun.BeamGunItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressBlock;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressBlockEntity;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressMenu;
import com.hendrilillo.fiskcompat.content.weapon.gun.Bullets;
import com.hendrilillo.fiskcompat.content.weapon.gun.GrapplingHookEntity;
import com.hendrilillo.fiskcompat.content.weapon.gun.GunItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.GunLike;
import com.hendrilillo.fiskcompat.content.weapon.gun.ModeItem;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.item.ModParticles;
import com.hendrilillo.fiskcompat.net.Net;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class GunClient {
   private static final Map<Entity, GunClient.Timers> TIMERS = new WeakHashMap<>();
   private static final List<GunClient.Tracer> TRACERS = new ArrayList<>();

   private GunClient() {
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      clientTick();
   }

   public static void setup() {
      Net.onGunShot = GunClient::onShot;
      ItemProperties.register((Item)FiskContent.BULLET.get(), ResourceLocation.fromNamespaceAndPath("fiskcompat", "bullet"), (s, l, e, seed) -> {
         int h = Bullets.get(s);
         return (float)(Bullets.casing(h).id() * 16 + Bullets.tip(h).id()) / 128.0F;
      });
   }

   public static GunClient.Timers timers(Entity e) {
      return TIMERS.computeIfAbsent(e, k -> new GunClient.Timers());
   }

   private static void onShot(Net.GunShot m) {
      GunClient.Tracer t = new GunClient.Tracer(m);
      if (AutoTest.ENABLED) {
         FiskCompat.LOGGER.info("[autotest] bala recibida lado={} largo={}", m.side(), t.length);
      }

      Minecraft mc = Minecraft.getInstance();
      Entity e = mc.level == null ? null : mc.level.getEntity(m.shooter());
      if (e != null) {
         float var10000;
         label44: {
            boolean fp = e == mc.player && mc.options.getCameraType().isFirstPerson();
            double sideOff = (double)(m.side() == 1 ? -1 : 1) * (fp ? 0.22 : 0.35);
            Vec3 local = new Vec3(sideOff, fp ? -0.18 : -0.3, fp ? 0.6 : 0.8);
            t.muzzle = local.xRot(-e.getXRot() * (float) (Math.PI / 180.0)).yRot(-e.getYRot() * (float) (Math.PI / 180.0)).add(t.origin);
            if (e instanceof LivingEntity le && le.getMainHandItem().getItem() instanceof GunItem g) {
               var10000 = g.recoil;
               break label44;
            }

            var10000 = 0.5F;
         }

         float rec = var10000;
         GunClient.Timers tm = timers(e);
         tm.recoil[m.side() * 2] += rec * (1.0F + 0.5F * (Bullets.propellant(m.bullet()).recoil() - 1.0F));
         tm.flash[m.side()] = 3;
      } else {
         t.muzzle = t.origin;
      }

      TRACERS.add(t);
   }

   public static void clientTick() {
      TIMERS.values().forEach(GunClient.Timers::update);
      heatGunFlames();
      Iterator<GunClient.Tracer> it = TRACERS.iterator();

      while (it.hasNext()) {
         GunClient.Tracer t = it.next();
         t.age++;
         if ((double)(t.age - 3.0F) * t.speed > t.length) {
            it.remove();
         }
      }
   }

   static Vec3 muzzle(LivingEntity e, float pt) {
      Minecraft mc = Minecraft.getInstance();
      boolean fp = e == mc.player && mc.options.getCameraType().isFirstPerson();
      Vec3 local = new Vec3(fp ? -0.22 : -0.35, fp ? -0.2 : -0.3, fp ? 0.7 : 0.9);
      float pitch = e.getViewXRot(pt);
      float yaw = e.getViewYRot(pt);
      return local.xRot(-pitch * (float) (Math.PI / 180.0)).yRot(-yaw * (float) (Math.PI / 180.0)).add(e.getEyePosition(pt));
   }

   private static void heatGunFlames() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(64.0))) {
            if (BeamGunItem.firing(e) > 0 && e.getUseItem().getItem() instanceof BeamGunItem g && !g.cold) {
               Vec3 from = muzzle(e, 1.0F);
               Vec3 to = g.cast(e, 1.0F).end();
               double d = from.distanceTo(to);

               for (double k = 0.0; k <= d; k += 0.15) {
                  Vec3 p = to.add(from.subtract(to).scale(k / Math.max(d, 0.01)));
                  mc.level
                     .addParticle(
                        (ParticleOptions)ModParticles.SHORT_FLAME.get(),
                        p.x + (Math.random() - 0.5) * 0.2,
                        p.y + (Math.random() - 0.5) * 0.2,
                        p.z + (Math.random() - 0.5) * 0.2,
                        (Math.random() - 0.5) * 0.05,
                        (Math.random() - 0.5) * 0.05,
                        (Math.random() - 0.5) * 0.05
                     );
               }
            }
         }
      }
   }

   private static boolean renderColdBeams(VertexConsumer vc, Vec3 cp, float pt) {
      Minecraft mc = Minecraft.getInstance();
      boolean drew = false;

      for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(64.0))) {
         if (BeamGunItem.firing(e) > 0) {
            Item from = e.getUseItem().getItem();
            if (from instanceof BeamGunItem) {
               BeamGunItem g = (BeamGunItem)from;
               if (g.cold) {
                  Vec3 fromx = muzzle(e, pt).subtract(cp);
                  Vec3 to = g.cast(e, pt).end().subtract(cp);
                  Matrix4f m = new Matrix4f();
                  double t = (double)(mc.level.getGameTime() % 1000000L) + (double)pt;
                  float wob = (float)(Math.sin(t * 1.3) * 0.01);
                  beam(vc, m, fromx, to, 0.09F + wob, 140, 200, 255, 90);
                  beam(vc, m, fromx, to, 0.035F, 230, 245, 255, 230);
                  drew = true;
               }
            }
         }
      }

      return drew;
   }

   private static void beam(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, float r, int cr, int cg, int cb, int ca) {
      Vec3 axis = b.subtract(a);
      if (!(axis.lengthSqr() < 1.0E-6)) {
         axis = axis.normalize();
         Vec3 u = axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize().scale((double)r);
         Vec3 v = axis.cross(u).normalize().scale((double)r);

         for (Vec3 s : new Vec3[]{u, v}) {
            Vec3 a0 = a.subtract(s);
            Vec3 a1 = a.add(s);
            Vec3 b1 = b.add(s);
            Vec3 b0 = b.subtract(s);
            vc.addVertex(m, (float)a0.x, (float)a0.y, (float)a0.z).setColor(cr, cg, cb, 0);
            vc.addVertex(m, (float)a.x, (float)a.y, (float)a.z).setColor(cr, cg, cb, ca);
            vc.addVertex(m, (float)b.x, (float)b.y, (float)b.z).setColor(cr, cg, cb, ca);
            vc.addVertex(m, (float)b0.x, (float)b0.y, (float)b0.z).setColor(cr, cg, cb, 0);
            vc.addVertex(m, (float)a.x, (float)a.y, (float)a.z).setColor(cr, cg, cb, ca);
            vc.addVertex(m, (float)a1.x, (float)a1.y, (float)a1.z).setColor(cr, cg, cb, 0);
            vc.addVertex(m, (float)b1.x, (float)b1.y, (float)b1.z).setColor(cr, cg, cb, 0);
            vc.addVertex(m, (float)b.x, (float)b.y, (float)b.z).setColor(cr, cg, cb, ca);
         }
      }
   }

   @SubscribeEvent
   public static void renderTracers(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES && Minecraft.getInstance().level != null) {
         Camera cam = event.getCamera();
         Vec3 cp = cam.getPosition();
         float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
         BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
         VertexConsumer vc = buffers.getBuffer(BeamRender.Types.BEAM);
         Matrix4f m = new Matrix4f();
         renderColdBeams(vc, cp, pt);

         for (GunClient.Tracer t : TRACERS) {
            double headD = Math.min(t.length, (double)(t.age + pt) * t.speed);
            double tailD = Math.max(0.0, headD - t.speed * 2.0);
            if (!(tailD >= t.length)) {
               Vec3 head = point(t, headD);
               Vec3 tail = point(t, tailD);
               float fade = (float)Math.min(1.0, (t.length - tailD) / Math.max(0.001, t.speed));
               cone(vc, m, head.subtract(cp), tail.subtract(cp), 0.06F * fade + 0.01F, 0.6F * fade);
            }
         }

         buffers.endBatch(BeamRender.Types.BEAM);
      }
   }

   private static Vec3 point(GunClient.Tracer t, double d) {
      Vec3 onRay = t.origin.add(t.dir.scale(d));
      double k = Math.max(0.0, 1.0 - d / 6.0);
      return onRay.add(t.muzzle.subtract(t.origin).scale(k));
   }

   private static void cone(VertexConsumer vc, Matrix4f m, Vec3 head, Vec3 tail, float r, float alpha) {
      Vec3 axis = head.subtract(tail);
      if (!(axis.lengthSqr() < 1.0E-8)) {
         axis = axis.normalize();
         Vec3 u = axis.cross(Math.abs(axis.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0)).normalize();
         Vec3 v = axis.cross(u);
         int a = (int)(alpha * 255.0F);

         for (int i = 0; i < 6; i++) {
            double a0 = (double)i * Math.PI / 3.0;
            double a1 = (double)(i + 1) * Math.PI / 3.0;
            Vec3 p0 = tail.add(u.scale(Math.cos(a0) * (double)r)).add(v.scale(Math.sin(a0) * (double)r));
            Vec3 p1 = tail.add(u.scale(Math.cos(a1) * (double)r)).add(v.scale(Math.sin(a1) * (double)r));
            vc.addVertex(m, (float)head.x, (float)head.y, (float)head.z).setColor(255, 240, 180, a);
            vc.addVertex(m, (float)head.x, (float)head.y, (float)head.z).setColor(255, 240, 180, a);
            vc.addVertex(m, (float)p1.x, (float)p1.y, (float)p1.z).setColor(255, 220, 140, 0);
            vc.addVertex(m, (float)p0.x, (float)p0.y, (float)p0.z).setColor(255, 220, 140, 0);
         }
      }
   }

   public static boolean scroll(Player p, int dir) {
      ItemStack s = p.getMainHandItem();
      if (s.getItem() instanceof ModeItem m && ModeItem.canScroll(p, s)) {
         int cur = ModeItem.mode(s, m.modes());
         int next = Mth.clamp(cur - dir, 0, m.modes() - 1);
         if (next != cur) {
            PacketDistributor.sendToServer(new Net.ItemMode(next), new CustomPacketPayload[0]);
         }

         return true;
      }

      return false;
   }

   public static void renderPressItem(PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      GunClient.BulletPressRenderer.render(0.0F, 0, pose, buffers, light, overlay == 0 ? OverlayTexture.NO_OVERLAY : overlay);
   }

   public static boolean firesWhileAiming(ItemStack s) {
      return s.getItem() instanceof GunItem || s.getItem() instanceof GunLike;
   }

   static boolean isGun(ItemStack s) {
      return s.getItem() instanceof GunItem;
   }

   static boolean isBag(ItemStack s) {
      return s.getItem() instanceof AmmoBagItem;
   }

   public static final class AmmoBagScreen extends AbstractContainerScreen<AmmoBagMenu> {
      private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/gui/container/ammo_bag.png");

      public AmmoBagScreen(AmmoBagMenu menu, Inventory inv, Component title) {
         super(menu, inv, title);
         this.imageHeight = 133;
         this.inventoryLabelY = this.imageHeight - 94;
      }

      public void render(GuiGraphics g, int mx, int my, float pt) {
         super.render(g, mx, my, pt);
         this.renderTooltip(g, mx, my);
      }

      protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
         g.blit(BG, (this.width - this.imageWidth) / 2, (this.height - this.imageHeight) / 2, 0, 0, this.imageWidth, this.imageHeight);
      }
   }

   public static final class BulletPressRenderer implements BlockEntityRenderer<BulletPressBlockEntity> {
      static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/tiles/bullet_press.png");

      public BulletPressRenderer(Context ctx) {
      }

      public void render(BulletPressBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
         int meta = be.getBlockState().hasProperty(BulletPressBlock.FACING)
            ? ((Direction)be.getBlockState().getValue(BulletPressBlock.FACING)).getOpposite().get2DDataValue()
            : 0;
         render(Mth.lerp(pt, be.prevPressAmount, be.pressAmount), meta, pose, buffers, light, overlay);
      }

      static void render(float press, int meta, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
         FiskModel model = FiskModel.get("com/fiskmods/heroes/client/model/tile/ModelBulletPress");
         if (model != null) {
            pose.pushPose();
            pose.translate(0.5, 1.5, 0.5);
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.mulPose(Axis.YP.rotationDegrees((float)(meta * 90)));
            model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, -1, "render", press, 0.0625F);
            pose.popPose();
         }
      }
   }

   public static final class BulletPressScreen extends AbstractContainerScreen<BulletPressMenu> {
      private static final ResourceLocation BG = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/gui/container/bullet_press.png");
      private static final int[] BAR = new int[]{5635925, 16777045, 16755200, 16733525, 11141120};

      public BulletPressScreen(BulletPressMenu menu, Inventory inv, Component title) {
         super(menu, inv, title);
         this.imageHeight = 166;
         this.inventoryLabelY = this.imageHeight - 94;
      }

      public void render(GuiGraphics g, int mx, int my, float pt) {
         super.render(g, mx, my, pt);
         this.renderTooltip(g, mx, my);
      }

      protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
         int x = (this.width - this.imageWidth) / 2;
         int y = (this.height - this.imageHeight) / 2;
         g.blit(BG, x, y, 0, 0, this.imageWidth, this.imageHeight);
         Bullets.Casing c = Bullets.casingFor(((BulletPressMenu)this.menu).matrix.getItem(1));
         Bullets.Propellant p = Bullets.propellantFor(((BulletPressMenu)this.menu).matrix.getItem(2));
         if (c != null) {
            this.bar(g, x + 71, y + 44, c.tolerance());
         }

         if (p != null) {
            this.bar(g, x + 71, y + 55, p.power());
         }

         if (c != null && p != null && p.power() > c.tolerance()) {
            g.blit(BG, x + 73, y + 19, 176, 0, 28, 21);
         }
      }

      private void bar(GuiGraphics g, int x, int y, int n) {
         int col = BAR[Mth.clamp(n - 1, 0, 4)];
         g.setColor((float)(col >> 16 & 0xFF) / 255.0F, (float)(col >> 8 & 0xFF) / 255.0F, (float)(col & 0xFF) / 255.0F, 1.0F);
         g.blit(BG, x, y, 176, 21, n * 5, 6);
         g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      }

      protected void renderLabels(GuiGraphics g, int mx, int my) {
         super.renderLabels(g, mx, my);
         int lx = mx - this.leftPos;
         int ly = my - this.topPos;
         if (lx >= 71 && lx < 96 && ly >= 44 && ly < 50) {
            g.renderTooltip(this.font, Component.translatable("gui.fiskheroes.bullet_press.tolerance", new Object[]{this.tolerance()}), lx, ly);
         }

         if (lx >= 71 && lx < 96 && ly >= 55 && ly < 61) {
            g.renderTooltip(this.font, Component.translatable("gui.fiskheroes.bullet_press.power", new Object[]{this.power()}), lx, ly);
         }
      }

      private String tolerance() {
         Bullets.Casing c = Bullets.casingFor(((BulletPressMenu)this.menu).matrix.getItem(1));
         return c == null ? "-" : String.valueOf(c.tolerance());
      }

      private String power() {
         Bullets.Propellant p = Bullets.propellantFor(((BulletPressMenu)this.menu).matrix.getItem(2));
         return p == null ? "-" : String.valueOf(p.power());
      }
   }

   public static final class GrapplingHookRenderer extends EntityRenderer<GrapplingHookEntity> {
      static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/grappling_hook.png");

      public GrapplingHookRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
         super(ctx);
      }

      public boolean shouldRender(GrapplingHookEntity e, Frustum f, double x, double y, double z) {
         return true;
      }

      public void render(GrapplingHookEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
         Vec3 here = e.getPosition(pt);
         Entity owner = e.getOwner();
         Vec3 dir = owner == null ? new Vec3(0.0, 0.0, 1.0) : here.subtract(owner.getEyePosition(pt));
         FiskModel model = FiskModel.get("ModelGrapplingHook");
         if (model != null) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float)(Mth.atan2(dir.x, dir.z) * 180.0F / (float)Math.PI)));
            pose.mulPose(Axis.XP.rotationDegrees((float)(-Mth.atan2(dir.y, dir.horizontalDistance()) * 180.0F / (float)Math.PI) + 90.0F));
            pose.scale(1.0F, -1.0F, -1.0F);
            model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, -1, "render", 0.0625F);
            pose.popPose();
         }

         if (owner instanceof LivingEntity le) {
            Vec3 from = GunClient.muzzle(le, pt).subtract(here);
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(FiskDraw.WHITE));
            Matrix4f m = pose.last().pose();
            int segs = 16;

            for (int i = 0; i < segs; i++) {
               float a = (float)i / (float)segs;
               float b = (float)(i + 1) / (float)segs;
               cableQuad(vc, m, from.scale((double)(1.0F - a)), from.scale((double)(1.0F - b)), light);
            }
         }

         super.render(e, yaw, pt, pose, buffers, light);
      }

      private static void cableQuad(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, int light) {
         float w = 0.015F;
         int c = -14013910;

         for (int k = 0; k < 2; k++) {
            float ox = k == 0 ? w : 0.0F;
            float oy = k == 0 ? 0.0F : w;
            v(vc, m, a.x - (double)ox, a.y - (double)oy, a.z, c, light);
            v(vc, m, a.x + (double)ox, a.y + (double)oy, a.z, c, light);
            v(vc, m, b.x + (double)ox, b.y + (double)oy, b.z, c, light);
            v(vc, m, b.x - (double)ox, b.y - (double)oy, b.z, c, light);
         }
      }

      private static void v(VertexConsumer vc, Matrix4f m, double x, double y, double z, int c, int light) {
         vc.addVertex(m, (float)x, (float)y, (float)z)
            .setColor(c)
            .setUv(0.0F, 0.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(0.0F, 1.0F, 0.0F);
      }

      public ResourceLocation getTextureLocation(GrapplingHookEntity e) {
         return TEXTURE;
      }
   }

   public static final class Timers {
      final float[] recoil = new float[4];
      final int[] flash = new int[2];

      public Timers() {
      }

      void update() {
         for (int i = 0; i < 2; i++) {
            this.recoil[i * 2 + 1] = this.recoil[i * 2];
            this.recoil[i * 2] = this.recoil[i * 2] * 0.35F;
            if (this.flash[i] > 0) {
               this.flash[i]--;
            }
         }
      }

      public float recoil(int side, float pt) {
         return Mth.lerp(pt, this.recoil[side * 2 + 1], this.recoil[side * 2]);
      }

      public float flash(int side, float pt) {
         return this.flash[side] > 0 ? ((float)this.flash[side] - pt) / 3.0F : 0.0F;
      }
   }

   private static final class Tracer {
      final Vec3 origin;
      final Vec3 end;
      final Vec3 dir;
      final double length;
      final double speed;
      final int shooter;
      final int side;
      float age;
      Vec3 muzzle;

      Tracer(Net.GunShot m) {
         this.origin = new Vec3(m.ox(), m.oy(), m.oz());
         this.end = new Vec3(m.ex(), m.ey(), m.ez());
         this.length = this.origin.distanceTo(this.end);
         this.dir = this.length > 0.0 ? this.end.subtract(this.origin).scale(1.0 / this.length) : new Vec3(0.0, 0.0, 1.0);
         this.speed = (double)m.speed();
         this.shooter = m.shooter();
         this.side = m.side();
      }
   }
}
