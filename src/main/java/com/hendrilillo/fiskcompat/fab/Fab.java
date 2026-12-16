package com.hendrilillo.fiskcompat.fab;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.api.JSItem;
import com.hendrilillo.fiskcompat.api.JSVector;
import com.hendrilillo.fiskcompat.api.JSWorld;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.SuitDriveItem;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.item.SuitItem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries.Keys;

public final class Fab {
   public static final String LOCKED_VAR = "fiskcompat:suit_locked";
   public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(Keys.ATTACHMENT_TYPES, "fiskcompat");
   public static final Supplier<AttachmentType<FabData>> DATA = ATTACHMENTS.register(
      "fabricator", () -> AttachmentType.builder(FabData::new).serialize(new IAttachmentSerializer<CompoundTag, FabData>() {
            public FabData read(IAttachmentHolder holder, CompoundTag tag, Provider provider) {
               FabData d = new FabData();
               d.load(tag);
               return d;
            }

            public CompoundTag write(FabData data, Provider provider) {
               return data.save();
            }
         }).copyOnDeath().build()
   );
   public static FabData client = new FabData();
   public static BiConsumer<String, String> onObjective = (n, k) -> {
   };
   public static Runnable onSync = () -> {
   };
   private static Set<String> triggers;

   private Fab() {
   }

   public static FabData get(Player p) {
      return p.level().isClientSide ? client : (FabData)p.getData(DATA);
   }

   public static boolean canUse(Player p, ItemStack stack) {
      if (!SuitItem.isSurvival(stack)) {
         return true;
      } else {
         String hero = SuitItem.baseHeroId(SuitItem.heroId(stack));
         if (hero == null) {
            return true;
         } else if (!p.level().isClientSide) {
            return get(p).isSuitUnlocked(hero);
         } else {
            if (DataStore.get(p, "fiskcompat:suit_locked") instanceof Boolean b && b) {
               return false;
            }

            return true;
         }
      }
   }

   private static void tickLock(ServerPlayer p) {
      boolean locked = false;

      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         ItemStack s = p.getItemBySlot(slot);
         if (SuitItem.isSurvival(s) && !canUse(p, s)) {
            locked = true;
            break;
         }
      }

      if (!(DataStore.get(p, "fiskcompat:suit_locked") instanceof Boolean b) || b != locked) {
         DataStore.set(p, "fiskcompat:suit_locked", locked);
      }
   }

   private static boolean hasTrigger(String t) {
      if (triggers == null) {
         Set<String> s = new HashSet<>();

         for (FabNode n : FabRegistry.nodes()) {
            for (FabCondition c : n.conditions) {
               s.add(c.trigger);
            }
         }

         triggers = s;
      }

      return triggers.contains(t);
   }

   public static void reset() {
      triggers = null;
   }

   public static void trigger(Player player, String trigger, Object... keyValues) {
      if (player instanceof ServerPlayer p && hasTrigger(trigger)) {
         Map<String, Object> vars = new HashMap<>();

         for (int i = 0; i + 1 < keyValues.length; i += 2) {
            vars.put((String)keyValues[i], keyValues[i + 1]);
         }

         FabData d = get(p);
         boolean changed = false;

         for (FabNode node : FabRegistry.nodes()) {
            if (!node.conditions.isEmpty()) {
               boolean open = d.isOpen(node);

               for (FabCondition c : node.conditions) {
                  if (c.trigger.equals(trigger)) {
                     FabData.Entry e = d.peek(node.id);
                     int count = e == null ? 0 : e.count(c.key);
                     if ((open || c.ignoreRequirements) && count < c.minSuccessCount) {
                        int r = c.test(vars);
                        if (r > 0) {
                           int now = Math.min(count + r, c.minSuccessCount);
                           d.entry(node.id).criteria.put(c.key, now);
                           changed = true;
                           if (now >= c.minSuccessCount) {
                              PacketDistributor.sendToPlayer(p, new FabNet.Objective(node.id, c.key), new CustomPacketPayload[0]);
                           }
                        }
                     }
                  }
               }
            }
         }

         if (changed) {
            sync(p);
         }

         return;
      }
   }

   private static void updateTier(ServerPlayer p) {
      FabData d = get(p);
      int max = d.computeMaxTier();
      if (max != d.maxTier) {
         d.maxTier = max;
         trigger(p, "fiskheroes:suit_tier", "PLAYER_UNLOCKING", JSEntity.of(p), "MAX_TIER_UNLOCKED", max);
      }
   }

   public static void sync(ServerPlayer p) {
      PacketDistributor.sendToPlayer(p, new FabNet.Sync(get(p).save()), new CustomPacketPayload[0]);
   }

   static void unlock(ServerPlayer p, String nodeId) {
      FabNode node = FabRegistry.node(nodeId);
      if (node != null) {
         if (get(p).unlock(p, node)) {
            updateTier(p);
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
         }

         sync(p);
      }
   }

   static void download(ServerPlayer p, List<String> suits) {
      ItemStack drive = p.getItemInHand(InteractionHand.MAIN_HAND);
      if (!drive.is((Item)FiskContent.SUIT_DATA_DRIVE.get())) {
         drive = p.getItemInHand(InteractionHand.OFF_HAND);
      }

      if (drive.is((Item)FiskContent.SUIT_DATA_DRIVE.get())) {
         FabData d = get(p);
         List<String> ok = new ArrayList<>();

         for (String s : suits) {
            if (ok.size() >= 8) {
               break;
            }

            if (!ok.contains(s) && d.isSuitUnlocked(s)) {
               ok.add(s);
            }
         }

         SuitDriveItem.setSuits(drive, ok);
      }
   }

   public static void register(IEventBus modBus) {
      ATTACHMENTS.register(modBus);
      FabNet.register(modBus);
      IEventBus bus = NeoForge.EVENT_BUS;
      bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
         if (e.getEntity() instanceof ServerPlayer p) {
            updateTier(p);
            sync(p);
         }
      });
      bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent e) -> {
         if (e.getEntity() instanceof ServerPlayer p) {
            sync(p);
         }
      });
      bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent e) -> {
         if (e.getEntity() instanceof ServerPlayer p) {
            sync(p);
         }
      });
      bus.addListener(
         (net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
               tickLock(p);
               if (hasTrigger("fiskheroes:tick")) {
                  trigger(p, "fiskheroes:tick", "PLAYER_TICKING", JSEntity.of(p));
               }

               if (p.tickCount % 20 == 0 && hasTrigger("fiskheroes:location")) {
                  trigger(
                     p,
                     "fiskheroes:location",
                     "PLAYER_IN_LOCATION",
                     JSEntity.of(p),
                     "LOCATION_PLAYER_IS_IN",
                     new JSWorld.JSLocation(p.level(), p.blockPosition())
                  );
               }
            }
         }
      );
      bus.addListener(
         (net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemCraftedEvent e) -> trigger(
               e.getEntity(), "fiskheroes:item_crafted", "PLAYER_CRAFTING_ITEM", JSEntity.of(e.getEntity()), "ITEM_BEING_CRAFTED", new JSItem(e.getCrafting())
            )
      );
      bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.ItemSmeltedEvent e) -> smelted(e.getEntity(), e.getSmelting()));
      bus.addListener(
         (net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e) -> trigger(
               e.getPlayer(),
               "fiskheroes:block_broken_by_player",
               "PLAYER_BREAKING_BLOCK",
               JSEntity.of(e.getPlayer()),
               "BLOCK_BEING_BROKEN",
               new JSWorld.JSBlock((Level)e.getLevel(), e.getPos())
            )
      );
      bus.addListener(
         (net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent e) -> {
            if (e.getEntity() instanceof Player p) {
               trigger(
                  p,
                  "fiskheroes:block_placed_by_player",
                  "PLAYER_PLACING_BLOCK",
                  JSEntity.of(p),
                  "BLOCK_BEING_PLACED",
                  new JSWorld.JSBlock((Level)e.getLevel(), e.getPos())
               );
            }
         }
      );
      bus.addListener(
         (net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) -> {
            if (e.getSource().getEntity() instanceof Player p && e.getEntity() != p) {
               trigger(
                  p,
                  "fiskheroes:entity_hurt_by_player",
                  "PLAYER_ATTACKING",
                  JSEntity.of(p),
                  "ENTITY_HURT",
                  JSEntity.of(e.getEntity()),
                  "DAMAGE_SOURCE",
                  new JSDamage(e.getSource())
               );
            }

            if (e.getEntity() instanceof Player p) {
               trigger(p, "fiskheroes:player_hurt", "PLAYER_HURT", JSEntity.of(p), "DAMAGE_SOURCE", new JSDamage(e.getSource()));
            }
         }
      );
      bus.addListener(
         (net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getSource().getEntity() instanceof Player p && e.getEntity() != p) {
               trigger(
                  p,
                  "fiskheroes:entity_killed_by_player",
                  "PLAYER_KILLING",
                  JSEntity.of(p),
                  "ENTITY_KILLED",
                  JSEntity.of(e.getEntity()),
                  "DAMAGE_SOURCE",
                  new JSDamage(e.getSource())
               );
            }

            if (e.getEntity() instanceof Player p) {
               trigger(p, "fiskheroes:player_killed", "PLAYER_KILLED", JSEntity.of(p), "DAMAGE_SOURCE", new JSDamage(e.getSource()));
            }
         }
      );
      bus.addListener((net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish e) -> {
         if (e.getEntity() instanceof Player p) {
            trigger(p, "fiskheroes:item_consumed_by_player", "PLAYER_CONSUMING_ITEM", JSEntity.of(p), "ITEM_BEING_CONSUMED", new JSItem(e.getItem()));
         }
      });
      bus.addListener(
         (net.neoforged.neoforge.event.entity.item.ItemTossEvent e) -> trigger(
               e.getPlayer(),
               "fiskheroes:item_dropped_by_player",
               "PLAYER_DROPPING_ITEM",
               JSEntity.of(e.getPlayer()),
               "ITEM_BEING_DROPPED",
               new JSItem(e.getEntity().getItem())
            )
      );
      bus.addListener(
         (net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Post e) -> {
            Entity owner = e.getItemEntity().getOwner();
            trigger(
               e.getPlayer(),
               "fiskheroes:item_picked_up_by_player",
               "PLAYER_PICKING_UP_ITEM",
               JSEntity.of(e.getPlayer()),
               "ITEM_BEING_PICKED_UP",
               new JSItem(e.getOriginalStack()),
               "PLAYER_TOSSING_ITEM",
               owner == null ? null : JSEntity.of(owner)
            );
         }
      );
      bus.addListener((net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent e) -> {
         if (e.getEntity() instanceof Player p) {
            trigger(p, "fiskheroes:player_struck_by_lightning", "PLAYER_STRUCK", JSEntity.of(p));
         }
      });
      bus.addListener(
         (net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderPearl e) -> trigger(
               e.getPlayer(),
               "fiskheroes:ender_pearl_teleport",
               "PLAYER_TELEPORTING",
               JSEntity.of(e.getPlayer()),
               "TELEPORT_DESTINATION",
               new JSVector.Vec3(e.getTargetX(), e.getTargetY(), e.getTargetZ())
            )
      );
      bus.addListener(
         (net.neoforged.neoforge.event.entity.player.AdvancementEvent.AdvancementEarnEvent e) -> trigger(
               e.getEntity(),
               "fiskheroes:achievement",
               "PLAYER_GETTING_ACHIEVEMENT",
               JSEntity.of(e.getEntity()),
               "ACHIEVEMENT_GAINED",
               e.getAdvancement().id().toString()
            )
      );
      bus.addListener(
         (net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem e) -> trigger(e.getEntity(), "fiskheroes:using_item", "PLAYER_USING_ITEM", JSEntity.of(e.getEntity()), "ITEM_BEING_USED", new JSItem(e.getItemStack()))
      );
   }

   public static void smelted(Player p, ItemStack stack) {
      trigger(p, "fiskheroes:item_smelted", "PLAYER_SMELTING_ITEM", JSEntity.of(p), "ITEM_BEING_SMELTED", new JSItem(stack));
   }
}
