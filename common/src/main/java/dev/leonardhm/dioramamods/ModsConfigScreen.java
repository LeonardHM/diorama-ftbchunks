package dev.leonardhm.dioramamods;

import dev.diorama.MinimapHud;
import java.util.ArrayList;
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
	/** Sizes run Off, then 50% to 300% in steps of 10: 26 steps above Off. */
	private static final int STEPS = 26;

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
		this.add(this.cycle(x, "claim_style", Cfg.ClaimsStyle.values(), () -> cfg.claimsStyle, v -> cfg.claimsStyle = v), y);
		y += ROW;
		this.add(this.cycle(x, "claim_color", Cfg.ClaimColor.values(), () -> cfg.claimColor, v -> cfg.claimColor = v), y);
		y += ROW;
		this.add(this.cycle(x, "text_align", Cfg.Align.values(), () -> cfg.textAlign, v -> cfg.textAlign = v), y);
		y += ROW;
		this.add(new SizeSlider(x, "coords_size", () -> cfg.coordsSize, v -> cfg.coordsSize = v), y);
		y += ROW;
		this.add(new SizeSlider(x, "biome_size", () -> cfg.biomeSize, v -> cfg.biomeSize = v), y);
		y += ROW;
		this.add(new SizeSlider(x, "claim_size", () -> cfg.claimSize, v -> cfg.claimSize = v), y);
		y += ROW;
		this.add(new SizeSlider(x, "time_size", () -> cfg.timeSize, v -> cfg.timeSize = v), y);
		y += ROW;
		this.add(new SizeSlider(x, "radar_size", () -> cfg.radarTextSize, v -> cfg.radarTextSize = v), y);
		y += ROW;
		for (int i = 0; i < cfg.order.size(); i++) {
			int index = i;
			Component name = Component.translatable("diorama_mods.line." + cfg.order.get(i));
			Button label = Button.builder(Component.literal(name.getString()), b -> { }).bounds(x, 0, WIDTH - 48, 20).build();
			label.active = false;
			this.add(label, y);
			Button up = Button.builder(Component.literal("▲"), b -> this.move(index, -1)).bounds(x + WIDTH - 46, 0, 22, 20).build();
			up.active = index > 0;
			this.add(up, y);
			Button down = Button.builder(Component.literal("▼"), b -> this.move(index, 1)).bounds(x + WIDTH - 22, 0, 22, 20).build();
			down.active = index < cfg.order.size() - 1;
			this.add(down, y);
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

	private void move(int index, int by) {
		List<String> order = Cfg.get().order;
		String kind = order.remove(index);
		order.add(index + by, kind);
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

	/** A slider over Off and 50% to 300%, saving as it moves. */
	private static final class SizeSlider extends AbstractSliderButton {
		private final String key;
		private final IntSupplier get;
		private final IntConsumer set;

		SizeSlider(int x, String key, IntSupplier get, IntConsumer set) {
			super(x, 0, WIDTH, 20, Component.empty(), toValue(get.getAsInt()));
			this.key = key;
			this.get = get;
			this.set = set;
			this.updateMessage();
		}

		private static double toValue(int percent) {
			if (percent <= 0) {
				return 0;
			}
			int step = Math.max(1, Math.min(STEPS, (percent - 40) / 10));
			return step / (double) STEPS;
		}

		private int percent() {
			int step = (int) Math.round(this.value * STEPS);
			return step == 0 ? 0 : 40 + 10 * step;
		}

		@Override
		protected void updateMessage() {
			if (this.key != null) {
				this.setMessage(Component.translatable("diorama_mods.config." + this.key).append(": ").append(sizeText(this.percent())));
			}
		}

		@Override
		protected void applyValue() {
			int percent = this.percent();
			if (percent != this.get.getAsInt()) {
				this.set.accept(percent);
				Cfg.save();
			}
		}
	}

	/**
	 * 1.21's Screen.render draws the blurred background itself, after everything else here,
	 * which would blur the whole screen. No @Override: 1.20.1 has no such method.
	 */
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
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
