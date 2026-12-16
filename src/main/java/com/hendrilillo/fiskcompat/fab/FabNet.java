package com.hendrilillo.fiskcompat.fab;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class FabNet {
   private FabNet() {
   }

   private static <T extends CustomPacketPayload> Type<T> payloadType(String name) {
      return new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", name));
   }

   static void register(IEventBus modBus) {
      modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> {
         PayloadRegistrar r = event.registrar("1");
         r.playToClient(FabNet.Sync.TYPE, FabNet.Sync.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
               FabData d = new FabData();
               d.load(m.data());
               Fab.client = d;
               Fab.onSync.run();
            }));
         r.playToClient(FabNet.Objective.TYPE, FabNet.Objective.CODEC, (m, ctx) -> ctx.enqueueWork(() -> Fab.onObjective.accept(m.node(), m.key())));
         r.playToServer(FabNet.Unlock.TYPE, FabNet.Unlock.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
               if (ctx.player() instanceof ServerPlayer p) {
                  Fab.unlock(p, m.node());
               }
            }));
         r.playToServer(FabNet.Download.TYPE, FabNet.Download.CODEC, (m, ctx) -> ctx.enqueueWork(() -> {
               if (ctx.player() instanceof ServerPlayer p) {
                  Fab.download(p, m.suits());
               }
            }));
      });
   }

   public static record Download(List<String> suits) implements CustomPacketPayload {
      public static final Type<FabNet.Download> TYPE = FabNet.payloadType("fab_download");
      public static final StreamCodec<RegistryFriendlyByteBuf, FabNet.Download> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(8)), FabNet.Download::suits, FabNet.Download::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Objective(String node, String key) implements CustomPacketPayload {
      public static final Type<FabNet.Objective> TYPE = FabNet.payloadType("fab_objective");
      public static final StreamCodec<RegistryFriendlyByteBuf, FabNet.Objective> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, FabNet.Objective::node, ByteBufCodecs.STRING_UTF8, FabNet.Objective::key, FabNet.Objective::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Sync(CompoundTag data) implements CustomPacketPayload {
      public static final Type<FabNet.Sync> TYPE = FabNet.payloadType("fab_sync");
      public static final StreamCodec<RegistryFriendlyByteBuf, FabNet.Sync> CODEC = StreamCodec.composite(
         ByteBufCodecs.COMPOUND_TAG, FabNet.Sync::data, FabNet.Sync::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Unlock(String node) implements CustomPacketPayload {
      public static final Type<FabNet.Unlock> TYPE = FabNet.payloadType("fab_unlock");
      public static final StreamCodec<RegistryFriendlyByteBuf, FabNet.Unlock> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, FabNet.Unlock::node, FabNet.Unlock::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
