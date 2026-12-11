package dev.leonardhm.dioramamods;

import dev.diorama.Claims;
import dev.diorama.Facing;
import dev.diorama.Projection;
import dev.diorama.bake.TileKey;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * Chunk-aligned claim overlay: each pixel maps to a world chunk at a fixed height, so the borders
 * stay square on the tilted map instead of following building faces, and caves show them too.
 */
public final class FlatPaint {
	private static final int FILL_ALPHA = 0x33;
	private static final int FORCE_LOADED_ALPHA = 0x52;
	private static final int EDGE_ALPHA = 0xCC;

	private FlatPaint() {
	}

	/** ABGR pixels for a tile, or null if no claim shows on it. */
	public static int @Nullable [] paint(TileKey key, Claims.Snapshot claims, Cfg.ClaimsStyle style) {
		int fillAlpha = style == Cfg.ClaimsStyle.OUTLINE ? 0 : (style == Cfg.ClaimsStyle.WALLS ? 0x28 : FILL_ALPHA);
		int edgeAlpha = style == Cfg.ClaimsStyle.WALLS ? 0xEE : EDGE_ALPHA;
		int edge = style == Cfg.ClaimsStyle.WALLS ? 3 : 2;
		int size = Projection.TILE_PIXELS;
		Facing facing = Projection.facing();
		int y = key.isCave() ? key.layer() : 64;
		int[] ids = new int[size * size];
		List<Claims.Claim> owners = new ArrayList<>();
		owners.add(null);
		Map<Claims.Claim, Integer> idOf = new HashMap<>();
		boolean any = false;
		for (int py = 0; py < size; py++) {
			for (int px = 0; px < size; px++) {
				double u = key.minU() + (px + 0.5) * key.units() / size;
				double v = key.minV() + (py + 0.5) * key.units() / size;
				double wz = Projection.zAt(v, y);
				int cx = (int) Math.floor(facing.worldX(u, wz)) >> 4;
				int cz = (int) Math.floor(facing.worldZ(u, wz)) >> 4;
				Claims.Claim claim = claims.at(cx, cz);
				int id = 0;
				if (claim != null) {
					any = true;
					Integer existing = idOf.get(claim);
					if (existing == null) {
						id = owners.size();
						owners.add(claim);
						idOf.put(claim, id);
					} else {
						id = existing;
					}
				}
				ids[py * size + px] = id;
			}
		}
		if (!any) {
			return null;
		}
		int[] fill = new int[owners.size()];
		int[] forceFill = new int[owners.size()];
		int[] line = new int[owners.size()];
		boolean[] isForce = new boolean[owners.size()];
		// An outline is only the border: force-loaded ground gets no checker inside it.
		int checkerAlpha = style == Cfg.ClaimsStyle.OUTLINE ? 0 : 0x78;
		for (int id = 1; id < owners.size(); id++) {
			Claims.Claim claim = owners.get(id);
			isForce[id] = claim.forceLoaded();
			fill[id] = abgr(fillAlpha, claim.rgb());
			forceFill[id] = abgr(checkerAlpha, darken(claim.rgb()));
			line[id] = abgr(edgeAlpha, claim.rgb());
		}
		int[] pixels = new int[size * size];
		for (int py = 0; py < size; py++) {
			for (int px = 0; px < size; px++) {
				int i = py * size + px;
				int id = ids[i];
				if (id == 0) {
					continue;
				}
				boolean border = false;
				for (int d = 1; d <= edge && !border; d++) {
					if (px - d < 0 || ids[py * size + px - d] != id
						|| px + d >= size || ids[py * size + px + d] != id
						|| py - d < 0 || ids[(py - d) * size + px] != id
						|| py + d >= size || ids[(py + d) * size + px] != id) {
						border = true;
					}
				}
				if (border) {
					pixels[i] = line[id];
				} else if (isForce[id] && (((px >> 1) + (py >> 1)) & 1) == 0) {
					pixels[i] = forceFill[id];
				} else {
					pixels[i] = fill[id];
				}
			}
		}
		return pixels;
	}

	private static int darken(int rgb) {
		int r = Math.max(0, (int) Math.round(((rgb >> 16) & 0xFF) * 0.85));
		int g = Math.max(0, (int) Math.round(((rgb >> 8) & 0xFF) * 0.85));
		int b = Math.max(0, (int) Math.round((rgb & 0xFF) * 0.85));
		return (r << 16) | (g << 8) | b;
	}

	private static int abgr(int alpha, int rgb) {
		return alpha << 24 | (rgb & 0xFF) << 16 | (rgb & 0xFF00) | (rgb >> 16 & 0xFF);
	}
}
