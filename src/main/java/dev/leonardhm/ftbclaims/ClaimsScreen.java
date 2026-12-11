package dev.leonardhm.ftbclaims;

import dev.diorama.api.DioramaApi;
import dev.diorama.api.MapView;
import dev.diorama.api.ViewPlace;
import dev.diorama.api.WorldPos;
import dev.diorama.api.ScreenPos;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A full-screen claims screen drawn on Diorama's map ({@link MapView}): pick a tool, then drag over
 * the chunks. Left-drag selects, right-drag moves the map, the wheel zooms.
 */
public final class ClaimsScreen extends Screen {
	/** The most chunks one selection may hold. */
	private static final long MAX_CHUNKS = 1024;

	private enum Tool {
		CLAIM("claim", Ftb.Action.CLAIM, 0x6044DD44, 0xFF44DD44),
		UNCLAIM("unclaim", Ftb.Action.UNCLAIM, 0x60DD4444, 0xFFDD4444),
		LOAD("load", Ftb.Action.LOAD, 0x60DDBB33, 0xFFDDBB33),
		UNLOAD("unload", Ftb.Action.UNLOAD, 0x60AA66DD, 0xFFAA66DD);

		final String key;
		final Ftb.Action action;
		final int fill;
		final int edge;

		Tool(String key, Ftb.Action action, int fill, int edge) {
			this.key = key;
			this.action = action;
			this.fill = fill;
			this.edge = edge;
		}
	}

	private @Nullable MapView view;
	private double centerX;
	private double centerY;
	private double centerZ;
	private double zoom = ViewPlace.DEFAULT_ZOOM;
	private Tool tool = Tool.CLAIM;
	private final List<Button> toolButtons = new ArrayList<>();
	private boolean panning;
	private int @Nullable [] selectFrom;
	private int @Nullable [] selectTo;

	public ClaimsScreen() {
		super(Component.translatable("diorama_ftb_claims.title"));
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			this.centerX = mc.player.getX();
			this.centerY = mc.player.getY();
			this.centerZ = mc.player.getZ();
		}
	}

	@Override
	protected void init() {
		DioramaApi api = ClaimsAddon.api();
		if (api != null && (this.view == null || !this.view.isOpen())) {
			try {
				this.view = api.openView(EnumSet.of(MapView.Part.PLAYER, MapView.Part.WAYPOINTS));
			} catch (RuntimeException e) {
				ClaimsMod.LOGGER.warn("Couldn't open a map view", e);
				this.view = null;
			}
		}
		this.toolButtons.clear();
		int x = 4;
		for (Tool t : Tool.values()) {
			Component name = Component.translatable("diorama_ftb_claims.tool." + t.key);
			int w = this.font.width(name) + 16;
			Button button = Button.builder(name, b -> {
				this.tool = t;
				this.refreshButtons();
			}).bounds(x, 4, w, 20).build();
			this.addRenderableWidget(button);
			this.toolButtons.add(button);
			x += w + 4;
		}
		this.refreshButtons();
	}

	private void refreshButtons() {
		Tool[] tools = Tool.values();
		for (int i = 0; i < tools.length; i++) {
			Component name = Component.translatable("diorama_ftb_claims.tool." + tools[i].key);
			this.toolButtons.get(i).setMessage(tools[i] == this.tool ? name.copy().withStyle(ChatFormatting.YELLOW) : name);
		}
	}

	@Override
	public void removed() {
		if (this.view != null) {
			this.view.close();
			this.view = null;
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private ViewPlace place() {
		return ViewPlace.builder(0, 0, Math.max(1, this.width), Math.max(1, this.height))
			.center(this.centerX, this.centerY, this.centerZ)
			.zoom(this.zoom)
			.build();
	}

	/** The height chunks are picked at: the player's, so what's selected is what's drawn there. */
	private double groundY() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null ? mc.player.getBlockY() : this.centerY;
	}

	private int @Nullable [] chunkAt(double screenX, double screenY) {
		if (this.view == null || !this.view.isOpen()) {
			return null;
		}
		WorldPos at = this.view.worldAt(this.place(), screenX, screenY, this.groundY());
		if (at == null || !Double.isFinite(at.x()) || !Double.isFinite(at.z())) {
			return null;
		}
		return new int[] {(int) Math.floor(at.x()) >> 4, (int) Math.floor(at.z()) >> 4};
	}

	private static long count(int[] a, int[] b) {
		return (Math.abs((long) a[0] - b[0]) + 1) * (Math.abs((long) a[1] - b[1]) + 1);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, this.width, this.height, 0xFF101010);
		boolean drawn = false;
		if (this.view != null && this.view.isOpen()) {
			drawn = this.view.render(g, this.place(), partialTick);
		}
		if (!drawn) {
			g.drawCenteredString(this.font, Component.translatable("diorama_ftb_claims.no_map"), this.width / 2, this.height / 2, 0xFFFFFF);
		} else {
			this.drawOverlay(g, mouseX, mouseY);
		}
		g.fill(0, 0, this.width, 28, 0x90000000);
		g.fill(0, this.height - 24, this.width, this.height, 0x90000000);
		g.drawString(this.font, Component.translatable("diorama_ftb_claims.hint"), 4, this.height - 20, 0xFFFFFF);
		g.drawString(this.font, Component.translatable("diorama_ftb_claims.claims_off"), 4, this.height - 10, 0xAAAAAA);
		if (!Ftb.available()) {
			g.drawString(this.font, Component.translatable("diorama_ftb_claims.no_ftb"), 4, 32, 0xFF5555);
		}
		super.render(g, mouseX, mouseY, partialTick);
	}

	private void drawOverlay(GuiGraphics g, int mouseX, int mouseY) {
		int[] from = this.selectFrom;
		int[] to = this.selectTo;
		if (from != null && to != null) {
			long n = count(from, to);
			int x0 = Math.min(from[0], to[0]);
			int x1 = Math.max(from[0], to[0]);
			int z0 = Math.min(from[1], to[1]);
			int z1 = Math.max(from[1], to[1]);
			boolean tooBig = n > MAX_CHUNKS;
			this.polygon(g, x0, z0, x1 + 1, z1 + 1, tooBig ? 0x60FF0000 : this.tool.fill, tooBig ? 0xFFFF0000 : this.tool.edge);
			Component text = tooBig
				? Component.translatable("diorama_ftb_claims.too_big", MAX_CHUNKS)
				: Component.translatable("diorama_ftb_claims.selection", n, x0, z0, x1, z1);
			g.drawString(this.font, text, 4, 32, tooBig ? 0xFF5555 : 0xFFFFFF);
			return;
		}
		int[] hover = this.panning ? null : this.chunkAt(mouseX, mouseY);
		if (hover != null && mouseY > 28 && mouseY < this.height - 24) {
			this.polygon(g, hover[0], hover[1], hover[0] + 1, hover[1] + 1, this.tool.fill, this.tool.edge);
			g.drawString(this.font, Component.translatable("diorama_ftb_claims.chunk", hover[0], hover[1]), 4, 32, 0xFFFFFF);
		}
	}

	/** A rectangle of chunks (corner chunks, the far one exclusive), drawn on the map's tilt. */
	private void polygon(GuiGraphics g, int cx0, int cz0, int cx1, int cz1, int fill, int edge) {
		if (this.view == null) {
			return;
		}
		ViewPlace place = this.place();
		double y = this.groundY();
		int[][] corners = {{cx0, cz0}, {cx1, cz0}, {cx1, cz1}, {cx0, cz1}};
		double[] xs = new double[4];
		double[] ys = new double[4];
		for (int i = 0; i < 4; i++) {
			ScreenPos p = this.view.project(place, corners[i][0] * 16.0, y, corners[i][1] * 16.0);
			if (p == null || !Double.isFinite(p.x()) || !Double.isFinite(p.y())) {
				return;
			}
			xs[i] = p.x();
			ys[i] = p.y();
		}
		int top = (int) Math.max(0, Math.floor(Math.min(Math.min(ys[0], ys[1]), Math.min(ys[2], ys[3]))));
		int bottom = (int) Math.min(this.height, Math.ceil(Math.max(Math.max(ys[0], ys[1]), Math.max(ys[2], ys[3]))));
		for (int row = top; row < bottom; row++) {
			double sy = row + 0.5;
			double lo = Double.POSITIVE_INFINITY;
			double hi = Double.NEGATIVE_INFINITY;
			for (int i = 0; i < 4; i++) {
				int j = (i + 1) % 4;
				if ((ys[i] <= sy && sy < ys[j]) || (ys[j] <= sy && sy < ys[i])) {
					double x = xs[i] + (sy - ys[i]) / (ys[j] - ys[i]) * (xs[j] - xs[i]);
					lo = Math.min(lo, x);
					hi = Math.max(hi, x);
				}
			}
			if (lo <= hi) {
				g.fill((int) Math.floor(lo), row, (int) Math.ceil(hi), row + 1, fill);
			}
		}
		for (int i = 0; i < 4; i++) {
			int j = (i + 1) % 4;
			this.line(g, xs[i], ys[i], xs[j], ys[j], edge);
		}
	}

	private void line(GuiGraphics g, double x0, double y0, double x1, double y1, int color) {
		int steps = (int) Math.min(4000, Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0))));
		for (int i = 0; i <= steps; i++) {
			double t = steps == 0 ? 0 : (double) i / steps;
			int x = (int) Math.round(x0 + (x1 - x0) * t);
			int y = (int) Math.round(y0 + (y1 - y0) * t);
			g.fill(x, y, x + 1, y + 1, color);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (super.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}
		if (mouseY <= 28 || mouseY >= this.height - 24) {
			return false;
		}
		if (button == 0) {
			int[] chunk = this.chunkAt(mouseX, mouseY);
			if (chunk != null) {
				this.selectFrom = chunk;
				this.selectTo = chunk;
			}
			return true;
		}
		if (button == 1 || button == 2) {
			this.panning = true;
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
		if (this.panning && this.view != null) {
			WorldPos moved = this.view.worldAt(this.place(), this.width / 2.0 - dx, this.height / 2.0 - dy, this.centerY);
			if (moved != null && Double.isFinite(moved.x()) && Double.isFinite(moved.z())) {
				this.centerX = moved.x();
				this.centerZ = moved.z();
			}
			return true;
		}
		if (button == 0 && this.selectFrom != null) {
			int[] chunk = this.chunkAt(mouseX, mouseY);
			if (chunk != null) {
				this.selectTo = chunk;
			}
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (button == 1 || button == 2) {
			this.panning = false;
		}
		if (button == 0 && this.selectFrom != null) {
			int[] from = this.selectFrom;
			int[] to = this.selectTo == null ? from : this.selectTo;
			this.selectFrom = null;
			this.selectTo = null;
			if (count(from, to) <= MAX_CHUNKS) {
				List<int[]> chunks = new ArrayList<>();
				for (int x = Math.min(from[0], to[0]); x <= Math.max(from[0], to[0]); x++) {
					for (int z = Math.min(from[1], to[1]); z <= Math.max(from[1], to[1]); z++) {
						chunks.add(new int[] {x, z});
					}
				}
				Ftb.request(this.tool.action, chunks);
			}
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		this.zoom = Math.max(0.05, Math.min(ViewPlace.MAX_ZOOM, this.zoom * (delta > 0 ? 1.2 : 1 / 1.2)));
		return true;
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode >= 49 && keyCode <= 52) {
			this.tool = Tool.values()[keyCode - 49];
			this.refreshButtons();
			return true;
		}
		if (ClaimsMod.openKey != null && ClaimsMod.openKey.matches(keyCode, scanCode)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
}
