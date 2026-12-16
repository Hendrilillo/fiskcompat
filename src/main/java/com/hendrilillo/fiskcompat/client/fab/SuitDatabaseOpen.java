package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.content.SuitDatabaseBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class SuitDatabaseOpen {
   private static BlockPos pos;
   private static boolean open;
   private static float timer;
   private static float prevTimer;

   private SuitDatabaseOpen() {
   }

   public static void open(BlockPos at) {
      if (!at.equals(pos)) {
         prevTimer = 0.0F;
         timer = 0.0F;
      }

      pos = at;
      open = true;
   }

   public static void close() {
      open = false;
   }

   @SubscribeEvent
   public static void tick(Post event) {
      prevTimer = timer;
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && pos != null) {
         if (!(mc.level.getBlockState(pos).getBlock() instanceof SuitDatabaseBlock)) {
            open = false;
         }

         timer = Mth.clamp(timer + (float)(open ? 1 : -1) / 6.0F, 0.0F, 1.0F);
         if (!open && timer <= 0.0F && prevTimer <= 0.0F) {
            pos = null;
         }
      }
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && pos != null) {
         float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
         float f = Mth.lerp(pt, prevTimer, timer);
         if (!(f <= 0.0F)) {
            f = (Mth.sin((f * 2.0F - 1.0F) * (float) Math.PI / 2.0F) + 1.0F) / 2.0F;
            Vec3 cam = event.getCamera().getPosition();
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate((double)pos.getX() - cam.x, (double)(pos.getY() + 1) - cam.y, (double)pos.getZ() - cam.z);
            BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
            Matrix4f m = pose.last().pose();
            float min = 0.1875F;
            float max = Mth.lerp(f, 0.5F, -0.375F);
            float h = f * 0.75F;
            int c = 6340607;
            int lo = 0;
            int hi = Math.round(96.0F * f);
            float[][] bottom = new float[][]{{min, min}, {1.0F - min, min}, {1.0F - min, 1.0F - min}, {min, 1.0F - min}};
            float[][] top = new float[][]{{max, max}, {1.0F - max, max}, {1.0F - max, 1.0F - max}, {max, 1.0F - max}};

            for (int i = 0; i < 4; i++) {
               int j = (i + 1) % 4;

               for (int side = 0; side < 2; side++) {
                  int a = side == 0 ? i : j;
                  int b = side == 0 ? j : i;
                  v(vc, m, top[a][0], h, top[a][1], c, lo);
                  v(vc, m, top[b][0], h, top[b][1], c, lo);
                  v(vc, m, bottom[b][0], 0.0F, bottom[b][1], c, hi);
                  v(vc, m, bottom[a][0], 0.0F, bottom[a][1], c, hi);
               }
            }

            buffers.endBatch(RenderType.lightning());
            pose.popPose();
         }
      }
   }

   private static void v(VertexConsumer vc, Matrix4f m, float x, float y, float z, int c, int a) {
      vc.addVertex(m, x, y, z).setColor(a << 24 | c);
   }
}
