package com.hendrilillo.fiskcompat.entity;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** El comando /fiskcompat npc y los villanos que aparecen solos de noche. */
@EventBusSubscriber(modid = "fiskcompat")
public final class HeroNpcs {
   private HeroNpcs() {
   }

   /** Trajes que no son de pelear (andamios, piezas sueltas, plantillas...). */
   private static final Pattern NOT_A_FIGHTER = Pattern.compile("(?i).*(gantry|equip|_base\\b|base_|test|dummy|sentry|mini|template|example|debug|civil|clothes|casual|_tony|outfit).*");

   // ---- Ajustes (config/fiskcompat-npcs.txt) ----
   private static long configStamp = -1L;
   static boolean villains = true;
   static double chance = 0.15;
   static int everySeconds = 30;
   static int maxNear = 2;
   static boolean nightOnly = true;
   static float dropChance = 0.05F;
   static List<String> suits = List.of();

   private static Path configFile() {
      return FMLPaths.CONFIGDIR.get().resolve("fiskcompat-npcs.txt");
   }

   private static void loadConfig() {
      Path f = configFile();

      try {
         if (!Files.exists(f)) {
            Files.writeString(
               f,
               "# Villanos con traje que aparecen solos (FiskCompat)\n"
                  + "# true = salen villanos, false = no sale ninguno\n"
                  + "villanos=true\n"
                  + "# Cada cuántos segundos se tira el dado por cada jugador\n"
                  + "cada_segundos=30\n"
                  + "# Probabilidad de que salga uno cada vez (0.15 = 15 %)\n"
                  + "probabilidad=0.15\n"
                  + "# Máximo de villanos a la vez cerca de un jugador\n"
                  + "maximo_cerca=2\n"
                  + "# true = solo de noche (y en cuevas no salen)\n"
                  + "solo_de_noche=true\n"
                  + "# Probabilidad de que suelten cada pieza del traje al morir (0.05 = 5 %)\n"
                  + "soltar_piezas=0.05\n"
                  + "# Trajes que pueden salir, separados por comas (por ejemplo: sind:mark3, secretheroes:homelander).\n"
                  + "# Vacío = cualquier traje de tus heropacks.\n"
                  + "trajes=\n",
               StandardCharsets.UTF_8
            );
         }

         long stamp = Files.getLastModifiedTime(f).toMillis();
         if (stamp == configStamp) {
            return;
         }

         configStamp = stamp;
         Properties p = new Properties();

         try (var r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            p.load(r);
         }

         villains = !"false".equalsIgnoreCase(p.getProperty("villanos", "true").trim());
         everySeconds = Math.max(5, Integer.parseInt(p.getProperty("cada_segundos", "30").trim()));
         chance = Double.parseDouble(p.getProperty("probabilidad", "0.15").trim());
         maxNear = Integer.parseInt(p.getProperty("maximo_cerca", "2").trim());
         nightOnly = !"false".equalsIgnoreCase(p.getProperty("solo_de_noche", "true").trim());
         dropChance = Float.parseFloat(p.getProperty("soltar_piezas", "0.05").trim());
         List<String> list = new ArrayList<>();

         for (String s : p.getProperty("trajes", "").split(",")) {
            if (!s.isBlank()) {
               list.add(s.trim().toLowerCase(Locale.ROOT));
            }
         }

         suits = list;
      } catch (Exception var8) {
         FiskCompat.LOGGER.warn("FiskCompat: no se pudo leer {}: {}", f.getFileName(), var8.toString());
      }
   }

   /** Trajes con los que puede salir un villano. */
   public static List<String> fighterSuits() {
      List<String> out = new ArrayList<>();

      for (HeroDefinition def : HeroRegistry.all()) {
         if (def.piece(1) != null && !NOT_A_FIGHTER.matcher(def.id()).matches() && (!def.powers().isEmpty() || !def.keyBinds().isEmpty())) {
            out.add(def.id());
         }
      }

      return out;
   }

   @SubscribeEvent
   public static void levelTick(LevelTickEvent.Post event) {
      if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % 20L == 7L) {
         loadConfig();
         if (!villains || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) {
            return;
         }

         if (nightOnly && (level.dimension() != Level.OVERWORLD || level.isDay())) {
            return;
         }

         if (level.getGameTime() / 20L % (long)everySeconds != 0L) {
            return;
         }

         for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && level.random.nextDouble() < chance) {
               int near = level.getEntitiesOfClass(HeroNpcEntity.class, p.getBoundingBox().inflate(64.0), n -> n.isHostile()).size();
               if (near < maxNear) {
                  trySpawnVillain(level, p);
               }
            }
         }
      }
   }

   private static void trySpawnVillain(ServerLevel level, ServerPlayer near) {
      List<String> pool = suits.isEmpty() ? fighterSuits() : suits;
      if (pool.isEmpty()) {
         return;
      }

      for (int i = 0; i < 10; i++) {
         double a = level.random.nextDouble() * Math.PI * 2.0;
         double d = 24.0 + level.random.nextDouble() * 16.0;
         int x = (int)Math.floor(near.getX() + Math.cos(a) * d);
         int z = (int)Math.floor(near.getZ() + Math.sin(a) * d);
         if (!level.hasChunkAt(new BlockPos(x, 0, z))) {
            continue;
         }

         int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         BlockPos pos = new BlockPos(x, y, z);
         if (!level.getFluidState(pos.below()).isEmpty() || !level.getBlockState(pos.below()).isSolid()) {
            continue;
         }

         if (nightOnly && level.canSeeSky(pos) && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos) > 7) {
            continue;
         }

         String suit = pool.get(level.random.nextInt(pool.size()));
         HeroNpcEntity npc = HeroNpcEntity.spawn(level, Vec3.atBottomCenterOf(pos), suit, true, dropChance);
         if (npc != null) {
            npc.markNatural();
            npc.clearRestriction();
            FiskCompat.LOGGER.debug("FiskCompat: villano {} cerca de {}", suit, near.getScoreboardName());
            return;
         }
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            Commands.literal("fiskcompat")
               .requires(s -> s.hasPermission(2))
               .then(
                  Commands.literal("npc")
                     .then(
                        Commands.argument("traje", StringArgumentType.string())
                           .suggests((c, b) -> SharedSuggestionProvider.suggest(HeroRegistry.all().stream().map(d -> "\"" + d.id() + "\""), b))
                           .executes(c -> npc(c, false))
                           .then(Commands.literal("amigo").executes(c -> npc(c, false)))
                           .then(Commands.literal("enemigo").executes(c -> npc(c, true)))
                     )
               )
               .then(Commands.literal("villano").executes(c -> {
                  CommandSourceStack src = c.getSource();
                  List<String> pool = suits.isEmpty() ? fighterSuits() : suits;
                  if (pool.isEmpty()) {
                     src.sendFailure(Component.translatable("msg.fiskcompat.npc.no_suits"));
                     return 0;
                  }

                  String suit = pool.get(src.getLevel().random.nextInt(pool.size()));
                  Vec3 at = src.getPosition().add(src.getRotation().y == 0 ? 0 : 0, 0, 0);
                  HeroNpcEntity npc = HeroNpcEntity.spawn(src.getLevel(), at.add(3.0, 0.0, 0.0), suit, true, dropChance);
                  if (npc != null) {
                     npc.markNatural();
                     npc.clearRestriction();
                     src.sendSuccess(() -> Component.translatable("msg.fiskcompat.npc.spawned_enemy", new Object[]{HeroNpcEntity.describe(suit)}), true);
                  }

                  return 1;
               }))
         );
   }

   private static int npc(CommandContext<CommandSourceStack> c, boolean hostile) {
      CommandSourceStack src = c.getSource();
      String suit = StringArgumentType.getString(c, "traje").toLowerCase(Locale.ROOT);
      if (HeroRegistry.get(com.hendrilillo.fiskcompat.item.SuitItem.baseHeroId(suit)) == null) {
         src.sendFailure(Component.translatable("msg.fiskcompat.npc.unknown", new Object[]{suit}));
         return 0;
      } else {
         HeroNpcEntity npc = HeroNpcEntity.spawn(src.getLevel(), src.getPosition(), suit, hostile, 0.0F);
         if (npc == null) {
            return 0;
         } else {
            src.sendSuccess(
               () -> Component.translatable(hostile ? "msg.fiskcompat.npc.spawned_enemy" : "msg.fiskcompat.npc.spawned_friend", new Object[]{HeroNpcEntity.describe(suit)}),
               true
            );
            return 1;
         }
      }
   }
}
