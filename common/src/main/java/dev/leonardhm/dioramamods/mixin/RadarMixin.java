package dev.leonardhm.dioramamods.mixin;

import dev.leonardhm.dioramamods.Cfg;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The size of the names on the minimap's radar, apart from the minimap's text size. */
@Mixin(targets = "dev.diorama.render.Radar", remap = false)
public abstract class RadarMixin {
	@Redirect(method = "draw", at = @At(value = "INVOKE", target = "Ldev/diorama/render/TextSize;scale(I)F", ordinal = 0), remap = false, require = 0)
	private static float dioramaMods$text(int percent) {
		int own = Cfg.get().radarTextSize;
		return dev.diorama.render.TextSize.scale(own > 0 ? own : percent);
	}
}
