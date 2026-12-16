package com.hendrilillo.fiskcompat.dev;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.fab.SuitDatabaseOpen;
import com.hendrilillo.fiskcompat.client.fab.SuitDatabaseScreen;
import com.hendrilillo.fiskcompat.client.fab.SuitDownloadScreen;
import com.hendrilillo.fiskcompat.content.AlloySmelteryBlock;
import com.hendrilillo.fiskcompat.content.AlloySmelteryBlockEntity;
import com.hendrilillo.fiskcompat.content.CreetleEntity;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.SuitDatabaseBlock;
import com.hendrilillo.fiskcompat.content.SuitDriveItem;
import com.hendrilillo.fiskcompat.content.SuitFabricatorBlock;
import com.hendrilillo.fiskcompat.content.SuitFabricatorBlockEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.fab.Fab;
import com.hendrilillo.fiskcompat.fab.FabCondition;
import com.hendrilillo.fiskcompat.fab.FabData;
import com.hendrilillo.fiskcompat.fab.FabNet;
import com.hendrilillo.fiskcompat.fab.FabNode;
import com.hendrilillo.fiskcompat.fab.FabRegistry;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.item.SuitItem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;

final class FabTest {
   static int baseY;
   static final BlockPos FAB = new BlockPos(-3, 0, 1);
   static final BlockPos DB = new BlockPos(2, 0, 1);
   static final BlockPos ALLOY = new BlockPos(0, 0, 1);

   private FabTest() {
   }

   static void setup(ServerLevel level, ServerPlayer player) {
      int y = level.getHeight(Types.MOTION_BLOCKING, 20, 20);
      baseY = y;

      for (int x = -8; x <= 8; x++) {
         for (int z = -8; z <= 8; z++) {
            for (int dy = 0; dy <= 10; dy++) {
               level.setBlock(new BlockPos(x, y + dy, z), Blocks.AIR.defaultBlockState(), 2);
            }

            level.setBlock(new BlockPos(x, y - 1, z), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
         }
      }

      player.teleportTo(level, 0.5, (double)y, -3.5, 0.0F, 10.0F);
      level.setWeatherParameters(6000, 0, false, false);

      for (Entity old : level.getEntities((Entity)null, player.getBoundingBox().inflate(80.0), e -> !(e instanceof Player))) {
         old.discard();
      }

      player.setGameMode(GameType.SURVIVAL);
      player.setInvulnerable(true);
      player.getInventory().clearContent();

      for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         player.setItemSlot(s, ItemStack.EMPTY);
      }

      ((FabData)player.getData(Fab.DATA)).clear();
      BlockPos fab = FAB.above(y);
      level.setBlockAndUpdate(
         fab,
         (BlockState)((BlockState)((SuitFabricatorBlock)FiskContent.SUIT_FABRICATOR.get())
               .defaultBlockState()
               .setValue(SuitFabricatorBlock.FACING, Direction.NORTH))
            .setValue(SuitFabricatorBlock.PART, BedPart.FOOT)
      );
      level.setBlockAndUpdate(
         fab.north(),
         (BlockState)((BlockState)((SuitFabricatorBlock)FiskContent.SUIT_FABRICATOR.get())
               .defaultBlockState()
               .setValue(SuitFabricatorBlock.FACING, Direction.NORTH))
            .setValue(SuitFabricatorBlock.PART, BedPart.HEAD)
      );
      level.setBlockAndUpdate(DB.above(y), ((SuitDatabaseBlock)FiskContent.SUIT_DATABASE.get()).defaultBlockState());
      level.setBlockAndUpdate(ALLOY.above(y), ((AlloySmelteryBlock)FiskContent.ALLOY_SMELTERY.get()).defaultBlockState());
      Block[] show = new Block[]{
         (Block)FiskContent.TUTRIDIUM_ORE.get(),
         (Block)FiskContent.TUTRIDIUM_STONE.get(),
         (Block)FiskContent.TITANIUM_ORE.get(),
         (Block)FiskContent.VIBRANIUM_ORE.get(),
         (Block)FiskContent.ETERNIUM_ORE.get(),
         (Block)FiskContent.TUTRIDIUM_BLOCK.get(),
         (Block)FiskContent.TITANIUM_BLOCK.get(),
         (Block)FiskContent.GOLD_TITANIUM_BLOCK.get(),
         (Block)FiskContent.VIBRANIUM_BLOCK.get(),
         (Block)FiskContent.ETERNIUM_BLOCK.get(),
         (Block)FiskContent.IRIDESCENT_GOLD_BLOCK.get()
      };

      for (int i = 0; i < show.length; i++) {
         level.setBlockAndUpdate(new BlockPos(-5 + i, y, 4), show[i].defaultBlockState());
      }

      Inventory inv = player.getInventory();
      inv.setItem(0, new ItemStack((ItemLike)FiskContent.SUIT_DATA_DRIVE.get()));
      inv.setItem(1, new ItemStack((ItemLike)FiskContent.TUTRIDIUM_GEM.get(), 64));
      inv.setItem(2, new ItemStack((ItemLike)FiskContent.IRIDESCENT_GOLD.get(), 64));
      inv.setItem(3, new ItemStack((ItemLike)FiskContent.TITANIUM_INGOT.get(), 64));
      inv.setItem(4, new ItemStack((ItemLike)FiskContent.GOLD_TITANIUM_INGOT.get(), 64));
      inv.setItem(5, new ItemStack((ItemLike)FiskContent.RAW_VIBRANIUM.get(), 64));
      inv.setItem(6, new ItemStack((ItemLike)FiskContent.ETERNIUM_SHARD.get(), 64));
      inv.setItem(7, new ItemStack((ItemLike)FiskContent.SUIT_CORE.get(), 8));
      inv.setItem(8, new ItemStack((ItemLike)FiskContent.TUTRIDIUM_PICKAXE.get()));
      inv.setItem(9, new ItemStack((ItemLike)FiskContent.TUTRIDIUM_GEM.get(), 64));

      for (int i = 10; i < 14; i++) {
         inv.setItem(i, new ItemStack((ItemLike)FiskContent.IRIDESCENT_GOLD.get(), 64));
      }

      player.setExperienceLevels(300);
      Fab.sync(player);
   }

   private static void log(String fmt, Object... args) {
      FiskCompat.LOGGER.info("[autotest] " + fmt, args);
   }

   private static void server(Minecraft mc, Consumer<ServerPlayer> c) {
      IntegratedServer server = mc.getSingleplayerServer();
      if (server != null) {
         server.execute(() -> c.accept((ServerPlayer)server.getPlayerList().getPlayers().get(0)));
      }
   }

   private static void unlockChain(ServerPlayer p, String id, Set<String> done) {
      if (done.add(id)) {
         FabNode n = FabRegistry.node(id);
         if (n == null) {
            log("nodo no encontrado: {}", id);
         } else {
            for (String r : n.requirements) {
               unlockChain(p, r, done);
            }

            FabData d = Fab.get(p);
            if (!d.isUnlocked(id)) {
               for (FabCondition c : n.conditions) {
                  if (d.peek(id) == null || d.peek(id).count(c.key) < c.minSuccessCount) {
                     log("  (objetivo {} de {} marcado como cumplido: {})", c.key, id, c.trigger);
                     d.entry(id).criteria.put(c.key, c.minSuccessCount);
                  }
               }

               boolean ok = d.unlock(p, n);
               int max = d.computeMaxTier();
               if (max != d.maxTier) {
                  d.maxTier = max;
                  Fab.trigger(p, "fiskheroes:suit_tier", "PLAYER_UNLOCKING", JSEntity.of(p), "MAX_TIER_UNLOCKED", max);
               }

               log(
                  "desbloquear {} -> {} (tutridio={}, oro={}, niveles={})",
                  id,
                  ok,
                  FabData.available(p, FabNode.Price.TUTRIDIUM),
                  FabData.available(p, FabNode.Price.IRID_GOLD),
                  p.experienceLevel
               );
            }
         }
      }
   }

   static void tick(Minecraft mc, int t) {
      if (t >= 40) {
         t -= 40;
         int y = baseY;
         if (t == 1) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            log(
               "registro: {} nodos; receta mark1={}; nodo mark1={}",
               FabRegistry.nodes().size(),
               FabRegistry.recipe("sind:mark1"),
               FabRegistry.node("sind:mark1") != null
            );
            FabNode n = FabRegistry.node("fiskheroes:captain_america");
            if (n != null) {
               log("captain_america: precio oro={} niveles={} reqs={}", n.price(FabNode.Price.IRID_GOLD), n.price(FabNode.Price.XP_LEVELS), n.requirements);
            }
         }

         if (t == 20) {
            AutoTestClient.shot(mc, "fiskcompat_fab_blocks.png");
         }

         if (t == 22) {
            server(
               mc,
               p -> {
                  Frozen reg = p.server.registryAccess();
                  Registry<Biome> biomes = reg.registryOrThrow(Registries.BIOME);

                  for (String b : new String[]{"plains", "savanna", "dark_forest"}) {
                     Biome biome = (Biome)biomes.get(ResourceLocation.withDefaultNamespace(b));
                     List<String> ours = new ArrayList<>();

                     for (HolderSet<PlacedFeature> step : biome.getGenerationSettings().features()) {
                        for (Holder<PlacedFeature> f : step) {
                           f.unwrapKey().ifPresent(k -> {
                              if (k.location().getNamespace().equals("fiskheroes")) {
                                 ours.add(k.location().getPath());
                              }
                           });
                        }
                     }

                     List<String> spawns = biome.getMobSettings()
                        .getMobs(MobCategory.MONSTER)
                        .unwrap()
                        .stream()
                        .filter(d -> d.type == FiskContent.CREETLE.get())
                        .map(d -> "creetle w=" + d.getWeight().asInt())
                        .toList();
                     log("bioma {}: menas={} aparecen={}", b, ours, spawns);
                  }

                  ServerLevel level = p.serverLevel();
                  BlockPos c = new BlockPos(200, -40, 200);

                  for (int x = -8; x < 8; x++) {
                     for (int z = -8; z < 8; z++) {
                        for (int yy = -8; yy < 8; yy++) {
                           level.setBlock(c.offset(x, yy, z), Blocks.STONE.defaultBlockState(), 2);
                        }
                     }
                  }

                  Registry<ConfiguredFeature<?, ?>> placed = reg.registryOrThrow(Registries.CONFIGURED_FEATURE);

                  for (String f : new String[]{"eternium_ore", "vibranium_ore", "tutridium_ore", "titanium_ore"}) {
                     ConfiguredFeature<?, ? extends Feature<?>> cf = (ConfiguredFeature<?, ? extends Feature<?>>)placed.get(
                        ResourceLocation.fromNamespaceAndPath("fiskheroes", f)
                     );
                     log("{} = {}", f, cf);
                     int n = 0;

                     for (int i = 0; i < 20; i++) {
                        if (cf != null && cf.place(level, level.getChunkSource().getGenerator(), level.random, c)) {
                           n++;
                        }
                     }

                     log("{}: colocado {} de 20 veces", f, n);
                  }

                  Map<String, Integer> count = new TreeMap<>();

                  for (int x = -8; x < 8; x++) {
                     for (int z = -8; z < 8; z++) {
                        for (int yy = -8; yy < 8; yy++) {
                           ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(c.offset(x, yy, z)).getBlock());
                           if (id.getNamespace().equals("fiskheroes")) {
                              count.merge(id.getPath(), 1, Integer::sum);
                           }
                        }
                     }
                  }

                  log("bloques puestos: {}", count);
               }
            );
         }

         if (t == 60) {
            SuitDatabaseOpen.open(DB.above(y));
            mc.setScreen(new SuitDatabaseScreen());
         }

         if (t == 80) {
            AutoTestClient.shot(mc, "fiskcompat_fab_tree.png");
         }

         if (t == 82 && mc.screen instanceof SuitDatabaseScreen s) {
            s.overviewForTest(0);
         }

         if (t == 91) {
            AutoTestClient.shot(mc, "fiskcompat_fab_tree_nodes.png");
         }

         if (t == 92 && mc.screen instanceof SuitDatabaseScreen s) {
            s.overviewForTest(1);
         }

         if (t == 99) {
            AutoTestClient.shot(mc, "fiskcompat_fab_tree_suits.png");
         }

         if (t == 85) {
            server(
               mc,
               p -> {
                  FabData d = Fab.get(p);
                  FabNode vib = FabRegistry.node("fiskheroes:vibranium");
                  log(
                     "tier1 desbloqueado={} melee abierto={} puede={}; vibranio puede={} (objetivos pendientes)",
                     d.isUnlocked("fiskheroes:tier1"),
                     d.isOpen(FabRegistry.node("fiskheroes:melee")),
                     d.canUnlock(p, FabRegistry.node("fiskheroes:melee")),
                     vib != null && d.canUnlock(p, vib)
                  );
                  BlockPos ore = new BlockPos(-2, y, 4);
                  p.setGameMode(GameType.SURVIVAL);
                  p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)FiskContent.TUTRIDIUM_PICKAXE.get()));
                  boolean broken = p.gameMode.destroyBlock(ore);
                  FabData.Entry e = d.peek("fiskheroes:vibranium");
                  log(
                     "romper mena de vibranio={} objetivo ore={} drops cerca={}",
                     broken,
                     e == null ? 0 : e.count("ore"),
                     p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10.0)).stream().map(i -> i.getItem().toString()).toList()
                  );
                  p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)FiskContent.SUIT_DATA_DRIVE.get()));
                  EventHooks.firePlayerCraftingEvent(p, new ItemStack(Items.BEACON), new SimpleContainer(9));
                  FabData.Entry ar = d.peek("sind:arc_reactor");
                  log("craftear faro -> arc_reactor ore={}", ar == null ? 0 : ar.count("ore"));
                  Set<String> done = new HashSet<>();
                  unlockChain(p, "fiskheroes:spider_man", done);
                  unlockChain(p, "sind:mark1", done);
                  log("desbloqueado mark1={} spider_man={} maxTier={}", d.isSuitUnlocked("sind:mark1"), d.isSuitUnlocked("fiskheroes:spider_man"), d.maxTier);
                  Fab.sync(p);
               }
            );
         }

         if (t == 100 && mc.screen instanceof SuitDatabaseScreen s) {
            s.selectForTest("sind:mark1");
         }

         if (t == 120) {
            AutoTestClient.shot(mc, "fiskcompat_fab_tree_mark1.png");
         }

         if (t == 125 && mc.screen instanceof SuitDatabaseScreen s) {
            s.selectForTest("fiskheroes:vibranium");
         }

         if (t == 140) {
            AutoTestClient.shot(mc, "fiskcompat_fab_tree_objectives.png");
         }

         if (t == 142 && mc.screen instanceof SuitDatabaseScreen s) {
            s.previewForTest("sind:mark1");
         }

         if (t == 147) {
            AutoTestClient.shot(mc, "fiskcompat_fab_tree_preview.png");
         }

         if (t == 150) {
            mc.setScreen(new SuitDownloadScreen());
         }

         if (t == 165) {
            AutoTestClient.shot(mc, "fiskcompat_fab_download.png");
         }

         if (t == 170) {
            mc.player.closeContainer();
            PacketDistributor.sendToServer(new FabNet.Download(List.of("sind:mark1", "fiskheroes:spider_man", "sind:mark85")), new CustomPacketPayload[0]);
         }

         if (t == 180) {
            server(
               mc,
               p -> {
                  ItemStack drive = p.getMainHandItem();
                  log("disco: {} (mark85 no estaba desbloqueado)", SuitDriveItem.suits(drive));
                  if (p.level().getBlockEntity(FAB.above(y)) instanceof SuitFabricatorBlockEntity be) {
                     be.setItem(10, drive.copy());
                     be.setItem(11, new ItemStack((ItemLike)FiskContent.SUIT_CORE.get(), 2));
                     be.setItem(0, new ItemStack((ItemLike)FiskContent.TUTRIDIUM_GEM.get(), 16));
                     be.setItem(1, new ItemStack((ItemLike)FiskContent.TITANIUM_INGOT.get(), 4));
                     be.setItem(2, new ItemStack(Items.IRON_INGOT, 20));
                     log(
                        "fabricadora: traje={} puede={} faltan={}",
                        be.result() == null ? null : be.result().id(),
                        be.canPrint(),
                        Arrays.toString(be.missing(FabRegistry.recipe(be.result().id())))
                     );
                     be.setItem(3, new ItemStack(Items.COAL, 6));
                     log("con carb\u00f3n: puede={}", be.canPrint());
                     p.openMenu(be, buf -> buf.writeBlockPos(be.getBlockPos()));
                  }
               }
            );
         }

         if (t == 200) {
            AutoTestClient.shot(mc, "fiskcompat_fab_fabricator.png");
         }

         if (t == 205 && mc.gameMode != null && mc.player.containerMenu != null) {
            mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, 0);
         }

         if (t == 225) {
            AutoTestClient.shot(mc, "fiskcompat_fab_printing.png");
         }

         if (t == 238) {
            server(mc, p -> {
               if (p.level().getBlockEntity(FAB.above(y)) instanceof SuitFabricatorBlockEntity be) {
                  log("fabricando={} tiempo={}", be.printing, be.printTime);
                  be.printTime = 1195;
               }
            });
         }

         if (t == 246) {
            server(mc, p -> {
               if (p.level().getBlockEntity(FAB.above(y)) instanceof SuitFabricatorBlockEntity be) {
                  StringBuilder out = new StringBuilder();

                  for (int i = 0; i < 16; i++) {
                     if (!be.getItem(i).isEmpty()) {
                        out.append(i).append('=').append(be.getItem(i)).append(' ');
                     }
                  }

                  log("terminado: fabricando={} inventario: {}", be.printing, out);
               }
            });
         }

         if (t == 228) {
            server(mc, p -> {
               if (p.level().getBlockEntity(FAB.above(y)) instanceof SuitFabricatorBlockEntity be && be.printing) {
                  be.printTime = 600;
               }
            });
         }

         if (t == 229 && mc.level.getBlockEntity(FAB.above(y)) instanceof SuitFabricatorBlockEntity be && be.printing) {
            be.printTime = 600;
         }

         if (t == 231) {
            mc.player.closeContainer();
         }

         if (t == 232) {
            server(mc, p -> p.teleportTo((double)FAB.getX() + 0.5, p.getY() + 1.6, (double)FAB.getZ() + 2.2));
         }

         if (t == 233) {
            mc.player.setXRot(55.0F);
            mc.player.setYRot(180.0F);
         }

         if (t == 236) {
            AutoTestClient.shot(mc, "fiskcompat_fab_printing_world.png");
         }

         if (t == 237) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == 250) {
            server(mc, p -> {
               BlockPos head = FAB.above(y).north();
               BlockState state = p.level().getBlockState(head);

               for (int i = 0; i < 4; i++) {
                  state.useWithoutItem(p.level(), p, new BlockHitResult(head.getCenter(), Direction.UP, head, false));
               }

               List<ItemStack> suit = new ArrayList<>();

               for (ItemStack s : p.getInventory().items) {
                  if (s.getItem() instanceof SuitItem) {
                     suit.add(s);
                  }
               }

               log("recogido: {}", suit.stream().map(sx -> SuitItem.heroId(sx) + (SuitItem.isSurvival(sx) ? "(fabricado)" : "")).toList());
               EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

               for (ItemStack sx : suit) {
                  p.setItemSlot(slots[((SuitItem)sx.getItem()).pieceIndex()], sx.copy());
                  sx.setCount(0);
               }

               ActiveHero hx = ActiveHero.of(p);
               log("puesto mark1 fabricado: activo={}", hx == null ? null : hx.suitId);
            });
         }

         if (t == 260) {
            ActiveHero h = ActiveHero.of(mc.player);
            log("cliente: activo={} bloqueado={}", h == null ? null : h.suitId, DataStore.get(mc.player, "fiskcompat:suit_locked"));
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         }

         if (t == 280) {
            AutoTestClient.shot(mc, "fiskcompat_fab_wearing.png");
         }

         if (t == 285) {
            server(mc, p -> {
               EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

               for (int i = 0; i < 4; i++) {
                  ItemStack s = ModItems.suitItems()[i].create("sind:mark85");
                  s.set((DataComponentType)ModItems.SURVIVAL.get(), true);
                  p.setItemSlot(slots[i], s);
               }

               ActiveHero hx = ActiveHero.of(p);
               log("puesto mark85 fabricado sin desbloquear: activo={}", hx == null ? null : hx.suitId);
            });
         }

         if (t == 300) {
            ActiveHero h = ActiveHero.of(mc.player);
            log("cliente mark85: activo={} bloqueado={}", h == null ? null : h.suitId, DataStore.get(mc.player, "fiskcompat:suit_locked"));
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         if (t == 305) {
            server(mc, p -> {
               if (p.level().getBlockEntity(ALLOY.above(y)) instanceof AlloySmelteryBlockEntity be) {
                  be.setItem(0, new ItemStack(Items.GOLD_INGOT, 4));
                  be.setItem(1, new ItemStack((ItemLike)FiskContent.TITANIUM_INGOT.get(), 4));
                  be.setItem(3, new ItemStack(Items.BLAZE_POWDER, 2));
                  p.openMenu(be);
               }
            });
         }

         if (t == 420) {
            AutoTestClient.shot(mc, "fiskcompat_fab_alloy.png");
         }

         if (t == 520) {
            server(
               mc,
               p -> {
                  if (p.level().getBlockEntity(ALLOY.above(y)) instanceof AlloySmelteryBlockEntity be) {
                     log(
                        "fundidora: salida={} entradas={} {} combustible={} restante={}",
                        be.getItem(2),
                        be.getItem(0),
                        be.getItem(1),
                        be.fuelAmount,
                        be.getItem(3)
                     );
                  }
               }
            );
         }

         if (t == 530) {
            mc.player.closeContainer();
            mc.options.hideGui = false;
         }

         if (t == 540) {
            AutoTestClient.shot(mc, "fiskcompat_fab_hotbar.png");
         }

         if (t == 545) {
            server(mc, p -> {
               for (int i = 0; i < 3; i++) {
                  CreetleEntity c = (CreetleEntity)((EntityType)FiskContent.CREETLE.get()).create(p.level());
                  if (c != null) {
                     c.moveTo((double)(-1 + i), (double)y, 0.5, 180.0F, 0.0F);
                     c.setNoAi(true);
                     p.level().addFreshEntity(c);
                  }
               }

               mc.execute(() -> {
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
                  mc.player.setXRot(35.0F);
               });
            });
         }

         if (t == 565) {
            AutoTestClient.shot(mc, "fiskcompat_fab_creetle.png");
         }

         if (t == 570) {
            server(mc, p -> {
               for (CreetleEntity c : p.level().getEntitiesOfClass(CreetleEntity.class, p.getBoundingBox().inflate(10.0))) {
                  c.hurt(p.damageSources().playerAttack(p), 100.0F);
               }
            });
         }

         if (t == 580) {
            server(
               mc,
               p -> log(
                     "caparazones soltados: {}",
                     p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10.0)).stream().map(i -> i.getItem().toString()).toList()
                  )
            );
         }

         if (t == 590) {
            mc.stop();
         }
      }
   }
}
