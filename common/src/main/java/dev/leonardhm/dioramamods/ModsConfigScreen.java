package dev.leonardhm.dioramamods;

import dev.diorama.Claims;
import dev.diorama.MinimapHud;
import dev.diorama.Settings;
import dev.diorama.render.TextSize;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The "Extras": this addon's settings, like Diorama's own screen with the minimap on the right, so
 * every change shows on it as it is made. Opened from a button in Diorama's settings or the Mods list.
 */
public final class ModsConfigScreen extends Screen {
	private static final int ROW = 24;
	private static final int WIDTH = 200;
	private static final int PREVIEW_ROOM = 140;
	private final @Nullable Screen parent;
	private final MinimapHud preview = new MinimapHud();
	private final List<AbstractWidget> rows = new ArrayList<>();
	private final List<Integer> rowY = new ArrayList<>();
	private int side;
	private int top;
	private int bottom;
	private int contentHeight;
	private double scroll;

	public ModsConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("diorama_mods.config.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		Cfg cfg = Cfg.get();
		this.rows.clear();
		this.rowY.clear();
		this.side = Math.max(Math.min(300, this.width - PREVIEW_ROOM), Math.min(this.width, WIDTH + 30));
		this.top = 24;
		this.bottom = this.height - 32;
		int x = this.side / 2 - WIDTH / 2;
		int y = 0;
		boolean claims = Claims.supported();
		boolean time = Settings.get().gameTime != Settings.GameTime.OFF;
		if (claims) {
			this.add(this.cycle(x, "claim_style", Cfg.ClaimsStyle.values(), () -> cfg.claimsStyle, v -> cfg.claimsStyle = v), y);
			y += ROW;
			this.add(this.cycle(x, "claim_color", Cfg.ClaimColor.values(), () -> cfg.claimColor, v -> cfg.claimColor = v), y);
			y += ROW;
		}
		this.add(this.cycle(x, "text_align", Cfg.Align.values(), () -> cfg.textAlign, v -> cfg.textAlign = v), y);
		y += ROW;
		this.add(new SizeSlider(x, "coords_size", () -> cfg.coordsSize, v -> cfg.coordsSize = v), y);
		y += ROW;
		this.add(new SizeSlider(x, "biome_size", () -> cfg.biomeSize, v -> cfg.biomeSize = v), y);
		y += ROW;
		if (claims) {
			this.add(new SizeSlider(x, "claim_size", () -> cfg.claimSize, v -> cfg.claimSize = v), y);
			y += ROW;
		}
		// Not offered while Diorama's own Game time is Off: that line isn't shown then.
		if (time) {
			this.add(new SizeSlider(x, "time_size", () -> cfg.timeSize, v -> cfg.timeSize = v), y);
			y += ROW;
		}
		this.add(new SizeSlider(x, "radar_size", () -> cfg.radarTextSize, v -> cfg.radarTextSize = v), y);
		y += ROW;
		for (int i = 0; i < cfg.order.size(); i++) {
			String kind = cfg.order.get(i);
			if (("L".equals(kind) && !claims) || ("T".equals(kind) && !time)) {
				continue;
			}
			int previous = -1;
			for (int j = i - 1; j >= 0 && previous < 0; j--) {
				previous = this.shown(cfg.order.get(j), claims, time) ? j : -1;
			}
			int next = -1;
			for (int j = i + 1; j < cfg.order.size() && next < 0; j++) {
				next = this.shown(cfg.order.get(j), claims, time) ? j : -1;
			}
			int index = i;
			int up = previous;
			int down = next;
			Component name = Component.translatable("diorama_mods.line." + kind);
			Button label = Button.builder(Component.literal(name.getString()), b -> { }).bounds(x, 0, WIDTH - 48, 20).build();
			label.active = false;
			this.add(label, y);
			Button upButton = Button.builder(Component.literal("▲"), b -> this.swap(index, up)).bounds(x + WIDTH - 46, 0, 22, 20).build();
			upButton.active = up >= 0;
			this.add(upButton, y);
			Button downButton = Button.builder(Component.literal("▼"), b -> this.swap(index, down)).bounds(x + WIDTH - 22, 0, 22, 20).build();
			downButton.active = down >= 0;
			this.add(downButton, y);
			y += 22;
		}
		this.contentHeight = y;
		this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll()));
		this.layout();
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
			.bounds(this.side / 2 - WIDTH / 2, this.height - 26, WIDTH, 20).build());
	}

	private void add(AbstractWidget widget, int y) {
		this.rows.add(this.addWidget(widget));
		this.rowY.add(y);
	}

	private double maxScroll() {
		return Math.max(0, this.contentHeight - (this.bottom - this.top));
	}

	/** Puts every row where the scroll has it, and hides the ones not wholly in view. */
	private void layout() {
		for (int i = 0; i < this.rows.size(); i++) {
			AbstractWidget row = this.rows.get(i);
			int y = this.top + this.rowY.get(i) - (int) this.scroll;
			row.setY(y);
			row.visible = y >= this.top && y + row.getHeight() <= this.bottom;
		}
	}

	private boolean shown(String kind, boolean claims, boolean time) {
		return !(("L".equals(kind) && !claims) || ("T".equals(kind) && !time));
	}

	private void swap(int index, int other) {
		Collections.swap(Cfg.get().order, index, other);
		Cfg.save();
		this.rebuildWidgets();
	}

	private <E extends Enum<E>> AbstractWidget cycle(int x, String key, E[] values, Supplier<E> get, Consumer<E> set) {
		Button[] self = new Button[1];
		self[0] = Button.builder(this.label(key, Component.translatable("diorama_mods.config." + key + "." + get.get().name().toLowerCase())), b -> {
			E next = values[(get.get().ordinal() + 1) % values.length];
			set.accept(next);
			Cfg.save();
			self[0].setMessage(this.label(key, Component.translatable("diorama_mods.config." + key + "." + next.name().toLowerCase())));
		}).bounds(x, 0, WIDTH, 20).build();
		return self[0];
	}

	private Component label(String key, Component value) {
		return Component.translatable("diorama_mods.config." + key).append(": ").append(value);
	}

	static Component sizeText(int percent) {
		return percent == 0 ? Component.translatable("diorama_mods.config.off") : Component.literal(percent + "%");
	}

	/**
	 * A slider over Off and the sizes Diorama can really draw at this GUI scale, the same steps as
	 * its own sliders: text is drawn at whole screen pixels, so other percentages would look alike.
	 */
	private static final class SizeSlider extends AbstractSliderButton {
		private final String key;
		private final int[] sizes;
		private final IntSupplier get;
		private final IntConsumer set;

		SizeSlider(int x, String key, IntSupplier get, IntConsumer set) {
			this(x, key, withOff(TextSize.sizes()), get, set);
		}

		private SizeSlider(int x, String key, int[] sizes, IntSupplier get, IntConsumer set) {
			super(x, 0, WIDTH, 20, Component.empty(), nearest(sizes, get.getAsInt()) / (double) (sizes.length - 1));
			this.key = key;
			this.sizes = sizes;
			this.get = get;
			this.set = set;
			this.updateMessage();
		}

		private static int[] withOff(int[] sizes) {
			int[] out = new int[sizes.length + 1];
			System.arraycopy(sizes, 0, out, 1, sizes.length);
			return out;
		}

		private static int nearest(int[] sizes, int percent) {
			int best = 0;
			for (int i = 1; i < sizes.length; i++) {
				if (Math.abs(sizes[i] - percent) < Math.abs(sizes[best] - percent)) {
					best = i;
				}
			}
			return best;
		}

		private int index() {
			return (int) Math.round(this.value * (this.sizes.length - 1));
		}

		@Override
		protected void updateMessage() {
			if (this.key != null) {
				this.setMessage(Component.translatable("diorama_mods.config." + this.key).append(": ").append(sizeText(this.sizes[this.index()])));
			}
		}

		@Override
		protected void applyValue() {
			int index = this.index();
			// The handle jumps to the step it is on.
			this.value = index / (double) (this.sizes.length - 1);
			int percent = this.sizes[index];
			if (percent != this.get.getAsInt()) {
				this.set.accept(percent);
				Cfg.save();
			}
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, this.width, this.height, 0x80000000);
		// The preview, cut off at the settings' edge so a big minimap doesn't reach under them.
		graphics.enableScissor(this.side, 0, this.width, this.height);
		this.preview.preview(graphics, partialTick);
		graphics.disableScissor();
		graphics.fill(0, 0, this.side, this.height, 0xD0101010);
		graphics.drawCenteredString(this.font, this.title, this.side / 2, 8, 0xFFFFFF);
		for (AbstractWidget row : this.rows) {
			if (row.visible) {
				row.render(graphics, mouseX, mouseY, partialTick);
			}
		}
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	private boolean scrolled(double mouseX, double amount) {
		if (mouseX >= this.side || this.maxScroll() <= 0) {
			return false;
		}
		this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - amount * 12));
		this.layout();
		return true;
	}

	/** 1.20.1's wheel. */
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		return this.scrolled(mouseX, amount);
	}

	/** 1.21's wheel. */
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		return this.scrolled(mouseX, vertical);
	}

	@Override
	public void removed() {
		this.preview.close();
	}

	@Override
	public void onClose() {
		Cfg.save();
		this.minecraft.setScreen(this.parent);
	}
}
