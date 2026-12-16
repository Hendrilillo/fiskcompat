package com.hendrilillo.fiskcompat.content;

import com.hendrilillo.fiskcompat.content.weapon.BoStaffItem;
import com.hendrilillo.fiskcompat.content.weapon.CapsShieldItem;
import com.hendrilillo.fiskcompat.content.weapon.FiskSwordItem;
import com.hendrilillo.fiskcompat.content.weapon.TonfaItem;
import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.content.weapon.archery.ArrowType;
import com.hendrilillo.fiskcompat.content.weapon.archery.CompoundBowItem;
import com.hendrilillo.fiskcompat.content.weapon.archery.QuiverItem;
import com.hendrilillo.fiskcompat.content.weapon.archery.QuiverMenu;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowEntity;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowItem;
import com.hendrilillo.fiskcompat.content.weapon.gadget.BladeEntity;
import com.hendrilillo.fiskcompat.content.weapon.gadget.ThrownGadgetEntity;
import com.hendrilillo.fiskcompat.content.weapon.gun.AmmoBagItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.AmmoBagMenu;
import com.hendrilillo.fiskcompat.content.weapon.gun.BeamGunItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.BerettaItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressBlock;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressBlockEntity;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressMenu;
import com.hendrilillo.fiskcompat.content.weapon.gun.Bullets;
import com.hendrilillo.fiskcompat.content.weapon.gun.DesertEagleItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.EnergyGunItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.GrapplingGunItem;
import com.hendrilillo.fiskcompat.content.weapon.gun.GrapplingHookEntity;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.FireworkExplosion.Shape;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Blocks;
import net.neoforged.neoforge.registries.DeferredRegister.Items;

public final class FiskContent {
   public static final String NS = "fiskheroes";
   public static final Blocks BLOCKS = DeferredRegister.createBlocks("fiskheroes");
   public static final Items ITEMS = DeferredRegister.createItems("fiskheroes");
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, "fiskcompat");
   public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, "fiskcompat");
   public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, "fiskcompat");
   public static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "fiskcompat");
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "fiskheroes");
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "fiskcompat");
   private static final List<Supplier<? extends Item>> TAB_ORDER = new ArrayList<>();
   public static final DeferredBlock<Block> TUTRIDIUM_ORE = block("tutridium_ore", () -> new DropExperienceBlock(UniformInt.of(3, 7), stone(3.0F, 5.0F)));
   public static final DeferredBlock<Block> TUTRIDIUM_STONE = block("tutridium_stone", () -> new DropExperienceBlock(UniformInt.of(0, 1), stone(1.5F, 10.0F)));
   public static final DeferredBlock<Block> TITANIUM_ORE = block("titanium_ore", () -> new Block(stone(4.0F, 100.0F)));
   public static final DeferredBlock<Block> VIBRANIUM_ORE = block(
      "vibranium_ore", () -> new DropExperienceBlock(UniformInt.of(2, 5), stone(3.0F, 2000.0F).lightLevel(s -> 10))
   );
   public static final DeferredBlock<Block> ETERNIUM_ORE = block("eternium_ore", () -> new Block(stone(5.0F, 3000.0F)));
   public static final DeferredBlock<Block> TUTRIDIUM_BLOCK = block("tutridium_block", () -> new Block(metal(5.0F, 10.0F, MapColor.COLOR_LIGHT_BLUE)));
   public static final DeferredBlock<Block> TITANIUM_BLOCK = block("titanium_block", () -> new Block(metal(10.0F, 100.0F, MapColor.METAL)));
   public static final DeferredBlock<Block> GOLD_TITANIUM_BLOCK = block("gold_titanium_block", () -> new Block(metal(8.0F, 200.0F, MapColor.GOLD)));
   public static final DeferredBlock<Block> VIBRANIUM_BLOCK = block("vibranium_block", () -> new Block(metal(5.0F, 4000.0F, MapColor.COLOR_GRAY)));
   public static final DeferredBlock<Block> ETERNIUM_BLOCK = block("eternium_block", () -> new Block(metal(7.5F, 6000.0F, MapColor.COLOR_PURPLE)));
   public static final DeferredBlock<Block> IRIDESCENT_GOLD_BLOCK = block("iridescent_gold_block", () -> new Block(metal(4.0F, 10.0F, MapColor.GOLD)));
   public static final DeferredBlock<Block> DWARF_STAR_ORE = block("dwarf_star_ore", () -> new Block(stone(5.0F, 1000.0F)));
   public static final DeferredBlock<RotatedPillarBlock> DWARF_STAR_BLOCK = block(
      "dwarf_star_block", () -> new RotatedPillarBlock(metal(17.5F, 4000.0F, MapColor.COLOR_BLUE))
   );
   public static final DeferredBlock<Block> SUPERCHARGED_ETERNIUM = block(
      "supercharged_eternium", () -> new Block(metal(20.0F, 6000.0F, MapColor.COLOR_PURPLE).lightLevel(s -> 15))
   );
   public static final DeferredBlock<SuitDatabaseBlock> SUIT_DATABASE = block("suit_database", () -> new SuitDatabaseBlock(metal(3.0F, 5.0F, MapColor.METAL)));
   public static final DeferredBlock<SuitFabricatorBlock> SUIT_FABRICATOR = block(
      "suit_fabricator", () -> new SuitFabricatorBlock(false, metal(3.0F, 5.0F, MapColor.METAL).noOcclusion().pushReaction(PushReaction.BLOCK))
   );
   public static final DeferredBlock<SuitFabricatorBlock> COSMIC_SUIT_FABRICATOR = block(
      "cosmic_suit_fabricator",
      () -> new SuitFabricatorBlock(true, metal(3.0F, 5.0F, MapColor.COLOR_LIGHT_BLUE).noOcclusion().pushReaction(PushReaction.BLOCK))
   );
   public static final DeferredBlock<AlloySmelteryBlock> ALLOY_SMELTERY = block(
      "alloy_smeltery", () -> new AlloySmelteryBlock(stone(5.0F, 10.0F).lightLevel(s -> s.getValue(AlloySmelteryBlock.LIT) ? 13 : 0))
   );
   public static final DeferredItem<Item> TUTRIDIUM_GEM = item("tutridium_gem");
   public static final DeferredItem<Item> TITANIUM_INGOT = item("titanium_ingot");
   public static final DeferredItem<Item> TITANIUM_NUGGET = item("titanium_nugget");
   public static final DeferredItem<Item> GOLD_TITANIUM_INGOT = item("gold_titanium_ingot");
   public static final DeferredItem<Item> GOLD_TITANIUM_NUGGET = item("gold_titanium_nugget");
   public static final DeferredItem<Item> RAW_VIBRANIUM = item("raw_vibranium");
   public static final DeferredItem<Item> VIBRANIUM_INGOT = item("vibranium_ingot");
   public static final DeferredItem<Item> ETERNIUM_SHARD = item("eternium_shard");
   public static final DeferredItem<Item> IRIDESCENT_GOLD = item("iridescent_gold");
   public static final DeferredItem<Item> RAW_DWARF_STAR = item("raw_dwarf_star");
   public static final DeferredItem<Item> DWARF_STAR_ALLOY = item("dwarf_star_alloy");
   public static final DeferredItem<Item> TOMATO = item(
      "tomato", () -> new Item(new Properties().food(new Builder().nutrition(4).saturationModifier(0.3F).build()))
   );
   public static final DeferredItem<Item> TOMATO_SAUCE = item(
      "tomato_sauce",
      () -> new Item(
            new Properties().stacksTo(1).food(new Builder().nutrition(5).saturationModifier(0.6F).usingConvertsTo(net.minecraft.world.item.Items.BOWL).build())
         )
   );
   public static final DeferredItem<Item> CREETLE_SHELL = item("creetle_shell");
   public static final DeferredItem<Item> SUIT_CORE = item("suit_core");
   public static final DeferredItem<SuitDriveItem> SUIT_DATA_DRIVE = item("suit_data_drive", () -> new SuitDriveItem(new Properties().stacksTo(1)));
   public static final DeferredItem<Item> SWORD_BLADE = item("sword_blade");
   public static final DeferredItem<Item> SCIMITAR_BLADE = item("scimitar_blade");
   public static final DeferredItem<Item> HANDLE = item("handle");
   public static final DeferredItem<Item> GUN_BASE = item("gun_base");
   public static final Tier TUTRIDIUM_TIER = new SimpleTier(
      BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1652, 10.0F, 2.0F, 8, () -> Ingredient.of(new ItemLike[]{(ItemLike)TUTRIDIUM_GEM.get()})
   );
   public static final DeferredItem<Item> TUTRIDIUM_PICKAXE = item(
      "tutridium_pickaxe", () -> new PickaxeItem(TUTRIDIUM_TIER, new Properties().attributes(PickaxeItem.createAttributes(TUTRIDIUM_TIER, 1.0F, -2.8F)))
   );
   public static final DeferredItem<Item> TUTRIDIUM_SHOVEL = item(
      "tutridium_shovel", () -> new ShovelItem(TUTRIDIUM_TIER, new Properties().attributes(ShovelItem.createAttributes(TUTRIDIUM_TIER, 1.5F, -3.0F)))
   );
   public static final DeferredHolder<EntityType<?>, EntityType<CreetleEntity>> CREETLE = ENTITIES.register(
      "creetle",
      () -> net.minecraft.world.entity.EntityType.Builder.of(CreetleEntity::new, MobCategory.MONSTER).sized(0.7F, 0.3F).clientTrackingRange(8).build("creetle")
   );
   public static final DeferredItem<Item> CREETLE_SPAWN_EGG = item(
      "creetle_spawn_egg", () -> new DeferredSpawnEggItem(CREETLE, 5915790, 5159568, new Properties())
   );
   public static final DeferredItem<CapsShieldItem> CAPTAIN_AMERICAS_SHIELD = item("captain_americas_shield", CapsShieldItem::new);
   public static final DeferredItem<FiskSwordItem> KATANA = item("katana", () -> new FiskSwordItem.Dual(6.5F, 800));
   public static final DeferredItem<FiskSwordItem> CHOKUTO = item("chokuto", () -> new FiskSwordItem.Dual(6.5F, 800));
   public static final DeferredItem<FiskSwordItem> SCIMITAR = item("scimitar", () -> new FiskSwordItem(6.5F, 800, false));
   public static final DeferredItem<TonfaItem> TACTICAL_TONFA = item("tactical_tonfa", TonfaItem::new);
   public static final DeferredItem<BoStaffItem> BO_STAFF = item("bo_staff", BoStaffItem::new);
   public static final DeferredItem<FiskSwordItem> RUPTURES_SCYTHE = item("ruptures_scythe", () -> new FiskSwordItem(5.0F, 800, false));
   public static final DeferredItem<CompoundBowItem> COMPOUND_BOW = item("compound_bow", CompoundBowItem::new);
   public static final DeferredItem<QuiverItem> QUIVER = item("quiver", QuiverItem::new);
   public static final DeferredItem<TrickArrowItem> TRICK_ARROW_ITEM = item("trick_arrow", TrickArrowItem::new);
   public static final DeferredHolder<EntityType<?>, EntityType<TrickArrowEntity>> TRICK_ARROW = ENTITIES.register(
      "trick_arrow",
      () -> net.minecraft.world.entity.EntityType.Builder.of(TrickArrowEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .eyeHeight(0.13F)
            .clientTrackingRange(4)
            .updateInterval(20)
            .build("trick_arrow")
   );
   public static final DeferredHolder<MenuType<?>, MenuType<QuiverMenu>> QUIVER_MENU = MENUS.register(
      "quiver", () -> IMenuTypeExtension.create((id, inv, buf) -> new QuiverMenu(id, inv, buf.readVarInt()))
   );
   public static final DeferredItem<DesertEagleItem> DESERT_EAGLE = item("desert_eagle", DesertEagleItem::new);
   public static final DeferredItem<BerettaItem> BERETTA_93R = item("beretta_93r", BerettaItem::new);
   public static final DeferredItem<EnergyGunItem> RIP_HUNTERS_GUN = item("rip_hunters_gun", EnergyGunItem::ripHunter);
   public static final DeferredItem<EnergyGunItem> CHRONOS_RIFLE = item("chronos_rifle", EnergyGunItem::chronos);
   public static final DeferredItem<BeamGunItem> COLD_GUN = item("cold_gun", () -> new BeamGunItem(true));
   public static final DeferredItem<BeamGunItem> HEAT_GUN = item("heat_gun", () -> new BeamGunItem(false));
   public static final DeferredItem<GrapplingGunItem> GRAPPLING_GUN = item("grappling_gun", GrapplingGunItem::new);
   public static final DeferredHolder<EntityType<?>, EntityType<GrapplingHookEntity>> GRAPPLING_HOOK = ENTITIES.register(
      "grappling_hook",
      () -> net.minecraft.world.entity.EntityType.Builder.of(GrapplingHookEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(8)
            .updateInterval(1)
            .build("grappling_hook")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<BladeEntity>> BLADE = ENTITIES.register(
      "batarang",
      () -> net.minecraft.world.entity.EntityType.Builder.of(BladeEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(4)
            .updateInterval(20)
            .build("batarang")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<ThrownGadgetEntity>> THROWN_GADGET = ENTITIES.register(
      "thrown_gadget",
      () -> net.minecraft.world.entity.EntityType.Builder.of(ThrownGadgetEntity::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .build("thrown_gadget")
   );
   public static final DeferredItem<BulletItem> BULLET = item("bullet", BulletItem::new);
   public static final DeferredItem<AmmoBagItem> AMMO_BAG = item("ammo_bag", AmmoBagItem::new);
   public static final DeferredBlock<BulletPressBlock> BULLET_PRESS = block(
      "bullet_press", () -> new BulletPressBlock(metal(10.0F, 100.0F, MapColor.METAL).noOcclusion())
   );
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BulletPressBlockEntity>> BULLET_PRESS_BE = BLOCK_ENTITIES.register(
      "bullet_press",
      () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(BulletPressBlockEntity::new, new Block[]{(Block)BULLET_PRESS.get()}).build(null)
   );
   public static final DeferredHolder<MenuType<?>, MenuType<BulletPressMenu>> BULLET_PRESS_MENU = MENUS.register(
      "bullet_press", () -> new MenuType(BulletPressMenu::new, FeatureFlags.DEFAULT_FLAGS)
   );
   public static final DeferredHolder<MenuType<?>, MenuType<AmmoBagMenu>> AMMO_BAG_MENU = MENUS.register(
      "ammo_bag", () -> IMenuTypeExtension.create((id, inv, buf) -> new AmmoBagMenu(id, inv, buf.readVarInt()))
   );
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuitFabricatorBlockEntity>> SUIT_FABRICATOR_BE = BLOCK_ENTITIES.register(
      "suit_fabricator",
      () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(
               SuitFabricatorBlockEntity::new, new Block[]{(Block)SUIT_FABRICATOR.get(), (Block)COSMIC_SUIT_FABRICATOR.get()}
            )
            .build(null)
   );
   public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloySmelteryBlockEntity>> ALLOY_SMELTERY_BE = BLOCK_ENTITIES.register(
      "alloy_smeltery",
      () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(AlloySmelteryBlockEntity::new, new Block[]{(Block)ALLOY_SMELTERY.get()})
            .build(null)
   );
   public static final DeferredHolder<MenuType<?>, MenuType<SuitFabricatorMenu>> SUIT_FABRICATOR_MENU = MENUS.register(
      "suit_fabricator", () -> IMenuTypeExtension.create(SuitFabricatorMenu::new)
   );
   public static final DeferredHolder<MenuType<?>, MenuType<AlloySmelteryMenu>> ALLOY_SMELTERY_MENU = MENUS.register(
      "alloy_smeltery", () -> new MenuType(AlloySmelteryMenu::new, FeatureFlags.DEFAULT_FLAGS)
   );
   public static final DeferredHolder<Feature<?>, TutridiumFeature> TUTRIDIUM_FEATURE = FEATURES.register(
      "tutridium", () -> new TutridiumFeature(NoneFeatureConfiguration.CODEC)
   );
   public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<SuitDriveDyeRecipe>> DRIVE_DYE = RECIPES.register(
      "suit_drive_dye", () -> new SimpleCraftingRecipeSerializer(SuitDriveDyeRecipe::new)
   );
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register(
      "fisk",
      () -> CreativeModeTab.builder()
            .title(Component.literal("FiskCompat - Fisk"))
            .icon(() -> new ItemStack((ItemLike)SUIT_CORE.get()))
            .displayItems(
               (params, output) -> {
                  for (Supplier<? extends Item> s : TAB_ORDER) {
                     if (s.get() == SUIT_DATA_DRIVE.get()) {
                        for (int i = 0; i < 16; i++) {
                           output.accept(SuitDriveItem.withColor(new ItemStack((ItemLike)s.get()), i));
                        }
                     } else {
                        output.accept((ItemLike)s.get());
                        if (s.get() instanceof Weapons.DualOptional) {
                           output.accept(Weapons.makeDual(new ItemStack((ItemLike)s.get())));
                        }

                        if (s.get() == TRICK_ARROW_ITEM.get()) {
                           for (ArrowType t : ArrowType.values()) {
                              if (t != ArrowType.NORMAL) {
                                 ItemStack a = TrickArrowItem.make(s.get(), t, 1);
                                 if (t == ArrowType.VIAL) {
                                    ItemStack pot = PotionContents.createItemStack(net.minecraft.world.item.Items.SPLASH_POTION, Potions.HEALING);
                                    TrickArrowItem.setAttached(a, pot, params.holders());
                                 }

                                 if (t == ArrowType.FIREWORK) {
                                    ItemStack fw = new ItemStack(net.minecraft.world.item.Items.FIREWORK_ROCKET);
                                    fw.set(
                                       DataComponents.FIREWORKS,
                                       new Fireworks(
                                          3, List.of(new FireworkExplosion(Shape.SMALL_BALL, IntList.of(15790320, 11743532), IntList.of(), false, false))
                                       )
                                    );
                                    TrickArrowItem.setAttached(a, fw, params.holders());
                                 }

                                 output.accept(a);
                              }
                           }
                        }

                        if (s.get() == BULLET.get()) {
                           for (Bullets.Tip tx : Bullets.TIPS) {
                              if (tx.id() != 0) {
                                 output.accept(Bullets.create(Bullets.hash(tx.id(), 0, 0), 1));
                              }
                           }
                        }

                        if (s.get() == QUIVER.get()) {
                           output.accept(Weapons.setFlag(new ItemStack((ItemLike)s.get()), "Auto", true));
                        }

                        if (s.get() == CAPTAIN_AMERICAS_SHIELD.get()) {
                           output.accept(Weapons.setFlag(new ItemStack((ItemLike)s.get()), "Electromagnetic", true));
                        }
                     }
                  }
               }
            )
            .build()
   );

   private FiskContent() {
   }

   private static net.minecraft.world.level.block.state.BlockBehaviour.Properties stone(float hardness, float resistance) {
      return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
         .mapColor(MapColor.STONE)
         .strength(hardness, resistance)
         .requiresCorrectToolForDrops()
         .sound(SoundType.STONE);
   }

   private static net.minecraft.world.level.block.state.BlockBehaviour.Properties metal(float hardness, float resistance, MapColor color) {
      return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
         .mapColor(color)
         .strength(hardness, resistance)
         .requiresCorrectToolForDrops()
         .sound(SoundType.METAL);
   }

   private static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> sup) {
      DeferredBlock<B> b = BLOCKS.register(name, sup);
      DeferredItem<BlockItem> i = ITEMS.registerSimpleBlockItem(b);
      TAB_ORDER.add(i);
      return b;
   }

   public static void addToTab(Supplier<? extends Item> item) {
      TAB_ORDER.add(item);
   }

   private static DeferredItem<Item> item(String name) {
      return item(name, () -> new Item(new Properties()));
   }

   private static <I extends Item> DeferredItem<I> item(String name, Supplier<I> sup) {
      DeferredItem<I> i = ITEMS.register(name, sup);
      TAB_ORDER.add(i);
      return i;
   }

   public static void register(IEventBus bus) {
      BLOCKS.register(bus);
      ITEMS.register(bus);
      BLOCK_ENTITIES.register(bus);
      MENUS.register(bus);
      FEATURES.register(bus);
      RECIPES.register(bus);
      ENTITIES.register(bus);
      TABS.register(bus);
      bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> e.put((EntityType)CREETLE.get(), CreetleEntity.createAttributes().build()));
      bus.addListener(
         (net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(
               (EntityType)CREETLE.get(), SpawnPlacementTypes.ON_GROUND, Types.MOTION_BLOCKING_NO_LEAVES, CreetleEntity::checkSpawn, Operation.REPLACE
            )
      );
   }
}
