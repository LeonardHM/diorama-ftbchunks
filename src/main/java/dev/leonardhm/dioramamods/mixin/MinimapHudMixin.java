package dev.leonardhm.dioramamods.mixin;

import dev.diorama.Settings;
import dev.leonardhm.dioramamods.DioramaModsMod;
import dev.leonardhm.dioramamods.InfoLines;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The lines under the minimap. Diorama is told it has as many blank lines as this addon has, with
 * a size that makes them as tall as the real ones, so it makes room; the addon draws the real ones.
 */
@Mixin(targets = "dev.diorama.MinimapHud", remap = false)
public abstract class MinimapHudMixin {
	@Inject(method = "infoLines", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
	private void dioramaMods$lines(Settings settings, Entity viewer, Minecraft mc, CallbackInfoReturnable<List<Object>> cir) {
		try {
			InfoLines.update(settings, viewer, mc);
			List<Object> blanks = new ArrayList<>();
			for (int i = 0; i < InfoLines.current().size(); i++) {
				Object blank = InfoLines.blank();
				if (blank == null) {
					return;
				}
				blanks.add(blank);
			}
			cir.setReturnValue(blanks);
		} catch (RuntimeException | LinkageError e) {
			DioramaModsMod.LOGGER.warn("Couldn't work out the minimap lines", e);
		}
	}

	/** Makes the blank lines as tall, together, as the real ones. */
	@Redirect(method = "draw", at = @At(value = "INVOKE", target = "Ldev/diorama/render/TextSize;scale(I)F", ordinal = 0), remap = false, require = 0)
	private float dioramaMods$height(int percent) {
		int lines = InfoLines.current().size();
		if (lines == 0) {
			return dev.diorama.render.TextSize.scale(percent);
		}
		return (InfoLines.height() - 0.01F) / (10F * lines);
	}

	@Inject(method = "draw", at = @At("RETURN"), remap = false, require = 0)
	private void dioramaMods$draw(GuiGraphics graphics, float partialTick, @Coerce Object anchor, int[] effects, int bossBars, int wanted, CallbackInfoReturnable<int[]> cir) {
		int[] bounds = cir.getReturnValue();
		if (bounds != null && bounds.length >= 7) {
			InfoLines.draw(graphics, bounds[4], bounds[5], bounds[6]);
		}
	}
}
