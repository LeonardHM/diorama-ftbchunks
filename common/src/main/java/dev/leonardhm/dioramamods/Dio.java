package dev.leonardhm.dioramamods;

import dev.diorama.Claims;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * What Diorama keeps out of reach, found by reflection: a chunk's claim whether or not claims are
 * shown, and its right-click menu. Every call is safe to fail.
 */
public final class Dio {
	private static boolean claimsLooked;
	private static Field known;
	private static Constructor<?> region;

	private Dio() {
	}

	/** A chunk's claim as Diorama last had it from the claims mods, shown or not; null for none or unknown. */
	@SuppressWarnings("unchecked")
	public static Claims.@Nullable Claim claim(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
		try {
			if (!claimsLooked) {
				claimsLooked = true;
				known = Claims.class.getDeclaredField("known");
				known.setAccessible(true);
				region = Class.forName("dev.diorama.Claims$Region").getDeclaredConstructor(int.class, int.class);
				region.setAccessible(true);
			}
			if (known == null || region == null) {
				return null;
			}
			Map<ResourceKey<Level>, Map<Object, Claims.Claim[]>> all = (Map<ResourceKey<Level>, Map<Object, Claims.Claim[]>>) known.get(null);
			Map<Object, Claims.Claim[]> regions = all.get(dimension);
			if (regions == null) {
				return null;
			}
			Claims.Claim[] chunks = regions.get(region.newInstance(chunkX >> 5, chunkZ >> 5));
			return chunks == null ? null : chunks[Claims.index(chunkX, chunkZ)];
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			known = null;
			DioramaModsMod.LOGGER.debug("Couldn't read Diorama's claims", e);
			return null;
		}
	}

	/** A right-click menu info line ({@code MapMenu.Item.info}). */
	public static Object info(Component label) throws ReflectiveOperationException {
		return item().getMethod("info", Component.class).invoke(null, label);
	}

	/** A right-click menu entry ({@code MapMenu.Item.action}). */
	public static Object action(Component label, Runnable action) throws ReflectiveOperationException {
		return item().getMethod("action", Component.class, boolean.class, Runnable.class).invoke(null, label, true, action);
	}

	private static Class<?> item() throws ClassNotFoundException {
		return Class.forName("dev.diorama.MapMenu$Item");
	}

	/** A menu of items at a cursor, as Diorama opens its own. */
	public static Object menu(List<Object> items, Font font, double x, double y, int width, int height) throws ReflectiveOperationException {
		Class<?> menu = Class.forName("dev.diorama.MapMenu");
		Constructor<?> constructor = menu.getConstructor(List.class, Font.class, double.class, double.class, int.class, int.class);
		return constructor.newInstance(items, font, x, y, width, height);
	}

	/** Reads a private field. */
	public static Object read(Object owner, String name) throws ReflectiveOperationException {
		Field field = owner.getClass().getDeclaredField(name);
		field.setAccessible(true);
		return field.get(owner);
	}

	/** Writes a private field. */
	public static void write(Object owner, String name, Object value) throws ReflectiveOperationException {
		Field field = owner.getClass().getDeclaredField(name);
		field.setAccessible(true);
		field.set(owner, value);
	}

	/** Calls a no-argument method, public or not. */
	public static Object call(Object owner, String name) throws ReflectiveOperationException {
		Method method = owner.getClass().getDeclaredMethod(name);
		method.setAccessible(true);
		return method.invoke(owner);
	}
}
