package dev.leonardhm.dioramamods;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.fml.loading.FMLPaths;

/** This addon's own settings, kept in config/diorama-mods.json (Diorama's settings file is untouched). */
public final class Cfg {
	public enum ClaimsStyle {
		SURFACE, OUTLINE, WALLS
	}

	public enum ClaimColor {
		ICON, TEXT, BOTH, NONE
	}

	public enum Align {
		AUTO, LEFT, CENTER, RIGHT
	}

	public ClaimsStyle claimsStyle = ClaimsStyle.SURFACE;
	public ClaimColor claimColor = ClaimColor.BOTH;
	public Align textAlign = Align.AUTO;
	/** Sizes of the lines under the minimap in percent; 0 hides the line. */
	public int coordsSize = 100;
	public int biomeSize = 100;
	public int claimSize = 100;
	public int timeSize = 100;
	/** Size of the names on the minimap's radar in percent; 0 leaves Diorama's own size. */
	public int radarTextSize = 0;
	/** Order of the lines: C coordinates, B biome, L claim, T time. */
	public List<String> order = new ArrayList<>(List.of("C", "B", "L", "T"));

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Cfg instance;

	public static Cfg get() {
		if (instance == null) {
			instance = load();
		}
		return instance;
	}

	private static Path file() {
		return FMLPaths.CONFIGDIR.get().resolve("diorama-mods.json");
	}

	private static Cfg load() {
		Path file = file();
		Cfg loaded = null;
		if (Files.exists(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				loaded = GSON.fromJson(reader, Cfg.class);
			} catch (IOException | RuntimeException e) {
				DioramaModsMod.LOGGER.warn("Couldn't read {}; using the defaults", file, e);
			}
		}
		if (loaded == null) {
			loaded = new Cfg();
		}
		loaded.fix();
		return loaded;
	}

	private void fix() {
		if (this.claimsStyle == null) {
			this.claimsStyle = ClaimsStyle.SURFACE;
		}
		if (this.claimColor == null) {
			this.claimColor = ClaimColor.BOTH;
		}
		if (this.textAlign == null) {
			this.textAlign = Align.AUTO;
		}
		this.coordsSize = size(this.coordsSize);
		this.biomeSize = size(this.biomeSize);
		this.claimSize = size(this.claimSize);
		this.timeSize = size(this.timeSize);
		this.radarTextSize = size(this.radarTextSize);
		List<String> fixed = new ArrayList<>();
		if (this.order != null) {
			for (String kind : this.order) {
				if (List.of("C", "B", "L", "T").contains(kind) && !fixed.contains(kind)) {
					fixed.add(kind);
				}
			}
		}
		for (String kind : List.of("C", "B", "L", "T")) {
			if (!fixed.contains(kind)) {
				fixed.add(kind);
			}
		}
		this.order = fixed;
	}

	private static int size(int percent) {
		return percent <= 0 ? 0 : Math.max(50, Math.min(300, percent));
	}

	public static void save() {
		try (Writer writer = Files.newBufferedWriter(file())) {
			GSON.toJson(get(), writer);
		} catch (IOException e) {
			DioramaModsMod.LOGGER.warn("Couldn't save the settings", e);
		}
	}
}
