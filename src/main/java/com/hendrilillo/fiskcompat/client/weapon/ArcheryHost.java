package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.client.fiskmodel.Part;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.archery.ArrowType;
import com.hendrilillo.fiskcompat.content.weapon.archery.CompoundBowItem;
import com.hendrilillo.fiskcompat.content.weapon.archery.QuiverItem;
import com.hendrilillo.fiskcompat.content.weapon.archery.Quivers;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowEntity;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowItem;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class ArcheryHost {
   private static final Map<ArrowType, TrickArrowEntity> DUMMIES = new EnumMap<>(ArrowType.class);

   private ArcheryHost() {
   }

   static FiskVM.Token token(ArrowType t) {
      return FiskVM.Token.of("ARROW:" + t.name);
   }

   static ArrowType arrow(Object o) {
      if (o instanceof FiskVM.Token t && t.id().startsWith("ARROW:")) {
         return ArrowType.byName(t.id().substring(6));
      }

      return null;
   }

   static TrickArrowEntity dummy(ArrowType t) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return null;
      } else {
         TrickArrowEntity d = DUMMIES.get(t);
         if (d == null || d.level() != level) {
            d = new TrickArrowEntity((EntityType<? extends TrickArrowEntity>)FiskContent.TRICK_ARROW.get(), level);
            d.getEntityData().set(typeAccessor(), t.id);
            DUMMIES.put(t, d);
         }

         return d;
      }
   }

   private static EntityDataAccessor<Integer> typeAccessor() {
      try {
         Field f = TrickArrowEntity.class.getDeclaredField("TYPE");
         f.setAccessible(true);
         return (EntityDataAccessor<Integer>)f.get(null);
      } catch (Exception var1) {
         throw new IllegalStateException(var1);
      }
   }

   private static Object item1710(String owner, String name) {
      if (owner.equals("net/minecraft/init/Items")) {
         Item i = switch (name) {
            case "field_151059_bz" -> Items.FIRE_CHARGE;
            case "field_151123_aH" -> Items.SLIME_BALL;
            case "field_151079_bi" -> Items.ENDER_PEARL;
            case "field_151115_aP" -> Items.PUFFERFISH;
            case "field_151172_bF" -> Items.CARROT;
            case "field_151152_bP" -> Items.FIREWORK_ROCKET;
            case "field_151010_B" -> Items.GOLDEN_SWORD;
            case "field_151075_bm" -> Items.NETHER_WART;
            case "field_151068_bn" -> Items.POTION;
            case "field_151032_g" -> Items.ARROW;
            default -> null;
         };
         return i == null ? FiskVM.UNHANDLED : i;
      } else if (owner.equals("net/minecraft/init/Blocks")) {
         Block b = switch (name) {
            case "field_150478_aa" -> Blocks.TORCH;
            case "field_150429_aA" -> Blocks.REDSTONE_TORCH;
            case "field_150335_W" -> Blocks.TNT;
            case "field_150434_aF" -> Blocks.CACTUS;
            case "field_150320_F" -> Blocks.STICKY_PISTON;
            default -> null;
         };
         return b == null ? FiskVM.UNHANDLED : b;
      } else {
         return FiskVM.UNHANDLED;
      }
   }

   static Object hostStatic(FiskHost h, String owner, String name, String desc) {
      if (owner.equals("com/fiskmods/heroes/common/arrowtype/ArrowTypeManager")) {
         ArrowType t = ArrowType.byManagerField(name);
         return t == null ? FiskVM.UNHANDLED : token(t);
      } else {
         return owner.equals("com/fiskmods/heroes/client/render/TexturePair") && name.equals("NULL") ? FiskVM.Token.of("TEXPAIR_NULL") : item1710(owner, name);
      }
   }

   static Object hostField(FiskHost h, Object target, String owner, String name, String desc) {
      if (arrow(target) != null && name.equals("delegate")) {
         return target;
      } else if (target instanceof TrickArrowEntity e) {
         return switch (name) {
            case "field_70126_B" -> e.yRotO;
            case "field_70177_z" -> e.getYRot();
            case "field_70127_C" -> e.xRotO;
            case "field_70125_A" -> e.getXRot();
            case "field_70249_b" -> e.shakeTime;
            case "spinTime" -> e.spinTime;
            case "prevSpinTime" -> e.prevSpinTime;
            case "field_70254_i" -> e.inGround() ? 1 : 0;
            case "field_70173_aa" -> e.tickCount;
            case "field_70165_t" -> e.getX();
            case "field_70163_u" -> e.getY();
            case "field_70161_v" -> e.getZ();
            case "field_70169_q" -> e.xo;
            case "field_70167_r" -> e.yo;
            case "field_70166_s" -> e.zo;
            case "horizontal" -> 0;
            default -> FiskVM.UNHANDLED;
         };
      } else {
         if (target instanceof Entity e) {
            switch (name) {
               case "field_70165_t":
                  return e.getX();
               case "field_70163_u":
                  return e.getY();
               case "field_70161_v":
                  return e.getZ();
               case "field_70169_q":
                  return e.xo;
               case "field_70167_r":
                  return e.yo;
               case "field_70166_s":
                  return e.zo;
               case "field_70177_z":
                  return e.getYRot();
               case "field_70126_B":
                  return e.yRotO;
               case "field_70761_aq": {
                  return e instanceof LivingEntity le ? le.yBodyRot : e.getYRot();
               }
               case "field_70760_ar": {
                  return e instanceof LivingEntity le ? le.yBodyRotO : e.yRotO;
               }
               case "field_70131_O":
                  return e.getBbHeight();
            }
         }

         if (target instanceof FiskVM.Token t && t.id().equals("BIPED") && h.biped != null) {
            ModelPart p = switch (name) {
               case "field_78115_e" -> h.biped.body;
               case "field_78112_f" -> h.biped.rightArm;
               case "field_78113_g" -> h.biped.leftArm;
               case "field_78116_c" -> h.biped.head;
               case "field_78123_h" -> h.biped.rightLeg;
               case "field_78124_i" -> h.biped.leftLeg;
               default -> null;
            };
            if (p != null) {
               return Part.of(p);
            }
         }

         return FiskVM.UNHANDLED;
      }
   }

   static Object host(FiskHost h, String owner, String name, String desc, Object target, Object[] a) {
      ArrowType at = arrow(target);
      if (at != null) {
         return switch (name) {
            case "name" -> at.name;
            case "getDummyEntity" -> {
               TrickArrowEntity d = dummy(at);
               yield d == null ? FiskVM.NULL : d;
            }
            case "getDamageMultiplier" -> at.damage;
            case "getVelocityFactor" -> at.velocity;
            case "getGravityFactor" -> at.gravity;
            default -> FiskVM.UNHANDLED;
         };
      } else {
         switch (owner) {
            case "com/fiskmods/heroes/common/arrowtype/ArrowType":
               if (name.equals("getArrowById")) {
                  return token(ArrowType.byId(FiskVM.i(a[0])));
               } else if (name.equals("getArrowFromName")) {
                  ArrowType t = ArrowType.byName(String.valueOf(a[0]));
                  return t == null ? FiskVM.NULL : token(t);
               } else {
                  if (name.equals("getIdFromArrow")) {
                     ArrowType t = arrow(a[0]);
                     return t == null ? 0 : t.id;
                  }

                  return FiskVM.UNHANDLED;
               }
            case "com/fiskmods/heroes/common/registry/FiskDelegate":
               ArrowType t = arrow(target);
               return t != null && name.equals("name") ? t.name : FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/common/quiver/QuiverHelper":
               if (a.length > 0 && a[0] instanceof Player p) {
                  return switch (name) {
                     case "getArrowTypeToFire" -> {
                        ItemStack s = Quivers.arrowToFire(p);
                        yield s.isEmpty() ? FiskVM.NULL : token(TrickArrowItem.type(s));
                     }
                     case "getArrowToFire" -> {
                        ItemStack s = Quivers.arrowToFire(p);
                        yield s.isEmpty() ? FiskVM.NULL : s;
                     }
                     case "getEquippedQuiver" -> {
                        ItemStack s = Quivers.equipped(p);
                        yield s.isEmpty() ? FiskVM.NULL : s;
                     }
                     case "hasQuiver" -> Quivers.equipped(p).isEmpty() ? 0 : 1;
                     default -> FiskVM.UNHANDLED;
                  };
               }

               return FiskVM.NULL;
            case "com/fiskmods/heroes/common/item/weapon/ItemCompoundBow":
               if (name.equals("isBroken")) {
                  return 0;
               }

               return FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/common/item/ItemTrickArrow":
               if (name.equals("getItem") && a[0] instanceof ItemStack s) {
                  ItemStack att = TrickArrowItem.attached(s, Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.registryAccess());
                  return att.isEmpty() ? FiskVM.NULL : att;
               } else {
                  if (name.equals("getType") && a[0] instanceof ItemStack s) {
                     return token(TrickArrowItem.type(s));
                  }

                  return FiskVM.UNHANDLED;
               }
            case "com/fiskmods/heroes/common/entity/attribute/ArmorAttribute":
               if (target instanceof FiskVM.Token t_264 && t_264.simple().endsWith("BOW_DRAWBACK") && a.length > 0 && a[0] instanceof LivingEntity le) {
                  return CompoundBowItem.drawback(le);
               }

               return a.length > 1 ? FiskVM.f(a[a.length - 1]) : FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/common/quiver/Quiver":
               if (target instanceof ArcheryHost.QuiverRef q) {
                  return switch (name) {
                     case "get" -> {
                        NonNullList<ItemStack> list = QuiverItem.contents(q.stack);
                        int i = FiskVM.i(a[0]);
                        ItemStack s = i >= 0 && i < list.size() ? (ItemStack)list.get(i) : ItemStack.EMPTY;
                        yield new ArcheryHost.Pair(s.isEmpty() ? FiskVM.NULL : token(TrickArrowItem.type(s)), s.getCount());
                     }
                     case "isEnchanted" -> q.stack.hasFoil() ? 1 : 0;
                     case "getActiveSlot" -> Quivers.selected(q.player);
                     case "getType" -> {
                        NonNullList<ItemStack> list = QuiverItem.contents(q.stack);
                        int i = FiskVM.i(a[0]);
                        ItemStack s = i >= 0 && i < list.size() ? (ItemStack)list.get(i) : ItemStack.EMPTY;
                        yield s.isEmpty() ? FiskVM.NULL : token(TrickArrowItem.type(s));
                     }
                     default -> FiskVM.UNHANDLED;
                  };
               }

               return FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/common/Pair":
               if (target instanceof ArcheryHost.Pair p) {
                  return name.equals("getKey") ? p.key : (name.equals("getValue") ? p.value : FiskVM.UNHANDLED);
               }

               return FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/common/data/var/DataVar":
            case "com/fiskmods/heroes/common/data/var/DataVarInterp":
               if (target instanceof FiskVM.Token t_299 && a.length > 0 && a[0] instanceof Player p) {
                  String v = t_299.simple().substring(t_299.simple().lastIndexOf(46) + 1);
                  switch (v) {
                     case "EQUIPPED_QUIVER":
                        ItemStack q = Quivers.equipped(p);
                        return q.isEmpty() ? FiskVM.NULL : new ArcheryHost.QuiverRef(p, q);
                     case "CURRENT_ARROW":
                        ItemStack s = Quivers.arrowToFire(p);
                        return s.isEmpty() ? FiskVM.NULL : s;
                     case "HORIZONTAL_BOW_TIMER":
                        return (
                              name.equals("interpolate")
                                 ? DataStore.getInterpolated(p, "fiskheroes:horizontal_bow_timer", h.pt)
                                 : DataStore.get(p, "fiskheroes:horizontal_bow_timer")
                           ) instanceof Number n
                           ? n.floatValue()
                           : 0.0F;
                     case "HORIZONTAL_BOW":
                        if (DataStore.get(p, "fiskheroes:horizontal_bow") instanceof Boolean b && b) {
                           return 1;
                        }

                        return 0;
                  }
               }

               return FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/client/render/item/weapon/LiveryRenderer":
               if (name.equals("getLivery")) {
                  FiskItemRenderer.TexPair p = WeaponLivery.find(a[0] instanceof Entity e ? e : null, String.valueOf(a[2]));
                  return p == null ? FiskVM.Token.of("TEXPAIR_NULL") : p;
               }

               return FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/client/render/TexturePair":
               if (target instanceof FiskVM.Token t_334 && t_334.id().equals("TEXPAIR_NULL")) {
                  if (name.equals("orElse")) {
                     return a[0];
                  }

                  if (name.equals("render")) {
                     return null;
                  }
               }

               if (name.equals("from")) {
                  return FiskVM.Token.of("TEXPAIR_NULL");
               } else {
                  if (name.equals("render") && target instanceof FiskItemRenderer.TexPair p && a.length == 1) {
                     return h.host(owner, name, "(Ljava/lang/Runnable;Z)V", target, new Object[]{a[0], 0});
                  }

                  return FiskVM.UNHANDLED;
               }
            case "com/fiskmods/heroes/client/render/hero/HeroRenderer":
               if (!name.equals("get")) {
                  if (name.equals("shouldRenderDefaultModel")) {
                     return 1;
                  }

                  if (name.equals("getEffect")) {
                     return FiskVM.NULL;
                  }

                  return FiskVM.UNHANDLED;
               }

               return a.length > 1 && a[1] instanceof LivingEntity le ? new ArcheryHost.HeroRendererRef(le) : FiskVM.NULL;
            case "com/fiskmods/heroes/common/hero/HeroIteration":
               if (!name.equals("get")) {
                  return FiskVM.UNHANDLED;
               } else {
                  if (a[0] instanceof String s && !s.isEmpty()) {
                     return FiskVM.Token.of("ITER");
                  }

                  return FiskVM.NULL;
               }
            case "com/fiskmods/heroes/client/model/ModelBipedMultiLayer":
               return FiskVM.UNHANDLED;
            case "com/fiskmods/heroes/util/SHRenderHelper":
               switch (name) {
                  case "interpolate":
                     float cur = FiskVM.f(a[0]);
                     float prev = FiskVM.f(a[1]);
                     return prev + (cur - prev) * h.pt;
                  case "setLighting":
                     h.light = FiskVM.i(a[0]);
                     return null;
                  case "resetLighting":
                     h.light = h.baseLight;
                     return null;
                  case "getColorFromHex":
                     int c = FiskVM.i(a[0]);
                     return new FiskVM.Vec((double)(c >> 16 & 0xFF) / 255.0, (double)(c >> 8 & 0xFF) / 255.0, (double)(c & 0xFF) / 255.0);
                  case "setGlColor":
                     if (a[0] instanceof FiskVM.Vec v) {
                        h.r = (float)v.x;
                        h.g = (float)v.y;
                        h.b = (float)v.z;
                     }

                     return null;
                  case "faceVec":
                     return null;
                  default:
                     return FiskVM.UNHANDLED;
               }
            case "net/minecraft/potion/PotionHelper":
               if (h.lastPotion != null) {
                  PotionContents pc = (PotionContents)h.lastPotion.get(DataComponents.POTION_CONTENTS);
                  return pc == null ? 3694022 : pc.getColor() & 16777215;
               }

               return 3694022;
            case "net/minecraft/item/ItemStack":
               if (name.equals("<init>")) {
                  Object o = a.length > 0 ? a[0] : null;
                  Item it = o instanceof Item i ? i : (o instanceof Block b ? b.asItem() : null);
                  if (it == null) {
                     return FiskVM.NULL;
                  }

                  return new ItemStack(it, a.length > 1 ? Math.max(1, FiskVM.i(a[1])) : 1);
               } else {
                  if (target instanceof ItemStack s) {
                     switch (name) {
                        case "func_77946_l":
                           return s.copy();
                        case "func_77964_b":
                           return null;
                        case "func_77960_j":
                           h.lastPotion = s;
                           return 0;
                     }
                  }

                  return FiskVM.UNHANDLED;
               }
            case "net/minecraft/client/renderer/ItemRenderer":
               if (name.equals("func_78443_a") && a.length >= 2 && a[1] instanceof ItemStack s) {
                  renderVanilla(h, s, !(s.getItem() instanceof BlockItem));
               }

               return null;
            case "net/minecraft/client/renderer/RenderBlocks":
               if (name.equals("getInstance")) {
                  return FiskVM.Token.of("RENDERBLOCKS");
               }

               if (name.equals("func_147800_a") && a.length > 0 && a[0] instanceof Block b) {
                  renderVanilla(h, new ItemStack(b), false);
               }

               return null;
            case "net/minecraft/client/model/ModelLeashKnot":
               return null;
            case "com/fiskmods/heroes/common/item/weapon/ItemGun":
            case "com/fiskmods/heroes/common/item/weapon/IGun":
               return FiskVM.UNHANDLED;
            default:
               if (target instanceof TrickArrowEntity e) {
                  return switch (name) {
                     case "getHero" -> e.hero().isEmpty() ? FiskVM.NULL : e.hero();
                     case "getShooter", "func_85052_h" -> e.getOwner() == null ? FiskVM.NULL : e.getOwner();
                     case "getArrowItem" -> e.arrowItem().isEmpty() ? FiskVM.NULL : e.arrowItem();
                     case "getArrowId" -> e.type().id;
                     case "func_145782_y" -> e.getId();
                     case "getIsCableCut" -> e.cableCut() ? 1 : 0;
                     case "getIsSnake" -> 0;
                     case "func_70027_ad" -> e.isOnFire() ? 1 : 0;
                     case "setArrowItem" -> e;
                     default -> FiskVM.UNHANDLED;
                  };
               }

               if (target instanceof ArcheryHost.QuiverRef q && owner.endsWith("Quiver")) {
                  return FiskVM.UNHANDLED;
               }

               if (target instanceof Entity e) {
                  switch (name) {
                     case "func_70047_e":
                        return e.getEyeHeight();
                     case "func_70032_d":
                        return a[0] instanceof Entity o ? e.distanceTo(o) : 0.0F;
                  }
               }

               return FiskVM.UNHANDLED;
         }
      }
   }

   private static void renderVanilla(FiskHost h, ItemStack s, boolean flat) {
      PoseStack pose = h.pose;
      pose.pushPose();
      if (flat) {
         pose.translate(0.5F, 0.5F, -0.03125F);
      }

      Minecraft.getInstance()
         .getItemRenderer()
         .renderStatic(s, ItemDisplayContext.NONE, h.light, h.overlay, pose, h.buffers(), Minecraft.getInstance().level, 0);
      pose.popPose();
   }

   static record HeroRendererRef(LivingEntity entity) {
   }

   static record Pair(Object key, int value) {
   }

   static record QuiverRef(Player player, ItemStack stack) {
   }
}
