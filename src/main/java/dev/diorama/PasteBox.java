package dev.diorama;

import java.util.function.Predicate;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * A text box that lets {@code takes} see typed and pasted text first, and keeps it when that says
 * yes. A named class, not an anonymous one: its constructor's parameters are spelled out here.
 */
final class PasteBox extends EditBox {
	private final Predicate<String> takes;

	PasteBox(Font font, int x, int y, int width, int height, Component label, Predicate<String> takes) {
		super(font, x, y, width, height, label);
		this.takes = takes;
	}

	@Override
	public void insertText(String text) {
		if (!this.takes.test(text)) {
			super.insertText(text);
		}
	}
}
