package dev.leonardhm.dioramamods.mixin;

import dev.diorama.render.MapViewport;
import dev.leonardhm.dioramamods.ClaimChunks;
import dev.leonardhm.dioramamods.Dio;
import dev.leonardhm.dioramamods.DioramaModsMod;
import dev.leonardhm.dioramamods.Ftb;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FTB Chunks claiming on the full map: right-click menu entries and right-drag selection. */
@Mixin(targets = "dev.diorama.MapScreen", remap = false)
public abstract class MapScreenMixin {
	@Shadow(remap = false)
	private double pressX;
	@Shadow(remap = false)
	private double pressY;
	@Shadow(remap = false)
	private boolean pressOnMenu;
	@Shadow(remap = false)
	private int pressButton;
	@Shadow(remap = false)
	private String otherDimension;
	@Shadow(remap = false)
	private int layer;
	@Shadow(remap = false)
	private MapViewport.View lastView;

	/** Where the menu is opened, as the chunk it is for comes from the cursor. */
	@Inject(method = "openMenu", at = @At("HEAD"), remap = false, require = 0)
	private void dioramaMods$opening(double x, double y, CallbackInfo ci) {
		ClaimChunks.menuX = x;
		ClaimChunks.menuY = y;
	}

	/** The menu of a spot gets the chunk's entries. */
	@Inject(method = "spotItems", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
	private void dioramaMods$items(@Coerce Object found, @Coerce Object rough, CallbackInfoReturnable<List<Object>> cir) {
		if (this.otherDimension != null) {
			return;
		}
		int[] chunk = ClaimChunks.chunkAt(this.lastView, this.layer, ClaimChunks.menuX, ClaimChunks.menuY);
		if (chunk == null) {
			return;
		}
		List<Object> extra = ClaimChunks.items(List.of(chunk));
		if (!extra.isEmpty()) {
			List<Object> all = new ArrayList<>(cir.getReturnValue());
			all.addAll(extra);
			cir.setReturnValue(all);
		}
	}

	/** A right-drag selects chunks. */
	@Inject(method = "dragged", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private void dioramaMods$drag(double x, double y, int button, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
		if (button != 1 || this.pressButton != 1 || this.pressOnMenu || this.otherDimension != null || !Ftb.available()) {
			return;
		}
		try {
			if (drawing(this)) {
				return;
			}
			if (ClaimChunks.dragStart == null && Math.hypot(x - this.pressX, y - this.pressY) <= 3) {
				return;
			}
			if (ClaimChunks.dragStart == null) {
				ClaimChunks.dragStart = ClaimChunks.chunkAt(this.lastView, this.layer, this.pressX, this.pressY);
			}
			ClaimChunks.dragEnd = ClaimChunks.chunkAt(this.lastView, this.layer, x, y);
			Dio.write(this, "dragged", true);
			Dio.write(this, "menu", null);
			cir.setReturnValue(true);
		} catch (ReflectiveOperationException | RuntimeException e) {
			ClaimChunks.reset();
			DioramaModsMod.LOGGER.warn("Chunk selection failed", e);
		}
	}

	/** Letting go of the right button opens the menu for the selected area. */
	@Inject(method = "released", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private void dioramaMods$release(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
		if (button != 1) {
			return;
		}
		int[] from = ClaimChunks.dragStart;
		int[] to = ClaimChunks.dragEnd;
		ClaimChunks.reset();
		if (from == null || to == null) {
			return;
		}
		try {
			List<Object> items;
			if (ClaimChunks.count(from, to) > ClaimChunks.MAX_AREA) {
				items = new ArrayList<>();
				items.add(Dio.info(Component.translatable("diorama_mods.menu.too_big", ClaimChunks.MAX_AREA)));
			} else {
				items = ClaimChunks.items(ClaimChunks.rect(from, to));
			}
			this.pressButton = -1;
			if (!items.isEmpty()) {
				Screen screen = (Screen) (Object) this;
				Dio.write(this, "menu", Dio.menu(items, Minecraft.getInstance().font, x, y, screen.width, screen.height));
			}
			cir.setReturnValue(true);
		} catch (ReflectiveOperationException | RuntimeException e) {
			DioramaModsMod.LOGGER.warn("Couldn't open the chunk menu", e);
		}
	}

	/** The selection over the map. */
	@Inject(method = {"render", "m_88315_"}, at = @At("RETURN"), remap = false, require = 0)
	private void dioramaMods$selection(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (ClaimChunks.dragStart != null && this.lastView != null) {
			ClaimChunks.drawSelection(graphics, this.lastView, this.layer);
		}
	}

	private static boolean drawing(Object screen) throws ReflectiveOperationException {
		Object draw = Dio.read(screen, "draw");
		return (boolean) draw.getClass().getMethod("active").invoke(draw);
	}
}
