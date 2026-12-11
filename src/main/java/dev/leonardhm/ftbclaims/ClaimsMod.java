package dev.leonardhm.ftbclaims;

import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

/** The mod itself: one key that opens the claims screen. Client only. */
@Mod("diorama_ftb_claims")
public final class ClaimsMod {
	public static final Logger LOGGER = LogUtils.getLogger();

	/** Made when Forge asks for key mappings; client only. */
	static KeyMapping openKey;

	public ClaimsMod() {
		if (FMLEnvironment.dist != Dist.CLIENT) {
			return;
		}
		FMLJavaModLoadingContext.get().getModEventBus().addListener(ClaimsMod::registerKeys);
		MinecraftForge.EVENT_BUS.addListener(ClaimsMod::onTick);
	}

	private static void registerKeys(RegisterKeyMappingsEvent event) {
		openKey = new KeyMapping("key.diorama_ftb_claims.open", GLFW.GLFW_KEY_K, "key.categories.diorama_ftb_claims");
		event.register(openKey);
	}

	private static void onTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END || openKey == null) {
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		while (openKey.consumeClick()) {
			if (mc.player == null || mc.screen != null) {
				continue;
			}
			if (ClaimsAddon.api() == null) {
				mc.player.displayClientMessage(Component.translatable("diorama_ftb_claims.no_map"), true);
			} else {
				mc.setScreen(new ClaimsScreen());
			}
		}
	}
}
