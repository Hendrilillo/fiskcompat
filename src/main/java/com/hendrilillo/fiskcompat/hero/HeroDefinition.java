package com.hendrilillo.fiskcompat.hero;

import com.hendrilillo.fiskcompat.pack.PackLang;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class HeroDefinition {
   public static final String[] SLOT_NAMES = new String[]{"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
   private static final String[] DEFAULT_PIECES = new String[]{
      "item.superhero_armor.piece.helmet", "item.superhero_armor.piece.chestplate", "item.superhero_armor.piece.leggings", "item.superhero_armor.piece.boots"
   };
   private final String id;
   private ScriptObjectMirror script;
   String name;
   String version;
   String[] aliases = new String[0];
   int tier = 1;
   boolean cosmic;
   boolean hidden;
   final String[] armor = new String[4];
   final List<String> powers = new ArrayList<>();
   final List<Object[]> equipment = new ArrayList<>();
   final List<Object[]> weapons = new ArrayList<>();
   final List<HeroDefinition.Attribute> attributes = new ArrayList<>();
   final Map<String, HeroDefinition.AttributeProfile> attributeProfiles = new LinkedHashMap<>();
   final Map<String, Object> damageProfiles = new LinkedHashMap<>();
   final Map<String, HeroDefinition.KeyBind> keyBinds = new LinkedHashMap<>();
   final Map<String, Object> functions = new LinkedHashMap<>();
   final Map<String, List<String>> soundEvents = new LinkedHashMap<>();
   final Map<String, Object> soundOverrides = new LinkedHashMap<>();
   Function<Object, Object> attributeProfileFunc;
   Function<Object, Object> damageProfileFunc;
   public Function<Object, Object> defaultScaleFunc;
   Function<Object, Object> tierOverrideFunc;
   BiFunction<Object, Object, Object> hasPropertyFunc;
   BiFunction<Object, Object, Object> hasPermissionFunc;
   BiFunction<Object, Object, Object> modifierEnabledFunc;
   BiFunction<Object, Object, Object> keyBindEnabledFunc;
   BiFunction<Object, Object, Object> ruleValueModifierFunc;
   BiFunction<Object, Object, Object> onToggleMaskFunc;
   BiFunction<Object, Object, Object> tickHandler;

   public HeroDefinition(String id) {
      this.id = id;
   }

   public void setName(String name) {
      this.name = name;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   public void setAliases(String... aliases) {
      this.aliases = aliases;
   }

   public void setTier(int tier) {
      this.tier = tier;
   }

   public void setCosmic() {
      this.cosmic = true;
   }

   public boolean cosmic() {
      return this.cosmic;
   }

   public String version() {
      return this.version;
   }

   public void hide() {
      this.hidden = true;
   }

   public void setHelmet(String name) {
      this.armor[0] = name;
   }

   public boolean hasAnyPiece() {
      for (String a : this.armor) {
         if (a != null) {
            return true;
         }
      }

      return false;
   }

   public void setChestplate(String name) {
      this.armor[1] = name;
   }

   public void setLeggings(String name) {
      this.armor[2] = name;
   }

   public void setBoots(String name) {
      this.armor[3] = name;
   }

   public void addEquipment(String item) {
      this.equipment.add(new Object[]{item});
   }

   public void addEquipment(String item, int amount) {
      this.equipment.add(new Object[]{item, amount});
   }

   public void addEquipment(String item, String nbt) {
      this.equipment.add(new Object[]{item, nbt});
   }

   public void addEquipment(String item, int amount, String nbt) {
      this.equipment.add(new Object[]{item, amount, nbt});
   }

   public void addPrimaryEquipment(String item, boolean b) {
      this.weapons.add(new Object[]{item, b});
   }

   public void addPrimaryEquipment(String item, boolean b, Function<Object, Object> pred) {
      this.weapons.add(new Object[]{item, b, pred});
   }

   public void setPrimaryEquipment(String item) {
      this.weapons.clear();
      this.weapons.add(new Object[]{item, false});
   }

   public List<Object[]> weapons() {
      return this.weapons;
   }

   public void addPowers(String... ids) {
      this.powers.addAll(Arrays.asList(ids));
   }

   public void addAbilities(String... ids) {
      this.addPowers(ids);
   }

   public void addWeaknesses(String... ids) {
      this.addPowers(ids);
   }

   public void addAttribute(String attr, double value, int operation) {
      this.attributes.add(new HeroDefinition.Attribute(attr, value, operation));
   }

   public void addKeyBind(String key, String name, int slot) {
      this.keyBinds.put(key, new HeroDefinition.KeyBind(key, name, slot, null));
   }

   public void addKeyBindFunc(String key, BiFunction<Object, Object, Object> func, String name, int slot) {
      this.keyBinds.put(key, new HeroDefinition.KeyBind(key, name, slot, func));
   }

   public void addAttributeProfile(String key, Function<Object, Object> builder) {
      HeroDefinition.AttributeProfile profile = new HeroDefinition.AttributeProfile();
      builder.apply(profile);
      this.attributeProfiles.put(key, profile);
   }

   public void setAttributeProfile(Function<Object, Object> func) {
      this.attributeProfileFunc = func;
   }

   public void addDamageProfile(String key, Object profile) {
      this.damageProfiles.put(key, profile);
   }

   public void setDamageProfile(Function<Object, Object> func) {
      this.damageProfileFunc = func;
   }

   public void setHasProperty(Object f) {
      this.hasPropertyFunc = bi(f);
   }

   public void setHasPermission(Object f) {
      this.hasPermissionFunc = bi(f);
   }

   public void setModifierEnabled(Object f) {
      this.modifierEnabledFunc = bi(f);
   }

   public void setKeyBindEnabled(Object f) {
      this.keyBindEnabledFunc = bi(f);
   }

   public void setOnToggleMask(Object f) {
      this.onToggleMaskFunc = bi(f);
   }

   public void setRuleValueModifier(Object f) {
      this.ruleValueModifierFunc = bi(f);
   }

   public void setTierOverride(Object f) {
      this.tierOverrideFunc = fn(f);
   }

   public void setTickHandler(Object f) {
      this.tickHandler = bi(f);
   }

   public void setDefaultScale(Object scale) {
      if (scale instanceof ScriptObjectMirror m && m.isFunction()) {
         this.defaultScaleFunc = e -> m.call(null, new Object[]{e});
         return;
      }

      double d = scale instanceof Number n ? n.doubleValue() : 1.0;
      this.defaultScaleFunc = e -> d;
   }

   public void supplyFunction(String name, Object value) {
      this.functions.put(name, value);
   }

   public void addSoundEvent(String trigger, Object sounds) {
      List<String> list = this.soundEvents.computeIfAbsent(trigger, k -> new ArrayList<>());
      if (sounds instanceof ScriptObjectMirror m && m.isArray()) {
         for (Object o : m.values()) {
            list.add(String.valueOf(o));
         }

         return;
      }

      if (sounds instanceof String[] arr) {
         list.addAll(Arrays.asList(arr));
      } else {
         list.add(String.valueOf(sounds));
      }
   }

   public void addSoundOverrides(String key, Object value) {
      this.soundOverrides.put(key, value);
   }

   private static BiFunction<Object, Object, Object> bi(Object f) {
      if (f instanceof BiFunction) {
         return (BiFunction<Object, Object, Object>)f;
      } else {
         if (f instanceof ScriptObjectMirror m && m.isFunction()) {
            return (x, y) -> m.call(null, new Object[]{x, y});
         }

         return null;
      }
   }

   private static Function<Object, Object> fn(Object f) {
      if (f instanceof Function) {
         return (Function<Object, Object>)f;
      } else {
         if (f instanceof ScriptObjectMirror m && m.isFunction()) {
            return x -> m.call(null, new Object[]{x});
         }

         return null;
      }
   }

   void setScript(ScriptObjectMirror script) {
      this.script = script;
   }

   public ScriptObjectMirror script() {
      return this.script;
   }

   public String id() {
      return this.id;
   }

   public String name() {
      if (this.name == null) {
         return this.id;
      } else {
         return this.name.indexOf(32) < 0 && this.name.contains(".") ? PackLang.get(this.name) : this.name;
      }
   }

   public String plainName() {
      return this.name().replaceAll("\u00a7.", "");
   }

   public int tier() {
      return this.tier;
   }

   public boolean hidden() {
      return this.hidden;
   }

   public List<String> powers() {
      return this.powers;
   }

   public List<HeroDefinition.Attribute> attributes() {
      return this.attributes;
   }

   public Map<String, HeroDefinition.KeyBind> keyBinds() {
      return this.keyBinds;
   }

   public BiFunction<Object, Object, Object> tickHandler() {
      return this.tickHandler;
   }

   public List<String> soundEvents(String trigger) {
      return this.soundEvents.get(trigger);
   }

   public String piece(int slot) {
      boolean any = false;

      for (String s : this.armor) {
         any |= s != null;
      }

      return !any ? DEFAULT_PIECES[slot] : this.armor[slot];
   }

   public String pieceDisplayName(int slot) {
      String p = this.piece(slot);
      if (p == null) {
         return "";
      } else {
         String translated = PackLang.get(p + ".name");
         if (!translated.equals(p + ".name")) {
            return translated;
         } else if (p.startsWith("item.superhero_armor.piece.")) {
            String raw = p.substring("item.superhero_armor.piece.".length()).replace('_', ' ');
            StringBuilder sb = new StringBuilder();

            for (String w : raw.split(" ")) {
               if (!w.isEmpty()) {
                  sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
               }
            }

            return sb.toString().trim();
         } else {
            return p;
         }
      }
   }

   public static record Attribute(String name, double value, int operation) {
   }

   public static final class AttributeProfile {
      public final List<HeroDefinition.Attribute> attributes = new ArrayList<>();
      public double weight = -1.0;
      public boolean inheritDefaults;
      public boolean revokeAugments;

      public AttributeProfile() {
      }

      public void addAttribute(String attr, double value, int operation) {
         this.attributes.add(new HeroDefinition.Attribute(attr, value, operation));
      }

      public void inheritDefaults() {
         this.inheritDefaults = true;
      }

      public void revokeAugments() {
         this.revokeAugments = true;
      }

      public void setWeight(double w) {
         this.weight = w;
      }
   }

   public static record KeyBind(String key, String name, int slot, BiFunction<Object, Object, Object> func) {
   }
}
