package com.hendrilillo.fiskcompat.client.packs;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(
   value = "fiskcompat",
   dist = {Dist.CLIENT}
)
public final class PacksClientMod {
   public PacksClientMod(ModContainer container) {
      container.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory)(c, parent) -> new HeroPacksScreen(parent));
   }
}
