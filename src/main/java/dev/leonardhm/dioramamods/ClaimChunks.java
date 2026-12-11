package dev.leonardhm.dioramamods;

import dev.diorama.Claims;
import dev.diorama.Facing;
import dev.diorama.MapSession;
import dev.diorama.Projection;
import dev.diorama.bake.BlockLooks;
import dev.diorama.bake.MapPick;
import dev.diorama.bake.TileKey;
import dev.diorama.bake.TileSpots;
import dev.diorama.render.MapViewport;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Picking chunks on Diorama's full map, the menu entries for them and the drag selection. Client thread. */
public final class ClaimChunks {
	/** The most chunks one drag may hold. */
	public static final long MAX_AREA = 1024;
	private static final int USUAL_GROUND_Y = 64;

	/** Where the right-click menu was opened. */
	public static double menuX;
	public static double menuY;
	/** The chunk a right-drag started at and where it is now, or null. */
	public static int @Nullable [] dragStart;
	public static int @Nullable [] dragEnd;

	private ClaimChunks() {
	}

	public static void reset() {
		dragStart = null;
		dragEnd = null;
	}

	private static int projectionY(int layer) {
		if (layer != TileKey.SURFACE) {
			return layer;
		}
		if (Cfg.get().claimsStyle != Cfg.ClaimsStyle.SURFACE) {
			return USUAL_GROUND_Y;
		}
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getBlockY() : USUAL_GROUND_Y;
	}

	/** The chunk under a screen point, the way the claims on the map are drawn; null if the view isn't known. */
	public static int @Nullable [] chunkAt(MapViewport.@Nullable View view, int layer, double screenX, double screenY) {
		if (view == null) {
			return null;
		}
		double u = view.centerU() + (screenX - view.x() - view.width() / 2.0) / view.zoom();
		double v = view.centerV() + (screenY - view.y() - view.height() / 2.0) / view.zoom();
		// In the surface style the claims follow the ground, so pick the ground block under the cursor.
		if (layer == TileKey.SURFACE && Cfg.get().claimsStyle == Cfg.ClaimsStyle.SURFACE) {
			try {
				MapSession session = MapSession.get();
				BlockLooks looks = BlockLooks.get();
				if (session != null && looks != null) {
					double rowV = TileSpots.rowMiddle(v);
					TileKey tile = new TileKey(layer, (int) Math.floor(u / Projection.TILE_UNITS), (int) Math.floor(rowV / Projection.TILE_UNITS));
					MapPick pick = new MapPick(session.map(), looks, tile, session.map().fogOfWar());
					if (pick.pick(u, rowV) == MapPick.FOUND) {
						BlockPos pos = Projection.facing().worldPos(new BlockPos((int) Math.floor(u), pick.y, pick.z));
						return new int[] {pos.getX() >> 4, pos.getZ() >> 4};
					}
				}
			} catch (RuntimeException | LinkageError e) {
				DioramaModsMod.LOGGER.debug("Couldn't pick the ground; using the flat map", e);
			}
		}
		int y = projectionY(layer);
		double z = Projection.zAt(v, y);
		Facing facing = Projection.facing();
		return new int[] {(int) Math.floor(facing.worldX(u, z)) >> 4, (int) Math.floor(facing.worldZ(u, z)) >> 4};
	}

	public static long count(int[] a, int[] b) {
		return (Math.abs((long) a[0] - b[0]) + 1) * (Math.abs((long) a[1] - b[1]) + 1);
	}

	public static List<int[]> rect(int[] a, int[] b) {
		List<int[]> out = new ArrayList<>((int) count(a, b));
		for (int x = Math.min(a[0], b[0]); x <= Math.max(a[0], b[0]); x++) {
			for (int z = Math.min(a[1], b[1]); z <= Math.max(a[1], b[1]); z++) {
				out.add(new int[] {x, z});
			}
		}
		return out;
	}

	/** Menu entries for one or more chunks, as Diorama's own menu items; empty without FTB Chunks. */
	public static List<Object> items(List<int[]> chunks) {
		Minecraft mc = Minecraft.getInstance();
		List<Object> items = new ArrayList<>();
		if (mc.level == null || chunks.isEmpty() || !Ftb.available()) {
			return items;
		}
		try {
			boolean unclaimed = false;
			boolean claimed = false;
			boolean forced = false;
			boolean notForced = false;
			for (int[] xz : chunks) {
				Claims.Claim claim = Dio.claim(mc.level.dimension(), xz[0], xz[1]);
				if (claim == null) {
					unclaimed = true;
				} else {
					claimed = true;
					if (claim.forceLoaded()) {
						forced = true;
					} else {
						notForced = true;
					}
				}
			}
			List<int[]> copy = new ArrayList<>(chunks);
			items.add(chunks.size() > 1
				? Dio.info(Component.translatable("diorama_mods.menu.chunks", chunks.size()))
				: Dio.info(Component.translatable("diorama_mods.menu.chunk", chunks.get(0)[0], chunks.get(0)[1])));
			if (unclaimed) {
				items.add(Dio.action(Component.translatable("diorama_mods.menu.claim"), () -> Ftb.request(Ftb.Action.CLAIM, copy)));
			}
			if (claimed) {
				items.add(Dio.action(Component.translatable("diorama_mods.menu.unclaim"), () -> Ftb.request(Ftb.Action.UNCLAIM, copy)));
			}
			if (notForced) {
				items.add(Dio.action(Component.translatable("diorama_mods.menu.forceload"), () -> Ftb.request(Ftb.Action.LOAD, copy)));
			}
			if (forced) {
				items.add(Dio.action(Component.translatable("diorama_mods.menu.unforceload"), () -> Ftb.request(Ftb.Action.UNLOAD, copy)));
			}
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			DioramaModsMod.LOGGER.warn("Couldn't build the chunk menu", e);
			items.clear();
		}
		return items.size() <= 1 ? new ArrayList<>() : items;
	}

	/** Highlights the chunks of the right-drag. */
	public static void drawSelection(GuiGraphics graphics, MapViewport.View view, int layer) {
		int[] a = dragStart;
		int[] b = dragEnd;
		if (a == null || b == null) {
			return;
		}
		int x0 = Math.min(a[0], b[0]);
		int x1 = Math.max(a[0], b[0]);
		int z0 = Math.min(a[1], b[1]);
		int z1 = Math.max(a[1], b[1]);
		int y = projectionY(layer);
		double[][] corners = {{x0 * 16.0, z0 * 16.0}, {(x1 + 1) * 16.0, z0 * 16.0}, {(x1 + 1) * 16.0, (z1 + 1) * 16.0}, {x0 * 16.0, (z1 + 1) * 16.0}};
		float minX = Float.POSITIVE_INFINITY;
		float minY = Float.POSITIVE_INFINITY;
		float maxX = Float.NEGATIVE_INFINITY;
		float maxY = Float.NEGATIVE_INFINITY;
		for (double[] c : corners) {
			float sx = view.screenX(Projection.u(c[0], c[1]));
			float sy = view.screenY(Projection.v(c[0], y, c[1]));
			minX = Math.min(minX, sx);
			minY = Math.min(minY, sy);
			maxX = Math.max(maxX, sx);
			maxY = Math.max(maxY, sy);
		}
		int left = (int) Math.floor(minX);
		int top = (int) Math.floor(minY);
		int right = (int) Math.ceil(maxX);
		int bottom = (int) Math.ceil(maxY);
		graphics.fill(left, top, right, bottom, 0x55FFFFFF);
		graphics.fill(left, top, right, top + 1, 0xFFFFFFFF);
		graphics.fill(left, bottom - 1, right, bottom, 0xFFFFFFFF);
		graphics.fill(left, top, left + 1, bottom, 0xFFFFFFFF);
		graphics.fill(right - 1, top, right, bottom, 0xFFFFFFFF);
	}
}
