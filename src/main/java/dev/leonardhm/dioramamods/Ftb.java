package dev.leonardhm.dioramamods;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.ModList;
import org.jspecify.annotations.Nullable;

/**
 * Asks FTB Chunks' server to claim, unclaim and force load chunks, by reflection, so this mod
 * needs no FTB Chunks jar to build and works across its versions: it sends the same request
 * FTB Chunks' own map sends.
 */
public final class Ftb {
	/** FTB Chunks' four requests, by the names of its operations. */
	public enum Action {
		CLAIM, UNCLAIM, LOAD, UNLOAD
	}

	private static boolean started;
	private static boolean failed;
	private static Class<?> operationType;
	private static Constructor<?> requestConstructor;
	private static Method xzOf;
	private static @Nullable Method sendOwn;
	private static @Nullable Method sendStatic;

	private Ftb() {
	}

	/** Whether FTB Chunks is installed and its request was found. */
	public static boolean available() {
		if (!started) {
			started = true;
			if (!ModList.get().isLoaded("ftbchunks")) {
				failed = true;
			} else {
				try {
					lookUp();
				} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
					failed = true;
					DioramaModsMod.LOGGER.warn("Couldn't find FTB Chunks' chunk request", e);
				}
			}
		}
		return !failed;
	}

	private static void lookUp() throws ReflectiveOperationException {
		Class<?> packet = Class.forName("dev.ftb.mods.ftbchunks.net.RequestChunkChangePacket");
		for (Constructor<?> constructor : packet.getConstructors()) {
			Class<?>[] types = constructor.getParameterTypes();
			if ((types.length == 2 || types.length == 4) && types[0].isEnum() && types[1] == Set.class) {
				requestConstructor = constructor;
				operationType = types[0];
				break;
			}
		}
		if (requestConstructor == null) {
			throw new NoSuchMethodException("RequestChunkChangePacket(operation, chunks)");
		}
		xzOf = Class.forName("dev.ftb.mods.ftblibrary.math.XZ").getMethod("of", int.class, int.class);
		try {
			sendOwn = packet.getMethod("sendToServer");
		} catch (NoSuchMethodException e) {
			sendStatic = sender(packet, "dev.ftb.mods.ftblibrary.platform.network.Play2ServerNetworking", "send");
			if (sendStatic == null) {
				sendStatic = sender(packet, "dev.architectury.networking.NetworkManager", "sendToServer");
			}
			if (sendStatic == null) {
				throw new NoSuchMethodException("a way to send the request to the server");
			}
		}
		for (Action action : Action.values()) {
			boolean found = false;
			for (Object constant : operationType.getEnumConstants()) {
				found |= ((Enum<?>) constant).name().equals(action.name());
			}
			if (!found) {
				throw new NoSuchFieldException(operationType.getName() + "." + action.name());
			}
		}
	}

	private static @Nullable Method sender(Class<?> packet, String owner, String name) {
		try {
			for (Method method : Class.forName(owner).getMethods()) {
				if (method.getName().equals(name) && Modifier.isStatic(method.getModifiers())
					&& method.getParameterCount() == 1 && method.getParameterTypes()[0].isAssignableFrom(packet)) {
					return method;
				}
			}
		} catch (ClassNotFoundException | LinkageError e) {
			// Not this version's way.
		}
		return null;
	}

	/** Asks the server to do {@code action} to each chunk ({@code {x, z}}). Client thread. */
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void request(Action action, Collection<int[]> chunks) {
		if (!available() || chunks.isEmpty() || !Minecraft.getInstance().isSameThread()) {
			return;
		}
		try {
			Object operation = Enum.valueOf((Class<? extends Enum>) operationType, action.name());
			Set<Object> xz = new HashSet<>();
			for (int[] chunk : chunks) {
				xz.add(xzOf.invoke(null, chunk[0], chunk[1]));
			}
			// Not as an admin, and as the player's own team.
			Object packet = requestConstructor.getParameterCount() == 2
				? requestConstructor.newInstance(operation, xz)
				: requestConstructor.newInstance(operation, xz, false, Optional.empty());
			if (sendOwn != null) {
				sendOwn.invoke(packet);
			} else {
				sendStatic.invoke(null, packet);
			}
		} catch (InvocationTargetException e) {
			DioramaModsMod.LOGGER.warn("FTB Chunks couldn't send a chunk request", e);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			failed = true;
			DioramaModsMod.LOGGER.warn("Couldn't send a chunk request to FTB Chunks", e);
		}
	}
}
