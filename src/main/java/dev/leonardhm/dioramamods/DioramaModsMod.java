package dev.leonardhm.dioramamods;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/** Client-only. The work is done by the mixins; this adds the settings screen to the Mods list. */
@Mod("diorama_mods")
public final class DioramaModsMod {
	public static final Logger LOGGER = LogUtils.getLogger();

	public DioramaModsMod() {
		if (FMLEnvironment.dist != Dist.CLIENT) {
			return;
		}
		ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
			() -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new ModsConfigScreen(parent)));
		LOGGER.info("Diorama Mods loaded: claim styles, minimap lines, radar text size and FTB claiming on the map");
	}
}
