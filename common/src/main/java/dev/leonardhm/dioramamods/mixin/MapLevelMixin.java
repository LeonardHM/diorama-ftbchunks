package dev.leonardhm.dioramamods.mixin;

import dev.diorama.Claims;
import dev.diorama.bake.TileKey;
import dev.diorama.render.MapTile;
import dev.leonardhm.dioramamods.Cfg;
import dev.leonardhm.dioramamods.DioramaModsMod;
import dev.leonardhm.dioramamods.FlatPaint;
import java.util.Map;
import java.util.WeakHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.Coerce;

/** The claim styles: flat, chunk-aligned claims, which also show in caves. */
@Mixin(targets = "dev.diorama.render.MapLevel", remap = false)
public abstract class MapLevelMixin {
	/** The style each tile's claims were last painted in. */
	private static final Map<Object, Cfg.ClaimsStyle> dioramaMods$painted = new WeakHashMap<>();

	/** A tile painted in another style paints again. */
	@Inject(method = "claims", at = @At("HEAD"), remap = false, require = 0)
	private void dioramaMods$restyle(TileKey key, MapTile tile, CallbackInfoReturnable<?> cir) {
		Cfg.ClaimsStyle style = Cfg.get().claimsStyle;
		Cfg.ClaimsStyle before = dioramaMods$painted.put(tile, style);
		if (before != null && before != style) {
			((MapTileAccess) (Object) tile).dioramaMods$setClaimsPainted(null);
		}
	}

	/** The flat styles paint caves too; the original paints only the surface. */
	@Redirect(method = "claims", at = @At(value = "INVOKE", target = "Ldev/diorama/bake/TileKey;isCave()Z"), remap = false, require = 0)
	private boolean dioramaMods$caves(TileKey key) {
		return key.isCave() && Cfg.get().claimsStyle == Cfg.ClaimsStyle.SURFACE;
	}

	/** In the flat styles, the chunk grid is what's painted, not the ground. */
	@Inject(method = "paintClaims", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private void dioramaMods$flat(@Coerce Object store, TileKey key, Claims.Snapshot claims, CallbackInfoReturnable<int[]> cir) {
		Cfg.ClaimsStyle style = Cfg.get().claimsStyle;
		if (style != Cfg.ClaimsStyle.SURFACE) {
			try {
				cir.setReturnValue(FlatPaint.paint(key, claims, style));
			} catch (RuntimeException e) {
				DioramaModsMod.LOGGER.warn("Couldn't paint claims in the {} style", style, e);
			}
		}
	}
}
