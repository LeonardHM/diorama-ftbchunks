//? if <1.21 {
/*package dev.diorama;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

// 1.20.1's checkbox tells no one it changed: this one tells {@code changed}. A named class, not an
// anonymous one: its constructor's parameters are spelled out here, so they can't clash.
public final class LegacyCheckbox extends Checkbox {
	private final Consumer<Boolean> changed;
	private final Font font;
	private final List<FormattedCharSequence> lines;

	// A checkbox that draws its own label.
	public LegacyCheckbox(int x, int y, int width, int height, Component label, boolean selected, Consumer<Boolean> changed) {
		super(x, y, width, height, label, selected);
		this.changed = changed;
		this.font = null;
		this.lines = null;
	}

	// A checkbox whose label is drawn here, wrapped onto {@code lines}.
	public LegacyCheckbox(int x, int y, int width, int height, Component label, boolean selected, Consumer<Boolean> changed, Font font, List<FormattedCharSequence> lines) {
		super(x, y, width, height, label, selected, false);
		this.changed = changed;
		this.font = font;
		this.lines = lines;
	}

	@Override
	public void onPress() {
		super.onPress();
		this.changed.accept(this.selected());
	}

	@Override
	public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderWidget(graphics, mouseX, mouseY, partialTick);
		if (this.lines != null) {
			int color = 0xE0E0E0 | Mth.ceil(this.alpha * 255.0F) << 24;
			int y = this.getY() + (this.height - this.lines.size() * this.font.lineHeight) / 2 + 1;
			for (FormattedCharSequence line : this.lines) {
				graphics.drawString(this.font, line, this.getX() + 24, y, color);
				y += this.font.lineHeight;
			}
		}
	}
}
*///?}
