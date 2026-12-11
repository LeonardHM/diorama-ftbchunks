package dev.leonardhm.dioramamods;

import dev.diorama.Claims;
import dev.diorama.MinimapHud;
import dev.diorama.Settings;
import dev.diorama.render.TextSize;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/** The lines under the minimap as this addon makes and draws them, in place of Diorama's. Render thread. */
public final class InfoLines {
	private static final int INFO_COLOR = 0xFFFFFFFF;
	private static final int BED_TIME_COLOR = 0xFF9CC4FF;
	/** No swatch. Not -1, which is opaque white, a colour a clan can have. */
	private static final int NO_SWATCH = 0;

	/** One line. */
	public record Line(String text, int color, float scale, int swatch) {
	}

	private static List<Line> current = List.of();
	private static @Nullable Constructor<?> placeholder;
	private static boolean lookedUp;

	private InfoLines() {
	}

	/** The lines now, worked out by {@link #update} and drawn by {@link #draw}. */
	public static List<Line> current() {
		return current;
	}

	/** Diorama's own line type, so it can be told to draw nothing in the lines' place; null if it can't be made. */
	public static @Nullable Object blank() {
		if (!lookedUp) {
			lookedUp = true;
			try {
				placeholder = Class.forName("dev.diorama.MinimapHud$InfoLine").getDeclaredConstructor(String.class, int.class);
				placeholder.setAccessible(true);
			} catch (ReflectiveOperationException | RuntimeException e) {
				DioramaModsMod.LOGGER.warn("Couldn't find Diorama's info line type; minimap lines stay as Diorama draws them", e);
			}
		}
		try {
			return placeholder == null ? null : placeholder.newInstance("", INFO_COLOR);
		} catch (ReflectiveOperationException | RuntimeException e) {
			placeholder = null;
			return null;
		}
	}

	/** Works out this frame's lines. */
	public static void update(Settings settings, Entity viewer, Minecraft mc) {
		Cfg cfg = Cfg.get();
		BlockPos pos = viewer.blockPosition();
		Line coords = null;
		if (cfg.coordsSize > 0) {
			coords = new Line(pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), INFO_COLOR, TextSize.scale(cfg.coordsSize), NO_SWATCH);
		}
		Line biome = null;
		if (cfg.biomeSize > 0) {
			var key = mc.level.getBiome(pos).unwrapKey();
			if (key.isPresent()) {
				biome = new Line(Component.translatable(key.get().location().toLanguageKey("biome")).getString(), INFO_COLOR, TextSize.scale(cfg.biomeSize), NO_SWATCH);
			}
		}
		Line claim = null;
		if (cfg.claimSize > 0 && Claims.supported()) {
			Claims.Claim c = Dio.claim(mc.level.dimension(), pos.getX() >> 4, pos.getZ() >> 4);
			if (c != null) {
				String name = c.name() == null || c.name().isEmpty() ? Component.translatable("diorama_mods.minimap.claim_unknown").getString() : c.name();
				String text = c.forceLoaded()
					? Component.translatable("diorama_mods.minimap.claim_forceload", name).getString()
					: name;
				int argb = 0xFF000000 | (c.rgb() & 0xFFFFFF);
				boolean tinted = cfg.claimColor == Cfg.ClaimColor.TEXT || cfg.claimColor == Cfg.ClaimColor.BOTH;
				int color = tinted ? argb : (c.forceLoaded() ? 0xFF55FF55 : INFO_COLOR);
				int swatch = cfg.claimColor == Cfg.ClaimColor.ICON || cfg.claimColor == Cfg.ClaimColor.BOTH ? argb : NO_SWATCH;
				claim = new Line(text, color, TextSize.scale(cfg.claimSize), swatch);
			}
		}
		Line time = null;
		if (settings.gameTime != Settings.GameTime.OFF && cfg.timeSize > 0) {
			mc.level.updateSkyBrightness();
			time = new Line(MinimapHud.gameTime(settings.gameTime, mc.level.getDayTime()), mc.level.isDarkOutside() ? BED_TIME_COLOR : INFO_COLOR,
				TextSize.scale(cfg.timeSize), NO_SWATCH);
		}
		List<Line> ordered = new ArrayList<>(4);
		for (String kind : cfg.order) {
			Line line = switch (kind) {
				case "C" -> coords;
				case "B" -> biome;
				case "L" -> claim;
				case "T" -> time;
				default -> null;
			};
			if (line != null) {
				ordered.add(line);
			}
		}
		current = ordered;
	}

	/** The height all the lines take together, in GUI pixels. */
	public static int height() {
		int height = 0;
		for (Line line : current) {
			height += (int) Math.ceil(10 * line.scale());
		}
		return height;
	}

	/** Draws the lines under a minimap at {@code x}, {@code y}, {@code size} wide. */
	public static void draw(GuiGraphics graphics, int x, int y, int size) {
		if (current.isEmpty()) {
			return;
		}
		Font font = Minecraft.getInstance().font;
		Cfg.Align align = Cfg.get().textAlign;
		if (align == Cfg.Align.AUTO) {
			// Follows the corner the minimap is in.
			double middle = x + size / 2.0;
			align = middle < graphics.guiWidth() / 3.0 ? Cfg.Align.LEFT : middle > graphics.guiWidth() * 2 / 3.0 ? Cfg.Align.RIGHT : Cfg.Align.CENTER;
		}
		float textY = y + size + 4;
		for (Line line : current) {
			float scale = line.scale();
			boolean swatch = line.swatch() != NO_SWATCH;
			int gap = swatch ? 10 : 0;
			float w = (font.width(line.text()) + gap) * scale;
			float tx = align == Cfg.Align.LEFT ? x : align == Cfg.Align.RIGHT ? x + size - w : x + (float) Math.floor((size - w) / 2);
			tx = TextSize.snap(Math.max(1, Math.min(tx, graphics.guiWidth() - 1 - w)));
			graphics.pose().pushPose();
			graphics.pose().translate(tx, textY, 0);
			graphics.pose().scale(scale, scale, 1);
			if (swatch) {
				graphics.fill(0, 0, 7, 7, 0xFF000000);
				graphics.fill(1, 1, 6, 6, line.swatch());
			}
			graphics.drawString(font, line.text(), gap, 0, line.color(), true);
			graphics.pose().popPose();
			textY += 10 * scale;
		}
	}
}
