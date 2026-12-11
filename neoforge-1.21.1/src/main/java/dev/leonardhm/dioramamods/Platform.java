package dev.leonardhm.dioramamods;

import java.nio.file.Path;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

/** What differs between the loaders. This is NeoForge's. */
public final class Platform {
	private Platform() {
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static boolean isLoaded(String modId) {
		return ModList.get().isLoaded(modId);
	}
}
