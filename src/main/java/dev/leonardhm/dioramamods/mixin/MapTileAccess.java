package dev.leonardhm.dioramamods.mixin;

import dev.diorama.Claims;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the addon make a tile paint its claims again, such as when the claim style changes. */
@Mixin(targets = "dev.diorama.render.MapTile", remap = false)
public interface MapTileAccess {
	@Accessor(value = "claimsPainted", remap = false)
	void dioramaMods$setClaimsPainted(Claims.Snapshot snapshot);
}
