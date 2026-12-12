package dev.leonardhm.dioramamods.mixin;

import dev.leonardhm.dioramamods.ModsConfigScreen;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An Extras button beside Done in Diorama's settings, opening this addon's settings with the same live preview. */
@Mixin(targets = "dev.diorama.SettingsScreen", remap = false)
public abstract class SettingsScreenMixin extends Screen {
	@Shadow(remap = false)
	private int side;

	protected SettingsScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = {"init", "m_7856_"}, at = @At("RETURN"), remap = false, require = 0)
	private void dioramaMods$extras(CallbackInfo ci) {
		String done = CommonComponents.GUI_DONE.getString();
		for (var child : this.children()) {
			if (child instanceof Button button && button.getMessage().getString().equals(done)) {
				button.setX(this.side / 2 - 100);
				button.setWidth(124);
			}
		}
		this.addRenderableWidget(Button.builder(Component.translatable("diorama_mods.config.extras"), b -> this.minecraft.setScreen(new ModsConfigScreen(this)))
			.bounds(this.side / 2 + 28, this.height - 26, 72, 20).build());
	}
}
