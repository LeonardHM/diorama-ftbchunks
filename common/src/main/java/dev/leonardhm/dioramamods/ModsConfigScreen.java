package dev.leonardhm.dioramamods;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** The addon's settings, opened from the Mods list. */
public final class ModsConfigScreen extends Screen {
	private static final int[] SIZES = {0, 50, 75, 100, 125, 150, 200, 300};

	private final @Nullable Screen parent;

	public ModsConfigScreen(@Nullable Screen parent) {
		super(Component.translatable("diorama_mods.config.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		Cfg cfg = Cfg.get();
		int colWidth = 150;
		int left = this.width / 2 - colWidth - 5;
		int right = this.width / 2 + 5;
		int y = 36;
		this.cycle(left, y, colWidth, "claim_style", Cfg.ClaimsStyle.values(), () -> cfg.claimsStyle, v -> cfg.claimsStyle = v);
		this.cycle(right, y, colWidth, "claim_color", Cfg.ClaimColor.values(), () -> cfg.claimColor, v -> cfg.claimColor = v);
		y += 24;
		this.size(left, y, colWidth, "coords_size", () -> cfg.coordsSize, v -> cfg.coordsSize = v);
		this.size(right, y, colWidth, "biome_size", () -> cfg.biomeSize, v -> cfg.biomeSize = v);
		y += 24;
		this.size(left, y, colWidth, "claim_size", () -> cfg.claimSize, v -> cfg.claimSize = v);
		this.size(right, y, colWidth, "time_size", () -> cfg.timeSize, v -> cfg.timeSize = v);
		y += 24;
		this.cycle(left, y, colWidth, "text_align", Cfg.Align.values(), () -> cfg.textAlign, v -> cfg.textAlign = v);
		this.size(right, y, colWidth, "radar_size", () -> cfg.radarTextSize, v -> cfg.radarTextSize = v);
		y += 30;
		for (int i = 0; i < cfg.order.size(); i++) {
			int index = i;
			String kind = cfg.order.get(i);
			Component name = Component.translatable("diorama_mods.line." + kind);
			this.addRenderableWidget(Button.builder(Component.literal(name.getString()), b -> { }).bounds(left, y, colWidth - 50, 20).build()).active = false;
			this.addRenderableWidget(Button.builder(Component.literal("▲"), b -> this.move(index, -1)).bounds(left + colWidth - 46, y, 22, 20).build())
				.active = index > 0;
			this.addRenderableWidget(Button.builder(Component.literal("▼"), b -> this.move(index, 1)).bounds(left + colWidth - 22, y, 22, 20).build())
				.active = index < cfg.order.size() - 1;
			y += 22;
		}
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
	}

	private void move(int index, int by) {
		List<String> order = Cfg.get().order;
		String kind = order.remove(index);
		order.add(index + by, kind);
		Cfg.save();
		this.rebuildWidgets();
	}

	private <E extends Enum<E>> void cycle(int x, int y, int width, String key, E[] values, Supplier<E> get, Consumer<E> set) {
		Button[] self = new Button[1];
		self[0] = Button.builder(this.label(key, Component.translatable("diorama_mods.config." + key + "." + get.get().name().toLowerCase())), b -> {
			E next = values[(get.get().ordinal() + 1) % values.length];
			set.accept(next);
			Cfg.save();
			self[0].setMessage(this.label(key, Component.translatable("diorama_mods.config." + key + "." + next.name().toLowerCase())));
		}).bounds(x, y, width, 20).build();
		this.addRenderableWidget(self[0]);
	}

	private void size(int x, int y, int width, String key, Supplier<Integer> get, Consumer<Integer> set) {
		Button[] self = new Button[1];
		self[0] = Button.builder(this.label(key, sizeText(get.get())), b -> {
			int now = get.get();
			int next = SIZES[0];
			for (int i = 0; i < SIZES.length; i++) {
				if (SIZES[i] > now) {
					next = SIZES[i];
					break;
				}
			}
			set.accept(next);
			Cfg.save();
			self[0].setMessage(this.label(key, sizeText(next)));
		}).bounds(x, y, width, 20).build();
		this.addRenderableWidget(self[0]);
	}

	private static Component sizeText(int percent) {
		return percent == 0 ? Component.translatable("diorama_mods.config.off") : Component.literal(percent + "%");
	}

	private Component label(String key, Component value) {
		return Component.translatable("diorama_mods.config." + key).append(": ").append(value);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, this.width, this.height, 0xD0101010);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 14, 0xFFFFFF);
		graphics.drawString(this.font, Component.translatable("diorama_mods.config.order"), this.width / 2 - 155, 128, 0xAAAAAA);
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public void onClose() {
		Cfg.save();
		this.minecraft.setScreen(this.parent);
	}
}
