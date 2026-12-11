package dev.leonardhm.dioramamods;

import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.slf4j.Logger;

/** Client-only. The work is done by the mixins; this adds the settings screen to the Mods list. */
@Mod("diorama_mods")
public final class DioramaModsMod {
	public static final Logger LOGGER = LogUtils.getLogger();

	public DioramaModsMod(ModContainer container) {
		if (FMLEnvironment.dist != Dist.CLIENT) {
			return;
		}
		container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new ModsConfigScreen(parent));
		LOGGER.info("Diorama Mods loaded: claim styles, minimap lines, radar text size and FTB claiming on the map");
	}
}
