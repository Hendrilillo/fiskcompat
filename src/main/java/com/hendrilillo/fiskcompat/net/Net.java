package com.hendrilillo.fiskcompat.net;

import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.anim.PlayerAnim;
import com.hendrilillo.fiskcompat.content.weapon.gun.ModeItem;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.DataVars;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.hero.KeyState;
import com.hendrilillo.fiskcompat.hero.SuitEquipment;
import com.hendrilillo.fiskcompat.power.Equipment;
import com.hendrilillo.fiskcompat.power.Gliding;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import com.hendrilillo.fiskcompat.power.modifier.Repulsor;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {
   static final StreamCodec<ByteBuf, Object> VALUE = new StreamCodec<ByteBuf, Object>() {
      public Object decode(ByteBuf buf) {
         return switch (buf.readByte()) {
            case 0 -> buf.readBoolean();
            case 1 -> buf.readByte();
            case 2 -> buf.readShort();
            case 3 -> buf.readInt();
            case 4 -> buf.readLong();
            case 5 -> buf.readFloat();
            case 6 -> buf.readDouble();
            default -> (String)ByteBufCodecs.STRING_UTF8.decode(buf);
            case 8 -> null;
            case 9 -> {
               int n = Math.min(buf.readShort(), 1024);
               List<Integer> l = new ArrayList<>(n);

               for (int i = 0; i < n; i++) {
                  l.add(buf.readInt());
               }

               yield l;
            }
         };
      }

      public void encode(ByteBuf buf, Object v) {
         if (v instanceof Boolean b) {
            buf.writeByte(0);
            buf.writeBoolean(b);
         } else if (v instanceof Byte b) {
            buf.writeByte(1);
            buf.writeByte(b);
         } else if (v instanceof Short s) {
            buf.writeByte(2);
            buf.writeShort(s);
         } else if (v instanceof Integer i) {
            buf.writeByte(3);
            buf.writeInt(i);
         } else if (v instanceof Long l) {
            buf.writeByte(4);
            buf.writeLong(l);
         } else if (v instanceof Float f) {
            buf.writeByte(5);
            buf.writeFloat(f);
         } else if (v instanceof Double d) {
            buf.writeByte(6);
            buf.writeDouble(d);
         } else if (v == null) {
            buf.writeByte(8);
         } else if (v instanceof List<?> l) {
            buf.writeByte(9);
            buf.writeShort(l.size());

            for (Object o : l) {
               buf.writeInt(o instanceof Number n ? n.intValue() : -1);
            }
         } else {
            buf.writeByte(7);
            ByteBufCodecs.STRING_UTF8.encode(buf, String.valueOf(v));
         }
      }
   };
   static final StreamCodec<ByteBuf, Map<String, Object>> VALUES = StreamCodec.of((buf, m) -> {
      ByteBufCodecs.VAR_INT.encode(buf, m.size());
      m.forEach((k, v) -> {
         ByteBufCodecs.STRING_UTF8.encode(buf, k);
         VALUE.encode(buf, v);
      });
   }, buf -> {
      int n = (Integer)ByteBufCodecs.VAR_INT.decode(buf);
      Map<String, Object> m = new HashMap<>();

      for (int i = 0; i < n; i++) {
         m.put((String)ByteBufCodecs.STRING_UTF8.decode(buf), VALUE.decode(buf));
      }

      return m;
   });
   public static Consumer<Net.LightningCast> onLightningCast = m -> {
   };
   public static Consumer<Net.Teleport> onTeleport = m -> {
   };
   public static Consumer<Net.SoundTrigger> onSoundTrigger = m -> {
   };
   public static Consumer<Net.GunShot> onGunShot = m -> {
   };
   public static Consumer<Net.RepulsorShot> onRepulsorShot = m -> {
   };
   private static final Map<ServerPlayer, Set<String>> DEFERRED = new WeakHashMap<>();

   private Net() {
   }

   static boolean sendable(String k, Object v) {
      if (v != null && !(v instanceof List)) {
         return v instanceof Boolean || v instanceof Number || v instanceof String;
      } else {
         return v == null ? DataVars.isNullable(k) : DataVars.isObject(k);
      }
   }

   static Map<String, Object> filter(Map<String, Object> in) {
      Map<String, Object> out = new HashMap<>();
      in.forEach((k, v) -> {
         if (sendable(k, v)) {
            out.put(k, v);
         }
      });
      return out;
   }

   public static void soundTrigger(Entity entity, String modifierType, String trigger) {
      soundTrigger(entity, null, modifierType, trigger);
   }

   public static void soundTrigger(Entity entity, String suit, String modifierType, String trigger) {
      if (!entity.level().isClientSide) {
         PacketDistributor.sendToPlayersTrackingEntityAndSelf(
            entity,
            new Net.SoundTrigger(entity.getId(), suit == null ? "" : suit, modifierType == null ? "" : modifierType, trigger),
            new CustomPacketPayload[0]
         );
      }
   }

   public static void clientSound(Entity e, String modifierType, String trigger) {
      if (e.level().isClientSide) {
         PacketDistributor.sendToServer(new Net.ClientSound(modifierType, trigger), new CustomPacketPayload[0]);
      } else {
         soundTrigger(e, modifierType, trigger);
      }
   }

   public static void register(IEventBus modBus) {
      modBus.addListener(Net::registerPayloads);
   }

   private static void registerPayloads(RegisterPayloadHandlersEvent event) {
      PayloadRegistrar r = event.registrar("1");
      r.playToClient(Net.DataSync.TYPE, Net.DataSync.CODEC, Net::handleDataSync);
      r.playToServer(Net.ClientData.TYPE, Net.ClientData.CODEC, Net::handleClientData);
      r.playToServer(Net.Keys.TYPE, Net.Keys.CODEC, Net::handleKeys);
      r.playToServer(Net.Fire.TYPE, Net.Fire.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer p) {
               if (msg.kind() == 0) {
                  Repulsor.shoot(p);
               } else if (msg.kind() == 1) {
                  com.hendrilillo.fiskcompat.power.modifier.LightningCast.cast(p);
               } else if (msg.kind() == 2) {
                  SuitEquipment.toggle(p);
               } else if (msg.kind() == 3) {
                  WebSwinging.shoot(p);
               } else if (msg.kind() == 6) {
                  Equipment.use(p);
               } else if (msg.kind() == 4 || msg.kind() == 5) {
                  Gliding.wallImpact(p, msg.kind() == 4 ? 1.0F : 0.0F);
               }
            }
         }));
      r.playToClient(Net.RepulsorShot.TYPE, Net.RepulsorShot.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> onRepulsorShot.accept(msg)));
      r.playToClient(Net.LightningCast.TYPE, Net.LightningCast.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> onLightningCast.accept(msg)));
      r.playToClient(Net.Teleport.TYPE, Net.Teleport.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> onTeleport.accept(msg)));
      r.playToClient(Net.SoundTrigger.TYPE, Net.SoundTrigger.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> onSoundTrigger.accept(msg)));
      r.playBidirectional(Net.Anim.TYPE, Net.Anim.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.flow().isClientbound()) {
               Net.ClientSide.anim(msg);
            } else if (ctx.player() instanceof ServerPlayer p && msg.entity() == p.getId()) {
               PacketDistributor.sendToPlayersTrackingEntity(p, msg, new CustomPacketPayload[0]);
            }
         }));
      r.playToClient(Net.GunShot.TYPE, Net.GunShot.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> onGunShot.accept(msg)));
      r.playToServer(Net.ItemMode.TYPE, Net.ItemMode.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer p) {
               ModeItem.receive(p, msg.mode());
            }
         }));
      r.playToServer(Net.Rappel.TYPE, Net.Rappel.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer p) {
               WebSwinging.rappel(p, msg.rope(), msg.dir());
            }
         }));
      r.playToServer(Net.ClientSound.TYPE, Net.ClientSound.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer p) {
               soundTrigger(p, msg.modifier(), msg.trigger());
            }
         }));
   }

   private static void handleDataSync(Net.DataSync msg, IPayloadContext ctx) {
      ctx.enqueueWork(() -> Net.ClientSide.apply(msg));
   }

   private static void handleClientData(Net.ClientData msg, IPayloadContext ctx) {
      ctx.enqueueWork(() -> {
         if (ctx.player() instanceof ServerPlayer p) {
            long var5 = p.level().getGameTime();
            msg.values().forEach((k, v) -> {
               DataStore.set(p, k, v);
               DataStore.markOwnerSynced(p, k, var5);
            });
         }
      });
   }

   private static void handleKeys(Net.Keys msg, IPayloadContext ctx) {
      ctx.enqueueWork(() -> {
         if (ctx.player() instanceof ServerPlayer p) {
            KeyState.set(p, msg.held());
            if (msg.pressed() != 0) {
               HeroTicker.onKeysPressed(p, msg.pressed());
            }
         }
      });
   }

   public static void broadcastChanges(Entity entity) {
      Map<String, Object> changed = filter(DataStore.drainDirty(entity));
      if (!changed.isEmpty() || entity instanceof ServerPlayer sp0 && DEFERRED.containsKey(sp0)) {
         if (!changed.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(entity, new Net.DataSync(entity.getId(), changed), new CustomPacketPayload[0]);
         }

         if (entity instanceof ServerPlayer self) {
            long time = self.level().getGameTime();
            Map<String, Object> own = new HashMap<>();
            changed.forEach((kx, v) -> {
               if (!DataStore.ownerSyncedRecently(self, kx, time)) {
                  own.put(kx, v);
               } else {
                  DEFERRED.computeIfAbsent(self, x -> new HashSet<>()).add(kx);
               }
            });
            Set<String> later = DEFERRED.get(self);
            if (later != null) {
               Iterator<String> it = later.iterator();

               while (it.hasNext()) {
                  String k = it.next();
                  if (!DataStore.ownerSyncedRecently(self, k, time)) {
                     it.remove();
                     if (!own.containsKey(k)) {
                        own.put(k, DataStore.get(self, k));
                     }
                  }
               }

               if (later.isEmpty()) {
                  DEFERRED.remove(self);
               }
            }

            if (!own.isEmpty()) {
               PacketDistributor.sendToPlayer(self, new Net.DataSync(entity.getId(), own), new CustomPacketPayload[0]);
            }
         }
      }
   }

   public static void sendAll(Entity entity, ServerPlayer to) {
      Map<String, Object> all = filter(DataStore.all(entity));
      if (!all.isEmpty()) {
         PacketDistributor.sendToPlayer(to, new Net.DataSync(entity.getId(), all), new CustomPacketPayload[0]);
      }
   }

   public static record Anim(int entity, int anim, int maxTicks, int next, int nextTicks) implements CustomPacketPayload {
      public static final Type<Net.Anim> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "anim"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Anim> CODEC = StreamCodec.of((buf, m) -> {
         buf.writeVarInt(m.entity);
         buf.writeVarInt(m.anim);
         buf.writeInt(m.maxTicks);
         buf.writeVarInt(m.next + 1);
         buf.writeInt(m.nextTicks);
      }, buf -> new Net.Anim(buf.readVarInt(), buf.readVarInt(), buf.readInt(), buf.readVarInt() - 1, buf.readInt()));

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record ClientData(Map<String, Object> values) implements CustomPacketPayload {
      public static final Type<Net.ClientData> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "client_data"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.ClientData> CODEC = StreamCodec.composite(
         Net.VALUES, Net.ClientData::values, Net.ClientData::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   static final class ClientSide {
      ClientSide() {
      }

      static void anim(Net.Anim m) {
         ClientLevel level = Minecraft.getInstance().level;
         Entity e = level == null ? null : level.getEntity(m.entity());
         PlayerAnim[] anims = PlayerAnim.values();
         if (e != null && m.anim() >= 0 && m.anim() < anims.length) {
            PlayerAnim next = m.next() >= 0 && m.next() < anims.length ? anims[m.next()] : null;
            AnimState.add(e, anims[m.anim()], m.maxTicks(), next, m.nextTicks(), false);
         }
      }

      static void apply(Net.DataSync msg) {
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null) {
            Entity e = level.getEntity(msg.entityId());
            if (e != null) {
               boolean self = e == Minecraft.getInstance().player;
               long time = level.getGameTime();
               msg.values().forEach((k, v) -> {
                  if (!self || !DataStore.ownerSyncedRecently(e, k, time)) {
                     DataStore.set(e, k, v);
                  }
               });
               DataStore.drainDirty(e);
            }
         }
      }
   }

   public static record ClientSound(String modifier, String trigger) implements CustomPacketPayload {
      public static final Type<Net.ClientSound> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "client_sound"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.ClientSound> CODEC = StreamCodec.composite(
         ByteBufCodecs.STRING_UTF8, Net.ClientSound::modifier, ByteBufCodecs.STRING_UTF8, Net.ClientSound::trigger, Net.ClientSound::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record DataSync(int entityId, Map<String, Object> values) implements CustomPacketPayload {
      public static final Type<Net.DataSync> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "data_sync"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.DataSync> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, Net.DataSync::entityId, Net.VALUES, Net.DataSync::values, Net.DataSync::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Fire(int kind) implements CustomPacketPayload {
      public static final Type<Net.Fire> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "fire"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Fire> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Net.Fire::kind, Net.Fire::new);

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record GunShot(int shooter, int side, double ox, double oy, double oz, double ex, double ey, double ez, float speed, int bullet)
      implements CustomPacketPayload {
      public static final Type<Net.GunShot> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "gun_shot"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.GunShot> CODEC = StreamCodec.of(
         (buf, m) -> {
            buf.writeVarInt(m.shooter);
            buf.writeByte(m.side);
            buf.writeDouble(m.ox);
            buf.writeDouble(m.oy);
            buf.writeDouble(m.oz);
            buf.writeDouble(m.ex);
            buf.writeDouble(m.ey);
            buf.writeDouble(m.ez);
            buf.writeFloat(m.speed);
            buf.writeVarInt(m.bullet);
         },
         buf -> new Net.GunShot(
               buf.readVarInt(),
               buf.readByte(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readFloat(),
               buf.readVarInt()
            )
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record ItemMode(int mode) implements CustomPacketPayload {
      public static final Type<Net.ItemMode> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "item_mode"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.ItemMode> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, Net.ItemMode::mode, Net.ItemMode::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Keys(int held, int pressed) implements CustomPacketPayload {
      public static final Type<Net.Keys> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "keys"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Keys> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, Net.Keys::held, ByteBufCodecs.VAR_INT, Net.Keys::pressed, Net.Keys::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record LightningCast(int shooter, double x, double y, double z, double[] chain) implements CustomPacketPayload {
      public static final Type<Net.LightningCast> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "lightning_cast"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.LightningCast> CODEC = StreamCodec.of((buf, m) -> {
         buf.writeVarInt(m.shooter);
         buf.writeDouble(m.x);
         buf.writeDouble(m.y);
         buf.writeDouble(m.z);
         buf.writeVarInt(m.chain.length);

         for (double d : m.chain) {
            buf.writeDouble(d);
         }
      }, buf -> {
         int id = buf.readVarInt();
         double x = buf.readDouble();
         double y = buf.readDouble();
         double z = buf.readDouble();
         double[] c = new double[Math.min(buf.readVarInt(), 300)];

         for (int i = 0; i < c.length; i++) {
            c[i] = buf.readDouble();
         }

         return new Net.LightningCast(id, x, y, z, c);
      });

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Rappel(int rope, int dir) implements CustomPacketPayload {
      public static final Type<Net.Rappel> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "rappel"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Rappel> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, Net.Rappel::rope, ByteBufCodecs.INT, Net.Rappel::dir, Net.Rappel::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record RepulsorShot(int shooter, double x, double y, double z, float dx, float dy, float dz, float speed, float range, float radius)
      implements CustomPacketPayload {
      public static final Type<Net.RepulsorShot> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "repulsor_shot"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.RepulsorShot> CODEC = StreamCodec.of(
         (buf, m) -> {
            buf.writeVarInt(m.shooter);
            buf.writeDouble(m.x);
            buf.writeDouble(m.y);
            buf.writeDouble(m.z);
            buf.writeFloat(m.dx);
            buf.writeFloat(m.dy);
            buf.writeFloat(m.dz);
            buf.writeFloat(m.speed);
            buf.writeFloat(m.range);
            buf.writeFloat(m.radius);
         },
         buf -> new Net.RepulsorShot(
               buf.readVarInt(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readDouble(),
               buf.readFloat(),
               buf.readFloat(),
               buf.readFloat(),
               buf.readFloat(),
               buf.readFloat(),
               buf.readFloat()
            )
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record SoundTrigger(int entity, String suit, String modifier, String trigger) implements CustomPacketPayload {
      public static final Type<Net.SoundTrigger> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "sound_trigger"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.SoundTrigger> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         Net.SoundTrigger::entity,
         ByteBufCodecs.STRING_UTF8,
         Net.SoundTrigger::suit,
         ByteBufCodecs.STRING_UTF8,
         Net.SoundTrigger::modifier,
         ByteBufCodecs.STRING_UTF8,
         Net.SoundTrigger::trigger,
         Net.SoundTrigger::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   public static record Teleport(int entity, boolean hasDest, int x, int y, int z) implements CustomPacketPayload {
      public static final Type<Net.Teleport> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("fiskcompat", "teleport"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Net.Teleport> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT,
         Net.Teleport::entity,
         ByteBufCodecs.BOOL,
         Net.Teleport::hasDest,
         ByteBufCodecs.VAR_INT,
         Net.Teleport::x,
         ByteBufCodecs.VAR_INT,
         Net.Teleport::y,
         ByteBufCodecs.VAR_INT,
         Net.Teleport::z,
         Net.Teleport::new
      );

      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
