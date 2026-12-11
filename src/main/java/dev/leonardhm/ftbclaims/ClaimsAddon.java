package dev.leonardhm.ftbclaims;

import dev.diorama.api.DioramaAddon;
import dev.diorama.api.DioramaApi;
import dev.diorama.api.DioramaEntrypoint;
import org.jspecify.annotations.Nullable;

/**
 * What Diorama finds and calls once the game has loaded. Only this class and the screen touch
 * {@code dev.diorama.api}; Diorama is a required dependency, so that is safe.
 */
@DioramaEntrypoint
public final class ClaimsAddon implements DioramaAddon {
	private static volatile @Nullable DioramaApi api;

	@Override
	public void onReady(DioramaApi api) {
		ClaimsAddon.api = api;
		ClaimsMod.LOGGER.info("Diorama {} API ready: the claims screen can open", api.apiVersion());
	}

	/** Diorama's API, or null before {@link #onReady}, or if Diorama switched this addon off. */
	public static @Nullable DioramaApi api() {
		return api;
	}
}
