package com.hendrilillo.fiskcompat;

import com.hendrilillo.fiskcompat.content.AutoFiskItems;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.data.DataVars;
import com.hendrilillo.fiskcompat.entity.ModEntities;
import com.hendrilillo.fiskcompat.fab.Fab;
import com.hendrilillo.fiskcompat.fab.FabRegistry;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.item.ModParticles;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.pack.PackLang;
import com.hendrilillo.fiskcompat.power.Attacks;
import com.hendrilillo.fiskcompat.power.Cosmic;
import com.hendrilillo.fiskcompat.power.PowerRegistry;
import com.hendrilillo.fiskcompat.power.Spells;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

@Mod("fiskcompat")
public class FiskCompat {
   public static final String MODID = "fiskcompat";
   public static final Logger LOGGER = LogUtils.getLogger();

   public FiskCompat(IEventBus modBus) {
      ModItems.register(modBus);
      FiskContent.register(modBus);
      Fab.register(modBus);
      ModEntities.register(modBus);
      ModParticles.register(modBus);
      Net.register(modBus);
      Attacks.register(modBus);
      Cosmic.init();
      Spells.register(modBus);
      reloadHeroPacks();
      // Sin el pack base de Fisk no hay trajes base ni modelos: si falta, se descarga solo y se vuelve a cargar
      if (com.hendrilillo.fiskcompat.pack.FiskBase.ensure(FMLPaths.GAMEDIR.get())) {
         reloadHeroPacks();
      }

      // Tus heropacks de siempre, si faltan y hay clave de CurseForge
      if (com.hendrilillo.fiskcompat.pack.MyPacks.ensure()) {
         reloadHeroPacks();
      }

      AutoFiskItems.register();
   }

   public static void reloadHeroPacks() {
      com.hendrilillo.fiskcompat.js.AutoFix.clear();
      com.hendrilillo.fiskcompat.js.ScriptGuard.reset();
      HeroPackManager.load(FMLPaths.GAMEDIR.get());
      DataVars.load();
      PackLang.clear();
      PowerRegistry.clear();
      ActiveHero.clearCache();
      HeroRegistry.loadAll();
      FabRegistry.clear();
      Fab.reset();
   }
}
