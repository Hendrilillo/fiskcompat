package com.hendrilillo.fiskcompat.content.weapon.archery;

public enum ArrowType {
   NORMAL(0, "normal", 1.0F, 1.5F, 0.05F),
   EXPLOSIVE(1, "explosive", 1.0F, 1.0F, 0.05F),
   GRAPPLE(2, "grappling_hook", 1.0F, 1.5F, 0.05F),
   TRIPLE(3, "triple", 1.0F, 1.5F, 0.05F),
   CARROT(4, "carrot", 0.2F, 1.5F, 0.05F),
   FIREWORK(5, "firework", 1.0F, 1.5F, 0.05F),
   FIRE_CHARGE(6, "fire_charge", 0.75F, 1.5F, 0.05F),
   CACTUS(7, "cactus", 1.0F, 0.75F, 0.05F),
   BOXING_GLOVE(8, "boxing_glove", 0.5F, 1.0F, 0.05F),
   VIAL(9, "vial", 1.0F, 1.0F, 0.075F),
   TORCH(10, "torch", 1.0F, 1.5F, 0.05F),
   VIBRANIUM(11, "vibranium", 1.0F, 1.5F, 0.075F),
   PHANTOM(12, "phantom", 0.5F, 1.0F, 0.05F),
   PUFFERFISH(13, "pufferfish", 0.6F, 0.75F, 0.05F),
   EXPL_PUFFERFISH(14, "explosive_pufferfish", 0.6F, 0.75F, 0.05F),
   VINE(15, "vine", 1.0F, 1.5F, 0.05F),
   SMOKE_BOMB(16, "smoke_bomb", 1.0F, 1.0F, 0.05F),
   SLIME(17, "slime", 0.3F, 0.75F, 0.05F),
   TRIPLE_EXPLOSIVE(18, "triple_explosive", 1.0F, 1.0F, 0.05F),
   ENDER_PEARL(19, "ender_pearl", 0.5F, 0.25F, 0.02F),
   TUTRIDIUM(20, "tutridium", 0.8F, 1.5F, 0.075F),
   EXCESSIVE(21, "excessive", 1.2F, 0.4F, 0.05F),
   GROSS(22, "gross", 0.75F, 1.5F, 0.05F),
   GLITCH(23, "glitch", 1.0F, 1.5F, 0.05F),
   BLAZE(24, "blaze", 1.0F, 1.5F, 0.05F),
   PULSE(25, "pulse", 1.0F, 1.5F, 0.05F),
   DETONATOR(26, "detonator", 1.0F, 1.0F, 0.05F),
   FIREBALL(27, "fireball", 1.0F, 1.0F, 0.05F);

   public final int id;
   public final String name;
   public final float damage;
   public final float velocity;
   public final float gravity;
   private static final ArrowType[] BY_ID = new ArrowType[values().length];

   private ArrowType(int id, String name, float damage, float velocity, float gravity) {
      this.id = id;
      this.name = name;
      this.damage = damage;
      this.velocity = velocity;
      this.gravity = gravity;
   }

   public static ArrowType byId(int id) {
      return id >= 0 && id < BY_ID.length ? BY_ID[id] : NORMAL;
   }

   public static ArrowType byName(String name) {
      for (ArrowType t : values()) {
         if (t.name.equals(name)) {
            return t;
         }
      }

      return null;
   }

   public ArrowType fired() {
      return this == TRIPLE ? NORMAL : (this == TRIPLE_EXPLOSIVE ? EXPLOSIVE : this);
   }

   public boolean isGrapple() {
      return this == GRAPPLE || this == VINE;
   }

   public static ArrowType byManagerField(String field) {
      return switch (field) {
         case "EXPL_PUFFERF" -> EXPL_PUFFERFISH;
         case "TRIPLE_EXPL" -> TRIPLE_EXPLOSIVE;
         default -> {
            try {
               yield valueOf(field);
            } catch (IllegalArgumentException e) {
               yield null;
            }
         }
      };
   }

   static {
      for (ArrowType t : values()) {
         BY_ID[t.id] = t;
      }
   }
}
