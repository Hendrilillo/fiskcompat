package com.hendrilillo.fiskcompat.hero;

import com.hendrilillo.fiskcompat.api.JSEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers.Entry;

public final class HeroAttributes {
   private static final Map<String, List<HeroAttributes.Target>> MAPPING = new HashMap<>();
   private static final String PREFIX = "hero_";

   private HeroAttributes() {
   }

   private static ResourceLocation id(String attr, int i) {
      return ResourceLocation.fromNamespaceAndPath("fiskcompat", "hero_" + attr.toLowerCase() + "_" + i);
   }

   public static double value(LivingEntity e, ActiveHero hero, JSEntity js, String name, double base) {
      double add = 0.0;
      double mul = 0.0;

      for (HeroDefinition.Attribute a : current(hero, js)) {
         if (a.name().equals(name)) {
            if (a.operation() == 0) {
               add += a.value();
            } else {
               mul += a.value();
            }
         }
      }

      return (base + add) * (1.0 + mul);
   }

   public static double impactDamage(LivingEntity e, ActiveHero hero, JSEntity js, double base) {
      return value(e, hero, js, "IMPACT_DAMAGE", base);
   }

   private static List<HeroDefinition.Attribute> current(ActiveHero hero, JSEntity js) {
      List<HeroDefinition.Attribute> attrs = new ArrayList<>(hero.def.attributes());
      if (hero.def.attributeProfileFunc != null) {
         try {
            Object key = hero.def.attributeProfileFunc.apply(js);
            HeroDefinition.AttributeProfile profile = key == null ? null : hero.def.attributeProfiles.get(String.valueOf(key));
            if (profile != null) {
               if (!profile.inheritDefaults) {
                  attrs.clear();
               }

               attrs.addAll(profile.attributes);
            }
         } catch (Throwable var5) {
         }
      }

      return attrs;
   }

   public static void apply(LivingEntity e, ActiveHero hero, JSEntity js) {
      List<HeroDefinition.Attribute> attrs = new ArrayList<>(hero.def.attributes());
      if (hero.def.attributeProfileFunc != null) {
         try {
            Object key = hero.def.attributeProfileFunc.apply(js);
            HeroDefinition.AttributeProfile profile = key == null ? null : hero.def.attributeProfiles.get(String.valueOf(key));
            if (profile != null) {
               if (!profile.inheritDefaults) {
                  attrs.clear();
               }

               attrs.addAll(profile.attributes);
            }
         } catch (Throwable var20) {
         }
      }

      Map<ResourceLocation, AttributeModifier> wanted = new HashMap<>();
      Map<ResourceLocation, Holder<Attribute>> where = new HashMap<>();
      Map<String, Integer> counter = new HashMap<>();
      boolean weapon = isWeapon(e.getMainHandItem());
      Iterator var8 = attrs.iterator();

      while (true) {
         HeroDefinition.Attribute a;
         String name;
         while (true) {
            while (true) {
               if (!var8.hasNext()) {
                  for (Holder<Attribute> attr : allAttributes()) {
                     AttributeInstance inst = e.getAttribute(attr);
                     if (inst != null) {
                        for (AttributeModifier mod : new ArrayList<AttributeModifier>(inst.getModifiers())) {
                           if (mod.id().getNamespace().equals("fiskcompat")
                              && mod.id().getPath().startsWith("hero_")
                              && (!wanted.containsKey(mod.id()) || where.get(mod.id()) != attr)) {
                              inst.removeModifier(mod.id());
                           }
                        }
                     }
                  }

                  wanted.forEach((idx, modx) -> {
                     AttributeInstance instx = e.getAttribute(where.get(idx));
                     if (instx != null) {
                        AttributeModifier cur = instx.getModifier(idx);
                        if (cur == null || cur.amount() != modx.amount() || cur.operation() != modx.operation()) {
                           instx.removeModifier(idx);
                           instx.addTransientModifier(modx);
                        }
                     }
                  });
                  return;
               }

               a = (HeroDefinition.Attribute)var8.next();
               name = a.name();
               boolean sprint = name.equals("SPRINT_SPEED");
               if (!sprint) {
                  break;
               }

               if (e.isSprinting()) {
                  name = "BASE_SPEED";
                  break;
               }
            }

            if (!name.equals("PUNCH_DAMAGE") || !weapon) {
               if (!name.equals("WEAPON_DAMAGE")) {
                  break;
               }

               if (weapon) {
                  name = "PUNCH_DAMAGE";
                  break;
               }
            }
         }

         List<HeroAttributes.Target> targets = MAPPING.get(name);
         if (targets != null) {
            for (HeroAttributes.Target t : targets) {
               int i = counter.merge(name, 1, Integer::sum);
               ResourceLocation id = id(name, i);
               Operation op = a.operation() == 0 ? Operation.ADD_VALUE : Operation.ADD_MULTIPLIED_BASE;
               double amount = a.operation() == 0 ? a.value() * t.scale() : a.value();
               if (name.equals("BASE_SPEED") && op == Operation.ADD_MULTIPLIED_BASE) {
                  amount = Math.max(-1.0, amount);
               }

               wanted.put(id, new AttributeModifier(id, amount, op));
               where.put(id, t.attribute());
            }
         }
      }
   }

   public static boolean isWeapon(ItemStack s) {
      if (s.isEmpty()) {
         return false;
      } else {
         for (Entry entry : s.getAttributeModifiers().modifiers()) {
            if (entry.attribute().is(Attributes.ATTACK_DAMAGE) && entry.modifier().amount() > 0.0) {
               return true;
            }
         }

         return false;
      }
   }

   public static void remove(LivingEntity e) {
      for (Holder<Attribute> attr : allAttributes()) {
         AttributeInstance inst = e.getAttribute(attr);
         if (inst != null) {
            for (AttributeModifier mod : new ArrayList<AttributeModifier>(inst.getModifiers())) {
               if (mod.id().getNamespace().equals("fiskcompat") && mod.id().getPath().startsWith("hero_")) {
                  inst.removeModifier(mod.id());
               }
            }
         }
      }
   }

   private static List<Holder<Attribute>> allAttributes() {
      List<Holder<Attribute>> out = new ArrayList<>();

      for (List<HeroAttributes.Target> ts : MAPPING.values()) {
         for (HeroAttributes.Target t : ts) {
            if (!out.contains(t.attribute())) {
               out.add(t.attribute());
            }
         }
      }

      return out;
   }

   static {
      MAPPING.put("PUNCH_DAMAGE", List.of(new HeroAttributes.Target(Attributes.ATTACK_DAMAGE, 1.0)));
      MAPPING.put("BASE_SPEED", List.of(new HeroAttributes.Target(Attributes.MOVEMENT_SPEED, 1.0)));
      MAPPING.put("JUMP_HEIGHT", List.of(new HeroAttributes.Target(Attributes.JUMP_STRENGTH, 0.1)));
      MAPPING.put("FALL_RESISTANCE", List.of(new HeroAttributes.Target(Attributes.SAFE_FALL_DISTANCE, 1.0)));
      MAPPING.put("KNOCKBACK", List.of(new HeroAttributes.Target(Attributes.ATTACK_KNOCKBACK, 1.0)));
      MAPPING.put("STEP_HEIGHT", List.of(new HeroAttributes.Target(Attributes.STEP_HEIGHT, 1.0)));
      MAPPING.put(
         "REACH_DISTANCE",
         List.of(new HeroAttributes.Target(Attributes.ENTITY_INTERACTION_RANGE, 1.0), new HeroAttributes.Target(Attributes.BLOCK_INTERACTION_RANGE, 1.0))
      );
      MAPPING.put("DAMAGE_REDUCTION", List.of(new HeroAttributes.Target(Attributes.ARMOR, 1.0)));
   }

   private static record Target(Holder<Attribute> attribute, double scale) {
   }
}
